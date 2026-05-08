package org.qbicc.binfile.elf;

import org.qbicc.binfile.SegmentWriter;

/**
 * A writer for producing program segments within an ELF object file.
 * <p>
 * This interface extends {@link SegmentWriter} with ELF-specific properties
 * such as the segment type and physical address.
 */
public sealed interface ElfSegmentWriter extends SegmentWriter permits ElfSegmentWriterImpl {
    /**
     * Set the ELF segment type.
     *
     * @param type the segment type
     */
    void segmentType(ElfSegmentType type);

    /**
     * Set the physical address of the segment.
     *
     * @param address the physical address
     */
    void physicalAddress(long address);
}
