package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.RelocationType;

/**
 * A relocation type specific to the XCOFF object file format.
 */
public sealed interface XCoffRelocationType extends RelocationType
        permits XCoffPpcRelocationType, XCoffUnknownRelocationType {
}
