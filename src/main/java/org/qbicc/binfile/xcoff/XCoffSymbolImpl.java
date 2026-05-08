package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;

/**
 * Implementation of {@link XCoffSymbol} that holds the parsed symbol data.
 */
final class XCoffSymbolImpl implements XCoffSymbol {
    private final XCoffBinaryFileImpl objectFile;
    private final String name;
    private final long value;
    private long size;
    private final SymbolBinding binding;
    private final SymbolType type;
    private final XCoffStorageClass storageClass;
    private final int numberOfAuxEntries;
    private final XCoffSectionImpl section; // null if undefined

    XCoffSymbolImpl(XCoffBinaryFileImpl objectFile, String name, long value, long size,
                    SymbolBinding binding, SymbolType type, XCoffStorageClass storageClass,
                    int numberOfAuxEntries, XCoffSectionImpl section) {
        this.objectFile = objectFile;
        this.name = name;
        this.value = value;
        this.size = size;
        this.binding = binding;
        this.type = type;
        this.storageClass = storageClass;
        this.numberOfAuxEntries = numberOfAuxEntries;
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
        // XCOFF does not have symbol visibility; always DEFAULT
        return SymbolVisibility.DEFAULT;
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    @Override
    public XCoffStorageClass storageClass() {
        return storageClass;
    }

    @Override
    public int numberOfAuxEntries() {
        return numberOfAuxEntries;
    }
}
