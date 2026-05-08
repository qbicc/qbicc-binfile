package org.qbicc.binfile;

import java.util.List;

/**
 * Flags describing properties of an object file section.
 */
public enum SectionFlag {
    /** The section occupies memory during process execution. */
    ALLOC,
    /** The section contains writable data. */
    WRITE,
    /** The section contains executable machine instructions. */
    EXECINSTR,
    /** The section data may be merged to eliminate duplication. */
    MERGE,
    /** The section contains null-terminated character strings. */
    STRINGS,
    /** The section holds thread-local storage. */
    TLS,
    /** The section contains debugging information. */
    DEBUG,
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<SectionFlag> values = List.of(values());
}
