package org.qbicc.binfile.macho;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormatException;

/**
 * A Mach-O object file.
 * <p>
 * This interface extends {@link BinaryFile} with Mach-O-specific properties
 * such as CPU type, CPU subtype, and load commands.
 */
public sealed interface MachOBinaryFile extends BinaryFile permits MachOBinaryFileImpl {
    /**
     * Parse a Mach-O object file from raw data.
     *
     * @param segment the memory segment containing the Mach-O file data
     * @return the parsed Mach-O object file
     * @throws BinaryFileFormatException if the data is not a valid Mach-O file
     */
    static MachOBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        return MachOBinaryFileImpl.parse(segment);
    }

    /**
     * {@return the Mach-O CPU type}
     */
    MachOCpuType cpuType();

    /**
     * {@return the Mach-O CPU subtype}
     */
    MachOCpuSubtype cpuSubtype();

    /**
     * {@return the list of load commands in this Mach-O file}
     */
    List<MachOLoadCommand> loadCommands();

    /**
     * {@return the Mach-O file type (e.g. {@link MachOFileType#MH_OBJECT}, {@link MachOFileType#MH_EXECUTE})}
     */
    MachOFileType fileType();

    /**
     * {@return the Mach-O header flags}
     */
    Set<MachOHeaderFlag> flags();

    /**
     * {@return the entry point offset from {@code LC_MAIN}, or empty if not present}
     */
    OptionalLong entryPoint();

    /**
     * {@return the install name from {@code LC_ID_DYLIB}, or empty if not a dylib}
     */
    Optional<String> installName();
}
