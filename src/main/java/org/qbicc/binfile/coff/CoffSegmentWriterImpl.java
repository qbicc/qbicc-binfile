package org.qbicc.binfile.coff;

import org.qbicc.binfile.SectionWriter;

/**
 * Implementation of {@link CoffSegmentWriter} that collects segment metadata
 * for COFF object file output.
 */
final class CoffSegmentWriterImpl implements CoffSegmentWriter {
    private long virtualAddress;
    private long memorySize;
    private int alignment = 1;

    CoffSegmentWriterImpl() {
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
    }

    @Override
    public void close() {
    }
}
