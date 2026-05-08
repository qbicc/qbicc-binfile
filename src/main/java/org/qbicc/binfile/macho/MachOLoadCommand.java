package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;

/**
 * A load command within a Mach-O binary file.
 * <p>
 * Load commands describe the layout and linking characteristics of the binary.
 * Specific subtypes provide typed access to well-known load command structures.
 */
public sealed interface MachOLoadCommand
        permits MachODylibCommand, MachOEntryPointCommand, MachODylinkerCommand, MachOLoadCommandImpl {
    /**
     * {@return the type of this load command}
     */
    MachOLoadCommandType type();

    /**
     * {@return the total size of this load command in bytes, including the header}
     */
    long size();

    /**
     * {@return the raw data of this load command as a memory segment}
     */
    MemorySegment data();
}
