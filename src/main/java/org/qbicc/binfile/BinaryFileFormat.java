package org.qbicc.binfile;

import java.util.List;

/**
 * The binary format of a native object file.
 */
public enum BinaryFileFormat {
    /**
     * Executable and Linkable Format, used on Linux, BSDs, and other Unix-like systems.
     */
    ELF,
    /**
     * Mach Object format, used on macOS and iOS.
     */
    MACH_O,
    /**
     * Common Object File Format, used on Windows (including PE/COFF).
     */
    COFF,
    /**
     * eXtended Common Object File Format, used on AIX (PowerPC).
     */
    XCOFF,
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<BinaryFileFormat> values = List.of(values());
}
