package org.qbicc.binfile.xcoff;

import java.io.IOException;
import java.nio.file.Path;

import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.BinaryFileWriter;

/**
 * A writer for producing XCOFF binary files.
 */
public sealed interface XCoffBinaryFileWriter extends BinaryFileWriter permits XCoffBinaryFileWriterImpl {
    /**
     * Create a new XCOFF binary file writer.
     *
     * @param output the output file path
     * @param machineType the target machine architecture
     * @param fileType the type of binary to produce
     * @return a new XCOFF binary file writer
     * @throws IOException if the output file cannot be created
     */
    static XCoffBinaryFileWriter create(Path output, MachineType machineType, BinaryFileType fileType) throws IOException {
        return new XCoffBinaryFileWriterImpl(output, machineType, fileType);
    }
}
