package org.qbicc.binfile;

import java.util.List;

/**
 * The binding (linkage scope) of a symbol in an object file.
 */
public enum SymbolBinding {
    /** The symbol is local to the object file and not visible to the linker. */
    LOCAL,
    /** The symbol is globally visible and can satisfy references from other object files. */
    GLOBAL,
    /** Like {@link #GLOBAL}, but may be overridden by a non-weak definition. */
    WEAK,
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<SymbolBinding> values = List.of(values());
}
