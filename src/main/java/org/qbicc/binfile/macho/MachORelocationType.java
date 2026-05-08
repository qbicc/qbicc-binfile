package org.qbicc.binfile.macho;

import org.qbicc.binfile.RelocationType;

/**
 * A relocation type specific to the Mach-O object file format.
 */
public sealed interface MachORelocationType extends RelocationType
        permits MachOX86_64RelocationType, MachOArm64RelocationType, MachOArmRelocationType,
                MachOPpcRelocationType, MachOUnknownRelocationType {
}
