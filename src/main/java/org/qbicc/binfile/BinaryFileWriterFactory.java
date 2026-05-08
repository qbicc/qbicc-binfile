package org.qbicc.binfile;

import java.io.IOException;
import java.nio.file.Path;

import org.qbicc.binfile.coff.CoffBinaryFileWriter;
import org.qbicc.binfile.elf.ElfBinaryFileWriter;
import org.qbicc.binfile.macho.MachOBinaryFileWriter;
import org.qbicc.binfile.xcoff.XCoffBinaryFileWriter;

/**
 * Package-private factory that delegates to the appropriate format-specific
 * writer implementation.
 */
final class BinaryFileWriterFactory {
    private BinaryFileWriterFactory() {}

    /**
     * Create a new binary file writer for the specified format, architecture, and file type.
     *
     * @param output the output file path
     * @param format the binary file format
     * @param machineType the target machine architecture
     * @param fileType the type of binary to produce
     * @return a new binary file writer
     * @throws IOException if the output file cannot be created
     */
    static BinaryFileWriter create(Path output, BinaryFileFormat format, MachineType machineType,
                                   BinaryFileType fileType) throws IOException {
        return switch (format) {
            case ELF -> ElfBinaryFileWriter.create(output, machineType, fileType);
            case MACH_O -> MachOBinaryFileWriter.create(output, machineType, fileType);
            case COFF -> CoffBinaryFileWriter.create(output, machineType, fileType);
            case XCOFF -> XCoffBinaryFileWriter.create(output, machineType, fileType);
        };
    }
}
