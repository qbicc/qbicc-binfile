package org.qbicc.binfile;

import org.qbicc.binfile.coff.CoffRelocationType;
import org.qbicc.binfile.elf.ElfRelocationType;
import org.qbicc.binfile.macho.MachORelocationType;
import org.qbicc.binfile.xcoff.XCoffRelocationType;

/**
 * The type of a relocation entry, identifying the fixup computation to be applied.
 * <p>
 * Each object file format defines its own set of architecture-specific relocation
 * types. Use pattern matching or {@code instanceof} to determine the specific type.
 */
public sealed interface RelocationType permits ElfRelocationType, MachORelocationType, CoffRelocationType, XCoffRelocationType {
    /**
     * {@return the numeric relocation type code as defined by the object file format}
     */
    int code();

    /**
     * {@return the name of this relocation type}
     */
    String name();
}
