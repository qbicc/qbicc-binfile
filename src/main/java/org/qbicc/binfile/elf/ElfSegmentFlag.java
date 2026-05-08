package org.qbicc.binfile.elf;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * ELF program header (segment) flags ({@code PF_*}).
 */
public enum ElfSegmentFlag implements RawValued {
    PF_X(0x1),
    PF_W(0x2),
    PF_R(0x4),
    ;

    public static final List<ElfSegmentFlag> values = List.of(values());

    private final int rawValue;

    ElfSegmentFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    public int rawValue() {
        return rawValue;
    }

    public static Set<ElfSegmentFlag> fromRawValue(int raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<ElfSegmentFlag> result = EnumSet.noneOf(ElfSegmentFlag.class);
        for (ElfSegmentFlag flag : values) {
            if ((raw & flag.rawValue) != 0) {
                result.add(flag);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public static int toRawValue(Set<ElfSegmentFlag> flags) {
        int raw = 0;
        for (ElfSegmentFlag flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
