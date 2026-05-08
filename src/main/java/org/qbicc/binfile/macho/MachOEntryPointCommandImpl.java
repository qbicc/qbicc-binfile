package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;

final class MachOEntryPointCommandImpl implements MachOEntryPointCommand {
    private final long size;
    private final MemorySegment data;
    private final long entryOffset;
    private final long stackSize;

    MachOEntryPointCommandImpl(long size, MemorySegment data, long entryOffset, long stackSize) {
        this.size = size;
        this.data = data;
        this.entryOffset = entryOffset;
        this.stackSize = stackSize;
    }

    @Override public MachOLoadCommandType type() { return MachOLoadCommandType.LC_MAIN; }
    @Override public long size() { return size; }
    @Override public MemorySegment data() { return data; }
    @Override public long entryOffset() { return entryOffset; }
    @Override public long stackSize() { return stackSize; }
}
