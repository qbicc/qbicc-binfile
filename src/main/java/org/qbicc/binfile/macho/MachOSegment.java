package org.qbicc.binfile.macho;

import java.util.Set;

import org.qbicc.binfile.Segment;

/**
 * A segment within a Mach-O object file.
 * <p>
 * This interface extends {@link Segment} with Mach-O-specific memory protection attributes.
 */
public sealed interface MachOSegment extends Segment permits MachOSegmentImpl {
    /**
     * {@return the segment name (e.g. {@code __TEXT}, {@code __DATA})}
     */
    String name();

    /**
     * {@return the maximum VM protection flags for this segment}
     */
    Set<MachOVmProtection> maxProtection();

    /**
     * {@return the initial VM protection flags for this segment}
     */
    Set<MachOVmProtection> initialProtection();
}
