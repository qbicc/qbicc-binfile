package org.qbicc.binfile.elf;

import java.io.IOException;
import java.nio.file.Path;

import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.BinaryFileWriter;
import org.qbicc.binfile.MachineType;

/**
 * A writer for producing ELF binary files.
 */
public sealed interface ElfBinaryFileWriter extends BinaryFileWriter permits ElfBinaryFileWriterImpl {
    /**
     * Create a new ELF binary file writer.
     *
     * @param output the output file path
     * @param machineType the target machine architecture
     * @param fileType the type of binary to produce
     * @return a new ELF binary file writer
     * @throws IOException if the output file cannot be created
     */
    static ElfBinaryFileWriter create(Path output, MachineType machineType, BinaryFileType fileType) throws IOException {
        return new ElfBinaryFileWriterImpl(output, machineType, fileType);
    }
}
