package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;
import java.time.Instant;

final class MachODylibCommandImpl implements MachODylibCommand {
    private final MachOLoadCommandType type;
    private final long size;
    private final MemorySegment data;
    private final String name;
    private final Instant timestamp;
    private final int currentVersion;
    private final int compatibilityVersion;

    MachODylibCommandImpl(MachOLoadCommandType type, long size, MemorySegment data,
                          String name, Instant timestamp, int currentVersion, int compatibilityVersion) {
        this.type = type;
        this.size = size;
        this.data = data;
        this.name = name;
        this.timestamp = timestamp;
        this.currentVersion = currentVersion;
        this.compatibilityVersion = compatibilityVersion;
    }

    @Override public MachOLoadCommandType type() { return type; }
    @Override public long size() { return size; }
    @Override public MemorySegment data() { return data; }
    @Override public String name() { return name; }
    @Override public Instant timestamp() { return timestamp; }
    @Override public int currentVersion() { return currentVersion; }
    @Override public int compatibilityVersion() { return compatibilityVersion; }
}
