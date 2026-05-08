package org.qbicc.binfile.xcoff;

import java.util.Set;

import org.qbicc.binfile.Section;

/**
 * A section within an XCOFF object file.
 * <p>
 * This interface extends {@link Section} with XCOFF-specific properties
 * such as the section type flags and one-based section number.
 */
public sealed interface XCoffSection extends Section permits XCoffSectionImpl {
    /**
     * {@return the XCOFF section type flags (s_flags)}
     */
    Set<XCoffSectionFlag> sectionFlags();

    /**
     * {@return the one-based section number within the XCOFF file}
     */
    int sectionNumber();
}
