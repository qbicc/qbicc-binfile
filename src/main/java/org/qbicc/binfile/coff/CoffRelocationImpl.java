package org.qbicc.binfile.coff;

import org.qbicc.binfile.RelocationType;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.Symbol;

/**
 * Implementation of {@link CoffRelocation} that holds the parsed relocation data.
 */
final class CoffRelocationImpl implements CoffRelocation {
    private final long offset;
    private final CoffSymbolImpl symbol;
    private final CoffRelocationType type;
    private final CoffSectionImpl section;

    CoffRelocationImpl(long offset, CoffSymbolImpl symbol, CoffRelocationType type,
                       CoffSectionImpl section) {
        this.offset = offset;
        this.symbol = symbol;
        this.type = type;
        this.section = section;
    }

    @Override
    public long offset() {
        return offset;
    }

    @Override
    public Symbol symbol() {
        return symbol;
    }

    @Override
    public RelocationType type() {
        return type;
    }

    @Override
    public long addend() {
        // COFF relocations do not have an explicit addend field;
        // any addend is encoded inline in the section data.
        return 0;
    }

    @Override
    public Section section() {
        return section;
    }
}
