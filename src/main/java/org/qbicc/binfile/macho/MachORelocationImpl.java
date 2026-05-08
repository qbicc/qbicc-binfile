package org.qbicc.binfile.macho;

import org.qbicc.binfile.RelocationType;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.Symbol;

/**
 * Implementation of {@link MachORelocation} backed by parsed Mach-O relocation entry data.
 */
final class MachORelocationImpl implements MachORelocation {
    private final long offset;
    private final MachOSymbolImpl symbol;
    private final MachORelocationType type;
    private final long addend;
    private final MachOSectionImpl section;
    private final boolean pcRelative;
    private final int length;
    private final boolean extern;

    MachORelocationImpl(long offset, MachOSymbolImpl symbol, MachORelocationType type,
                        long addend, MachOSectionImpl section, boolean pcRelative,
                        int length, boolean extern) {
        this.offset = offset;
        this.symbol = symbol;
        this.type = type;
        this.addend = addend;
        this.section = section;
        this.pcRelative = pcRelative;
        this.length = length;
        this.extern = extern;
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
        return addend;
    }

    @Override
    public Section section() {
        return section;
    }

    @Override
    public boolean isPcRelative() {
        return pcRelative;
    }

    @Override
    public int length() {
        return length;
    }

    @Override
    public boolean isExtern() {
        return extern;
    }
}
