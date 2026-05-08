package org.qbicc.binfile.macho;

/**
 * A Mach-O {@link MachOLoadCommandType#LC_MAIN} load command specifying the entry point.
 */
public sealed interface MachOEntryPointCommand extends MachOLoadCommand permits MachOEntryPointCommandImpl {
    /**
     * {@return the offset of the entry point relative to the {@code __TEXT} segment}
     */
    long entryOffset();

    /**
     * {@return the initial stack size, or 0 for the default}
     */
    long stackSize();
}
