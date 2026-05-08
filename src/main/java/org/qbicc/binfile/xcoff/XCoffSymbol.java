package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.Symbol;

/**
 * A symbol within an XCOFF object file.
 * <p>
 * This interface extends {@link Symbol} with XCOFF-specific properties
 * such as the storage class and auxiliary symbol count.
 */
public sealed interface XCoffSymbol extends Symbol permits XCoffSymbolImpl {
    /**
     * {@return the XCOFF storage class of this symbol}
     */
    XCoffStorageClass storageClass();

    /**
     * {@return the number of auxiliary symbol table entries following this symbol}
     */
    int numberOfAuxEntries();
}
