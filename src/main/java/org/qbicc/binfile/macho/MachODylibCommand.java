package org.qbicc.binfile.macho;

import java.time.Instant;

/**
 * A Mach-O load command for dynamic library references.
 * <p>
 * Covers {@link MachOLoadCommandType#LC_LOAD_DYLIB}, {@link MachOLoadCommandType#LC_ID_DYLIB},
 * {@link MachOLoadCommandType#LC_LAZY_LOAD_DYLIB}, and related dylib commands.
 */
public sealed interface MachODylibCommand extends MachOLoadCommand permits MachODylibCommandImpl {
    /**
     * {@return the library name or path}
     */
    String name();

    /**
     * {@return the library timestamp as an instant}
     */
    Instant timestamp();

    /**
     * {@return the current version of the library, encoded as a packed integer}
     */
    int currentVersion();

    /**
     * {@return the compatibility version of the library, encoded as a packed integer}
     */
    int compatibilityVersion();
}
