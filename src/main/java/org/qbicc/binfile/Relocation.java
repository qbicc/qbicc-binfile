package org.qbicc.binfile;

import org.qbicc.binfile.coff.CoffRelocation;
import org.qbicc.binfile.elf.ElfRelocation;
import org.qbicc.binfile.macho.MachORelocation;
import org.qbicc.binfile.xcoff.XCoffRelocation;

/**
 * A relocation entry within a parsed object file.
 * <p>
 * A relocation describes a modification that the linker must apply to a section's
 * data to resolve a reference to a symbol. The relocation specifies the offset
 * within the section, the target symbol, the type of fixup, and an optional addend.
 */
public sealed interface Relocation permits ElfRelocation, MachORelocation, CoffRelocation, XCoffRelocation {

    /**
     * {@return the byte offset within the section where the relocation applies}
     */
    long offset();

    /**
     * {@return the target symbol of this relocation, or {@code null} if none}
     */
    Symbol symbol();

    /**
     * {@return the architecture-specific relocation type}
     */
    RelocationType type();

    /**
     * {@return the addend value to be used in the relocation computation}
     */
    long addend();

    /**
     * {@return the section that this relocation applies to}
     */
    Section section();
}
