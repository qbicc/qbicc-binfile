package org.qbicc.binfile;

import org.qbicc.binfile.coff.CoffSymbol;
import org.qbicc.binfile.elf.ElfSymbol;
import org.qbicc.binfile.macho.MachOSymbol;
import org.qbicc.binfile.xcoff.XCoffSymbol;

/**
 * A symbol within a parsed object file.
 * <p>
 * A symbol represents a named entity such as a function, variable, or label.
 * Symbols may be defined (associated with a section and value) or undefined
 * (representing an external reference to be resolved by the linker).
 */
public sealed interface Symbol permits ElfSymbol, MachOSymbol, CoffSymbol, XCoffSymbol {

    /**
     * {@return the name of this symbol}
     */
    String name();

    /**
     * {@return the value of this symbol, typically an offset within its section}
     */
    long value();

    /**
     * {@return the size of this symbol in bytes, or 0 if unknown}
     */
    long size();

    /**
     * {@return the section this symbol is defined in, or {@code null} if undefined or absolute}
     */
    Section section();

    /**
     * {@return the binding (linkage scope) of this symbol}
     */
    SymbolBinding binding();

    /**
     * {@return the type of entity this symbol represents}
     */
    SymbolType type();

    /**
     * {@return the visibility of this symbol}
     */
    SymbolVisibility visibility();

    /**
     * {@return {@code true} if this symbol is defined (has an associated section)}
     */
    default boolean isDefined() {
        return section() != null;
    }

    /**
     * {@return the object file that contains this symbol}
     */
    BinaryFile objectFile();
}
