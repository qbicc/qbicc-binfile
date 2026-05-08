package org.qbicc.binfile;

import java.util.List;

/**
 * Flags describing the memory protection of an object file segment.
 */
public enum SegmentFlag {
    /** The segment is readable. */
    READ,
    /** The segment is writable. */
    WRITE,
    /** The segment is executable. */
    EXECUTE,
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<SegmentFlag> values = List.of(values());
}
