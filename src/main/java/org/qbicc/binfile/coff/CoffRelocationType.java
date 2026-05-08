package org.qbicc.binfile.coff;

import org.qbicc.binfile.RelocationType;

/**
 * A relocation type specific to the COFF/PE object file format.
 */
public sealed interface CoffRelocationType extends RelocationType
        permits CoffAmd64RelocationType, CoffI386RelocationType, CoffArm64RelocationType,
                CoffArmRelocationType, CoffUnknownRelocationType {
}
