package org.qbicc.binfile;

import java.util.List;

/**
 * The type of binary file, independent of format.
 */
public enum BinaryFileType {
    /** A relocatable object file. */
    OBJECT,
    /** An executable file. */
    EXECUTABLE,
    /** A shared library (dynamic shared object / dylib / DLL). */
    SHARED_LIBRARY,
    /** A core dump file. */
    CORE_DUMP,
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<BinaryFileType> values = List.of(values());
}
