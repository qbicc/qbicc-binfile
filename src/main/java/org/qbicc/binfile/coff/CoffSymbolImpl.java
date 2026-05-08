package org.qbicc.binfile.coff;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;

/**
 * Implementation of {@link CoffSymbol} that holds the parsed symbol data.
 */
final class CoffSymbolImpl implements CoffSymbol {
    private final CoffBinaryFileImpl objectFile;
    private final String name;
    private final long value;
    private long size;
    private final SymbolBinding binding;
    private final SymbolType type;
    private final CoffStorageClass storageClass;
    private final int numberOfAuxSymbols;
    private final CoffSectionImpl section; // null if undefined

    CoffSymbolImpl(CoffBinaryFileImpl objectFile, String name, long value, long size,
                   SymbolBinding binding, SymbolType type, CoffStorageClass storageClass,
                   int numberOfAuxSymbols, CoffSectionImpl section) {
        this.objectFile = objectFile;
        this.name = name;
        this.value = value;
        this.size = size;
        this.binding = binding;
        this.type = type;
        this.storageClass = storageClass;
        this.numberOfAuxSymbols = numberOfAuxSymbols;
        this.section = section;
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
        // COFF does not have symbol visibility; always DEFAULT
        return SymbolVisibility.DEFAULT;
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    @Override
    public CoffStorageClass storageClass() {
        return storageClass;
    }

    @Override
    public int numberOfAuxSymbols() {
        return numberOfAuxSymbols;
    }
}
