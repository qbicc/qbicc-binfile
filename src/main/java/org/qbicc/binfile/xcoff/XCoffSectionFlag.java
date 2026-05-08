package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * XCOFF section type flags ({@code STYP_*}).
 */
public enum XCoffSectionFlag implements RawValued {
    STYP_PAD(0x0008),
    STYP_TEXT(0x0020),
    STYP_DATA(0x0040),
    STYP_BSS(0x0080),
    STYP_EXCEPT(0x0100),
    STYP_INFO(0x0200),
    STYP_TDATA(0x0400),
    STYP_TBSS(0x0800),
    STYP_LOADER(0x1000),
    STYP_DEBUG(0x2000),
    STYP_TYPCHK(0x4000),
    STYP_OVRFLO(0x8000),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<XCoffSectionFlag> values = List.of(values());

    private final int rawValue;

    XCoffSectionFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw bit value of this flag}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode a raw flags value into a set of {@code XCoffSectionFlag} values.
     *
     * @param raw the raw flags value
     * @return an unmodifiable set of flags
     */
    public static Set<XCoffSectionFlag> fromRawValue(int raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<XCoffSectionFlag> result = EnumSet.noneOf(XCoffSectionFlag.class);
        for (XCoffSectionFlag flag : values) {
            if ((raw & flag.rawValue) != 0) {
                result.add(flag);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * Encode a set of flags into a raw value.
     *
     * @param flags the set of flags
     * @return the raw flags value
     */
    public static int toRawValue(Set<XCoffSectionFlag> flags) {
        int raw = 0;
        for (XCoffSectionFlag flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
