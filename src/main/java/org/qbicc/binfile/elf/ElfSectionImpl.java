package org.qbicc.binfile.elf;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Relocation;

/**
 * Implementation of {@link ElfSection} that parses ELF section header entries from a {@link MemorySegment}.
 */
final class ElfSectionImpl implements ElfSection {
    private final ElfBinaryFileImpl objectFile;
    private final String name;
    private final ElfSectionType sectionType;
    private final Set<ElfSectionFlag> elfFlags;
    private final long virtualAddress;
    private final long fileOffset;
    private final long size;
    private final int link;
    private final int info;
    private final long alignment;
    private final long entrySize;
    private final MemorySegment data;
    private volatile List<ElfRelocationImpl> relocations;
    // section index in the section header table, for use by other parsers
    final int index;

    ElfSectionImpl(ElfBinaryFileImpl objectFile, int index, String name, ElfSectionType sectionType,
                   long elfFlags, long address, long fileOffset, long size,
                   int link, int info, long alignment, long entrySize, MemorySegment sectionData) {
        this.objectFile = objectFile;
        this.index = index;
        this.name = name;
        this.sectionType = sectionType;
        this.elfFlags = ElfSectionFlag.fromRawValue(elfFlags);
        this.virtualAddress = address;
        this.fileOffset = fileOffset;
        this.size = size;
        this.link = link;
        this.info = info;
        this.alignment = alignment;
        this.entrySize = entrySize;
        this.data = sectionData;
    }

    /**
     * Parse all section header entries from the given ELF file data.
     *
     * @param objectFile the owning ELF object file
     * @param fileData the raw file data
     * @param is64 {@code true} for ELF64 format, {@code false} for ELF32
     * @param bo the byte order of the file
     * @param shOff the file offset of the section header table
     * @param shEntSize the size of each section header entry
     * @param shNum the number of section header entries
     * @param shStrNdx the section header table index of the section name string table
     * @return an unmodifiable list of parsed sections
     */
    static List<ElfSectionImpl> parseAll(ElfBinaryFileImpl objectFile, MemorySegment fileData,
                                         boolean is64, ByteOrder bo, long shOff, int shEntSize,
                                         int shNum, int shStrNdx) {
        if (shNum == 0 || shOff == 0) {
            return List.of();
        }
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(bo);
        ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(bo);

        // First pass: parse raw section headers to find the string table section
        long strTabOff = 0;
        long strTabSize = 0;
        if (shStrNdx > 0 && shStrNdx < shNum) {
            long off = shOff + (long) shStrNdx * shEntSize;
            if (is64) {
                strTabOff = fileData.get(LONG, off + 24);
                strTabSize = fileData.get(LONG, off + 32);
            } else {
                strTabOff = Integer.toUnsignedLong(fileData.get(INT, off + 16));
                strTabSize = Integer.toUnsignedLong(fileData.get(INT, off + 20));
            }
        }
        MemorySegment strTab = strTabSize > 0
                ? fileData.asSlice(strTabOff, strTabSize) : MemorySegment.NULL;

        List<ElfSectionImpl> sections = new ArrayList<>(shNum);
        for (int i = 0; i < shNum; i++) {
            long off = shOff + (long) i * shEntSize;
            int nameIdx = fileData.get(INT, off);
            int typeVal = fileData.get(INT, off + 4);
            long flags;
            long addr;
            long offset;
            long sz;
            int lnk;
            int inf;
            long align;
            long entSz;
            if (is64) {
                flags = fileData.get(LONG, off + 8);
                addr = fileData.get(LONG, off + 16);
                offset = fileData.get(LONG, off + 24);
                sz = fileData.get(LONG, off + 32);
                lnk = fileData.get(INT, off + 40);
                inf = fileData.get(INT, off + 44);
                align = fileData.get(LONG, off + 48);
                entSz = fileData.get(LONG, off + 56);
            } else {
                flags = Integer.toUnsignedLong(fileData.get(INT, off + 8));
                addr = Integer.toUnsignedLong(fileData.get(INT, off + 12));
                offset = Integer.toUnsignedLong(fileData.get(INT, off + 16));
                sz = Integer.toUnsignedLong(fileData.get(INT, off + 20));
                lnk = fileData.get(INT, off + 24);
                inf = fileData.get(INT, off + 28);
                align = Integer.toUnsignedLong(fileData.get(INT, off + 32));
                entSz = Integer.toUnsignedLong(fileData.get(INT, off + 36));
            }
            String sName = !strTab.equals(MemorySegment.NULL)
                    ? strTab.getString(Integer.toUnsignedLong(nameIdx), StandardCharsets.UTF_8) : "";
            ElfSectionType secType = findSectionType(typeVal);
            MemorySegment secData;
            // SHT_NOBITS sections have no data in file
            if (secType == ElfSectionType.SHT_NOBITS || sz == 0) {
                secData = MemorySegment.NULL;
            } else {
                secData = fileData.asSlice(offset, sz);
            }
            sections.add(new ElfSectionImpl(objectFile, i, sName, secType, flags, addr, offset,
                    sz, lnk, inf, align, entSz, secData));
        }
        return Collections.unmodifiableList(sections);
    }

    void parseRelocations(MemorySegment fileData, boolean is64, ByteOrder bo,
                          List<ElfSectionImpl> allSections, List<ElfSymbolImpl> allSymbols) {
        List<ElfRelocationImpl> relocs = this.relocations;
        if (relocs != null) return;
        relocs = ElfRelocationImpl.parseForSection(this, fileData, is64, bo, allSections, allSymbols);
        this.relocations = relocs;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public int alignment() {
        return (int) Math.min(alignment, Integer.MAX_VALUE);
    }

    @Override
    public OptionalLong virtualAddress() {
        return elfFlags.contains(ElfSectionFlag.SHF_ALLOC) ? OptionalLong.of(virtualAddress) : OptionalLong.empty();
    }

    @Override
    public OptionalLong physicalAddress() {
        return OptionalLong.empty();
    }

    @Override
    public long fileOffset() {
        return fileOffset;
    }

    @Override
    public MemorySegment data() {
        return data;
    }

    @Override
    public int relocationCount() {
        return relocations().size();
    }

    @Override
    public ElfRelocationImpl relocation(int index) {
        List<ElfRelocationImpl> r = relocations;
        if (r == null) {
            throw new IndexOutOfBoundsException(index);
        }
        return r.get(index);
    }

    @Override
    public List<? extends Relocation> relocations() {
        List<ElfRelocationImpl> r = relocations;
        if (r == null) {
            return List.of();
        }
        return r;
    }

    @Override
    public boolean isExecutable() {
        return elfFlags.contains(ElfSectionFlag.SHF_EXECINSTR);
    }

    @Override
    public boolean isWritable() {
        return elfFlags.contains(ElfSectionFlag.SHF_WRITE);
    }

    @Override
    public boolean isNoBits() {
        return sectionType == ElfSectionType.SHT_NOBITS;
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    @Override
    public ElfSectionType sectionType() {
        return sectionType;
    }

    @Override
    public Set<ElfSectionFlag> elfFlags() {
        return elfFlags;
    }

    @Override
    public int link() {
        return link;
    }

    @Override
    public int info() {
        return info;
    }

    @Override
    public OptionalLong entrySize() {
        return entrySize != 0 ? OptionalLong.of(entrySize) : OptionalLong.empty();
    }

    private static ElfSectionType findSectionType(int val) {
        return ElfSectionType.forRawValue(val, ElfSectionType.SHT_NULL);
    }
}
