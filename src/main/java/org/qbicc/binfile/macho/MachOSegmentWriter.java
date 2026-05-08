package org.qbicc.binfile.macho;

import java.util.Set;

import org.qbicc.binfile.SegmentWriter;

/**
 * A writer for producing segments within a Mach-O object file.
 * <p>
 * This interface extends {@link SegmentWriter} with Mach-O-specific segment properties
 * such as name and VM protection flags.
 */
public sealed interface MachOSegmentWriter extends SegmentWriter permits MachOSegmentWriterImpl {
    /**
     * Set the segment name.
     *
     * @param name the segment name (e.g. {@code __TEXT}, {@code __DATA})
     */
    void name(String name);

    /**
     * Set the maximum VM protection flags for this segment.
     *
     * @param protection the maximum protection flags
     */
    void maxProtection(Set<MachOVmProtection> protection);

    /**
     * Set the initial VM protection flags for this segment.
     *
     * @param protection the initial protection flags
     */
    void initialProtection(Set<MachOVmProtection> protection);
}
