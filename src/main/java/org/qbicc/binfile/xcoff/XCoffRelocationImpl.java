package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.RelocationType;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.Symbol;

/**
 * Implementation of {@link XCoffRelocation} that holds the parsed relocation data.
 */
final class XCoffRelocationImpl implements XCoffRelocation {
    private final long offset;
    private final XCoffSymbolImpl symbol;
    private final XCoffRelocationType type;
    private final int rSize;
    private final XCoffSectionImpl section;

    XCoffRelocationImpl(long offset, XCoffSymbolImpl symbol, XCoffRelocationType type,
                        int rSize, XCoffSectionImpl section) {
        this.offset = offset;
        this.symbol = symbol;
        this.type = type;
        this.rSize = rSize;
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
        // XCOFF relocations do not have an explicit addend field;
        // any addend is encoded inline in the section data.
        return 0;
    }

    @Override
    public boolean signed() {
        return (rSize & 0x80) != 0;
    }

    @Override
    public int bitLength() {
        return (rSize & 0x3F) + 1;
    }

    @Override
    public Section section() {
        return section;
    }
}
