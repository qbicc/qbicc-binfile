package org.qbicc.binfile.coff;

import java.util.OptionalInt;

final class PeImportEntryImpl implements PeImportEntry {
    private final String libraryName;
    private final String symbolName;
    private final int hint;
    private final int ordinal;
    private final boolean byOrdinal;

    PeImportEntryImpl(String libraryName, String symbolName, int hint) {
        this.libraryName = libraryName;
        this.symbolName = symbolName;
        this.hint = hint;
        this.ordinal = -1;
        this.byOrdinal = false;
    }

    PeImportEntryImpl(String libraryName, int ordinal) {
        this.libraryName = libraryName;
        this.symbolName = "";
        this.hint = -1;
        this.ordinal = ordinal;
        this.byOrdinal = true;
    }

    @Override public String libraryName() { return libraryName; }
    @Override public String symbolName() { return symbolName; }

    @Override
    public OptionalInt hint() {
        return byOrdinal ? OptionalInt.empty() : OptionalInt.of(hint);
    }

    @Override
    public OptionalInt ordinal() {
        return byOrdinal ? OptionalInt.of(ordinal) : OptionalInt.empty();
    }
}
