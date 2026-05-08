package org.qbicc.binfile.xcoff;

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
 * Implementation of {@link XCoffBinaryFile} that parses XCOFF object files from a {@link MemorySegment}.
 */
final class XCoffBinaryFileImpl implements XCoffBinaryFile {
    private static final ValueLayout.OfShort SHORT_BE = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);
    private static final ValueLayout.OfInt INT_BE = ValueLayout.JAVA_INT_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);
    private static final ValueLayout.OfLong LONG_BE = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);

    private final MemorySegment data;
    private final XCoffMagic xcoffMagic;
    private final MachineType machineType;
    private final Set<XCoffFileFlag> flags;
    private final Instant timestamp;
    private final boolean is64Bit;
    private final long pointerToSymbolTable;
    private final int numberOfSymbols;
    private final int sectionCount;
    private final long sectionHeaderOffset;
    private final long optionalHeaderEntryPoint;
    private final int sizeOfOptionalHeader;

    private volatile List<XCoffSectionImpl> sections;
    private volatile List<XCoffSymbolImpl> symbols;
    private volatile List<XCoffSegmentImpl> segments;
    private volatile Symbol[] sortedSymbols;
    private volatile List<String> neededLibs;

    private XCoffBinaryFileImpl(MemorySegment data, XCoffMagic xcoffMagic,
                                 MachineType machineType, Set<XCoffFileFlag> flags, Instant timestamp,
                                 boolean is64Bit, long pointerToSymbolTable, int numberOfSymbols,
                                 int sectionCount, long sectionHeaderOffset,
                                 long optionalHeaderEntryPoint, int sizeOfOptionalHeader) {
        this.data = data;
        this.xcoffMagic = xcoffMagic;
        this.machineType = machineType;
        this.flags = flags;
        this.timestamp = timestamp;
        this.is64Bit = is64Bit;
        this.pointerToSymbolTable = pointerToSymbolTable;
        this.numberOfSymbols = numberOfSymbols;
        this.sectionCount = sectionCount;
        this.sectionHeaderOffset = sectionHeaderOffset;
        this.optionalHeaderEntryPoint = optionalHeaderEntryPoint;
        this.sizeOfOptionalHeader = sizeOfOptionalHeader;
    }

    public static XCoffBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        if (segment.byteSize() < 20) {
            throw new BinaryFileFormatException("XCOFF file too small");
        }

        int magic = Short.toUnsignedInt(segment.get(SHORT_BE, 0));
        boolean is64;
        XCoffMagic xcoffMagic;
        if (magic == XCoffMagic.XCOFF32.rawValue()) {
            is64 = false;
            xcoffMagic = XCoffMagic.XCOFF32;
        } else if (magic == XCoffMagic.XCOFF64.rawValue()) {
            is64 = true;
            xcoffMagic = XCoffMagic.XCOFF64;
        } else {
            throw new BinaryFileFormatException("Not a valid XCOFF file: bad magic 0x" + Integer.toHexString(magic));
        }

        if (is64) {
            return parse64(segment, xcoffMagic);
        } else {
            return parse32(segment, xcoffMagic);
        }
    }

    private static XCoffBinaryFileImpl parse32(MemorySegment segment, XCoffMagic magic) {
        // 32-bit XCOFF file header: 20 bytes
        int numSections = Short.toUnsignedInt(segment.get(SHORT_BE, 2));
        int timeDateStamp = segment.get(INT_BE, 4);
        long ptrSymbolTable = Integer.toUnsignedLong(segment.get(INT_BE, 8));
        int numSymbols = segment.get(INT_BE, 12);
        int sizeOfOptionalHeader = Short.toUnsignedInt(segment.get(SHORT_BE, 16));
        int fileFlags = Short.toUnsignedInt(segment.get(SHORT_BE, 18));

        long shOff = 20 + sizeOfOptionalHeader;

        // Parse entry point from optional header if present
        // 32-bit XCOFF aux header: o_mflag(2), o_vstamp(2), o_tsize(4), o_dsize(4), o_bsize(4), o_entry(4)
        long entry = -1;
        if (sizeOfOptionalHeader >= 20) {
            entry = Integer.toUnsignedLong(segment.get(INT_BE, 20 + 16)); // o_entry at offset 16 within aux header
        }

        return new XCoffBinaryFileImpl(segment, magic, MachineType.PPC32, XCoffFileFlag.fromRawValue(fileFlags),
                Instant.ofEpochSecond(Integer.toUnsignedLong(timeDateStamp)),
                false, ptrSymbolTable, numSymbols, numSections, shOff, entry, sizeOfOptionalHeader);
    }

    private static XCoffBinaryFileImpl parse64(MemorySegment segment, XCoffMagic magic)
        throws BinaryFileFormatException {
        if (segment.byteSize() < 24) {
            throw new BinaryFileFormatException("XCOFF64 file too small");
        }
        // 64-bit XCOFF file header: 24 bytes
        int numSections = Short.toUnsignedInt(segment.get(SHORT_BE, 2));
        int timeDateStamp = segment.get(INT_BE, 4);
        long ptrSymbolTable = segment.get(LONG_BE, 8);
        int sizeOfOptionalHeader = Short.toUnsignedInt(segment.get(SHORT_BE, 16));
        int fileFlags = Short.toUnsignedInt(segment.get(SHORT_BE, 18));
        int numSymbols = segment.get(INT_BE, 20);

        long shOff = 24 + sizeOfOptionalHeader;

        // Parse entry point from 64-bit optional header if present
        // 64-bit aux header layout: o_mflag(2), o_vstamp(2), o_debugger(4), o_text_start(8), o_data_start(8),
        //   o_toc(8), o_snentry(2), o_sntext(2), o_sndata(2), o_sntoc(2), o_snloader(2), o_snbss(2),
        //   o_algntext(2), o_algndata(2), o_modtype(2), o_cpuflag(1), o_cputype(1), o_textpsize(1),
        //   o_datapsize(1), o_stackpsize(1), o_flags(1), o_tsize(8), o_dsize(8), o_bsize(8), o_entry(8)
        long entry = -1;
        if (sizeOfOptionalHeader >= 88) {
            entry = segment.get(LONG_BE, 24 + 80); // o_entry at offset 80 within 64-bit aux header
        }

        return new XCoffBinaryFileImpl(segment, magic, MachineType.PPC64, XCoffFileFlag.fromRawValue(fileFlags),
                Instant.ofEpochSecond(Integer.toUnsignedLong(timeDateStamp)),
                true, ptrSymbolTable, numSymbols, numSections, shOff, entry, sizeOfOptionalHeader);
    }

    private List<XCoffSectionImpl> parseSections() {
        List<XCoffSectionImpl> s = this.sections;
        if (s == null) {
            if (is64Bit) {
                s = XCoffSectionImpl.parseAll64(this, data, sectionHeaderOffset, sectionCount);
            } else {
                s = XCoffSectionImpl.parseAll32(this, data, sectionHeaderOffset, sectionCount);
            }
            this.sections = s;
        }
        return s;
    }

    private List<XCoffSymbolImpl> parseSymbols() {
        List<XCoffSymbolImpl> s = this.symbols;
        if (s == null) {
            s = parseAllSymbols();
            this.symbols = s;
            // Trigger relocation parsing now that symbols are available
            for (XCoffSectionImpl sec : parseSections()) {
                if (is64Bit) {
                    sec.parseRelocations64(data, s);
                } else {
                    sec.parseRelocations32(data, s);
                }
            }
        }
        return s;
    }

    private List<XCoffSymbolImpl> parseAllSymbols() {
        if (pointerToSymbolTable == 0 || numberOfSymbols <= 0) {
            return List.of();
        }

        List<XCoffSectionImpl> secs = parseSections();
        int symEntrySize = 18; // 18 bytes for both 32 and 64-bit XCOFF

        // Locate string table (immediately after the symbol table)
        long stringTableOffset = pointerToSymbolTable + (long) numberOfSymbols * symEntrySize;
        MemorySegment stringTable = MemorySegment.NULL;
        if (stringTableOffset + 4 <= data.byteSize()) {
            int stringTableSize = data.get(INT_BE, stringTableOffset);
            if (stringTableSize > 4 && stringTableOffset + stringTableSize <= data.byteSize()) {
                stringTable = data.asSlice(stringTableOffset, stringTableSize);
            }
        }

        List<XCoffSymbolImpl> allSymbols = new ArrayList<>();
        int i = 0;
        while (i < numberOfSymbols) {
            long off = pointerToSymbolTable + (long) i * symEntrySize;

            String symName;
            long value;
            short sectionNumber;
            int symType;
            int storageClassVal;
            int numAux;

            if (is64Bit) {
                // 64-bit symbol entry: value(8), offset(4), scnnum(2), type(2), sclass(1), numaux(1)
                value = data.get(LONG_BE, off);
                int strOff = data.get(INT_BE, off + 8);
                sectionNumber = data.get(SHORT_BE, off + 12);
                symType = Short.toUnsignedInt(data.get(SHORT_BE, off + 14));
                storageClassVal = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, off + 16));
                numAux = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, off + 17));

                if (strOff > 0 && !stringTable.equals(MemorySegment.NULL)) {
                    symName = stringTable.getString(strOff, StandardCharsets.UTF_8);
                } else {
                    symName = "";
                }
            } else {
                // 32-bit symbol entry: name(8), value(4), scnnum(2), type(2), sclass(1), numaux(1)
                symName = readSymbolName32(data, off, stringTable);
                value = Integer.toUnsignedLong(data.get(INT_BE, off + 8));
                sectionNumber = data.get(SHORT_BE, off + 12);
                symType = Short.toUnsignedInt(data.get(SHORT_BE, off + 14));
                storageClassVal = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, off + 16));
                numAux = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, off + 17));
            }

            XCoffStorageClass sc = findStorageClass(storageClassVal);

            SymbolBinding binding = switch (sc) {
                case C_EXT -> SymbolBinding.GLOBAL;
                case C_WEAKEXT -> SymbolBinding.WEAK;
                default -> SymbolBinding.LOCAL;
            };

            SymbolType type;
            if ((symType & 0xF0) == 0x20) {
                type = SymbolType.FUNCTION;
            } else {
                type = switch (sc) {
                    case C_FILE -> SymbolType.FILE;
                    default -> SymbolType.NONE;
                };
            }

            XCoffSectionImpl symSection = null;
            if (sectionNumber > 0 && sectionNumber <= secs.size()) {
                symSection = secs.get(sectionNumber - 1);
            }

            allSymbols.add(new XCoffSymbolImpl(this, symName, value, 0,
                    binding, type, sc, numAux, symSection));

            i += 1 + numAux;
        }

        computeSymbolSizes(allSymbols, secs);

        return Collections.unmodifiableList(allSymbols);
    }

    private void computeSymbolSizes(List<XCoffSymbolImpl> allSymbols, List<XCoffSectionImpl> secs) {
        for (XCoffSectionImpl sec : secs) {
            List<XCoffSymbolImpl> secSymbols = new ArrayList<>();
            for (XCoffSymbolImpl sym : allSymbols) {
                if (sym.section() == sec) {
                    secSymbols.add(sym);
                }
            }
            if (secSymbols.isEmpty()) continue;
            secSymbols.sort(Comparator.comparingLong(XCoffSymbolImpl::value));
            for (int j = 0; j < secSymbols.size() - 1; j++) {
                long sz = secSymbols.get(j + 1).value() - secSymbols.get(j).value();
                secSymbols.get(j).setSize(sz);
            }
            XCoffSymbolImpl last = secSymbols.getLast();
            long lastSize = sec.size() - last.value();
            if (lastSize > 0) {
                last.setSize(lastSize);
            }
        }
    }

    private List<XCoffSegmentImpl> parseSegments() {
        List<XCoffSegmentImpl> s = this.segments;
        if (s == null) {
            s = XCoffSegmentImpl.createSegments(this, parseSections());
            this.segments = s;
        }
        return s;
    }

    private Symbol[] sortedSymbols() {
        Symbol[] ss = this.sortedSymbols;
        if (ss == null) {
            List<XCoffSymbolImpl> syms = parseSymbols();
            ss = syms.toArray(Symbol[]::new);
            Arrays.sort(ss, Comparator.comparing(Symbol::name));
            this.sortedSymbols = ss;
        }
        return ss;
    }

    @Override
    public XCoffMagic xcoffMagic() {
        return xcoffMagic;
    }

    @Override
    public Set<XCoffFileFlag> flags() {
        return flags;
    }

    @Override
    public Instant timestamp() {
        return timestamp;
    }

    @Override
    public boolean is64Bit() {
        return is64Bit;
    }

    @Override
    public BinaryFileType binaryFileType() {
        if (flags.contains(XCoffFileFlag.F_SHROBJ)) return BinaryFileType.SHARED_LIBRARY;
        if (flags.contains(XCoffFileFlag.F_EXEC)) return BinaryFileType.EXECUTABLE;
        return BinaryFileType.OBJECT;
    }

    @Override
    public BinaryFileFormat format() {
        return BinaryFileFormat.XCOFF;
    }

    @Override
    public MachineType machineType() {
        return machineType;
    }

    @Override
    public ByteOrder byteOrder() {
        return ByteOrder.BIG_ENDIAN;
    }

    @Override
    public int sectionCount() {
        return parseSections().size();
    }

    @Override
    public XCoffSectionImpl section(int index) {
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
    public XCoffSymbolImpl symbol(int index) {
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
    public XCoffSegmentImpl segment(int index) {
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

    @Override
    public OptionalLong entryPoint() {
        if (sizeOfOptionalHeader > 0 && optionalHeaderEntryPoint >= 0) {
            return OptionalLong.of(optionalHeaderEntryPoint);
        }
        return OptionalLong.empty();
    }

    @Override
    public List<String> neededLibraries() {
        List<String> libs = this.neededLibs;
        if (libs == null) {
            libs = parseNeededLibraries();
            this.neededLibs = libs;
        }
        return libs;
    }

    private List<String> parseNeededLibraries() {
        // Find the .loader section (STYP_LOADER)
        for (XCoffSectionImpl sec : parseSections()) {
            if (sec.sectionFlags().contains(XCoffSectionFlag.STYP_LOADER)) {
                return parseLoaderImportFileIDs(sec);
            }
        }
        return List.of();
    }

    private List<String> parseLoaderImportFileIDs(XCoffSectionImpl loaderSection) {
        MemorySegment loaderData = loaderSection.data();
        if (loaderData.equals(MemorySegment.NULL) || loaderData.byteSize() < 32) {
            return List.of();
        }

        int nimpid;
        long impoff;

        if (is64Bit) {
            // 64-bit loader header: l_version(4), l_nsyms(4), l_nreloc(4), l_istlen(4),
            //   l_nimpid(4), l_stlen(4), l_impoff(8), l_stoff(8), ...
            if (loaderData.byteSize() < 36) return List.of();
            nimpid = loaderData.get(INT_BE, 16);
            impoff = loaderData.get(LONG_BE, 24);
        } else {
            // 32-bit loader header: l_version(4), l_nsyms(4), l_nreloc(4), l_istlen(4),
            //   l_nimpid(4), l_impoff(4), l_stlen(4), l_stoff(4)
            nimpid = loaderData.get(INT_BE, 16);
            impoff = Integer.toUnsignedLong(loaderData.get(INT_BE, 20));
        }

        if (nimpid <= 0 || impoff <= 0 || impoff >= loaderData.byteSize()) {
            return List.of();
        }

        // Import file IDs are series of three null-terminated strings each:
        // path component, base component, member component.
        // The first entry (index 0) is typically the file itself; skip it.
        // The "base" component is the library name we want.
        List<String> result = new ArrayList<>();
        long pos = impoff;
        for (int i = 0; i < nimpid && pos < loaderData.byteSize(); i++) {
            // Read path component
            String path = readCString(loaderData, pos);
            pos += path.length() + 1;
            if (pos >= loaderData.byteSize()) break;
            // Read base component (library name)
            String base = readCString(loaderData, pos);
            pos += base.length() + 1;
            if (pos >= loaderData.byteSize()) break;
            // Read member component
            String member = readCString(loaderData, pos);
            pos += member.length() + 1;

            // Skip the first entry (index 0 = the file itself)
            if (i > 0 && !base.isEmpty()) {
                result.add(base);
            }
        }
        return Collections.unmodifiableList(result);
    }

    private static String readCString(MemorySegment data, long offset) {
        int len = 0;
        while (offset + len < data.byteSize()) {
            if (data.get(ValueLayout.JAVA_BYTE, offset + len) == 0) break;
            len++;
        }
        if (len == 0) return "";
        byte[] bytes = new byte[len];
        for (int i = 0; i < len; i++) {
            bytes[i] = data.get(ValueLayout.JAVA_BYTE, offset + i);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String readSymbolName32(MemorySegment fileData, long offset,
                                            MemorySegment stringTable) {
        int first4 = fileData.get(INT_BE, offset);
        if (first4 == 0) {
            long strOff = Integer.toUnsignedLong(fileData.get(INT_BE, offset + 4));
            if (!stringTable.equals(MemorySegment.NULL)) {
                return stringTable.getString(strOff, StandardCharsets.UTF_8);
            }
            return "";
        }
        byte[] nameBytes = new byte[8];
        for (int j = 0; j < 8; j++) {
            nameBytes[j] = fileData.get(ValueLayout.JAVA_BYTE, offset + j);
        }
        int len = 0;
        for (int j = 0; j < 8; j++) {
            if (nameBytes[j] == 0) break;
            len++;
        }
        return new String(nameBytes, 0, len);
    }

    private static XCoffStorageClass findStorageClass(int rawValue) {
        return XCoffStorageClass.forRawValue(rawValue, XCoffStorageClass.C_NULL);
    }
}
