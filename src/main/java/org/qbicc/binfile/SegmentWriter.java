package org.qbicc.binfile;

import org.qbicc.binfile.coff.CoffSegmentWriter;
import org.qbicc.binfile.elf.ElfSegmentWriter;
import org.qbicc.binfile.macho.MachOSegmentWriter;
import org.qbicc.binfile.xcoff.XCoffSegmentWriter;

/**
 * A writer for a single segment within an object file being produced.
 * <p>
 * Segments define how sections are grouped for loading into memory.
 * Use {@link #includeSection(SectionWriter)} to associate previously created
 * sections with this segment.
 */
public sealed interface SegmentWriter extends AutoCloseable
        permits ElfSegmentWriter, MachOSegmentWriter, CoffSegmentWriter, XCoffSegmentWriter {

    /**
     * {@return the virtual address at which this segment will be loaded}
     */
    long virtualAddress();

    /**
     * Set the virtual address at which this segment will be loaded.
     *
     * @param address the virtual address
     */
    void virtualAddress(long address);

    /**
     * {@return the in-memory size of this segment}
     */
    long memorySize();

    /**
     * Set the in-memory size of this segment.
     *
     * @param size the memory size in bytes
     */
    void memorySize(long size);

    /**
     * {@return the alignment requirement of this segment}
     */
    int alignment();

    /**
     * Set the alignment requirement of this segment.
     *
     * @param alignment the alignment in bytes (must be a power of two)
     */
    void alignment(int alignment);

    /**
     * Associate a section with this segment.
     *
     * @param section a previously created section writer to include in this segment
     */
    void includeSection(SectionWriter section);

    /**
     * Close this segment writer.
     *
     */
    void close();
}
