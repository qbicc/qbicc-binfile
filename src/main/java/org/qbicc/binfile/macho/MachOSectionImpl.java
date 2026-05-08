package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Relocation;

/**
 * Implementation of {@link MachOSection} backed by parsed Mach-O section header data.
 */
final class MachOSectionImpl implements MachOSection {
    private final MachOBinaryFileImpl objectFile;
    private final String name;
    private final String segmentName;
    private final long size;
    private final int alignment;
    private final long fileOffset;
    private final MachOSectionType sectionType;
    private final Set<MachOSectionAttribute> sectionAttributes;
    private final MemorySegment data;
    private final long virtualAddress;
    private final long reloff;
    private final int nreloc;
    private volatile List<MachORelocationImpl> relocations;

    MachOSectionImpl(MachOBinaryFileImpl objectFile, String name, String segmentName,
                     long address, long size, long fileOffset, int alignment,
                     long reloff, int nreloc, int sectionFlags, MemorySegment data) {
        this.objectFile = objectFile;
        this.name = name;
        this.segmentName = segmentName;
        this.virtualAddress = address;
        this.size = size;
        this.fileOffset = fileOffset;
        this.alignment = 1 << alignment; // Mach-O stores alignment as power of 2
        this.reloff = reloff;
        this.nreloc = nreloc;
        this.sectionType = MachOSectionType.forRawValue(sectionFlags & 0xFF, MachOSectionType.S_REGULAR);
        this.sectionAttributes = MachOSectionAttribute.fromRawFlags(sectionFlags);
        this.data = data;
    }

    @Override
    public OptionalLong virtualAddress() {
        return OptionalLong.of(virtualAddress);
    }

    @Override
    public OptionalLong physicalAddress() {
        return OptionalLong.empty();
    }

    long reloff() {
        return reloff;
    }

    int nreloc() {
        return nreloc;
    }

    void setRelocations(List<MachORelocationImpl> relocations) {
        this.relocations = relocations;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String segmentName() {
        return segmentName;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public int alignment() {
        return alignment;
    }

    @Override
    public long fileOffset() {
        return fileOffset;
    }

    @Override
    public MachOSectionType sectionType() {
        return sectionType;
    }

    @Override
    public Set<MachOSectionAttribute> sectionAttributes() {
        return sectionAttributes;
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
    public MachORelocationImpl relocation(int index) {
        List<MachORelocationImpl> r = relocations;
        if (r == null) {
            throw new IndexOutOfBoundsException(index);
        }
        return r.get(index);
    }

    @Override
    public List<? extends Relocation> relocations() {
        List<MachORelocationImpl> r = relocations;
        if (r == null) {
            return List.of();
        }
        return r;
    }

    @Override
    public boolean isExecutable() {
        return sectionAttributes.contains(MachOSectionAttribute.S_ATTR_PURE_INSTRUCTIONS)
                || sectionAttributes.contains(MachOSectionAttribute.S_ATTR_SOME_INSTRUCTIONS)
                || "__TEXT".equals(segmentName);
    }

    @Override
    public boolean isWritable() {
        return "__DATA".equals(segmentName);
    }

    @Override
    public boolean isNoBits() {
        return switch (sectionType) {
            case S_ZEROFILL, S_GB_ZEROFILL, S_THREAD_LOCAL_ZEROFILL -> true;
            default -> false;
        };
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }
}
