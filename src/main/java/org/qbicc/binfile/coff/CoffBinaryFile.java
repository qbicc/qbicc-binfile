package org.qbicc.binfile.coff;

import java.lang.foreign.MemorySegment;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormatException;

/**
 * A COFF/PE object file.
 * <p>
 * This interface extends {@link BinaryFile} with COFF-specific properties
 * such as the COFF machine type, PE detection, and PE optional header access.
 */
public sealed interface CoffBinaryFile extends BinaryFile permits CoffBinaryFileImpl {
    /**
     * Parse a COFF object file from raw data.
     *
     * @param segment the memory segment containing the COFF file data
     * @return the parsed COFF object file
     * @throws BinaryFileFormatException if the data is not a valid COFF file
     */
    static CoffBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        return CoffBinaryFileImpl.parse(segment);
    }

    /**
     * {@return the COFF machine type constant}
     */
    CoffMachineType coffMachineType();

    /**
     * {@return the COFF file header characteristics flags}
     */
    Set<CoffFileFlag> characteristics();

    /**
     * {@return the timestamp from the COFF file header as an instant}
     */
    Instant timestamp();

    /**
     * {@return {@code true} if this file has a PE optional header}
     */
    boolean isPE();

    /**
     * {@return the PE optional header, or empty if this is not a PE file}
     */
    Optional<PeOptionalHeader> peOptionalHeader();

    /**
     * {@return the list of PE import entries, or empty if not a PE file or no imports}
     */
    List<PeImportEntry> imports();

    /**
     * {@return the list of PE export entries, or empty if not a PE file or no exports}
     */
    List<PeExportEntry> exports();
}
