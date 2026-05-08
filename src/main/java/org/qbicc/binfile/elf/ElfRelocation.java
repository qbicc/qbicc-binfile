package org.qbicc.binfile.elf;

import org.qbicc.binfile.Relocation;

/**
 * A relocation entry within an ELF object file.
 * <p>
 * This interface extends {@link Relocation} for ELF-specific relocation representations.
 */
public sealed interface ElfRelocation extends Relocation permits ElfRelocationImpl {
}
