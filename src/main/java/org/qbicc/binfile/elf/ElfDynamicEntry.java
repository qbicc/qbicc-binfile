package org.qbicc.binfile.elf;

import java.util.Optional;

/**
 * An entry from the ELF {@code .dynamic} section.
 * <p>
 * Each entry has a {@linkplain #tag() tag} identifying the entry type and a
 * {@linkplain #value() value} whose interpretation depends on the tag.
 * For tags that reference strings (e.g. {@link ElfDynamicTag#DT_NEEDED},
 * {@link ElfDynamicTag#DT_SONAME}), the {@link #stringValue()} method
 * resolves the string from the dynamic string table.
 */
public sealed interface ElfDynamicEntry permits ElfDynamicEntryImpl {
    /**
     * {@return the tag identifying the type of this dynamic entry}
     */
    ElfDynamicTag tag();

    /**
     * {@return the raw value of this dynamic entry}
     */
    long value();

    /**
     * {@return the string value of this entry, or empty if the tag does not reference a string}
     */
    Optional<String> stringValue();
}
