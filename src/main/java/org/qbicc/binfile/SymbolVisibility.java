package org.qbicc.binfile;

import java.util.List;

/**
 * The visibility of a symbol, controlling how it may be accessed after linking.
 */
public enum SymbolVisibility {
    /** Default visibility; the symbol may be preempted or interposed. */
    DEFAULT,
    /** The symbol is visible to other modules but cannot be preempted. */
    PROTECTED,
    /** The symbol is not visible outside the defining module. */
    HIDDEN,
    /** Reserved for internal use; implies {@link #HIDDEN} to external modules. */
    INTERNAL,
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<SymbolVisibility> values = List.of(values());
}
