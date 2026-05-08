package org.qbicc.binfile.coff;

import java.util.Set;

import org.qbicc.binfile.Segment;

/**
 * A loadable segment within a COFF/PE object file.
 * <p>
 * COFF does not have a separate program header table like ELF; segments are
 * derived from sections that have memory-mapped characteristics.
 */
public sealed interface CoffSegment extends Segment permits CoffSegmentImpl {
    /**
     * {@return the COFF section characteristics flags for this segment}
     */
    Set<CoffSectionFlag> characteristics();
}
