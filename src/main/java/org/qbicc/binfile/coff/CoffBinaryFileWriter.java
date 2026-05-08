package org.qbicc.binfile.coff;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.Marker;
import org.qbicc.binfile.BinaryFileWriter;

/**
 * A writer for producing COFF/PE binary files.
 */
public sealed interface CoffBinaryFileWriter extends BinaryFileWriter permits CoffBinaryFileWriterImpl {
    /**
     * Create a new COFF binary file writer.
     *
     * @param output the output file path
     * @param machineType the target machine architecture
     * @param fileType the type of binary to produce
     * @return a new COFF binary file writer
     * @throws IOException if the output file cannot be created
     */
    static CoffBinaryFileWriter create(Path output, MachineType machineType, BinaryFileType fileType) throws IOException {
        return new CoffBinaryFileWriterImpl(output, machineType, fileType);
    }

    /**
     * Set the PE subsystem. Only meaningful for executables and DLLs.
     * Default is {@link PeSubsystem#IMAGE_SUBSYSTEM_WINDOWS_CUI}.
     *
     * @param subsystem the PE subsystem
     */
    void subsystem(PeSubsystem subsystem);

    /**
     * Set the PE DLL characteristics flags. Only meaningful for executables and DLLs.
     *
     * @param characteristics the DLL characteristics flags
     */
    void dllCharacteristics(Set<PeDllCharacteristic> characteristics);

    /**
     * Set the PE image base address. Only meaningful for executables and DLLs.
     * Default is {@code 0x140000000} for 64-bit and {@code 0x00400000} for 32-bit.
     *
     * @param imageBase the image base address
     */
    void imageBase(long imageBase);

    /**
     * Add a PE import entry. The writer will auto-generate the {@code .idata} section
     * containing Import Directory Table, Import Lookup Table, and Hint/Name Table entries.
     *
     * @param dllName the name of the DLL to import from
     * @param symbolName the name of the symbol to import
     */
    void addImport(String dllName, String symbolName);

    /**
     * Add a PE export entry. The writer will auto-generate the {@code .edata} section
     * containing the Export Directory Table, Export Address Table, Name Pointer Table,
     * and Ordinal Table.
     *
     * @param name the name of the symbol to export
     * @param location the marker pointing to the exported symbol's location
     * @param ordinal the export ordinal
     */
    void addExport(String name, Marker location, int ordinal);
}
