package org.qbicc.binfile;

import java.util.Objects;

/**
 * A reference to a symbol for use in relocations during object file writing.
 * <p>
 * Symbol references are returned by the {@code addSymbol} and
 * {@code addUndefinedSymbol} methods of {@link BinaryFileWriter} and
 * are passed to {@link SectionWriter#addRelocation} to create relocation entries.
 *
 * @see SymbolDefinition
 */
public class SymbolRef {
    private final String name;

    /**
     * Construct a new symbol reference.
     *
     * @param name the symbol name (must not be {@code null})
     */
    public SymbolRef(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    /**
     * {@return the name of the referenced symbol}
     */
    public String name() {
        return name;
    }

    /**
     * {@return {@code true} if this object is equal to the given object, or {@code false} if it is not}
     * @param obj the other object
     */
    public boolean equals(final Object obj) {
        return obj instanceof SymbolRef other && equals(other);
    }

    /**
     * {@return {@code true} if this symbol ref is equal to the given symbol ref, or {@code false} if it is not}
     * Equality is based on the symbol name.
     *
     * @param other the other symbol ref
     */
    public boolean equals(final SymbolRef other) {
        return this == other || other != null && name.equals(other.name);
    }

    /**
     * {@return the hash code for this symbol ref, which is based on the symbol name}
     */
    public int hashCode() {
        return name.hashCode();
    }
}
