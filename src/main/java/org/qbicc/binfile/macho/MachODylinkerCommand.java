package org.qbicc.binfile.macho;

/**
 * A Mach-O load command identifying the dynamic linker.
 * <p>
 * Covers {@link MachOLoadCommandType#LC_LOAD_DYLINKER} and {@link MachOLoadCommandType#LC_ID_DYLINKER}.
 */
public sealed interface MachODylinkerCommand extends MachOLoadCommand permits MachODylinkerCommandImpl {
    /**
     * {@return the dynamic linker path}
     */
    String name();
}
