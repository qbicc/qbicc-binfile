package org.qbicc.binfile.elf;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormatException;
import org.qbicc.binfile.Symbol;

/**
 * An ELF (Executable and Linkable Format) object file.
 * <p>
 * This interface extends {@link BinaryFile} with ELF-specific header properties
 * such as the ELF class, OS/ABI identification, and file type.
 */
public sealed interface ElfBinaryFile extends BinaryFile permits ElfBinaryFileImpl {
    /**
     * Parse an ELF object file from raw data.
     *
     * @param segment the memory segment containing the ELF file data
     * @return the parsed ELF object file
     * @throws BinaryFileFormatException if the data is not a valid ELF file
     */
    static ElfBinaryFile parse(MemorySegment segment) throws BinaryFileFormatException {
        return ElfBinaryFileImpl.parse(segment);
    }

    /**
     * {@return the ELF file class (32-bit or 64-bit)}
     */
    ElfClass elfClass();

    /**
     * {@return the OS/ABI identification}
     */
    ElfOsAbi osAbi();

    /**
     * {@return the ELF file type}
     */
    ElfFileType fileType();

    /**
     * {@return the entry point virtual address, or empty for relocatable objects}
     */
    OptionalLong entryPoint();

    /**
     * {@return the ELF dynamic section entries, or an empty list for non-dynamic binaries}
     */
    List<ElfDynamicEntry> dynamicEntries();

    /**
     * {@return the dynamic symbol table entries ({@code .dynsym}), or an empty list if none}
     */
    List<? extends Symbol> dynamicSymbols();

    /**
     * {@return the processor-specific flags from the ELF header}
     */
    Set<ElfProcessorFlag> processorFlags();
}
