package org.qbicc.binfile.elf;

import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.Section;

/**
 * A section within an ELF object file.
 * <p>
 * This interface extends {@link Section} with ELF-specific properties
 * such as the section type and ELF flags.
 */
public sealed interface ElfSection extends Section permits ElfSectionImpl {
    /**
     * {@return the ELF section type}
     */
    ElfSectionType sectionType();

    /**
     * {@return the ELF section flags (e.g. {@code SHF_ALLOC}, {@code SHF_WRITE})}
     */
    Set<ElfSectionFlag> elfFlags();

    /**
     * {@return the section header table index link, whose interpretation depends on the section type}
     */
    int link();

    /**
     * {@return the extra information, whose interpretation depends on the section type}
     */
    int info();

    /**
     * {@return the size in bytes of each entry, for sections that contain fixed-size entries,
     * or empty if the section does not contain fixed-size entries}
     */
    OptionalLong entrySize();
}
