package org.qbicc.binfile.coff;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * PE optional header DLL characteristics flags ({@code IMAGE_DLLCHARACTERISTICS_*}).
 */
public enum PeDllCharacteristic implements RawValued {
    HIGH_ENTROPY_VA(0x0020),
    DYNAMIC_BASE(0x0040),
    FORCE_INTEGRITY(0x0080),
    NX_COMPAT(0x0100),
    NO_ISOLATION(0x0200),
    NO_SEH(0x0400),
    NO_BIND(0x0800),
    APPCONTAINER(0x1000),
    WDM_DRIVER(0x2000),
    GUARD_CF(0x4000),
    TERMINAL_SERVER_AWARE(0x8000),
    ;

    public static final List<PeDllCharacteristic> values = List.of(values());

    private final int rawValue;

    PeDllCharacteristic(int rawValue) {
        this.rawValue = rawValue;
    }

    public int rawValue() {
        return rawValue;
    }

    public static Set<PeDllCharacteristic> fromRawValue(int raw) {
        if (raw == 0) return Set.of();
        EnumSet<PeDllCharacteristic> result = EnumSet.noneOf(PeDllCharacteristic.class);
        for (PeDllCharacteristic c : values) {
            if ((raw & c.rawValue) != 0) {
                result.add(c);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public static int toRawValue(Set<PeDllCharacteristic> chars) {
        int raw = 0;
        for (PeDllCharacteristic c : chars) {
            raw |= c.rawValue;
        }
        return raw;
    }
}
