package org.qbicc.binfile.macho;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;

/**
 * Implementation of {@link MachOSymbol} backed by parsed Mach-O symbol table ({@code nlist}) data.
 */
final class MachOSymbolImpl implements MachOSymbol {
    private final MachOBinaryFileImpl objectFile;
    private final String name;
    private final long value;
    private long size; // computed lazily by sorting symbols within sections
    private final SymbolBinding binding;
    private final SymbolType type;
    private final SymbolVisibility visibility;
    private final MachOSectionImpl section; // null if undefined
    private final boolean external;
    private final boolean privateExternal;

    MachOSymbolImpl(MachOBinaryFileImpl objectFile, String name, long value,
                    SymbolBinding binding, SymbolType type, SymbolVisibility visibility,
                    MachOSectionImpl section, boolean external, boolean privateExternal) {
        this.objectFile = objectFile;
        this.name = name;
        this.value = value;
        this.binding = binding;
        this.type = type;
        this.visibility = visibility;
        this.section = section;
        this.external = external;
        this.privateExternal = privateExternal;
    }

    void setSize(long size) {
        this.size = size;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public long value() {
        return value;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public Section section() {
        return section;
    }

    MachOSectionImpl sectionImpl() {
        return section;
    }

    @Override
    public SymbolBinding binding() {
        return binding;
    }

    @Override
    public SymbolType type() {
        return type;
    }

    @Override
    public SymbolVisibility visibility() {
        return visibility;
    }

    @Override
    public boolean isExternal() {
        return external;
    }

    @Override
    public boolean isPrivateExternal() {
        return privateExternal;
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }
}
