package org.qbicc.binfile.coff;

import java.util.List;

/**
 * PE data directory entry indices.
 */
public enum PeDataDirectoryIndex {
    EXPORT_TABLE(0),
    IMPORT_TABLE(1),
    RESOURCE_TABLE(2),
    EXCEPTION_TABLE(3),
    CERTIFICATE_TABLE(4),
    BASE_RELOCATION_TABLE(5),
    DEBUG(6),
    ARCHITECTURE(7),
    GLOBAL_PTR(8),
    TLS_TABLE(9),
    LOAD_CONFIG_TABLE(10),
    BOUND_IMPORT(11),
    IAT(12),
    DELAY_IMPORT_DESCRIPTOR(13),
    CLR_RUNTIME_HEADER(14),
    RESERVED(15),
    ;

    public static final List<PeDataDirectoryIndex> values = List.of(values());

    private final int index;

    PeDataDirectoryIndex(int index) {
        this.index = index;
    }

    public int index() {
        return index;
    }
}
