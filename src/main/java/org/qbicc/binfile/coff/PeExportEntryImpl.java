package org.qbicc.binfile.coff;

import java.util.Optional;

final class PeExportEntryImpl implements PeExportEntry {
    private final String name;
    private final int ordinal;
    private final long address;
    private final String forwardedTo;

    PeExportEntryImpl(String name, int ordinal, long address, String forwardedTo) {
        this.name = name;
        this.ordinal = ordinal;
        this.address = address;
        this.forwardedTo = forwardedTo;
    }

    @Override public Optional<String> name() { return Optional.ofNullable(name); }
    @Override public int ordinal() { return ordinal; }
    @Override public long address() { return address; }
    @Override public Optional<String> forwardedTo() { return Optional.ofNullable(forwardedTo); }
}
