package org.qbicc.binfile.elf;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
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

/**
 * Implementation of {@link ElfBinaryFile} that parses ELF object files from a {@link MemorySegment}.
 */
final class ElfBinaryFileImpl implements ElfBinaryFile {
    private final MemorySegment data;
    private final ElfClass elfClass;
    private final ByteOrder byteOrder;
    private final ElfOsAbi osAbi;
    private final ElfFileType fileType;
    private final MachineType machineType;
    private final long entryPoint;
    private final Set<ElfProcessorFlag> processorFlags;

    // lazily computed
    private final int sectionCount;
    private final long sectionHeaderOffset;
    private final int sectionHeaderEntrySize;
    private final int stringTableIndex;
    private final int programHeaderCount;
    private final long programHeaderOffset;
    private final int programHeaderEntrySize;

    private volatile List<ElfSectionImpl> sections;
    private volatile List<ElfSymbolImpl> symbols;
    private volatile List<ElfSymbolImpl> dynamicSymbols;
    private volatile List<ElfSegmentImpl> segments;
    private volatile Symbol[] sortedSymbols;
    private volatile List<ElfDynamicEntry> dynamicEntries;

    private ElfBinaryFileImpl(MemorySegment data, ElfClass elfClass, ByteOrder byteOrder,
                              ElfOsAbi osAbi, ElfFileType fileType, MachineType machineType,
                              long entryPoint, Set<ElfProcessorFlag> processorFlags, int sectionCount,
                              long sectionHeaderOffset, int sectionHeaderEntrySize,
                              int stringTableIndex, int programHeaderCount,
                              long programHeaderOffset, int programHeaderEntrySize) {
        this.data = data;
        this.elfClass = elfClass;
        this.byteOrder = byteOrder;
        this.osAbi = osAbi;
        this.fileType = fileType;
        this.machineType = machineType;
        this.entryPoint = entryPoint;
        this.processorFlags = processorFlags;
        this.sectionCount = sectionCount;
        this.sectionHeaderOffset = sectionHeaderOffset;
        this.sectionHeaderEntrySize = sectionHeaderEntrySize;
        this.stringTableIndex = stringTableIndex;
        this.programHeaderCount = programHeaderCount;
        this.programHeaderOffset = programHeaderOffset;
        this.programHeaderEntrySize = programHeaderEntrySize;
    }

    /**
     * Parse an ELF object file from raw data.
     *
     * @param segment the memory segment containing the ELF file data
     * @return the parsed ELF object file
     * @throws BinaryFileFormatException if the data is not a valid ELF file
     */
    public static ElfBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        if (segment.byteSize() < 16) {
            throw new BinaryFileFormatException("ELF file too small");
        }
        // e_ident[EI_CLASS]
        int classVal = Byte.toUnsignedInt(segment.get(ValueLayout.JAVA_BYTE, 4));
        ElfClass elfClass = switch (classVal) {
            case 1 -> ElfClass.ELFCLASS32;
            case 2 -> ElfClass.ELFCLASS64;
            default -> throw new BinaryFileFormatException("Unknown ELF class: " + classVal);
        };
        boolean is64 = elfClass == ElfClass.ELFCLASS64;
        // e_ident[EI_DATA]
        int dataVal = Byte.toUnsignedInt(segment.get(ValueLayout.JAVA_BYTE, 5));
        ByteOrder bo = switch (dataVal) {
            case 1 -> ByteOrder.LITTLE_ENDIAN;
            case 2 -> ByteOrder.BIG_ENDIAN;
            default -> throw new BinaryFileFormatException("Unknown ELF data encoding: " + dataVal);
        };
        // e_ident[EI_OSABI]
        int osAbiVal = Byte.toUnsignedInt(segment.get(ValueLayout.JAVA_BYTE, 7));
        ElfOsAbi osAbi = findOsAbi(osAbiVal);
        // Now read header fields with correct byte order
        ValueLayout.OfShort SHORT = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(bo);
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(bo);
        ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(bo);

        int fileTypeVal = Short.toUnsignedInt(segment.get(SHORT, 16));
        ElfFileType fileType = findFileType(fileTypeVal);
        int machineVal = Short.toUnsignedInt(segment.get(SHORT, 18));
        MachineType machineType = mapElfMachine(machineVal, bo);

        long entryPoint;
        long sectionHeaderOffset;
        int flags;
        int sectionHeaderEntrySize;
        int sectionCount;
        int stringTableIndex;
        long programHeaderOffset;
        int programHeaderEntrySize;
        int programHeaderCount;

        if (is64) {
            if (segment.byteSize() < 64) {
                throw new BinaryFileFormatException("ELF64 header too small");
            }
            entryPoint = segment.get(LONG, 24);
            programHeaderOffset = segment.get(LONG, 32);
            sectionHeaderOffset = segment.get(LONG, 40);
            flags = segment.get(INT, 48);
            programHeaderEntrySize = Short.toUnsignedInt(segment.get(SHORT, 54));
            programHeaderCount = Short.toUnsignedInt(segment.get(SHORT, 56));
            sectionHeaderEntrySize = Short.toUnsignedInt(segment.get(SHORT, 58));
            sectionCount = Short.toUnsignedInt(segment.get(SHORT, 60));
            stringTableIndex = Short.toUnsignedInt(segment.get(SHORT, 62));
        } else {
            if (segment.byteSize() < 52) {
                throw new BinaryFileFormatException("ELF32 header too small");
            }
            entryPoint = Integer.toUnsignedLong(segment.get(INT, 24));
            programHeaderOffset = Integer.toUnsignedLong(segment.get(INT, 28));
            sectionHeaderOffset = Integer.toUnsignedLong(segment.get(INT, 32));
            flags = segment.get(INT, 36);
            programHeaderEntrySize = Short.toUnsignedInt(segment.get(SHORT, 42));
            programHeaderCount = Short.toUnsignedInt(segment.get(SHORT, 44));
            sectionHeaderEntrySize = Short.toUnsignedInt(segment.get(SHORT, 46));
            sectionCount = Short.toUnsignedInt(segment.get(SHORT, 48));
            stringTableIndex = Short.toUnsignedInt(segment.get(SHORT, 50));
        }

        return new ElfBinaryFileImpl(segment, elfClass, bo, osAbi, fileType, machineType,
                entryPoint, mapProcessorFlags(machineType, flags), sectionCount, sectionHeaderOffset,
                sectionHeaderEntrySize, stringTableIndex, programHeaderCount, programHeaderOffset,
                programHeaderEntrySize);
    }

    private List<ElfSectionImpl> parseSections() {
        List<ElfSectionImpl> s = this.sections;
        if (s == null) {
            s = ElfSectionImpl.parseAll(this, data, elfClass == ElfClass.ELFCLASS64,
                    byteOrder, sectionHeaderOffset, sectionHeaderEntrySize, sectionCount,
                    stringTableIndex);
            this.sections = s;
        }
        return s;
    }

    private List<ElfSymbolImpl> parseSymbols() {
        List<ElfSymbolImpl> s = this.symbols;
        if (s == null) {
            List<ElfSectionImpl> secs = parseSections();
            s = ElfSymbolImpl.parseAll(this, data, elfClass == ElfClass.ELFCLASS64,
                    byteOrder, secs);
            this.symbols = s;
            // Now that symbols are available, parse relocations for all sections
            boolean is64 = elfClass == ElfClass.ELFCLASS64;
            for (ElfSectionImpl sec : secs) {
                sec.parseRelocations(data, is64, byteOrder, secs, s);
            }
        }
        return s;
    }

    private List<ElfSegmentImpl> parseSegments() {
        List<ElfSegmentImpl> s = this.segments;
        if (s == null) {
            s = ElfSegmentImpl.parseAll(this, data, elfClass == ElfClass.ELFCLASS64,
                    byteOrder, programHeaderOffset, programHeaderEntrySize, programHeaderCount,
                    parseSections());
            this.segments = s;
        }
        return s;
    }

    private Symbol[] sortedSymbols() {
        Symbol[] ss = this.sortedSymbols;
        if (ss == null) {
            List<ElfSymbolImpl> syms = parseSymbols();
            ss = syms.toArray(Symbol[]::new);
            Arrays.sort(ss, Comparator.comparing(Symbol::name));
            this.sortedSymbols = ss;
        }
        return ss;
    }

    @Override
    public BinaryFileType binaryFileType() {
        return switch (fileType) {
            case ET_REL -> BinaryFileType.OBJECT;
            case ET_EXEC -> BinaryFileType.EXECUTABLE;
            case ET_DYN -> BinaryFileType.SHARED_LIBRARY;
            case ET_CORE -> BinaryFileType.CORE_DUMP;
            case ET_NONE -> BinaryFileType.OBJECT;
        };
    }

    @Override
    public ElfClass elfClass() {
        return elfClass;
    }

    @Override
    public ElfOsAbi osAbi() {
        return osAbi;
    }

    @Override
    public ElfFileType fileType() {
        return fileType;
    }

    @Override
    public OptionalLong entryPoint() {
        return switch (fileType) {
            case ET_EXEC, ET_DYN -> OptionalLong.of(entryPoint);
            default -> OptionalLong.empty();
        };
    }

    @Override
    public Optional<String> interpreterPath() {
        for (ElfSegmentImpl seg : parseSegments()) {
            if (seg.segmentType() == ElfSegmentType.PT_INTERP) {
                MemorySegment segData = seg.data();
                if (segData != null && segData.byteSize() > 0) {
                    return Optional.of(segData.getString(0, StandardCharsets.UTF_8));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<String> neededLibraries() {
        List<String> result = new ArrayList<>();
        for (ElfDynamicEntry entry : dynamicEntries()) {
            if (entry.tag() == ElfDynamicTag.DT_NEEDED) {
                entry.stringValue().ifPresent(result::add);
            }
        }
        return List.copyOf(result);
    }

    @Override
    public List<ElfDynamicEntry> dynamicEntries() {
        List<ElfDynamicEntry> entries = this.dynamicEntries;
        if (entries == null) {
            entries = parseDynamicEntries();
            this.dynamicEntries = entries;
        }
        return entries;
    }

    @Override
    public List<? extends Symbol> dynamicSymbols() {
        List<ElfSymbolImpl> s = this.dynamicSymbols;
        if (s == null) {
            s = ElfSymbolImpl.parseFromSectionType(this, data, elfClass == ElfClass.ELFCLASS64,
                    byteOrder, parseSections(), ElfSectionType.SHT_DYNSYM);
            this.dynamicSymbols = s;
        }
        return s;
    }

    private List<ElfDynamicEntry> parseDynamicEntries() {
        boolean is64 = elfClass == ElfClass.ELFCLASS64;
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(byteOrder);
        ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(byteOrder);

        // Find the SHT_DYNAMIC section
        ElfSectionImpl dynSection = null;
        for (ElfSectionImpl sec : parseSections()) {
            if (sec.sectionType() == ElfSectionType.SHT_DYNAMIC) {
                dynSection = sec;
                break;
            }
        }
        if (dynSection == null) return List.of();

        // Get the string table linked from the dynamic section
        int strTabIdx = dynSection.link();
        MemorySegment strTab = MemorySegment.NULL;
        if (strTabIdx > 0 && strTabIdx < parseSections().size()) {
            strTab = parseSections().get(strTabIdx).data();
        }

        MemorySegment dynData = dynSection.data();
        if (dynData == null) return List.of();

        int entrySize = (int) dynSection.entrySize().orElse(is64 ? 16 : 8);
        int count = (int) (dynData.byteSize() / entrySize);
        List<ElfDynamicEntry> result = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            long off = (long) i * entrySize;
            long tag;
            long value;
            if (is64) {
                tag = dynData.get(LONG, off);
                value = dynData.get(LONG, off + 8);
            } else {
                tag = Integer.toUnsignedLong(dynData.get(INT, off));
                value = Integer.toUnsignedLong(dynData.get(INT, off + 4));
            }

            ElfDynamicTag dtag = ElfDynamicTag.forRawValue(tag, ElfDynamicTag.DT_NULL);
            if (dtag == ElfDynamicTag.DT_NULL && tag == 0 && i > 0) {
                break; // DT_NULL terminates the array
            }

            // Resolve string for string-valued tags
            String strVal = null;
            if (isStringTag(dtag) && !strTab.equals(MemorySegment.NULL)) {
                strVal = strTab.getString(value, StandardCharsets.UTF_8);
            }

            result.add(new ElfDynamicEntryImpl(dtag, value, strVal));
        }

        return List.copyOf(result);
    }

    private static boolean isStringTag(ElfDynamicTag tag) {
        return switch (tag) {
            case DT_NEEDED, DT_SONAME, DT_RPATH, DT_RUNPATH -> true;
            default -> false;
        };
    }

    @Override
    public Set<ElfProcessorFlag> processorFlags() {
        return processorFlags;
    }

    @Override
    public BinaryFileFormat format() {
        return BinaryFileFormat.ELF;
    }

    @Override
    public MachineType machineType() {
        return machineType;
    }

    @Override
    public ByteOrder byteOrder() {
        return byteOrder;
    }

    @Override
    public int sectionCount() {
        return sectionCount;
    }

    @Override
    public ElfSectionImpl section(int index) {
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
    public ElfSymbolImpl symbol(int index) {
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
    public ElfSegmentImpl segment(int index) {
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


    private static ElfOsAbi findOsAbi(int val) {
        return ElfOsAbi.forRawValue(val, ElfOsAbi.ELFOSABI_NONE);
    }

    private static ElfFileType findFileType(int val) {
        return ElfFileType.forRawValue(val, ElfFileType.ET_NONE);
    }

    private static Set<ElfProcessorFlag> mapProcessorFlags(MachineType mt, int rawFlags) {
        if (rawFlags == 0) return Set.of();
        return switch (mt) {
            case ARM, ARMBE -> ElfArmProcessorFlag.fromRawValue(rawFlags);
            case RISCV32, RISCV64 -> ElfRiscVProcessorFlag.fromRawValue(rawFlags);
            case MIPS, MIPSEL, MIPS64, MIPS64EL -> ElfMipsProcessorFlag.fromRawValue(rawFlags);
            case PPC64, PPC64LE -> ElfPpc64ProcessorFlag.fromRawValue(rawFlags);
            case SPARC, SPARC64 -> ElfSparcProcessorFlag.fromRawValue(rawFlags);
            case LOONGARCH64 -> ElfLoongArch64ProcessorFlag.fromRawValue(rawFlags);
            case S390, S390X -> ElfS390xProcessorFlag.fromRawValue(rawFlags);
            default -> Set.of(new ElfUnknownProcessorFlag(rawFlags));
        };
    }

    private static MachineType mapElfMachine(int machine, ByteOrder bo) throws BinaryFileFormatException {
        return switch (machine) {
            case 3 -> MachineType.X86;           // EM_386
            case 62 -> MachineType.X86_64;       // EM_X86_64
            case 40 -> bo == ByteOrder.BIG_ENDIAN ? MachineType.ARMBE : MachineType.ARM; // EM_ARM
            case 183 -> bo == ByteOrder.BIG_ENDIAN ? MachineType.AARCH64BE : MachineType.AARCH64; // EM_AARCH64
            case 20 -> bo == ByteOrder.LITTLE_ENDIAN ? MachineType.PPC32LE : MachineType.PPC32; // EM_PPC
            case 21 -> bo == ByteOrder.LITTLE_ENDIAN ? MachineType.PPC64LE : MachineType.PPC64; // EM_PPC64
            case 243 -> MachineType.RISCV64;     // EM_RISCV - assume 64-bit; caller must check ELF class
            case 8 -> bo == ByteOrder.LITTLE_ENDIAN ? MachineType.MIPSEL : MachineType.MIPS; // EM_MIPS
            case 2 -> MachineType.SPARC;         // EM_SPARC
            case 43 -> MachineType.SPARC64;      // EM_SPARCV9
            case 22 -> bo == ByteOrder.BIG_ENDIAN ? MachineType.S390X : MachineType.S390; // EM_S390
            case 258 -> MachineType.LOONGARCH64; // EM_LOONGARCH
            default -> throw new BinaryFileFormatException("Unknown ELF machine type: " + machine);
        };
    }
}
