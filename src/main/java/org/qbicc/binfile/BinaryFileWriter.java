package org.qbicc.binfile;

import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.file.Path;

import org.qbicc.binfile.coff.CoffBinaryFileWriter;
import org.qbicc.binfile.elf.ElfBinaryFileWriter;
import org.qbicc.binfile.macho.MachOBinaryFileWriter;
import org.qbicc.binfile.xcoff.XCoffBinaryFileWriter;

/**
 * A writer for producing native object files.
 * <p>
 * Object file writers are created via the {@link #create(Path, BinaryFileFormat, MachineType)}
 * factory method. Sections, symbols, and segments are added incrementally, and the final
 * object file is assembled and written when {@link #close()} is called.
 * <p>
 * All {@link SectionWriter} and {@link SegmentWriter} instances must be closed before
 * closing the object file writer.
 */
public sealed interface BinaryFileWriter extends AutoCloseable
    permits ElfBinaryFileWriter, MachOBinaryFileWriter, CoffBinaryFileWriter, XCoffBinaryFileWriter {

    /**
     * Create a new binary file writer for the specified format and architecture,
     * producing a relocatable object file.
     *
     * @param output the output file path
     * @param format the binary file format to produce
     * @param machineType the target machine architecture
     * @return a new binary file writer
     * @throws IOException if the output file cannot be created
     */
    static BinaryFileWriter create(Path output, BinaryFileFormat format, MachineType machineType) throws IOException {
        return BinaryFileWriterFactory.create(output, format, machineType, BinaryFileType.OBJECT);
    }

    /**
     * Create a new binary file writer for the specified format, architecture, and file type.
     *
     * @param output the output file path
     * @param format the binary file format to produce
     * @param machineType the target machine architecture
     * @param fileType the type of binary to produce
     * @return a new binary file writer
     * @throws IOException if the output file cannot be created
     */
    static BinaryFileWriter create(Path output, BinaryFileFormat format, MachineType machineType,
                                   BinaryFileType fileType) throws IOException {
        return BinaryFileWriterFactory.create(output, format, machineType, fileType);
    }

    /**
     * {@return the binary file format being written}
     */
    BinaryFileFormat format();

    /**
     * {@return the type of binary being produced}
     */
    BinaryFileType fileType();

    /**
     * {@return the target machine architecture}
     */
    MachineType machineType();

    /**
     * {@return the byte order used for writing multi-byte values}
     */
    ByteOrder byteOrder();

    /**
     * Add a new section to the object file.
     *
     * @param name the section name (e.g. {@code ".text"}, {@code ".data"})
     * @param flags the section attribute flags
     * @return a writer for the new section
     * @throws IOException if an I/O error occurs
     */
    SectionWriter addSection(String name, SectionFlag... flags) throws IOException;

    /**
     * Add a defined symbol to the object file.
     *
     * @param name the symbol name
     * @param location a marker indicating the symbol's position within a section
     * @param binding the symbol binding
     * @param type the symbol type
     * @return a reference to the new symbol, for use in relocations
     */
    SymbolRef addSymbol(String name, Marker location, SymbolBinding binding, SymbolType type);

    /**
     * Add a defined symbol with an explicit size to the object file.
     *
     * @param name the symbol name
     * @param location a marker indicating the symbol's position within a section
     * @param size the size of the symbol in bytes
     * @param binding the symbol binding
     * @param type the symbol type
     * @return a reference to the new symbol, for use in relocations
     */
    SymbolRef addSymbol(String name, Marker location, long size, SymbolBinding binding, SymbolType type);

    /**
     * Add an undefined (external) symbol to the object file.
     *
     * @param name the symbol name
     * @param binding the symbol binding
     * @return a reference to the new symbol, for use in relocations
     */
    SymbolRef addUndefinedSymbol(String name, SymbolBinding binding);

    /**
     * Add a new segment to the object file.
     *
     * @param flags the segment memory protection flags
     * @return a writer for the new segment
     */
    SegmentWriter addSegment(SegmentFlag... flags);

    /**
     * Set the entry point address for executables.
     *
     * @param address the entry point virtual address
     */
    void entryPoint(long address);

    /**
     * Set the interpreter or dynamic linker path (e.g. {@code "/lib64/ld-linux-x86-64.so.2"}).
     *
     * @param path the interpreter path
     */
    void interpreterPath(String path);

    /**
     * Add a shared library dependency (e.g. ELF {@code DT_NEEDED}, Mach-O {@code LC_LOAD_DYLIB}).
     *
     * @param name the library name or path
     */
    void addNeededLibrary(String name);

    /**
     * Set the shared object name of this library (e.g. ELF {@code DT_SONAME}, Mach-O install name).
     *
     * @param name the shared object name
     */
    void soname(String name);

    /**
     * Add a defined symbol with explicit visibility to the binary file.
     *
     * @param name the symbol name
     * @param location a marker indicating the symbol's position within a section
     * @param binding the symbol binding
     * @param type the symbol type
     * @param visibility the symbol visibility
     * @return a reference to the new symbol, for use in relocations
     */
    SymbolRef addSymbol(String name, Marker location, SymbolBinding binding, SymbolType type, SymbolVisibility visibility);

    /**
     * Assemble and write the final binary file, then release all resources.
     *
     * @throws IOException if an I/O error occurs during assembly or writing
     */
    void close() throws IOException;
}
