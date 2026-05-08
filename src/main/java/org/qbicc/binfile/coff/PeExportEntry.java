package org.qbicc.binfile.coff;

import java.util.Optional;

/**
 * An entry in the PE export table, representing a symbol exported from this image.
 */
public sealed interface PeExportEntry permits PeExportEntryImpl {
    /**
     * {@return the name of the exported symbol, or empty if exported by ordinal only}
     */
    Optional<String> name();

    /**
     * {@return the export ordinal}
     */
    int ordinal();

    /**
     * {@return the RVA of the exported symbol}
     */
    long address();

    /**
     * {@return the forwarded-to string (e.g. "OTHER.dll.FuncName"), or empty if not a forwarder}
     */
    Optional<String> forwardedTo();
}
