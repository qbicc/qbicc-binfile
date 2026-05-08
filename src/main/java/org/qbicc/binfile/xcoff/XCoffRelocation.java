package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.Relocation;

/**
 * A relocation entry within an XCOFF object file.
 */
public sealed interface XCoffRelocation extends Relocation permits XCoffRelocationImpl {
    /**
     * {@return {@code true} if this relocation value is signed}
     */
    boolean signed();

    /**
     * {@return the bit length of this relocation (e.g. 32 or 64)}
     */
    int bitLength();
}
