package org.qbicc.binfile.elf;

import java.util.Set;

import org.qbicc.binfile.Segment;

/**
 * A program segment (program header entry) within an ELF object file.
 * <p>
 * This interface extends {@link Segment} with ELF-specific properties
 * such as the segment type, physical address, and ELF flags.
 */
public sealed interface ElfSegment extends Segment permits ElfSegmentImpl {
    /**
     * {@return the ELF segment type}
     */
    ElfSegmentType segmentType();

    /**
     * {@return the physical address of the segment}
     */
    long physicalAddress();

    /**
     * {@return the ELF segment flags (combination of {@code PF_R}, {@code PF_W}, {@code PF_X})}
     */
    Set<ElfSegmentFlag> elfFlags();
}
