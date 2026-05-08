package org.qbicc.binfile.xcoff;

import java.lang.foreign.MemorySegment;
import java.time.Instant;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormatException;

/**
 * An XCOFF object file.
 * <p>
 * This interface extends {@link BinaryFile} with XCOFF-specific properties.
 */
public sealed interface XCoffBinaryFile extends BinaryFile permits XCoffBinaryFileImpl {
    /**
     * Parse an XCOFF object file from raw data.
     *
     * @param segment the memory segment containing the XCOFF file data
     * @return the parsed XCOFF object file
     * @throws BinaryFileFormatException if the data is not a valid XCOFF file
     */
    static XCoffBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        return XCoffBinaryFileImpl.parse(segment);
    }

    /**
     * {@return the XCOFF magic number identifying the format variant}
     */
    XCoffMagic xcoffMagic();

    /**
     * {@return the XCOFF file header flags}
     */
    Set<XCoffFileFlag> flags();

    /**
     * {@return the timestamp from the XCOFF file header as an instant}
     */
    Instant timestamp();

    /**
     * {@return {@code true} if this is a 64-bit XCOFF file}
     */
    boolean is64Bit();

    /**
     * {@return the entry point address from the auxiliary header, or empty if not present}
     */
    OptionalLong entryPoint();

    /**
     * {@return the list of needed (imported) library names from the loader section}
     */
    List<String> neededLibraries();
}
