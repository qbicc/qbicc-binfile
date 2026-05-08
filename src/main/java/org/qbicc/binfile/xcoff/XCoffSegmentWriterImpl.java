package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.SectionWriter;

/**
 * Implementation of {@link XCoffSegmentWriter} that collects segment metadata
 * for XCOFF object file output.
 */
final class XCoffSegmentWriterImpl implements XCoffSegmentWriter {
    private long virtualAddress;
    private long memorySize;
    private int alignment = 1;

    XCoffSegmentWriterImpl() {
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
