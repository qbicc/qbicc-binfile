package org.qbicc.binfile;

import java.util.Objects;
import java.util.function.LongConsumer;

/**
 * A symbol definition that tracks the lifespan of a symbol being written to a section.
 * <p>
 * Symbol definitions are created via {@link SectionWriter#defineSymbol} and extend
 * {@link SymbolRef}, so they can be used directly wherever a symbol reference is expected
 * (for example, in {@link SectionWriter#addRelocation}).
 * <p>
 * This class implements {@link AutoCloseable} to support automatic size computation.
 * When used in a try-with-resources block, the symbol's size is computed as the difference
 * between the section writer's position at close time and the position when the symbol
 * was defined. Alternatively, the size can be set explicitly via {@link #setSize(long)},
 * which may only be called once.
 * <p>
 * The computed or explicitly set size is used by formats that support symbol sizes (such as ELF)
 * and silently ignored by formats that do not (such as Mach-O and COFF).
 *
 * <h2>Usage example</h2>
 * <pre>{@code
 * try (SymbolDefinition sym = section.defineSymbol("myFunction", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
 *     section.writeBytes(functionCode);
 *     // sym.close() automatically sets size = section.position() - start position
 * }
 * }</pre>
 */
public final class SymbolDefinition extends SymbolRef implements AutoCloseable {
    private final SectionWriter sectionWriter;
    private final long startOffset;
    private final LongConsumer sizeConsumer;
    private boolean sizeSet;
    private boolean closed;

    /**
     * Construct a new symbol definition.
     * <p>
     * This constructor is intended to be called by {@link SectionWriter} implementations.
     * Users should obtain instances via {@link SectionWriter#defineSymbol}.
     *
     * @param name the symbol name (must not be {@code null})
     * @param sectionWriter the section writer this symbol is defined in (must not be {@code null})
     * @param startOffset the byte offset within the section where the symbol starts
     * @param sizeConsumer a callback that receives the computed or explicitly set symbol size
     */
    public SymbolDefinition(String name, SectionWriter sectionWriter, long startOffset,
                            LongConsumer sizeConsumer) {
        super(name);
        this.sectionWriter = Objects.requireNonNull(sectionWriter, "sectionWriter");
        this.startOffset = startOffset;
        this.sizeConsumer = Objects.requireNonNull(sizeConsumer, "sizeConsumer");
    }

    /**
     * Set the size of this symbol explicitly.
     * <p>
     * This method may only be called once. If the size is set explicitly, the
     * automatic size computation in {@link #close()} is suppressed.
     *
     * @param size the symbol size in bytes
     * @throws IllegalStateException if the size has already been set
     */
    public void setSize(long size) {
        if (sizeSet) {
            throw new IllegalStateException("Symbol size has already been set");
        }
        sizeSet = true;
        sizeConsumer.accept(size);
    }

    /**
     * Close this symbol definition.
     * <p>
     * If the size has not been explicitly set via {@link #setSize(long)}, the size is
     * computed as the difference between the section writer's current position and the
     * position at which this symbol was defined. This method is idempotent.
     */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (!sizeSet) {
            sizeSet = true;
            sizeConsumer.accept(sectionWriter.position() - startOffset);
        }
    }
}
