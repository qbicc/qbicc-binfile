package org.qbicc.binfile.coff;

import java.util.OptionalInt;

/**
 * An entry in the PE import table, representing a symbol imported from a DLL.
 */
public sealed interface PeImportEntry permits PeImportEntryImpl {
    /**
     * {@return the name of the DLL this symbol is imported from}
     */
    String libraryName();

    /**
     * {@return the name of the imported symbol, or empty if imported by ordinal only}
     */
    String symbolName();

    /**
     * {@return the import hint (index into the DLL's export name pointer table)}
     */
    OptionalInt hint();

    /**
     * {@return the ordinal if imported by ordinal, or empty if imported by name}
     */
    OptionalInt ordinal();
}
