package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;

/**
 * Implementation of {@link MachOSegment} backed by parsed Mach-O segment load command data.
 */
final class MachOSegmentImpl implements MachOSegment {
    private final MachOBinaryFileImpl objectFile;
    private final String name;
    private final long fileOffset;
    private final long fileSize;
    private final long virtualAddress;
    private final long memorySize;
    private final int alignment;
    private final Set<MachOVmProtection> maxProtection;
    private final Set<MachOVmProtection> initialProtection;
    private final MemorySegment data;
    private final List<MachOSectionImpl> containedSections;

    MachOSegmentImpl(MachOBinaryFileImpl objectFile, String name,
                     long fileOffset, long fileSize, long virtualAddress, long memorySize,
                     int maxProtection, int initialProtection,
                     MemorySegment data, List<MachOSectionImpl> containedSections) {
        this.objectFile = objectFile;
        this.name = name;
        this.fileOffset = fileOffset;
        this.fileSize = fileSize;
        this.virtualAddress = virtualAddress;
        this.memorySize = memorySize;
        // Segments in Mach-O don't have an explicit alignment field in the same way;
        // use page size as default alignment
        this.alignment = 1;
        this.maxProtection = MachOVmProtection.fromRawValue(maxProtection);
        this.initialProtection = MachOVmProtection.fromRawValue(initialProtection);
        this.data = data;
        this.containedSections = containedSections;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public long fileOffset() {
        return fileOffset;
    }

    @Override
    public long fileSize() {
        return fileSize;
    }

    @Override
    public OptionalLong virtualAddress() {
        return OptionalLong.of(virtualAddress);
    }

    @Override
    public long memorySize() {
        return memorySize;
    }

    @Override
    public int alignment() {
        return alignment;
    }

    @Override
    public Set<MachOVmProtection> maxProtection() {
        return maxProtection;
    }

    @Override
    public Set<MachOVmProtection> initialProtection() {
        return initialProtection;
    }

    @Override
    public boolean isReadable() {
        return initialProtection.contains(MachOVmProtection.VM_PROT_READ);
    }

    @Override
    public boolean isWritable() {
        return initialProtection.contains(MachOVmProtection.VM_PROT_WRITE);
    }

    @Override
    public boolean isExecutable() {
        return initialProtection.contains(MachOVmProtection.VM_PROT_EXECUTE);
    }

    @Override
    public MemorySegment data() {
        return data;
    }

    @Override
    public List<? extends Section> sections() {
        return containedSections;
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }
}
