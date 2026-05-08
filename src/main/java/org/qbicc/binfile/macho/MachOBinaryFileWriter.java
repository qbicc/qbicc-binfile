package org.qbicc.binfile.macho;

import java.io.IOException;
import java.nio.file.Path;

import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.BinaryFileWriter;

/**
 * A writer for producing Mach-O binary files.
 */
public sealed interface MachOBinaryFileWriter extends BinaryFileWriter permits MachOBinaryFileWriterImpl {
    /**
     * Create a new Mach-O binary file writer.
     *
     * @param output the output file path
     * @param machineType the target machine architecture
     * @param fileType the type of binary to produce
     * @return a new Mach-O binary file writer
     * @throws IOException if the output file cannot be created
     */
    static MachOBinaryFileWriter create(Path output, MachineType machineType, BinaryFileType fileType) throws IOException {
        return new MachOBinaryFileWriterImpl(output, machineType, fileType);
    }
}
