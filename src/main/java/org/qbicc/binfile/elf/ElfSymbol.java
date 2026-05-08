package org.qbicc.binfile.elf;

import org.qbicc.binfile.Symbol;

/**
 * A symbol within an ELF object file.
 * <p>
 * This interface extends {@link Symbol} for ELF-specific symbol representations.
 */
public sealed interface ElfSymbol extends Symbol permits ElfSymbolImpl {
}
