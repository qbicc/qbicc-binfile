package org.qbicc.binfile.macho;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.SegmentFlag;

/**
 * Implementation of {@link MachOSegmentWriter} that collects segment metadata
 * and included sections for assembly into a Mach-O object file.
 */
final class MachOSegmentWriterImpl implements MachOSegmentWriter {
    private final List<SectionWriter> includedSections = new ArrayList<>();
    private String name = "";
    private long virtualAddress;
    private long memorySize;
    private int alignment = 1;
    private int maxProtection;
    private int initialProtection;

    MachOSegmentWriterImpl(SegmentFlag[] flags) {
        // Set default protections from flags
        for (SegmentFlag flag : flags) {
            switch (flag) {
                case READ -> {
                    maxProtection |= MachOVmProtection.VM_PROT_READ.rawValue();
                    initialProtection |= MachOVmProtection.VM_PROT_READ.rawValue();
                }
                case WRITE -> {
                    maxProtection |= MachOVmProtection.VM_PROT_WRITE.rawValue();
                    initialProtection |= MachOVmProtection.VM_PROT_WRITE.rawValue();
                }
                case EXECUTE -> {
                    maxProtection |= MachOVmProtection.VM_PROT_EXECUTE.rawValue();
                    initialProtection |= MachOVmProtection.VM_PROT_EXECUTE.rawValue();
                }
            }
        }
    }

    @Override
    public void name(String name) {
        this.name = name;
    }

    @Override
    public void maxProtection(Set<MachOVmProtection> protection) {
        this.maxProtection = MachOVmProtection.toRawValue(protection);
    }

    @Override
    public void initialProtection(Set<MachOVmProtection> protection) {
        this.initialProtection = MachOVmProtection.toRawValue(protection);
    }

    @Override
    public long virtualAddress() {
        return virtualAddress;
    }

    @Override
    public void virtualAddress(long address) {
        this.virtualAddress = address;
    }

    @Override
    public long memorySize() {
        return memorySize;
    }

    @Override
    public void memorySize(long size) {
        this.memorySize = size;
    }

    @Override
    public int alignment() {
        return alignment;
    }

    @Override
    public void alignment(int alignment) {
        this.alignment = alignment;
    }

    @Override
    public void includeSection(SectionWriter section) {
        includedSections.add(section);
    }

    @Override
    public void close() {
    }

    String segmentName() {
        return name;
    }

    int maxProt() {
        return maxProtection;
    }

    int initProt() {
        return initialProtection;
    }

    List<SectionWriter> includedSections() {
        return includedSections;
    }
}
