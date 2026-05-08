package org.qbicc.binfile;

import java.util.List;

/**
 * The type of a symbol in an object file, indicating the kind of entity it represents.
 */
public enum SymbolType {
    /** No type or unspecified. */
    NONE,
    /** A data object (variable, array, etc.). */
    OBJECT,
    /** A function or other executable code. */
    FUNCTION,
    /** Associated with a section (used internally by linkers). */
    SECTION,
    /** The name of the source file associated with the object file. */
    FILE,
    /** An uninitialized common block (like Fortran COMMON or tentative C definitions). */
    COMMON,
    /** A thread-local storage entity. */
    TLS,
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<SymbolType> values = List.of(values());
}
