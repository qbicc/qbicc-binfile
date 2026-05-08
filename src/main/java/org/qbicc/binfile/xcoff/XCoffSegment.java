package org.qbicc.binfile.xcoff;

import java.util.Set;

import org.qbicc.binfile.Segment;

/**
 * A loadable segment within an XCOFF object file.
 * <p>
 * XCOFF does not have a separate program header table like ELF; segments are
 * derived from sections that have loadable characteristics.
 */
public sealed interface XCoffSegment extends Segment permits XCoffSegmentImpl {
    /**
     * {@return the XCOFF section type flags for the underlying section}
     */
    Set<XCoffSectionFlag> sectionFlags();
}
