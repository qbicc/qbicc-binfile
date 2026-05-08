package org.qbicc.binfile.macho;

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
import org.qbicc.binfile.SymbolVisibility;

/**
 * Implementation of {@link MachOBinaryFile} that lazily parses Mach-O object files
 * from a {@link MemorySegment}.
 */
final class MachOBinaryFileImpl implements MachOBinaryFile {
    private final MemorySegment data;
    private final ByteOrder byteOrder;
    private final boolean is64;
    private final MachineType machineType;
    private final MachOCpuType cpuType;
    private final MachOCpuSubtype cpuSubtype;
    private final MachOFileType fileType;
    private final int ncmds;
    private final Set<MachOHeaderFlag> flags;
    private final long headerSize;

    // lazily computed
    private volatile List<MachOLoadCommand> loadCommands;
    private volatile List<MachOSectionImpl> sections;
    private volatile List<MachOSymbolImpl> symbols;
    private volatile List<MachOSegmentImpl> segments;
    private volatile Symbol[] sortedSymbols;

    private MachOBinaryFileImpl(MemorySegment data, ByteOrder byteOrder, boolean is64,
                                MachineType machineType, MachOCpuType cpuType, MachOCpuSubtype cpuSubtype,
                                MachOFileType fileType, int ncmds, Set<MachOHeaderFlag> flags, long headerSize) {
        this.data = data;
        this.byteOrder = byteOrder;
        this.is64 = is64;
        this.machineType = machineType;
        this.cpuType = cpuType;
        this.cpuSubtype = cpuSubtype;
        this.fileType = fileType;
        this.ncmds = ncmds;
        this.flags = flags;
        this.headerSize = headerSize;
    }

    /**
     * Parse a Mach-O object file from raw data.
     *
     * @param segment the memory segment containing the Mach-O file data
     * @return the parsed Mach-O object file
     * @throws BinaryFileFormatException if the data is not a valid Mach-O file
     */
    public static MachOBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        if (segment.byteSize() < 28) {
            throw new BinaryFileFormatException("Mach-O file too small");
        }

        // Read magic to determine byte order and 32/64-bit
        int magic = segment.get(ValueLayout.JAVA_INT_UNALIGNED, 0);
        boolean is64;
        ByteOrder bo;
        switch (magic) {
            case 0xFEEDFACE -> { is64 = false; bo = ByteOrder.BIG_ENDIAN; }
            case 0xFEEDFACF -> { is64 = true; bo = ByteOrder.BIG_ENDIAN; }
            case 0xCEFAEDFE -> { is64 = false; bo = ByteOrder.LITTLE_ENDIAN; }
            case 0xCFFAEDFE -> { is64 = true; bo = ByteOrder.LITTLE_ENDIAN; }
            default -> throw new BinaryFileFormatException("Invalid Mach-O magic: 0x" + Integer.toHexString(magic));
        }

        long hdrSize = is64 ? 32 : 28;
        if (segment.byteSize() < hdrSize) {
            throw new BinaryFileFormatException("Mach-O header too small");
        }

        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(bo);

        int cputypeVal = segment.get(INT, 4);
        int cpuSubtype = segment.get(INT, 8);
        int filetypeVal = segment.get(INT, 12);
        int ncmds = segment.get(INT, 16);
        int flags = segment.get(INT, 24);

        MachOCpuType cpuType = findCpuType(cputypeVal);
        if (cpuType == null) {
            throw new BinaryFileFormatException("Unknown Mach-O CPU type: " + cputypeVal);
        }
        MachineType machineType = mapCpuType(cpuType);
        MachOFileType fileType = findFileType(filetypeVal);

        return new MachOBinaryFileImpl(segment, bo, is64, machineType, cpuType,
                mapCpuSubtype(cpuType, cpuSubtype), fileType, ncmds,
                MachOHeaderFlag.fromRawValue(flags), hdrSize);
    }

    private List<MachOLoadCommand> parseLoadCommands() {
        List<MachOLoadCommand> lcs = this.loadCommands;
        if (lcs == null) {
            ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(byteOrder);
            ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(byteOrder);
            lcs = new ArrayList<>(ncmds);
            long offset = headerSize;
            for (int i = 0; i < ncmds; i++) {
                int cmd = data.get(INT, offset);
                long cmdsize = Integer.toUnsignedLong(data.get(INT, offset + 4));
                MachOLoadCommandType lcType = findLoadCommandType(cmd);
                MemorySegment lcData = data.asSlice(offset, cmdsize);
                lcs.add(parseTypedLoadCommand(lcType, cmdsize, lcData, INT, LONG));
                offset += cmdsize;
            }
            lcs = Collections.unmodifiableList(lcs);
            this.loadCommands = lcs;
        }
        return lcs;
    }

    private static MachOLoadCommand parseTypedLoadCommand(MachOLoadCommandType lcType, long cmdsize,
                                                           MemorySegment lcData,
                                                           ValueLayout.OfInt INT, ValueLayout.OfLong LONG) {
        return switch (lcType) {
            case LC_LOAD_DYLIB, LC_ID_DYLIB, LC_LAZY_LOAD_DYLIB -> {
                // dylib_command: cmd(4) + cmdsize(4) + name_offset(4) + timestamp(4) + current_version(4) + compat_version(4)
                int nameOff = lcData.get(INT, 8);
                int rawTimestamp = lcData.get(INT, 12);
                int currentVersion = lcData.get(INT, 16);
                int compatVersion = lcData.get(INT, 20);
                String name = readCString(lcData, nameOff);
                yield new MachODylibCommandImpl(lcType, cmdsize, lcData, name,
                        Instant.ofEpochSecond(Integer.toUnsignedLong(rawTimestamp)), currentVersion, compatVersion);
            }
            case LC_MAIN -> {
                // entry_point_command: cmd(4) + cmdsize(4) + entryoff(8) + stacksize(8)
                long entryOff = lcData.get(LONG, 8);
                long stackSize = lcData.get(LONG, 16);
                yield new MachOEntryPointCommandImpl(cmdsize, lcData, entryOff, stackSize);
            }
            case LC_LOAD_DYLINKER, LC_ID_DYLINKER -> {
                // dylinker_command: cmd(4) + cmdsize(4) + name_offset(4)
                int nameOff = lcData.get(INT, 8);
                String name = readCString(lcData, nameOff);
                yield new MachODylinkerCommandImpl(lcType, cmdsize, lcData, name);
            }
            default -> new MachOLoadCommandImpl(lcType, cmdsize, lcData);
        };
    }

    private static String readCString(MemorySegment seg, long offset) {
        if (offset >= seg.byteSize()) return "";
        return seg.getString(offset, StandardCharsets.UTF_8);
    }

    private List<MachOSectionImpl> parseSections() {
        List<MachOSectionImpl> s = this.sections;
        if (s == null) {
            ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(byteOrder);
            ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(byteOrder);
            s = new ArrayList<>();
            int sectionIndex = 0;
            long offset = headerSize;
            for (int i = 0; i < ncmds; i++) {
                int cmd = data.get(INT, offset);
                long cmdsize = Integer.toUnsignedLong(data.get(INT, offset + 4));
                // LC_SEGMENT = 1, LC_SEGMENT_64 = 25
                if (cmd == 1 || cmd == 25) {
                    boolean seg64 = (cmd == 25);
                    long secStart;
                    int nsects;
                    if (seg64) {
                        // cmd(4) + cmdsize(4) + segname(16) + vmaddr(8) + vmsize(8) +
                        // fileoff(8) + filesize(8) + maxprot(4) + initprot(4) + nsects(4) + flags(4)
                        nsects = data.get(INT, offset + 8 + 16 + 8 + 8 + 8 + 8 + 4 + 4);
                        secStart = offset + 8 + 16 + 8 + 8 + 8 + 8 + 4 + 4 + 4 + 4;
                    } else {
                        // cmd(4) + cmdsize(4) + segname(16) + vmaddr(4) + vmsize(4) +
                        // fileoff(4) + filesize(4) + maxprot(4) + initprot(4) + nsects(4) + flags(4)
                        nsects = data.get(INT, offset + 8 + 16 + 4 + 4 + 4 + 4 + 4 + 4);
                        secStart = offset + 8 + 16 + 4 + 4 + 4 + 4 + 4 + 4 + 4 + 4;
                    }
                    for (int j = 0; j < nsects; j++) {
                        long secOff = secStart;
                        String sectname = readFixedString(data, secOff, 16);
                        String segname = readFixedString(data, secOff + 16, 16);
                        long addr;
                        long size;
                        long fileOffset;
                        int alignVal;
                        long reloff;
                        int nreloc;
                        int secFlags;
                        long secEntrySize;
                        if (seg64) {
                            addr = data.get(LONG, secOff + 32);
                            size = data.get(LONG, secOff + 40);
                            fileOffset = Integer.toUnsignedLong(data.get(INT, secOff + 48));
                            alignVal = data.get(INT, secOff + 52);
                            reloff = Integer.toUnsignedLong(data.get(INT, secOff + 56));
                            nreloc = data.get(INT, secOff + 60);
                            secFlags = data.get(INT, secOff + 64);
                            secEntrySize = 80;
                        } else {
                            addr = Integer.toUnsignedLong(data.get(INT, secOff + 32));
                            size = Integer.toUnsignedLong(data.get(INT, secOff + 36));
                            fileOffset = Integer.toUnsignedLong(data.get(INT, secOff + 40));
                            alignVal = data.get(INT, secOff + 44);
                            reloff = Integer.toUnsignedLong(data.get(INT, secOff + 48));
                            nreloc = data.get(INT, secOff + 52);
                            secFlags = data.get(INT, secOff + 56);
                            secEntrySize = 68;
                        }
                        MachOSectionType secType = MachOSectionType.forRawValue(secFlags & 0xFF, MachOSectionType.S_REGULAR);
                        boolean isZeroFill = switch (secType) {
                            case S_ZEROFILL, S_GB_ZEROFILL, S_THREAD_LOCAL_ZEROFILL -> true;
                            default -> false;
                        };
                        MemorySegment secData;
                        if (isZeroFill || size == 0) {
                            secData = MemorySegment.NULL;
                        } else {
                            secData = data.asSlice(fileOffset, size);
                        }
                        s.add(new MachOSectionImpl(this, sectname, segname,
                                addr, size, fileOffset, alignVal, reloff, nreloc, secFlags,
                                secData));
                        sectionIndex++;
                        secStart += secEntrySize;
                    }
                }
                offset += cmdsize;
            }
            s = Collections.unmodifiableList(s);
            this.sections = s;
        }
        return s;
    }

    private List<MachOSymbolImpl> parseSymbols() {
        List<MachOSymbolImpl> s = this.symbols;
        if (s == null) {
            ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(byteOrder);
            ValueLayout.OfShort SHORT = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(byteOrder);
            ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(byteOrder);
            s = new ArrayList<>();
            List<MachOSectionImpl> secs = parseSections();

            // Find LC_SYMTAB
            long offset = headerSize;
            for (int i = 0; i < ncmds; i++) {
                int cmd = data.get(INT, offset);
                long cmdsize = Integer.toUnsignedLong(data.get(INT, offset + 4));
                if (cmd == 2) { // LC_SYMTAB
                    long symoff = Integer.toUnsignedLong(data.get(INT, offset + 8));
                    int nsyms = data.get(INT, offset + 12);
                    long stroff = Integer.toUnsignedLong(data.get(INT, offset + 16));
                    long strsize = Integer.toUnsignedLong(data.get(INT, offset + 20));

                    MemorySegment strTab = strsize > 0
                            ? data.asSlice(stroff, strsize) : MemorySegment.NULL;

                    int nlistSize = is64 ? 16 : 12;
                    for (int j = 0; j < nsyms; j++) {
                        long symOff = symoff + (long) j * nlistSize;
                        int n_strx = data.get(INT, symOff);
                        int n_type = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, symOff + 4));
                        int n_sect = Byte.toUnsignedInt(data.get(ValueLayout.JAVA_BYTE, symOff + 5));
                        int n_desc = Short.toUnsignedInt(data.get(SHORT, symOff + 6));
                        long n_value;
                        if (is64) {
                            n_value = data.get(LONG, symOff + 8);
                        } else {
                            n_value = Integer.toUnsignedLong(data.get(INT, symOff + 8));
                        }

                        String symName = !strTab.equals(MemorySegment.NULL)
                                ? strTab.getString(Integer.toUnsignedLong(n_strx), StandardCharsets.UTF_8) : "";

                        // Decode n_type
                        boolean isExternal = (n_type & 0x01) != 0; // N_EXT
                        boolean isPrivateExternal = (n_type & 0x10) != 0; // N_PEXT
                        int typeBits = (n_type >> 1) & 0x07; // N_TYPE mask is 0x0E, shifted right 1

                        // Map binding
                        SymbolBinding binding;
                        if ((n_desc & 0x0080) != 0) { // N_WEAK_DEF
                            binding = SymbolBinding.WEAK;
                        } else if (isExternal) {
                            binding = SymbolBinding.GLOBAL;
                        } else {
                            binding = SymbolBinding.LOCAL;
                        }

                        // Map visibility
                        SymbolVisibility visibility;
                        if (isPrivateExternal) {
                            visibility = SymbolVisibility.HIDDEN;
                        } else {
                            visibility = SymbolVisibility.DEFAULT;
                        }

                        // Map symbol type
                        SymbolType symType = SymbolType.NONE;

                        // Find section (n_sect is 1-based)
                        MachOSectionImpl symSection = null;
                        if (typeBits == 0x07 && n_sect > 0 && n_sect <= secs.size()) {
                            // N_SECT - defined in a section
                            symSection = secs.get(n_sect - 1);
                            // Infer type from section attributes
                            if (symSection.isExecutable()) {
                                symType = SymbolType.FUNCTION;
                            } else {
                                symType = SymbolType.OBJECT;
                            }
                        }

                        s.add(new MachOSymbolImpl(this, symName, n_value, binding, symType,
                                visibility, symSection, isExternal, isPrivateExternal));
                    }
                }
                offset += cmdsize;
            }

            // Compute symbol sizes by sorting symbols within each section by value
            computeSymbolSizes(s, secs);

            // Parse relocations for each section
            parseRelocations(secs, s);

            s = Collections.unmodifiableList(s);
            this.symbols = s;
        }
        return s;
    }

    private void computeSymbolSizes(List<MachOSymbolImpl> syms, List<MachOSectionImpl> secs) {
        // Group symbols by section, sort by value, compute sizes as gaps
        for (MachOSectionImpl sec : secs) {
            List<MachOSymbolImpl> secSyms = new ArrayList<>();
            for (MachOSymbolImpl sym : syms) {
                if (sym.sectionImpl() == sec) {
                    secSyms.add(sym);
                }
            }
            if (secSyms.isEmpty()) continue;
            secSyms.sort(Comparator.comparingLong(MachOSymbolImpl::value));
            for (int i = 0; i < secSyms.size() - 1; i++) {
                secSyms.get(i).setSize(secSyms.get(i + 1).value() - secSyms.get(i).value());
            }
            // Last symbol extends to end of section
            MachOSymbolImpl last = secSyms.getLast();
            last.setSize(sec.virtualAddress().orElse(0) + sec.size() - last.value());
        }
    }

    private void parseRelocations(List<MachOSectionImpl> secs, List<MachOSymbolImpl> allSymbols) {
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(byteOrder);

        for (MachOSectionImpl sec : secs) {
            if (sec.nreloc() == 0) {
                sec.setRelocations(List.of());
                continue;
            }
            List<MachORelocationImpl> relocs = new ArrayList<>(sec.nreloc());
            for (int i = 0; i < sec.nreloc(); i++) {
                long relOff = sec.reloff() + (long) i * 8;
                int r_address = data.get(INT, relOff);
                int r_info = data.get(INT, relOff + 4);

                // Parse r_info fields
                // The bit layout is the same regardless of byte order since we already
                // read r_info with the correct byte order. The field layout within the
                // 32-bit integer is:
                // symbolnum[0:23], pcrel[24], length[25:26], extern[27], type[28:31]
                int symbolnum = r_info & 0x00FFFFFF;
                boolean pcrel = ((r_info >> 24) & 1) != 0;
                int length = (r_info >> 25) & 0x3;
                boolean extern = ((r_info >> 27) & 1) != 0;
                int typeVal = (r_info >>> 28) & 0xF;

                MachOSymbolImpl sym = null;
                if (extern && symbolnum < allSymbols.size()) {
                    sym = allSymbols.get(symbolnum);
                }

                MachORelocationType relocType = mapRelocationType(machineType, typeVal);
                long relocOffset = Integer.toUnsignedLong(r_address);

                relocs.add(new MachORelocationImpl(relocOffset, sym, relocType, 0, sec,
                        pcrel, length, extern));
            }
            sec.setRelocations(Collections.unmodifiableList(relocs));
        }
    }

    private List<MachOSegmentImpl> parseSegments() {
        List<MachOSegmentImpl> s = this.segments;
        if (s == null) {
            ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(byteOrder);
            ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(byteOrder);
            List<MachOSectionImpl> allSections = parseSections();
            s = new ArrayList<>();
            int sectionIndex = 0;
            long offset = headerSize;
            for (int i = 0; i < ncmds; i++) {
                int cmd = data.get(INT, offset);
                long cmdsize = Integer.toUnsignedLong(data.get(INT, offset + 4));
                if (cmd == 1 || cmd == 25) { // LC_SEGMENT or LC_SEGMENT_64
                    boolean seg64 = (cmd == 25);
                    String segname = readFixedString(data, offset + 8, 16);
                    long vmaddr;
                    long vmsize;
                    long fileoff;
                    long filesize;
                    int maxprot;
                    int initprot;
                    int nsects;
                    if (seg64) {
                        vmaddr = data.get(LONG, offset + 24);
                        vmsize = data.get(LONG, offset + 32);
                        fileoff = data.get(LONG, offset + 40);
                        filesize = data.get(LONG, offset + 48);
                        maxprot = data.get(INT, offset + 56);
                        initprot = data.get(INT, offset + 60);
                        nsects = data.get(INT, offset + 64);
                    } else {
                        vmaddr = Integer.toUnsignedLong(data.get(INT, offset + 24));
                        vmsize = Integer.toUnsignedLong(data.get(INT, offset + 28));
                        fileoff = Integer.toUnsignedLong(data.get(INT, offset + 32));
                        filesize = Integer.toUnsignedLong(data.get(INT, offset + 36));
                        maxprot = data.get(INT, offset + 40);
                        initprot = data.get(INT, offset + 44);
                        nsects = data.get(INT, offset + 48);
                    }

                    MemorySegment segData = filesize > 0
                            ? data.asSlice(fileoff, filesize) : MemorySegment.NULL;

                    // Collect sections belonging to this segment
                    List<MachOSectionImpl> contained = new ArrayList<>(nsects);
                    for (int j = 0; j < nsects && sectionIndex + j < allSections.size(); j++) {
                        contained.add(allSections.get(sectionIndex + j));
                    }
                    sectionIndex += nsects;

                    s.add(new MachOSegmentImpl(this, segname, fileoff, filesize, vmaddr, vmsize,
                            maxprot, initprot, segData,
                            Collections.unmodifiableList(contained)));
                }
                offset += cmdsize;
            }
            s = Collections.unmodifiableList(s);
            this.segments = s;
        }
        return s;
    }

    private Symbol[] sortedSymbols() {
        Symbol[] ss = this.sortedSymbols;
        if (ss == null) {
            List<MachOSymbolImpl> syms = parseSymbols();
            ss = syms.toArray(Symbol[]::new);
            Arrays.sort(ss, Comparator.comparing(Symbol::name));
            this.sortedSymbols = ss;
        }
        return ss;
    }

    @Override
    public MachOCpuType cpuType() {
        return cpuType;
    }

    @Override
    public MachOCpuSubtype cpuSubtype() {
        return cpuSubtype;
    }

    @Override
    public List<MachOLoadCommand> loadCommands() {
        return parseLoadCommands();
    }

    @Override
    public MachOFileType fileType() {
        return fileType;
    }

    @Override
    public Set<MachOHeaderFlag> flags() {
        return flags;
    }

    @Override
    public OptionalLong entryPoint() {
        for (MachOLoadCommand lc : parseLoadCommands()) {
            if (lc instanceof MachOEntryPointCommand epc) {
                return OptionalLong.of(epc.entryOffset());
            }
        }
        return OptionalLong.empty();
    }

    @Override
    public Optional<String> interpreterPath() {
        for (MachOLoadCommand lc : parseLoadCommands()) {
            if (lc instanceof MachODylinkerCommand dlc
                    && dlc.type() == MachOLoadCommandType.LC_LOAD_DYLINKER) {
                return Optional.of(dlc.name());
            }
        }
        return Optional.empty();
    }

    @Override
    public List<String> neededLibraries() {
        List<String> result = new ArrayList<>();
        for (MachOLoadCommand lc : parseLoadCommands()) {
            if (lc instanceof MachODylibCommand dc
                    && dc.type() == MachOLoadCommandType.LC_LOAD_DYLIB) {
                result.add(dc.name());
            }
        }
        return List.copyOf(result);
    }

    @Override
    public Optional<String> installName() {
        for (MachOLoadCommand lc : parseLoadCommands()) {
            if (lc instanceof MachODylibCommand dc
                    && dc.type() == MachOLoadCommandType.LC_ID_DYLIB) {
                return Optional.of(dc.name());
            }
        }
        return Optional.empty();
    }

    @Override
    public BinaryFileType binaryFileType() {
        return switch (fileType) {
            case MH_OBJECT, MH_DSYM -> BinaryFileType.OBJECT;
            case MH_EXECUTE, MH_PRELOAD -> BinaryFileType.EXECUTABLE;
            case MH_DYLIB, MH_BUNDLE, MH_DYLIB_STUB, MH_DYLINKER, MH_FVMLIB, MH_KEXT_BUNDLE -> BinaryFileType.SHARED_LIBRARY;
            case MH_CORE -> BinaryFileType.CORE_DUMP;
        };
    }

    @Override
    public BinaryFileFormat format() {
        return BinaryFileFormat.MACH_O;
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
        return parseSections().size();
    }

    @Override
    public MachOSectionImpl section(int index) {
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
    public MachOSymbolImpl symbol(int index) {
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
    public MachOSegmentImpl segment(int index) {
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

    // Helper: read a fixed-length string field (null-padded)
    private static String readFixedString(MemorySegment segment, long offset, int maxLen) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < maxLen; i++) {
            byte b = segment.get(ValueLayout.JAVA_BYTE, offset + i);
            if (b == 0) break;
            sb.append((char) (b & 0xFF));
        }
        return sb.toString();
    }

    private static MachOCpuSubtype mapCpuSubtype(MachOCpuType cpuType, int rawSubtype) {
        return switch (cpuType) {
            case CPU_TYPE_X86 -> findCpuSubtype(MachOX86CpuSubtype.values, rawSubtype);
            case CPU_TYPE_X86_64 -> findCpuSubtype(MachOX86_64CpuSubtype.values, rawSubtype);
            case CPU_TYPE_ARM -> findCpuSubtype(MachOArmCpuSubtype.values, rawSubtype);
            case CPU_TYPE_ARM64, CPU_TYPE_ARM64_32 -> findCpuSubtype(MachOArm64CpuSubtype.values, rawSubtype);
            case CPU_TYPE_POWERPC, CPU_TYPE_POWERPC64 -> findCpuSubtype(MachOPpcCpuSubtype.values, rawSubtype);
        };
    }

    private static <E extends MachOCpuSubtype> MachOCpuSubtype findCpuSubtype(List<E> values, int raw) {
        for (E e : values) {
            if (e.rawValue() == raw) return e;
        }
        return new MachOUnknownCpuSubtype(raw);
    }

    private static MachOCpuType findCpuType(int val) {
        return MachOCpuType.forRawValue(val);
    }

    private static MachineType mapCpuType(MachOCpuType cpuType) {
        return switch (cpuType) {
            case CPU_TYPE_X86 -> MachineType.X86;
            case CPU_TYPE_X86_64 -> MachineType.X86_64;
            case CPU_TYPE_ARM -> MachineType.ARM;
            case CPU_TYPE_ARM64, CPU_TYPE_ARM64_32 -> MachineType.AARCH64;
            case CPU_TYPE_POWERPC -> MachineType.PPC32;
            case CPU_TYPE_POWERPC64 -> MachineType.PPC64;
        };
    }

    private static MachOFileType findFileType(int val) {
        return MachOFileType.forRawValue(val, MachOFileType.MH_OBJECT);
    }

    private static MachOLoadCommandType findLoadCommandType(int val) {
        return MachOLoadCommandType.forRawValue(val, MachOLoadCommandType.LC_SEGMENT);
    }

    private static MachORelocationType mapRelocationType(MachineType mt, int typeVal) {
        return switch (mt) {
            case X86_64 -> findInRelocEnum(MachOX86_64RelocationType.values, typeVal);
            case AARCH64, AARCH64BE -> findInRelocEnum(MachOArm64RelocationType.values, typeVal);
            case ARM, ARMBE -> findInRelocEnum(MachOArmRelocationType.values, typeVal);
            case PPC32, PPC32LE, PPC64, PPC64LE -> findInRelocEnum(MachOPpcRelocationType.values, typeVal);
            default -> new MachOUnknownRelocationType(typeVal);
        };
    }

    private static <E extends MachORelocationType> MachORelocationType findInRelocEnum(
            List<E> values, int code) {
        for (E e : values) {
            if (e.code() == code) return e;
        }
        return new MachOUnknownRelocationType(code);
    }
}
