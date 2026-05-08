package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;

/**
 * Implementation of {@link MachOLoadCommand} backed by parsed Mach-O load command data.
 */
final class MachOLoadCommandImpl implements MachOLoadCommand {
    private final MachOLoadCommandType type;
    private final long size;
    private final MemorySegment data;

    MachOLoadCommandImpl(MachOLoadCommandType type, long size, MemorySegment data) {
        this.type = type;
        this.size = size;
        this.data = data;
    }

    @Override
    public MachOLoadCommandType type() {
        return type;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public MemorySegment data() {
        return data;
    }
}
