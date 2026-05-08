package org.qbicc.binfile.macho;

import org.qbicc.binfile.Symbol;

/**
 * A symbol within a Mach-O object file.
 * <p>
 * This interface extends {@link Symbol} with Mach-O-specific visibility flags.
 */
public sealed interface MachOSymbol extends Symbol permits MachOSymbolImpl {
    /**
     * {@return {@code true} if this symbol has the {@code N_EXT} (external) flag set}
     */
    boolean isExternal();

    /**
     * {@return {@code true} if this symbol has the {@code N_PEXT} (private external) flag set}
     */
    boolean isPrivateExternal();
}
