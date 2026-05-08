package org.qbicc.binfile;

import java.io.IOException;
import java.lang.foreign.MemorySegment;
import java.util.function.IntUnaryOperator;
import java.util.function.LongUnaryOperator;

import org.qbicc.binfile.coff.CoffSectionWriter;
import org.qbicc.binfile.elf.ElfSectionWriter;
import org.qbicc.binfile.macho.MachOSectionWriter;
import org.qbicc.binfile.xcoff.XCoffSectionWriter;

/**
 * A writer for a single section within an object file being produced.
 * <p>
 * Data is written sequentially using the various {@code write} methods.
 * The current write position can be captured with {@link #mark()} and later
 * used for fixups and relocations. All multi-byte writes use the target
 * architecture's byte order.
 */
public sealed interface SectionWriter extends AutoCloseable
        permits ElfSectionWriter, MachOSectionWriter, CoffSectionWriter, XCoffSectionWriter {

    /**
     * {@return the name of this section}
     */
    String name();

    /**
     * {@return the current write position (byte offset from the start of the section)}
     */
    long position();

    /**
     * Capture the current write position as a {@link Marker}.
     *
     * @return a marker representing the current position in this section
     */
    Marker mark();

    /**
     * Define a new symbol at the current write position in this section.
     * <p>
     * The returned {@link SymbolDefinition} extends {@link SymbolRef} and can be
     * used directly in calls to {@link #addRelocation}. When the definition is
     * {@linkplain SymbolDefinition#close() closed}, the symbol's size is automatically
     * computed from the distance between the position at definition time and the
     * current position, unless it was set explicitly via {@link SymbolDefinition#setSize(long)}.
     * <p>
     * Typical usage with try-with-resources:
     * <pre>{@code
     * try (SymbolDefinition sym = section.defineSymbol("foo", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
     *     section.writeBytes(code);
     * } // size computed automatically
     * }</pre>
     *
     * @param name the symbol name
     * @param binding the symbol binding
     * @param type the symbol type
     * @return a symbol definition that can be used as a symbol reference and closed to finalize the size
     */
    SymbolDefinition defineSymbol(String name, SymbolBinding binding, SymbolType type);

    /**
     * Write a single byte.
     *
     * @param value the byte value (only the low 8 bits are used)
     * @throws IOException if an I/O error occurs
     */
    void writeByte(int value) throws IOException;

    /**
     * Write a 16-bit value in the target byte order.
     *
     * @param value the value (only the low 16 bits are used)
     * @throws IOException if an I/O error occurs
     */
    void writeShort(int value) throws IOException;

    /**
     * Write a 32-bit value in the target byte order.
     *
     * @param value the value to write
     * @throws IOException if an I/O error occurs
     */
    void writeInt(int value) throws IOException;

    /**
     * Write a 64-bit value in the target byte order.
     *
     * @param value the value to write
     * @throws IOException if an I/O error occurs
     */
    void writeLong(long value) throws IOException;

    /**
     * Write the contents of a byte array.
     *
     * @param data the data to write
     * @throws IOException if an I/O error occurs
     */
    void writeBytes(byte[] data) throws IOException;

    /**
     * Write a portion of a byte array.
     *
     * @param data the source array
     * @param offset the starting offset within the array
     * @param length the number of bytes to write
     * @throws IOException if an I/O error occurs
     */
    void writeBytes(byte[] data, int offset, int length) throws IOException;

    /**
     * Write the contents of a memory segment.
     *
     * @param segment the memory segment to write
     * @throws IOException if an I/O error occurs
     */
    void writeBytes(MemorySegment segment) throws IOException;

    /**
     * Write a portion of a memory segment.
     *
     * @param segment the source memory segment
     * @param offset the starting byte offset within the segment
     * @param length the number of bytes to write
     * @throws IOException if an I/O error occurs
     */
    void writeBytes(MemorySegment segment, long offset, long length) throws IOException;

    /**
     * Write the specified number of zero bytes.
     *
     * @param count the number of zero bytes to write
     * @throws IOException if an I/O error occurs
     */
    void writeZeroes(long count) throws IOException;

    /**
     * Pad the current position with zero bytes to reach the specified alignment.
     * Also updates the section's alignment requirement if the given alignment
     * is larger than the current one.
     *
     * @param alignment the desired alignment in bytes (must be a power of two)
     * @throws IOException if an I/O error occurs
     * @throws IllegalArgumentException if the alignment is not a power of two
     */
    void align(int alignment) throws IOException;

    /**
     * Add a relocation entry at the specified location.
     *
     * @param location the marker indicating where the relocation applies
     * @param symbol the target symbol
     * @param type the relocation type (must be appropriate for the object file format)
     * @param addend the addend value
     */
    void addRelocation(Marker location, SymbolRef symbol, RelocationType type, long addend);

    /**
     * Add a relocation entry at the current write position.
     *
     * @param symbol the target symbol
     * @param type the relocation type (must be appropriate for the object file format)
     * @param addend the addend value
     */
    void addRelocation(SymbolRef symbol, RelocationType type, long addend);

    /**
     * Read-modify-write a byte at the given location.
     *
     * @param location the marker indicating the byte to fix up
     * @param fixupOperation an operator that transforms the existing byte value to the new value
     * @throws IOException if an I/O error occurs
     */
    void fixupByte(Marker location, IntUnaryOperator fixupOperation) throws IOException;

    /**
     * Overwrite a byte at the given location.
     *
     * @param location the marker indicating the byte to fix up
     * @param value the new byte value
     * @throws IOException if an I/O error occurs
     */
    void fixupByte(Marker location, int value) throws IOException;

    /**
     * Read-modify-write a 16-bit value at the given location.
     *
     * @param location the marker indicating the value to fix up
     * @param fixupOperation an operator that transforms the existing value to the new value
     * @throws IOException if an I/O error occurs
     */
    void fixupShort(Marker location, IntUnaryOperator fixupOperation) throws IOException;

    /**
     * Overwrite a 16-bit value at the given location.
     *
     * @param location the marker indicating the value to fix up
     * @param value the new value
     * @throws IOException if an I/O error occurs
     */
    void fixupShort(Marker location, int value) throws IOException;

    /**
     * Read-modify-write a 32-bit value at the given location.
     *
     * @param location the marker indicating the value to fix up
     * @param fixupOperation an operator that transforms the existing value to the new value
     * @throws IOException if an I/O error occurs
     */
    void fixupInt(Marker location, IntUnaryOperator fixupOperation) throws IOException;

    /**
     * Overwrite a 32-bit value at the given location.
     *
     * @param location the marker indicating the value to fix up
     * @param value the new value
     * @throws IOException if an I/O error occurs
     */
    void fixupInt(Marker location, int value) throws IOException;

    /**
     * Read-modify-write a 64-bit value at the given location.
     *
     * @param location the marker indicating the value to fix up
     * @param fixupOperation an operator that transforms the existing value to the new value
     * @throws IOException if an I/O error occurs
     */
    void fixupLong(Marker location, LongUnaryOperator fixupOperation) throws IOException;

    /**
     * Overwrite a 64-bit value at the given location.
     *
     * @param location the marker indicating the value to fix up
     * @param value the new value
     * @throws IOException if an I/O error occurs
     */
    void fixupLong(Marker location, long value) throws IOException;

    /**
     * Close this section writer, flushing any buffered data.
     *
     * @throws IOException if an I/O error occurs
     */
    void close() throws IOException;
}
