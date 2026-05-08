package org.qbicc.binfile;

import java.lang.foreign.MemorySegment;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import org.qbicc.binfile.coff.CoffBinaryFile;
import org.qbicc.binfile.elf.ElfBinaryFile;
import org.qbicc.binfile.macho.MachOBinaryFile;
import org.qbicc.binfile.xcoff.XCoffBinaryFile;

/**
 * A parsed native object file.
 * <p>
 * Instances are obtained via the {@link #of(MemorySegment)} or
 * {@link #of(MemorySegment, BinaryFileFormat)} factory methods, which auto-detect
 * the format from magic bytes and delegate to the appropriate format-specific parser.
 * <p>
 * The object file data is read lazily; sections, symbols, and segments are parsed
 * on first access and cached for subsequent use.
 */
public sealed interface BinaryFile permits ElfBinaryFile, MachOBinaryFile, CoffBinaryFile, XCoffBinaryFile {

    /**
     * Parse an object file from raw data, auto-detecting the format.
     *
     * @param segment the memory segment containing the object file data
     * @return the parsed object file
     * @throws BinaryFileFormatException if the format cannot be detected or the data is invalid
     */
    static BinaryFile of(MemorySegment segment) throws BinaryFileFormatException {
        return BinaryFileReader.read(segment, null);
    }

    /**
     * Parse an object file from raw data, verifying it matches the expected format.
     *
     * @param segment the memory segment containing the object file data
     * @param expectedFormat the expected object file format
     * @return the parsed object file
     * @throws BinaryFileFormatException if the detected format does not match, or the data is invalid
     */
    static BinaryFile of(MemorySegment segment, BinaryFileFormat expectedFormat) throws BinaryFileFormatException {
        return BinaryFileReader.read(segment, expectedFormat);
    }

    /**
     * {@return the format-agnostic binary file type}
     */
    BinaryFileType binaryFileType();

    /**
     * {@return the entry point virtual address, or empty if this binary has no entry point}
     */
    default OptionalLong entryPoint() {
        return OptionalLong.empty();
    }

    /**
     * {@return the interpreter or dynamic linker path, or empty if none}
     */
    default Optional<String> interpreterPath() {
        return Optional.empty();
    }

    /**
     * {@return the names of shared libraries this binary depends on}
     */
    default List<String> neededLibraries() {
        return List.of();
    }

    /**
     * {@return the binary format of this file}
     */
    BinaryFileFormat format();

    /**
     * {@return the target machine architecture}
     */
    MachineType machineType();

    /**
     * {@return the byte order used by this object file}
     */
    ByteOrder byteOrder();

    /**
     * {@return the number of sections in this object file}
     */
    int sectionCount();

    /**
     * Return the section at the given index.
     *
     * @param index the zero-based section index
     * @return the section
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    Section section(int index);

    /**
     * {@return an unmodifiable list of all sections in this object file}
     */
    List<? extends Section> sections();

    /**
     * {@return the number of symbols in this object file}
     */
    int symbolCount();

    /**
     * Return the symbol at the given index.
     *
     * @param index the zero-based symbol index
     * @return the symbol
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    Symbol symbol(int index);

    /**
     * {@return an unmodifiable list of all symbols in this object file}
     */
    List<? extends Symbol> symbols();

    /**
     * Find a symbol by name using binary search.
     *
     * @param name the symbol name to search for
     * @return the symbol, or {@code null} if not found
     */
    Symbol findSymbol(String name);

    /**
     * {@return the number of segments (program headers) in this object file}
     */
    int segmentCount();

    /**
     * Return the segment at the given index.
     *
     * @param index the zero-based segment index
     * @return the segment
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    Segment segment(int index);

    /**
     * {@return an unmodifiable list of all segments in this object file}
     */
    List<? extends Segment> segments();

    /**
     * {@return the raw backing memory segment containing the entire object file data}
     */
    MemorySegment data();
}
