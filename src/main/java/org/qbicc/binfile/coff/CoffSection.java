package org.qbicc.binfile.coff;

import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.Section;

/**
 * A section within a COFF/PE object file.
 * <p>
 * This interface extends {@link Section} with COFF-specific properties.
 * <p>
 * The section header contains a union field ({@code Misc}) that is interpreted as
 * {@linkplain #virtualSize() VirtualSize} in PE images or as
 * {@linkplain #physicalAddress() PhysicalAddress} in plain COFF object files.
 */
public sealed interface CoffSection extends Section permits CoffSectionImpl {
    /**
     * {@return the virtual size of this section in memory, if this is a PE image}
     */
    OptionalLong virtualSize();

    /**
     * {@return the one-based section number within the COFF file}
     */
    int sectionNumber();

    /**
     * {@return the section characteristic flags}
     */
    Set<CoffSectionFlag> characteristics();
}
