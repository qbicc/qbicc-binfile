package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * XCOFF magic number constants identifying the file format variant.
 */
public enum XCoffMagic implements RawValued {
    /** 32-bit XCOFF. */
    XCOFF32(0x01DF),
    /** 64-bit XCOFF. */
    XCOFF64(0x01F7),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<XCoffMagic> values = List.of(values());

    private final int rawValue;

    XCoffMagic(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw numeric value of this magic constant}
     */
    public int rawValue() {
        return rawValue;
    }
}
