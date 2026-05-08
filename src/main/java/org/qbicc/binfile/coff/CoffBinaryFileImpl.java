package org.qbicc.binfile.coff;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFileFormat;
import org.qbicc.binfile.BinaryFileFormatException;
import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.Segment;
import org.qbicc.binfile.Symbol;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolType;

/**
 * Implementation of {@link CoffBinaryFile} that parses COFF/PE object files from a {@link MemorySegment}.
 */
final class CoffBinaryFileImpl implements CoffBinaryFile {
    private static final ValueLayout.OfShort SHORT_LE = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);
    private static final ValueLayout.OfInt INT_LE = ValueLayout.JAVA_INT_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);

    private final MemorySegment data;
    private final CoffMachineType coffMachineType;
    private final MachineType machineType;
    private final Set<CoffFileFlag> characteristics;
    private final Instant timestamp;
    private final boolean isPE;
    private final PeOptionalHeaderImpl peOptionalHeader;
    private final long pointerToSymbolTable;
    private final int numberOfSymbols;
    private final int sectionCount;
    private final long sectionHeaderOffset;

    private volatile List<CoffSectionImpl> sections;
    private volatile List<CoffSymbolImpl> symbols;
    private volatile List<CoffSegmentImpl> segments;
    private volatile Symbol[] sortedSymbols;
    private volatile List<PeImportEntry> imports;
    private volatile List<PeExportEntry> exports;

    private CoffBinaryFileImpl(MemorySegment data, CoffMachineType coffMachineType,
                                MachineType machineType, Set<CoffFileFlag> characteristics, Instant timestamp,
                                boolean isPE, PeOptionalHeaderImpl peOptionalHeader,
                                long pointerToSymbolTable, int numberOfSymbols,
                                int sectionCount, long sectionHeaderOffset) {
        this.data = data;
        this.coffMachineType = coffMachineType;
        this.machineType = machineType;
        this.characteristics = characteristics;
        this.timestamp = timestamp;
        this.isPE = isPE;
        this.peOptionalHeader = peOptionalHeader;
        this.pointerToSymbolTable = pointerToSymbolTable;
        this.numberOfSymbols = numberOfSymbols;
        this.sectionCount = sectionCount;
        this.sectionHeaderOffset = sectionHeaderOffset;
    }

    /**
     * Parse a COFF object file from raw data.
     *
     * @param segment the memory segment containing the COFF file data
     * @return the parsed COFF object file
     * @throws BinaryFileFormatException if the data is not a valid COFF file
     */
    public static CoffBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        if (segment.byteSize() < 20) {
            throw new BinaryFileFormatException("COFF file too small");
        }

        // Check for PE (starts with "MZ" DOS stub)
        long coffHeaderOffset = 0;
        int mz = Short.toUnsignedInt(segment.get(SHORT_LE, 0));
        if (mz == 0x5A4D) { // "MZ"
            if (segment.byteSize() < 64) {
                throw new BinaryFileFormatException("PE DOS stub too small");
            }
            // e_lfanew at offset 0x3C points to PE signature
            long peOffset = Integer.toUnsignedLong(segment.get(INT_LE, 0x3C));
            if (peOffset + 4 + 20 > segment.byteSize()) {
                throw new BinaryFileFormatException("Invalid PE signature offset");
            }
            // Verify PE signature "PE\0\0"
            int peSig = segment.get(INT_LE, peOffset);
            if (peSig != 0x00004550) { // "PE\0\0" in little-endian
                throw new BinaryFileFormatException("Invalid PE signature: 0x" + Integer.toHexString(peSig));
            }
            coffHeaderOffset = peOffset + 4;
        }

        // COFF header: 20 bytes
        int machine = Short.toUnsignedInt(segment.get(SHORT_LE, coffHeaderOffset));
        int numSections = Short.toUnsignedInt(segment.get(SHORT_LE, coffHeaderOffset + 2));
        int timeDateStamp = segment.get(INT_LE, coffHeaderOffset + 4);
        long ptrSymbolTable = Integer.toUnsignedLong(segment.get(INT_LE, coffHeaderOffset + 8));
        int numSymbols = segment.get(INT_LE, coffHeaderOffset + 12);
        int sizeOfOptionalHeader = Short.toUnsignedInt(segment.get(SHORT_LE, coffHeaderOffset + 16));
        int chars = Short.toUnsignedInt(segment.get(SHORT_LE, coffHeaderOffset + 18));

        CoffMachineType coffMachine = findMachineType(machine);
        MachineType mt = mapMachineType(coffMachine);
        boolean isPE = sizeOfOptionalHeader > 0;

        // Parse PE optional header if present
        PeOptionalHeaderImpl peOptHdr = null;
        long optionalHeaderOffset = coffHeaderOffset + 20;
        if (isPE) {
            peOptHdr = PeOptionalHeaderImpl.parse(segment, optionalHeaderOffset, sizeOfOptionalHeader);
        }

        // Section headers start after the COFF header + optional header
        long shOff = optionalHeaderOffset + sizeOfOptionalHeader;

        return new CoffBinaryFileImpl(segment, coffMachine, mt, CoffFileFlag.fromRawValue(chars),
                Instant.ofEpochSecond(Integer.toUnsignedLong(timeDateStamp)),
                isPE, peOptHdr, ptrSymbolTable, numSymbols, numSections, shOff);
    }

    private List<CoffSectionImpl> parseSections() {
        List<CoffSectionImpl> s = this.sections;
        if (s == null) {
            s = CoffSectionImpl.parseAll(this, data, sectionHeaderOffset, sectionCount);
            this.sections = s;
        }
        return s;
    }

    private List<CoffSymbolImpl> parseSymbols() {
        List<CoffSymbolImpl> s = this.symbols;
        if (s == null) {
            s = parseAllSymbols();
            this.symbols = s;
            // Trigger relocation parsing now that symbols are available
            for (CoffSectionImpl sec : parseSections()) {
                sec.parseRelocations(data, s);
            }
        }
        return s;
    }

    private List<CoffSymbolImpl> parseAllSymbols() {
        if (pointerToSymbolTable == 0 || numberOfSymbols <= 0) {
            return List.of();
        }

        List<CoffSectionImpl> secs = parseSections();

        // Locate string table (immediately after the symbol table)
        long stringTableOffset = pointerToSymbolTable + (long) numberOfSymbols * 18;
        MemorySegment stringTable = MemorySegment.NULL;
        if (stringTableOffset + 4 <= data.byteSize()) {
            int stringTableSize = data.get(INT_LE, stringTableOffset);
            if (stringTableSize > 4 && stringTableOffset + stringTableSize <= data.byteSize()) {
                stringTable = data.asSlice(stringTableOffset, stringTableSize);
            }
        }

        List<CoffSymbolImpl> allSymbols = new ArrayList<>();
        int i = 0;
        while (i < numberOfSymbols) {
            long off = pointerToSymbolTable + (long) i * 18;

            // Name: 8 bytes
            String symName = readSymbolName(data, off, stringTable);

            // Value: 4 bytes
            long value = Integer.toUnsignedLong(data.get(INT_LE, off + 8));

            // SectionNumber: 2 bytes (1-based, 0 = undefined, -1 = absolute, -2 = debug)
            short sectionNumber = data.get(SHORT_LE, off + 12);

            // Type: 2 bytes
            int symType = Short.toUnsignedInt(data.get(SHORT_LE, off + 14));

            // StorageClass: 1 byte
            int storageClassVal = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, off + 16));

            // NumberOfAuxSymbols: 1 byte
            int numAux = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, off + 17));

            CoffStorageClass sc = findStorageClass(storageClassVal);

            // Map to generic binding
            SymbolBinding binding = switch (sc) {
                case IMAGE_SYM_CLASS_EXTERNAL -> SymbolBinding.GLOBAL;
                case IMAGE_SYM_CLASS_WEAK_EXTERNAL -> SymbolBinding.WEAK;
                default -> SymbolBinding.LOCAL;
            };

            // Map to generic type
            SymbolType type;
            if ((symType & 0xF0) == 0x20) {
                type = SymbolType.FUNCTION;
            } else {
                type = switch (sc) {
                    case IMAGE_SYM_CLASS_FILE -> SymbolType.FILE;
                    case IMAGE_SYM_CLASS_SECTION -> SymbolType.SECTION;
                    default -> SymbolType.NONE;
                };
            }

            // Find section (1-based)
            CoffSectionImpl symSection = null;
            if (sectionNumber > 0 && sectionNumber <= secs.size()) {
                symSection = secs.get(sectionNumber - 1);
            }

            allSymbols.add(new CoffSymbolImpl(this, symName, value, 0,
                    binding, type, sc, numAux, symSection));

            // Skip auxiliary symbol entries
            i += 1 + numAux;
        }

        // Compute symbol sizes by sorting symbols within each section by value
        computeSymbolSizes(allSymbols, secs);

        return Collections.unmodifiableList(allSymbols);
    }

    private void computeSymbolSizes(List<CoffSymbolImpl> allSymbols, List<CoffSectionImpl> secs) {
        // Group symbols by section and sort by value to compute sizes
        for (CoffSectionImpl sec : secs) {
            List<CoffSymbolImpl> secSymbols = new ArrayList<>();
            for (CoffSymbolImpl sym : allSymbols) {
                if (sym.section() == sec) {
                    secSymbols.add(sym);
                }
            }
            if (secSymbols.isEmpty()) continue;
            secSymbols.sort(Comparator.comparingLong(CoffSymbolImpl::value));
            for (int j = 0; j < secSymbols.size() - 1; j++) {
                long sz = secSymbols.get(j + 1).value() - secSymbols.get(j).value();
                secSymbols.get(j).setSize(sz);
            }
            // Last symbol: size extends to end of section
            CoffSymbolImpl last = secSymbols.getLast();
            long lastSize = sec.size() - last.value();
            if (lastSize > 0) {
                last.setSize(lastSize);
            }
        }
    }

    private List<CoffSegmentImpl> parseSegments() {
        List<CoffSegmentImpl> s = this.segments;
        if (s == null) {
            s = CoffSegmentImpl.createSegments(this, parseSections());
            this.segments = s;
        }
        return s;
    }

    private Symbol[] sortedSymbols() {
        Symbol[] ss = this.sortedSymbols;
        if (ss == null) {
            List<CoffSymbolImpl> syms = parseSymbols();
            ss = syms.toArray(Symbol[]::new);
            Arrays.sort(ss, Comparator.comparing(Symbol::name));
            this.sortedSymbols = ss;
        }
        return ss;
    }

    @Override
    public CoffMachineType coffMachineType() {
        return coffMachineType;
    }

    @Override
    public Set<CoffFileFlag> characteristics() {
        return characteristics;
    }

    @Override
    public Instant timestamp() {
        return timestamp;
    }

    @Override
    public boolean isPE() {
        return isPE;
    }

    @Override
    public Optional<PeOptionalHeader> peOptionalHeader() {
        return Optional.ofNullable(peOptionalHeader);
    }

    @Override
    public OptionalLong entryPoint() {
        if (peOptionalHeader != null && peOptionalHeader.entryPointRva() != 0) {
            return OptionalLong.of(peOptionalHeader.imageBase() + peOptionalHeader.entryPointRva());
        }
        return OptionalLong.empty();
    }

    @Override
    public BinaryFileType binaryFileType() {
        if (!isPE) return BinaryFileType.OBJECT;
        if (characteristics.contains(CoffFileFlag.IMAGE_FILE_DLL)) return BinaryFileType.SHARED_LIBRARY;
        if (characteristics.contains(CoffFileFlag.IMAGE_FILE_EXECUTABLE_IMAGE)) return BinaryFileType.EXECUTABLE;
        return BinaryFileType.OBJECT;
    }

    @Override
    public BinaryFileFormat format() {
        return BinaryFileFormat.COFF;
    }

    @Override
    public MachineType machineType() {
        return machineType;
    }

    @Override
    public ByteOrder byteOrder() {
        return ByteOrder.LITTLE_ENDIAN;
    }

    @Override
    public int sectionCount() {
        return parseSections().size();
    }

    @Override
    public CoffSectionImpl section(int index) {
        return parseSections().get(index);
    }

    @Override
    public List<? extends Section> sections() {
        return parseSections();
    }

    @Override
    public int symbolCount() {
        return parseSymbols().size();
    }

    @Override
    public CoffSymbolImpl symbol(int index) {
        return parseSymbols().get(index);
    }

    @Override
    public List<? extends Symbol> symbols() {
        return parseSymbols();
    }

    @Override
    public Symbol findSymbol(String name) {
        Symbol[] ss = sortedSymbols();
        int idx = Arrays.binarySearch(ss, null, (a, b) -> {
            String aName = a != null ? a.name() : name;
            String bName = b != null ? b.name() : name;
            return aName.compareTo(bName);
        });
        return idx >= 0 ? ss[idx] : null;
    }

    @Override
    public int segmentCount() {
        return parseSegments().size();
    }

    @Override
    public CoffSegmentImpl segment(int index) {
        return parseSegments().get(index);
    }

    @Override
    public List<? extends Segment> segments() {
        return parseSegments();
    }

    @Override
    public MemorySegment data() {
        return data;
    }

    /**
     * Convert a relative virtual address (RVA) to a file offset using the section table.
     *
     * @param rva the RVA to convert
     * @return the file offset, or -1 if the RVA is not within any section
     */
    long rvaToFileOffset(long rva) {
        for (CoffSectionImpl sec : parseSections()) {
            long secRva = sec.virtualAddress().orElse(0);
            long secSize = sec.virtualSize().orElse(sec.size());
            if (rva >= secRva && rva < secRva + secSize) {
                return sec.fileOffset() + (rva - secRva);
            }
        }
        return -1;
    }

    @Override
    public List<PeImportEntry> imports() {
        List<PeImportEntry> i = this.imports;
        if (i == null) {
            i = parseImports();
            this.imports = i;
        }
        return i;
    }

    @Override
    public List<PeExportEntry> exports() {
        List<PeExportEntry> e = this.exports;
        if (e == null) {
            e = parseExports();
            this.exports = e;
        }
        return e;
    }

    @Override
    public List<String> neededLibraries() {
        List<String> result = new ArrayList<>();
        for (PeImportEntry ie : imports()) {
            String lib = ie.libraryName();
            if (!result.contains(lib)) {
                result.add(lib);
            }
        }
        return List.copyOf(result);
    }

    private List<PeImportEntry> parseImports() {
        if (peOptionalHeader == null) return List.of();
        PeDataDirectory importDir = peOptionalHeader.dataDirectory(PeDataDirectoryIndex.IMPORT_TABLE);
        if (!importDir.isPresent()) return List.of();

        long importTableFileOff = rvaToFileOffset(importDir.virtualAddress());
        if (importTableFileOff < 0) return List.of();

        boolean is64 = peOptionalHeader.isPE32Plus();
        List<PeImportEntry> result = new ArrayList<>();

        // Each Import Directory Table entry is 20 bytes
        // Terminated by an all-zero entry
        long entryOff = importTableFileOff;
        while (true) {
            if (entryOff + 20 > data.byteSize()) break;
            long iltRva = Integer.toUnsignedLong(data.get(INT_LE, entryOff));       // OriginalFirstThunk (ILT RVA)
            // timestamp at entryOff+4
            // forwarderChain at entryOff+8
            long nameRva = Integer.toUnsignedLong(data.get(INT_LE, entryOff + 12)); // Name RVA
            // firstThunk at entryOff+16 (IAT RVA)

            // All-zero entry terminates
            if (iltRva == 0 && nameRva == 0) break;

            String dllName = "";
            long nameFileOff = rvaToFileOffset(nameRva);
            if (nameFileOff >= 0 && nameFileOff < data.byteSize()) {
                dllName = readCString(data, nameFileOff);
            }

            // Parse Import Lookup Table (ILT)
            if (iltRva != 0) {
                long iltFileOff = rvaToFileOffset(iltRva);
                if (iltFileOff >= 0) {
                    long iltOff = iltFileOff;
                    int entrySize = is64 ? 8 : 4;
                    while (iltOff + entrySize <= data.byteSize()) {
                        long entry;
                        if (is64) {
                            entry = data.get(ValueLayout.JAVA_LONG_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN), iltOff);
                        } else {
                            entry = Integer.toUnsignedLong(data.get(INT_LE, iltOff));
                        }
                        if (entry == 0) break;

                        boolean byOrdinal = is64 ? (entry < 0) : ((entry & 0x80000000L) != 0);
                        if (byOrdinal) {
                            int ordinal = (int) (entry & 0xFFFF);
                            result.add(new PeImportEntryImpl(dllName, ordinal));
                        } else {
                            long hintNameRva = entry & (is64 ? 0x7FFFFFFFFFFFFFFFL : 0x7FFFFFFFL);
                            long hintNameFileOff = rvaToFileOffset(hintNameRva);
                            if (hintNameFileOff >= 0 && hintNameFileOff + 2 < data.byteSize()) {
                                int hint = Short.toUnsignedInt(data.get(SHORT_LE, hintNameFileOff));
                                String symName = readCString(data, hintNameFileOff + 2);
                                result.add(new PeImportEntryImpl(dllName, symName, hint));
                            }
                        }
                        iltOff += entrySize;
                    }
                }
            }

            entryOff += 20;
        }
        return List.copyOf(result);
    }

    private List<PeExportEntry> parseExports() {
        if (peOptionalHeader == null) return List.of();
        PeDataDirectory exportDir = peOptionalHeader.dataDirectory(PeDataDirectoryIndex.EXPORT_TABLE);
        if (!exportDir.isPresent()) return List.of();

        long exportTableFileOff = rvaToFileOffset(exportDir.virtualAddress());
        if (exportTableFileOff < 0) return List.of();

        long exportDirRva = exportDir.virtualAddress();
        long exportDirEnd = exportDirRva + exportDir.size();

        // Export Directory Table fields
        // +0: Characteristics (4), +4: TimeDateStamp (4), +8: MajorVersion (2), +10: MinorVersion (2)
        // +12: Name RVA (4), +16: OrdinalBase (4), +20: NumberOfFunctions (4)
        // +24: NumberOfNames (4), +28: AddressOfFunctions RVA (4)
        // +32: AddressOfNames RVA (4), +36: AddressOfNameOrdinals RVA (4)
        int ordinalBase = data.get(INT_LE, exportTableFileOff + 16);
        int numberOfFunctions = data.get(INT_LE, exportTableFileOff + 20);
        int numberOfNames = data.get(INT_LE, exportTableFileOff + 24);
        long eatRva = Integer.toUnsignedLong(data.get(INT_LE, exportTableFileOff + 28));
        long namePointerRva = Integer.toUnsignedLong(data.get(INT_LE, exportTableFileOff + 32));
        long ordinalTableRva = Integer.toUnsignedLong(data.get(INT_LE, exportTableFileOff + 36));

        long eatFileOff = rvaToFileOffset(eatRva);
        long namePointerFileOff = rvaToFileOffset(namePointerRva);
        long ordinalTableFileOff = rvaToFileOffset(ordinalTableRva);

        if (eatFileOff < 0) return List.of();

        // Build name-to-ordinal mapping
        String[] namesByOrdinal = new String[numberOfFunctions];
        if (namePointerFileOff >= 0 && ordinalTableFileOff >= 0) {
            for (int i = 0; i < numberOfNames; i++) {
                long npRva = Integer.toUnsignedLong(data.get(INT_LE, namePointerFileOff + (long) i * 4));
                int ordIdx = Short.toUnsignedInt(data.get(SHORT_LE, ordinalTableFileOff + (long) i * 2));
                long npFileOff = rvaToFileOffset(npRva);
                if (npFileOff >= 0 && ordIdx < numberOfFunctions) {
                    namesByOrdinal[ordIdx] = readCString(data, npFileOff);
                }
            }
        }

        List<PeExportEntry> result = new ArrayList<>();
        for (int i = 0; i < numberOfFunctions; i++) {
            long funcRva = Integer.toUnsignedLong(data.get(INT_LE, eatFileOff + (long) i * 4));
            if (funcRva == 0) continue; // unused entry

            int ordinal = ordinalBase + i;
            String name = namesByOrdinal[i];
            String forwardedTo = null;

            // If the RVA points within the export directory, it's a forwarder
            if (funcRva >= exportDirRva && funcRva < exportDirEnd) {
                long fwdFileOff = rvaToFileOffset(funcRva);
                if (fwdFileOff >= 0) {
                    forwardedTo = readCString(data, fwdFileOff);
                }
            }

            result.add(new PeExportEntryImpl(name, ordinal, funcRva, forwardedTo));
        }
        return List.copyOf(result);
    }

    private static String readCString(MemorySegment seg, long offset) {
        if (offset >= seg.byteSize()) return "";
        return seg.getString(offset, StandardCharsets.UTF_8);
    }

    long pointerToSymbolTable() {
        return pointerToSymbolTable;
    }

    int numberOfSymbols() {
        return numberOfSymbols;
    }

    private static String readSymbolName(MemorySegment fileData, long offset,
                                          MemorySegment stringTable) {
        // First 4 bytes: if all zeros, bytes 4-7 are an offset into string table
        int first4 = fileData.get(INT_LE, offset);
        if (first4 == 0) {
            long strOff = Integer.toUnsignedLong(fileData.get(INT_LE, offset + 4));
            if (!stringTable.equals(MemorySegment.NULL)) {
                return stringTable.getString(strOff, StandardCharsets.UTF_8);
            }
            return "";
        }
        // Otherwise, read up to 8 bytes as a null-terminated string
        int len = 0;
        byte[] nameBytes = new byte[8];
        for (int j = 0; j < 8; j++) {
            if ((nameBytes[j] = fileData.get(ValueLayout.JAVA_BYTE, offset + j)) == 0) {
                len = j;
                break;
            }
        }
        return new String(nameBytes, 0, len);
    }

    private static CoffMachineType findMachineType(int rawValue) {
        return CoffMachineType.forRawValue(rawValue, CoffMachineType.IMAGE_FILE_MACHINE_UNKNOWN);
    }

    private static CoffStorageClass findStorageClass(int rawValue) {
        return CoffStorageClass.forRawValue(rawValue, CoffStorageClass.IMAGE_SYM_CLASS_NULL);
    }

    private static MachineType mapMachineType(CoffMachineType coffMachine) throws BinaryFileFormatException {
        return switch (coffMachine) {
            case IMAGE_FILE_MACHINE_I386 -> MachineType.X86;
            case IMAGE_FILE_MACHINE_AMD64 -> MachineType.X86_64;
            case IMAGE_FILE_MACHINE_ARM, IMAGE_FILE_MACHINE_ARMNT -> MachineType.ARM;
            case IMAGE_FILE_MACHINE_ARM64 -> MachineType.AARCH64;
            case IMAGE_FILE_MACHINE_POWERPC -> MachineType.PPC32;
            case IMAGE_FILE_MACHINE_RISCV32 -> MachineType.RISCV32;
            case IMAGE_FILE_MACHINE_RISCV64 -> MachineType.RISCV64;
            case IMAGE_FILE_MACHINE_LOONGARCH32 -> MachineType.MIPS; // fallback
            case IMAGE_FILE_MACHINE_LOONGARCH64 -> MachineType.LOONGARCH64;
            default -> throw new BinaryFileFormatException("Unsupported COFF machine type: " + coffMachine);
        };
    }
}
