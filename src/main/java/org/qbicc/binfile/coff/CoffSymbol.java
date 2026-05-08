package org.qbicc.binfile.coff;

import org.qbicc.binfile.Symbol;

/**
 * A symbol within a COFF/PE object file.
 * <p>
 * This interface extends {@link Symbol} with COFF-specific properties
 * such as the storage class and auxiliary symbol count.
 */
public sealed interface CoffSymbol extends Symbol permits CoffSymbolImpl {
    /**
     * {@return the COFF storage class of this symbol}
     */
    CoffStorageClass storageClass();

    /**
     * {@return the number of auxiliary symbol table entries following this symbol}
     */
    int numberOfAuxSymbols();
}
