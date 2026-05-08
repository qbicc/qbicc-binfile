package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;

final class MachODylinkerCommandImpl implements MachODylinkerCommand {
    private final MachOLoadCommandType type;
    private final long size;
    private final MemorySegment data;
    private final String name;

    MachODylinkerCommandImpl(MachOLoadCommandType type, long size, MemorySegment data, String name) {
        this.type = type;
        this.size = size;
        this.data = data;
        this.name = name;
    }

    @Override public MachOLoadCommandType type() { return type; }
    @Override public long size() { return size; }
    @Override public MemorySegment data() { return data; }
    @Override public String name() { return name; }
}
