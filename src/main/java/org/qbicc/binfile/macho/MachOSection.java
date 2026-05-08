package org.qbicc.binfile.macho;

import java.util.Set;

import org.qbicc.binfile.Section;

/**
 * A section within a Mach-O object file.
 * <p>
 * This interface extends {@link Section} with Mach-O-specific properties
 * such as segment name, section type, and section attributes.
 */
public sealed interface MachOSection extends Section permits MachOSectionImpl {
    /**
     * {@return the name of the segment containing this section}
     */
    String segmentName();

    /**
     * {@return the Mach-O section type (low 8 bits of the flags field)}
     */
    MachOSectionType sectionType();

    /**
     * {@return the Mach-O section attributes (upper 24 bits of the flags field)}
     */
    Set<MachOSectionAttribute> sectionAttributes();
}
