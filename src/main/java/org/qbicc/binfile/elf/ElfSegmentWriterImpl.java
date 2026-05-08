package org.qbicc.binfile.elf;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.SegmentFlag;

/**
 * Implementation of {@link ElfSegmentWriter} that collects segment properties
 * and included sections for later assembly into the ELF program header table.
 */
final class ElfSegmentWriterImpl implements ElfSegmentWriter {
    private final Set<SegmentFlag> flags;
    private final List<SectionWriter> includedSections = new ArrayList<>();
    private ElfSegmentType segmentType = ElfSegmentType.PT_LOAD;
    private long virtualAddress;
    private long physicalAddress;
    private long memorySize;
    private int alignment = 1;

    ElfSegmentWriterImpl(SegmentFlag[] flags) {
        this.flags = Set.of(flags);
    }

    @Override
    public void segmentType(ElfSegmentType type) {
        this.segmentType = type;
    }

    @Override
    public void physicalAddress(long address) {
        this.physicalAddress = address;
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

    ElfSegmentType segmentType() {
        return segmentType;
    }

    long physicalAddress() {
        return physicalAddress;
    }

    Set<SegmentFlag> flags() {
        return flags;
    }

    List<SectionWriter> includedSections() {
        return includedSections;
    }
}
