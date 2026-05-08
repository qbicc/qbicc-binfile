package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * XCOFF file header flags ({@code F_*}).
 */
public enum XCoffFileFlag implements RawValued {
    F_RELFLG(0x0001),
    F_EXEC(0x0002),
    F_LNNO(0x0004),
    F_LSYMS(0x0008),
    F_FDPR_PROF(0x0010),
    F_FDPR_OPTI(0x0020),
    F_DSA(0x0040),
    F_VARPG(0x0100),
    F_DYNLOAD(0x1000),
    F_SHROBJ(0x2000),
    F_LOADONLY(0x4000),
    ;

    public static final List<XCoffFileFlag> values = List.of(values());

    private final int rawValue;

    XCoffFileFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    public int rawValue() {
        return rawValue;
    }

    public static Set<XCoffFileFlag> fromRawValue(int raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<XCoffFileFlag> result = EnumSet.noneOf(XCoffFileFlag.class);
        for (XCoffFileFlag flag : values) {
            if ((raw & flag.rawValue) != 0) {
                result.add(flag);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public static int toRawValue(Set<XCoffFileFlag> flags) {
        int raw = 0;
        for (XCoffFileFlag flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
