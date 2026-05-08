package org.qbicc.binfile.elf;

import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import io.smallrye.common.io.BufferedFile;
import io.smallrye.common.io.ByteOrderOption;
import io.smallrye.common.io.Files2;
import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.Marker;
import org.qbicc.binfile.BinaryFileFormat;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.SegmentFlag;
import org.qbicc.binfile.SegmentWriter;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolRef;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;

/**
 * Implementation of {@link ElfBinaryFileWriter} that writes ELF object files
 * using a {@link BufferedFile}.
 */
final class ElfBinaryFileWriterImpl implements ElfBinaryFileWriter {
    private final MachineType machineType;
    private final BinaryFileType fileType;
    private final ByteOrder byteOrder;
    private final boolean is64;
    final BufferedFile bfw;
    private final List<ElfSectionWriterImpl> sectionWriters = new ArrayList<>();
    private final List<ElfSegmentWriterImpl> segmentWriters = new ArrayList<>();
    private final List<SymbolEntry> symbols = new ArrayList<>();
    private final List<String> neededLibraries = new ArrayList<>();
    private long entryPoint;
    private String interpreterPath;
    private String soname;
    private boolean closed;

    static final class SymbolEntry {
        private final String name;
        private final Marker location;
        private long size;
        private final SymbolBinding binding;
        private final SymbolType type;
        private final SymbolVisibility visibility;
        private final boolean undefined;

        SymbolEntry(String name, Marker location, long size, SymbolBinding binding,
                    SymbolType type, SymbolVisibility visibility, boolean undefined) {
            this.name = name;
            this.location = location;
            this.size = size;
            this.binding = binding;
            this.type = type;
            this.visibility = visibility;
            this.undefined = undefined;
        }

        String name() { return name; }
        Marker location() { return location; }
        long size() { return size; }
        void setSize(long size) { this.size = size; }
        SymbolBinding binding() { return binding; }
        SymbolType type() { return type; }
        SymbolVisibility visibility() { return visibility; }
        boolean undefined() { return undefined; }
    }

    /**
     * Construct a new ELF binary file writer.
     *
     * @param outputPath the path to write the ELF file to
     * @param machineType the target machine type
     * @param fileType the type of binary to produce
     * @throws IOException if an I/O error occurs while creating the output file
     */
    public ElfBinaryFileWriterImpl(Path outputPath, MachineType machineType, BinaryFileType fileType) throws IOException {
        Objects.requireNonNull(outputPath, "outputPath");
        this.machineType = Objects.requireNonNull(machineType, "machineType");
        this.fileType = Objects.requireNonNull(fileType, "fileType");
        this.byteOrder = machineType.byteOrder();
        this.is64 = machineType.is64Bit();
        this.bfw = Files2.openBuffered(outputPath,
                StandardOpenOption.READ, StandardOpenOption.WRITE, StandardOpenOption.CREATE,
                ByteOrderOption.of(byteOrder));
        // Reserve space for ELF header
        long headerSize = is64 ? 64 : 52;
        bfw.setLength(headerSize);
        bfw.seek(headerSize);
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
    public BinaryFileType fileType() {
        return fileType;
    }

    @Override
    public ByteOrder byteOrder() {
        return byteOrder;
    }

    @Override
    public void entryPoint(long address) {
        this.entryPoint = address;
    }

    @Override
    public void interpreterPath(String path) {
        this.interpreterPath = Objects.requireNonNull(path, "path");
    }

    @Override
    public void addNeededLibrary(String name) {
        neededLibraries.add(Objects.requireNonNull(name, "name"));
    }

    @Override
    public void soname(String name) {
        this.soname = Objects.requireNonNull(name, "name");
    }

    @Override
    public SymbolRef addSymbol(String name, Marker location, SymbolBinding binding, SymbolType type,
                               SymbolVisibility visibility) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(binding, "binding");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(visibility, "visibility");
        symbols.add(new SymbolEntry(name, location, 0, binding, type, visibility, false));
        return new SymbolRef(name);
    }

    @Override
    public SectionWriter addSection(String name, SectionFlag... flags) throws IOException {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(flags, "flags");
        ElfSectionWriterImpl writer = new ElfSectionWriterImpl(this, name, flags, bfw,
                sectionWriters.isEmpty());
        sectionWriters.add(writer);
        return writer;
    }

    @Override
    public SymbolRef addSymbol(String name, Marker location, SymbolBinding binding, SymbolType type) {
        return addSymbol(name, location, 0, binding, type);
    }

    @Override
    public SymbolRef addSymbol(String name, Marker location, long size, SymbolBinding binding,
                               SymbolType type) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(binding, "binding");
        Objects.requireNonNull(type, "type");
        symbols.add(new SymbolEntry(name, location, size, binding, type, SymbolVisibility.DEFAULT, false));
        return new SymbolRef(name);
    }

    @Override
    public SymbolRef addUndefinedSymbol(String name, SymbolBinding binding) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(binding, "binding");
        symbols.add(new SymbolEntry(name, null, 0, binding, SymbolType.NONE, SymbolVisibility.DEFAULT, true));
        return new SymbolRef(name);
    }

    @Override
    public SegmentWriter addSegment(SegmentFlag... flags) {
        Objects.requireNonNull(flags, "flags");
        ElfSegmentWriterImpl writer = new ElfSegmentWriterImpl(flags);
        segmentWriters.add(writer);
        return writer;
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        try {
            // Close all section writers
            for (ElfSectionWriterImpl sw : sectionWriters) {
                sw.close();
            }
            // Close all segment writers
            for (ElfSegmentWriterImpl sw : segmentWriters) {
                sw.close();
            }
            assemble();
        } finally {
            bfw.close();
        }
    }

    /**
     * Add a symbol entry and return it for mutable size updates.
     */
    SymbolEntry addMutableSymbol(String name, Marker location, SymbolBinding binding, SymbolType type) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(binding, "binding");
        Objects.requireNonNull(type, "type");
        SymbolEntry entry = new SymbolEntry(name, location, 0, binding, type, SymbolVisibility.DEFAULT, false);
        symbols.add(entry);
        return entry;
    }

    private boolean isDynamic() {
        return fileType == BinaryFileType.EXECUTABLE || fileType == BinaryFileType.SHARED_LIBRARY;
    }

    private void assemble() throws IOException {
        boolean dynamic = isDynamic();

        // --- Section name string table (.shstrtab) ---
        StringBuilder shStrTab = new StringBuilder();
        shStrTab.append('\0');

        // User section name offsets
        int[] nameOffsets = new int[sectionWriters.size()];
        for (int i = 0; i < sectionWriters.size(); i++) {
            nameOffsets[i] = shStrTab.length();
            shStrTab.append(sectionWriters.get(i).name());
            shStrTab.append('\0');
        }

        // Standard internal section names
        int symtabNameOff = shStrTab.length();
        shStrTab.append(".symtab\0");
        int strtabNameOff = shStrTab.length();
        shStrTab.append(".strtab\0");
        int shstrtabNameOff = shStrTab.length();
        shStrTab.append(".shstrtab\0");

        // Relocation section names
        int[] relNameOffsets = new int[sectionWriters.size()];
        boolean[] hasRels = new boolean[sectionWriters.size()];
        for (int i = 0; i < sectionWriters.size(); i++) {
            if (!sectionWriters.get(i).relocations().isEmpty()) {
                relNameOffsets[i] = shStrTab.length();
                shStrTab.append(".rela").append(sectionWriters.get(i).name());
                shStrTab.append('\0');
                hasRels[i] = true;
            }
        }

        // Dynamic section names (only for executables/shared libraries)
        int interpNameOff = 0, dynsymNameOff = 0, dynstrNameOff = 0, hashNameOff = 0, dynamicNameOff = 0;
        if (dynamic) {
            if (interpreterPath != null) {
                interpNameOff = shStrTab.length();
                shStrTab.append(".interp\0");
            }
            dynsymNameOff = shStrTab.length();
            shStrTab.append(".dynsym\0");
            dynstrNameOff = shStrTab.length();
            shStrTab.append(".dynstr\0");
            hashNameOff = shStrTab.length();
            shStrTab.append(".hash\0");
            dynamicNameOff = shStrTab.length();
            shStrTab.append(".dynamic\0");
        }

        // --- Symbol string table (.strtab) ---
        StringBuilder strTab = new StringBuilder();
        strTab.append('\0');
        int[] symNameOffsets = new int[symbols.size()];
        for (int i = 0; i < symbols.size(); i++) {
            symNameOffsets[i] = strTab.length();
            strTab.append(symbols.get(i).name());
            strTab.append('\0');
        }

        // --- Dynamic symbols and dynamic string table ---
        // Collect dynamic symbols: non-LOCAL with DEFAULT or PROTECTED visibility
        List<SymbolEntry> dynSyms = new ArrayList<>();
        StringBuilder dynStrTab = new StringBuilder();
        dynStrTab.append('\0');
        int[] dynSymNameOffsets;
        if (dynamic) {
            for (SymbolEntry se : symbols) {
                if (se.binding() != SymbolBinding.LOCAL
                        && (se.visibility() == SymbolVisibility.DEFAULT
                            || se.visibility() == SymbolVisibility.PROTECTED)) {
                    dynSyms.add(se);
                }
            }
            // Also add undefined symbols
            for (SymbolEntry se : symbols) {
                if (se.undefined() && !dynSyms.contains(se)) {
                    dynSyms.add(se);
                }
            }
            dynSymNameOffsets = new int[dynSyms.size()];
            for (int i = 0; i < dynSyms.size(); i++) {
                dynSymNameOffsets[i] = dynStrTab.length();
                dynStrTab.append(dynSyms.get(i).name());
                dynStrTab.append('\0');
            }
            // Add DT_NEEDED library names and DT_SONAME to dynstr
            for (String lib : neededLibraries) {
                // offset will be computed when writing .dynamic
                dynStrTab.append(lib);
                dynStrTab.append('\0');
            }
            if (soname != null) {
                dynStrTab.append(soname);
                dynStrTab.append('\0');
            }
        } else {
            dynSymNameOffsets = new int[0];
        }

        // --- Write section data ---

        // .symtab
        long symtabOffset = bfw.filePosition();
        int symEntSize = is64 ? 24 : 16;
        bfw.writeZeros(symEntSize); // null symbol
        int localCount = 1;
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            if (se.binding() == SymbolBinding.LOCAL) {
                writeSymbolEntry(bfw, se, symNameOffsets[i]);
                localCount++;
            }
        }
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            if (se.binding() != SymbolBinding.LOCAL) {
                writeSymbolEntry(bfw, se, symNameOffsets[i]);
            }
        }
        long symtabSize = bfw.filePosition() - symtabOffset;

        // .strtab
        long strtabOffset = bfw.filePosition();
        bfw.writeString(strTab.toString(), StandardCharsets.ISO_8859_1);
        long strtabSize = bfw.filePosition() - strtabOffset;

        // .rela sections
        long[] relaOffsets = new long[sectionWriters.size()];
        long[] relaSizes = new long[sectionWriters.size()];
        for (int i = 0; i < sectionWriters.size(); i++) {
            if (hasRels[i]) {
                relaOffsets[i] = bfw.filePosition();
                for (var reloc : sectionWriters.get(i).relocations()) {
                    writeRelocationEntry(bfw, reloc);
                }
                relaSizes[i] = bfw.filePosition() - relaOffsets[i];
            }
        }

        // --- Dynamic linking sections ---
        long interpOffset = 0, interpSize = 0;
        long dynsymOffset = 0, dynsymSize = 0;
        long dynstrOffset = 0, dynstrSize = 0;
        long hashOffset = 0, hashSize = 0;
        long dynamicOffset = 0, dynamicSize = 0;

        if (dynamic) {
            // .interp
            if (interpreterPath != null) {
                interpOffset = bfw.filePosition();
                byte[] interpBytes = interpreterPath.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                bfw.write(interpBytes);
                bfw.writeByte(0); // null terminator
                interpSize = bfw.filePosition() - interpOffset;
            }

            // .dynsym
            dynsymOffset = bfw.filePosition();
            bfw.writeZeros(symEntSize); // null symbol
            for (int i = 0; i < dynSyms.size(); i++) {
                writeSymbolEntry(bfw, dynSyms.get(i), dynSymNameOffsets[i]);
            }
            dynsymSize = bfw.filePosition() - dynsymOffset;

            // .dynstr
            dynstrOffset = bfw.filePosition();
            bfw.writeString(dynStrTab.toString(), StandardCharsets.ISO_8859_1);
            dynstrSize = bfw.filePosition() - dynstrOffset;

            // .hash (SYSV hash table)
            hashOffset = bfw.filePosition();
            int nDynSyms = dynSyms.size() + 1; // +1 for null symbol
            writeHashTable(bfw, dynSyms, nDynSyms);
            hashSize = bfw.filePosition() - hashOffset;

            // .dynamic
            dynamicOffset = bfw.filePosition();
            // Walk dynstr to find library name offsets (past leading null + symbol names)
            int libStrBase = 1;
            for (int i = 0; i < dynSyms.size(); i++) {
                libStrBase += dynSyms.get(i).name().length() + 1;
            }
            for (String lib : neededLibraries) {
                writeDynamicEntry(bfw, 1 /* DT_NEEDED */, libStrBase);
                libStrBase += lib.length() + 1;
            }
            if (soname != null) {
                writeDynamicEntry(bfw, 14 /* DT_SONAME */, libStrBase);
            }
            // These will be patched with final addresses by the caller or are file offsets
            // For now, write them as file offsets (valid for position-independent inspection)
            writeDynamicEntry(bfw, 5 /* DT_STRTAB */, dynstrOffset);
            writeDynamicEntry(bfw, 10 /* DT_STRSZ */, dynstrSize);
            writeDynamicEntry(bfw, 6 /* DT_SYMTAB */, dynsymOffset);
            writeDynamicEntry(bfw, 11 /* DT_SYMENT */, symEntSize);
            writeDynamicEntry(bfw, 4 /* DT_HASH */, hashOffset);
            writeDynamicEntry(bfw, 0 /* DT_NULL */, 0);
            dynamicSize = bfw.filePosition() - dynamicOffset;
        }

        // .shstrtab
        long shstrtabOffset = bfw.filePosition();
        bfw.writeString(shStrTab.toString(), StandardCharsets.ISO_8859_1);
        long shstrtabSize = bfw.filePosition() - shstrtabOffset;

        // --- Program headers ---
        long phOff = 0;
        int phEntSize = is64 ? 56 : 32;
        int phNum;
        if (dynamic) {
            // Auto-generate program headers for dynamic binaries
            // PT_PHDR, PT_INTERP (optional), PT_LOAD (one covering all), PT_DYNAMIC
            int phCount = 2; // PT_PHDR + PT_LOAD
            if (interpreterPath != null) phCount++; // PT_INTERP
            phCount++; // PT_DYNAMIC
            phCount += segmentWriters.size(); // user-defined segments

            phOff = bfw.filePosition();

            // PT_PHDR
            writeProgramHeaderRaw(bfw, 6 /* PT_PHDR */, 5 /* PF_R */, phOff,
                    0, 0, (long) phCount * phEntSize, (long) phCount * phEntSize, is64 ? 8 : 4);

            // PT_INTERP
            if (interpreterPath != null) {
                writeProgramHeaderRaw(bfw, 3 /* PT_INTERP */, 4 /* PF_R */,
                        interpOffset, 0, 0, interpSize, interpSize, 1);
            }

            // PT_LOAD — covers everything from start of file to end of last section data
            // Find the actual end of user section data
            long maxEnd = is64 ? 64 : 52; // at least cover the ELF header
            for (ElfSectionWriterImpl sw : sectionWriters) {
                long end = sw.dataOffset() + sw.dataSize();
                if (end > maxEnd) maxEnd = end;
            }
            // Also include dynamic sections
            long dynEnd = Math.max(dynamicOffset + dynamicSize,
                    Math.max(hashOffset + hashSize,
                    Math.max(dynstrOffset + dynstrSize,
                    Math.max(dynsymOffset + dynsymSize,
                    interpOffset + interpSize))));
            if (dynEnd > maxEnd) maxEnd = dynEnd;

            writeProgramHeaderRaw(bfw, 1 /* PT_LOAD */, 5 /* PF_R | PF_X */,
                    0, 0, 0, maxEnd, maxEnd, 0x1000);

            // PT_DYNAMIC
            writeProgramHeaderRaw(bfw, 2 /* PT_DYNAMIC */, 6 /* PF_R | PF_W */,
                    dynamicOffset, 0, 0, dynamicSize, dynamicSize, is64 ? 8 : 4);

            // User-defined segments
            for (ElfSegmentWriterImpl sw : segmentWriters) {
                writeProgramHeader(bfw, sw);
            }
            phNum = phCount;
        } else {
            // Object file — only write user-defined segments
            phNum = segmentWriters.size();
            if (phNum > 0) {
                phOff = bfw.filePosition();
                for (ElfSegmentWriterImpl sw : segmentWriters) {
                    writeProgramHeader(bfw, sw);
                }
            }
        }

        // --- Section header table ---
        int relSectionCount = 0;
        for (boolean has : hasRels) if (has) relSectionCount++;
        int dynSectionCount = 0;
        if (dynamic) {
            dynSectionCount = 4; // .dynsym, .dynstr, .hash, .dynamic
            if (interpreterPath != null) dynSectionCount++; // .interp
        }
        int totalSections = 1 + sectionWriters.size() + 3 + relSectionCount + dynSectionCount;

        long shOff = bfw.filePosition();

        // Section 0: null
        writeSectionHeader(bfw, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

        // User sections (indices 1..N)
        for (int i = 0; i < sectionWriters.size(); i++) {
            ElfSectionWriterImpl sw = sectionWriters.get(i);
            long elfFlags = sw.computeElfFlags();
            writeSectionHeader(bfw, nameOffsets[i], 1 /* SHT_PROGBITS */, elfFlags,
                    0, sw.dataOffset(), sw.dataSize(), 0, 0,
                    sw.sectionAlignment(), 0);
        }

        // .symtab
        int symtabSectionIdx = 1 + sectionWriters.size();
        int strtabSectionIdx = symtabSectionIdx + 1;
        int shstrtabIdx = strtabSectionIdx + 1;
        writeSectionHeader(bfw, symtabNameOff, 2 /* SHT_SYMTAB */, 0,
                0, symtabOffset, symtabSize, strtabSectionIdx, localCount,
                is64 ? 8 : 4, symEntSize);
        // .strtab
        writeSectionHeader(bfw, strtabNameOff, 3 /* SHT_STRTAB */, 0,
                0, strtabOffset, strtabSize, 0, 0, 1, 0);
        // .shstrtab
        writeSectionHeader(bfw, shstrtabNameOff, 3 /* SHT_STRTAB */, 0,
                0, shstrtabOffset, shstrtabSize, 0, 0, 1, 0);

        // .rela sections
        for (int i = 0; i < sectionWriters.size(); i++) {
            if (hasRels[i]) {
                int relaEntSize = is64 ? 24 : 12;
                writeSectionHeader(bfw, relNameOffsets[i], 4 /* SHT_RELA */, 0,
                        0, relaOffsets[i], relaSizes[i],
                        symtabSectionIdx, i + 1,
                        is64 ? 8 : 4, relaEntSize);
            }
        }

        // Dynamic sections
        if (dynamic) {
            int nextIdx = 1 + sectionWriters.size() + 3 + relSectionCount;
            if (interpreterPath != null) {
                nextIdx++; // .interp section index
                writeSectionHeader(bfw, interpNameOff, 1 /* SHT_PROGBITS */, 2 /* SHF_ALLOC */,
                        0, interpOffset, interpSize, 0, 0, 1, 0);
            }
            int dynsymIdx = nextIdx++;
            int dynstrIdx = nextIdx;
            // .hash section index and .dynamic section index follows but we don't need them

            // .dynsym: SHT_DYNSYM, link=.dynstr, info=1 (one local: null symbol)
            writeSectionHeader(bfw, dynsymNameOff, 11 /* SHT_DYNSYM */, 2 /* SHF_ALLOC */,
                    0, dynsymOffset, dynsymSize, dynstrIdx, 1,
                    is64 ? 8 : 4, symEntSize);
            // .dynstr: SHT_STRTAB
            writeSectionHeader(bfw, dynstrNameOff, 3 /* SHT_STRTAB */, 2 /* SHF_ALLOC */,
                    0, dynstrOffset, dynstrSize, 0, 0, 1, 0);
            // .hash: SHT_HASH, link=.dynsym
            writeSectionHeader(bfw, hashNameOff, 5 /* SHT_HASH */, 2 /* SHF_ALLOC */,
                    0, hashOffset, hashSize, dynsymIdx, 0,
                    is64 ? 8 : 4, 4);
            // .dynamic: SHT_DYNAMIC, link=.dynstr
            int dynEntSize = is64 ? 16 : 8;
            writeSectionHeader(bfw, dynamicNameOff, 6 /* SHT_DYNAMIC */, 3 /* SHF_WRITE | SHF_ALLOC */,
                    0, dynamicOffset, dynamicSize, dynstrIdx, 0,
                    is64 ? 8 : 4, dynEntSize);
        }

        // --- ELF header ---
        bfw.seek(0);
        bfw.writeIntBE(0x7f454c46); // ELF magic
        bfw.writeByte((is64 ? ElfClass.ELFCLASS64 : ElfClass.ELFCLASS32).rawValue());
        bfw.writeByte(byteOrder == ByteOrder.LITTLE_ENDIAN ? 1 : 2); // EI_DATA
        bfw.writeByte(1); // EI_VERSION
        bfw.writeByte(0); // EI_OSABI
        bfw.writeLong(0); // EI_ABIVERSION + padding

        bfw.writeShort(elfFileType().rawValue());
        bfw.writeShort(elfMachineCode());
        bfw.writeInt(1); // e_version
        if (is64) {
            bfw.writeLong(entryPoint);
            bfw.writeLong(phOff);
            bfw.writeLong(shOff);
            bfw.writeInt(0); // e_flags
            bfw.writeShort(64); // e_ehsize
            bfw.writeShort(phEntSize);
            bfw.writeShort(phNum);
            bfw.writeShort(64); // e_shentsize
            bfw.writeShort(totalSections);
            bfw.writeShort(shstrtabIdx);
        } else {
            bfw.writeInt((int) entryPoint);
            bfw.writeInt((int) phOff);
            bfw.writeInt((int) shOff);
            bfw.writeInt(0); // e_flags
            bfw.writeShort(52); // e_ehsize
            bfw.writeShort(phEntSize);
            bfw.writeShort(phNum);
            bfw.writeShort(40); // e_shentsize
            bfw.writeShort(totalSections);
            bfw.writeShort(shstrtabIdx);
        }
        bfw.flush();
    }

    private void writeDynamicEntry(BufferedFile bfw, long tag, long value) throws IOException {
        if (is64) {
            bfw.writeLong(tag);
            bfw.writeLong(value);
        } else {
            bfw.writeInt((int) tag);
            bfw.writeInt((int) value);
        }
    }

    private void writeHashTable(BufferedFile bfw, List<SymbolEntry> dynSyms, int nSyms) throws IOException {
        // SYSV hash table: nbucket, nchain, bucket[nbucket], chain[nchain]
        int nbucket = Math.max(1, nSyms);
        int nchain = nSyms;
        int[] buckets = new int[nbucket];
        int[] chains = new int[nchain];
        Arrays.fill(buckets, 0); // 0 = STN_UNDEF

        // Hash each symbol and place in bucket/chain
        for (int i = 1; i < nSyms; i++) { // skip null symbol at index 0
            String name = dynSyms.get(i - 1).name();
            int hash = elfHash(name);
            int bucket = Integer.remainderUnsigned(hash, nbucket);
            chains[i] = buckets[bucket];
            buckets[bucket] = i;
        }

        bfw.writeInt(nbucket);
        bfw.writeInt(nchain);
        for (int b : buckets) bfw.writeInt(b);
        for (int c : chains) bfw.writeInt(c);
    }

    private static int elfHash(String name) {
        int h = 0;
        for (int i = 0; i < name.length(); i++) {
            h = (h << 4) + name.charAt(i);
            int g = h & 0xF0000000;
            if (g != 0) h ^= g >>> 24;
            h &= ~g;
        }
        return h;
    }

    private void writeProgramHeaderRaw(BufferedFile bfw, int type, int flags,
                                       long offset, long vaddr, long paddr,
                                       long filesz, long memsz, long align) throws IOException {
        if (is64) {
            bfw.writeInt(type);
            bfw.writeInt(flags);
            bfw.writeLong(offset);
            bfw.writeLong(vaddr);
            bfw.writeLong(paddr);
            bfw.writeLong(filesz);
            bfw.writeLong(memsz);
            bfw.writeLong(align);
        } else {
            bfw.writeInt(type);
            bfw.writeInt((int) offset);
            bfw.writeInt((int) vaddr);
            bfw.writeInt((int) paddr);
            bfw.writeInt((int) filesz);
            bfw.writeInt((int) memsz);
            bfw.writeInt(flags);
            bfw.writeInt((int) align);
        }
    }

    private void writeSymbolEntry(BufferedFile bfw, SymbolEntry se, int nameOffset) throws IOException {
        int stBind = switch (se.binding()) {
            case LOCAL -> 0;
            case GLOBAL -> 1;
            case WEAK -> 2;
        };
        int stType = switch (se.type()) {
            case NONE -> 0;
            case OBJECT -> 1;
            case FUNCTION -> 2;
            case SECTION -> 3;
            case FILE -> 4;
            case COMMON -> 5;
            case TLS -> 6;
        };
        int info = (stBind << 4) | stType;
        int stOther = switch (se.visibility()) {
            case DEFAULT -> 0;
            case INTERNAL -> 1;
            case HIDDEN -> 2;
            case PROTECTED -> 3;
        };
        int shndx = 0; // SHN_UNDEF by default
        long value = 0;
        if (!se.undefined() && se.location() != null) {
            for (int i = 0; i < sectionWriters.size(); i++) {
                if (sectionWriters.get(i) == se.location().section()) {
                    shndx = i + 1;
                    value = se.location().offset();
                    break;
                }
            }
        }
        if (is64) {
            bfw.writeInt(nameOffset);
            bfw.writeByte(info);
            bfw.writeByte(stOther);
            bfw.writeShort(shndx);
            bfw.writeLong(value);
            bfw.writeLong(se.size());
        } else {
            bfw.writeInt(nameOffset);
            bfw.writeInt((int) value);
            bfw.writeInt((int) se.size());
            bfw.writeByte(info);
            bfw.writeByte(stOther);
            bfw.writeShort(shndx);
        }
    }

    private void writeRelocationEntry(BufferedFile bfw, ElfSectionWriterImpl.RelocationEntry re) throws IOException {
        int symIdx = findSymbolIndex(re.symbolName());
        if (is64) {
            bfw.writeLong(re.offset());
            long info = ((long) symIdx << 32) | (re.typeCode() & 0xFFFFFFFFL);
            bfw.writeLong(info);
            bfw.writeLong(re.addend());
        } else {
            bfw.writeInt((int) re.offset());
            int info = (symIdx << 8) | (re.typeCode() & 0xFF);
            bfw.writeInt(info);
            bfw.writeInt((int) re.addend());
        }
    }

    private int findSymbolIndex(String name) {
        // Account for null symbol at index 0
        // First count locals
        int idx = 1;
        for (SymbolEntry se : symbols) {
            if (se.binding() == SymbolBinding.LOCAL) {
                if (se.name().equals(name)) return idx;
                idx++;
            }
        }
        for (SymbolEntry se : symbols) {
            if (se.binding() != SymbolBinding.LOCAL) {
                if (se.name().equals(name)) return idx;
                idx++;
            }
        }
        return 0;
    }

    private void writeSectionHeader(BufferedFile bfw, int nameIdx, int type, long flags,
                                    long addr, long offset, long size,
                                    int link, int info, long align, long entSize) throws IOException {
        if (is64) {
            bfw.writeInt(nameIdx);
            bfw.writeInt(type);
            bfw.writeLong(flags);
            bfw.writeLong(addr);
            bfw.writeLong(offset);
            bfw.writeLong(size);
            bfw.writeInt(link);
            bfw.writeInt(info);
            bfw.writeLong(align);
            bfw.writeLong(entSize);
        } else {
            bfw.writeInt(nameIdx);
            bfw.writeInt(type);
            bfw.writeInt((int) flags);
            bfw.writeInt((int) addr);
            bfw.writeInt((int) offset);
            bfw.writeInt((int) size);
            bfw.writeInt(link);
            bfw.writeInt(info);
            bfw.writeInt((int) align);
            bfw.writeInt((int) entSize);
        }
    }

    private void writeProgramHeader(BufferedFile bfw, ElfSegmentWriterImpl sw) throws IOException {
        int p_type = sw.segmentType().rawValue();

        int p_flags = 0;
        for (SegmentFlag f : sw.flags()) {
            p_flags |= switch (f) {
                case READ -> ElfSegmentFlag.PF_R.rawValue();
                case WRITE -> ElfSegmentFlag.PF_W.rawValue();
                case EXECUTE -> ElfSegmentFlag.PF_X.rawValue();
            };
        }

        // Compute file offset and file size from included sections
        long p_offset = 0;
        long p_filesz = 0;
        List<SectionWriter> included = sw.includedSections();
        if (!included.isEmpty()) {
            long minOff = Long.MAX_VALUE;
            long maxEnd = 0;
            for (SectionWriter sec : included) {
                for (ElfSectionWriterImpl esw : sectionWriters) {
                    if (esw == sec) {
                        long off = esw.dataOffset();
                        long end = off + esw.dataSize();
                        if (off < minOff) minOff = off;
                        if (end > maxEnd) maxEnd = end;
                        break;
                    }
                }
            }
            if (minOff != Long.MAX_VALUE) {
                p_offset = minOff;
                p_filesz = maxEnd - minOff;
            }
        }

        long p_vaddr = sw.virtualAddress();
        long p_paddr = sw.physicalAddress();
        long p_memsz = sw.memorySize() > 0 ? sw.memorySize() : p_filesz;
        long p_align = sw.alignment();

        if (is64) {
            bfw.writeInt(p_type);
            bfw.writeInt(p_flags);
            bfw.writeLong(p_offset);
            bfw.writeLong(p_vaddr);
            bfw.writeLong(p_paddr);
            bfw.writeLong(p_filesz);
            bfw.writeLong(p_memsz);
            bfw.writeLong(p_align);
        } else {
            bfw.writeInt(p_type);
            bfw.writeInt((int) p_offset);
            bfw.writeInt((int) p_vaddr);
            bfw.writeInt((int) p_paddr);
            bfw.writeInt((int) p_filesz);
            bfw.writeInt((int) p_memsz);
            bfw.writeInt(p_flags);
            bfw.writeInt((int) p_align);
        }
    }

    private ElfFileType elfFileType() {
        return switch (fileType) {
            case OBJECT -> ElfFileType.ET_REL;
            case EXECUTABLE -> ElfFileType.ET_EXEC;
            case SHARED_LIBRARY -> ElfFileType.ET_DYN;
            case CORE_DUMP -> ElfFileType.ET_CORE;
        };
    }

    private int elfMachineCode() {
        return switch (machineType) {
            case X86 -> 3;
            case X86_64 -> 62;
            case ARM, ARMBE -> 40;
            case AARCH64, AARCH64BE -> 183;
            case PPC32, PPC32LE -> 20;
            case PPC64, PPC64LE -> 21;
            case RISCV32, RISCV64 -> 243;
            case MIPS, MIPSEL, MIPS64, MIPS64EL -> 8;
            case SPARC -> 2;
            case SPARC64 -> 43;
            case S390, S390X -> 22;
            case LOONGARCH64 -> 258;
        };
    }
}
