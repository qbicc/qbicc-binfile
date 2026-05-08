package org.qbicc.binfile.coff;

import java.util.Set;

/**
 * The PE optional header, present in PE executables and DLLs.
 * <p>
 * Supports both PE32 ({@code magic = 0x10b}) and PE32+ ({@code magic = 0x20b}) formats.
 */
public sealed interface PeOptionalHeader permits PeOptionalHeaderImpl {

    /**
     * {@return {@code true} if this is a PE32+ (64-bit) optional header}
     */
    boolean isPE32Plus();

    /**
     * {@return the image base address}
     */
    long imageBase();

    /**
     * {@return the section alignment in memory}
     */
    int sectionAlignment();

    /**
     * {@return the file alignment on disk}
     */
    int fileAlignment();

    /**
     * {@return the address of the entry point relative to the image base}
     */
    long entryPointRva();

    /**
     * {@return the PE subsystem}
     */
    PeSubsystem subsystem();

    /**
     * {@return the DLL characteristics flags}
     */
    Set<PeDllCharacteristic> dllCharacteristics();

    /**
     * {@return the size of the image in memory when loaded}
     */
    long sizeOfImage();

    /**
     * {@return the combined size of all headers (DOS stub + PE signature + COFF header + optional header + section headers)}
     */
    long sizeOfHeaders();

    /**
     * {@return the number of data directory entries}
     */
    int numberOfDataDirectories();

    /**
     * Return the data directory entry at the given index.
     *
     * @param index the data directory index
     * @return the data directory entry, or {@link PeDataDirectory#EMPTY} if the index is out of range
     */
    PeDataDirectory dataDirectory(PeDataDirectoryIndex index);

    /**
     * Return the data directory entry at the given raw index.
     *
     * @param index the raw data directory index
     * @return the data directory entry, or {@link PeDataDirectory#EMPTY} if the index is out of range
     */
    PeDataDirectory dataDirectory(int index);

    /**
     * {@return the size of the stack to reserve}
     */
    long sizeOfStackReserve();

    /**
     * {@return the size of the stack to commit}
     */
    long sizeOfStackCommit();

    /**
     * {@return the size of the heap to reserve}
     */
    long sizeOfHeapReserve();

    /**
     * {@return the size of the heap to commit}
     */
    long sizeOfHeapCommit();

    /**
     * {@return the major operating system version}
     */
    int majorOperatingSystemVersion();

    /**
     * {@return the minor operating system version}
     */
    int minorOperatingSystemVersion();

    /**
     * {@return the major image version}
     */
    int majorImageVersion();

    /**
     * {@return the minor image version}
     */
    int minorImageVersion();

    /**
     * {@return the major subsystem version}
     */
    int majorSubsystemVersion();

    /**
     * {@return the minor subsystem version}
     */
    int minorSubsystemVersion();
}
