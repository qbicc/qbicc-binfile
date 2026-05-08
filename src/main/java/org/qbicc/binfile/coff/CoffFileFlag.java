package org.qbicc.binfile.coff;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * COFF/PE file header characteristic flags ({@code IMAGE_FILE_*}).
 */
public enum CoffFileFlag implements RawValued {
    IMAGE_FILE_RELOCS_STRIPPED(0x0001),
    IMAGE_FILE_EXECUTABLE_IMAGE(0x0002),
    IMAGE_FILE_LINE_NUMS_STRIPPED(0x0004),
    IMAGE_FILE_LOCAL_SYMS_STRIPPED(0x0008),
    IMAGE_FILE_AGGRESSIVE_WS_TRIM(0x0010),
    IMAGE_FILE_LARGE_ADDRESS_AWARE(0x0020),
    IMAGE_FILE_BYTES_REVERSED_LO(0x0080),
    IMAGE_FILE_32BIT_MACHINE(0x0100),
    IMAGE_FILE_DEBUG_STRIPPED(0x0200),
    IMAGE_FILE_REMOVABLE_RUN_FROM_SWAP(0x0400),
    IMAGE_FILE_NET_RUN_FROM_SWAP(0x0800),
    IMAGE_FILE_SYSTEM(0x1000),
    IMAGE_FILE_DLL(0x2000),
    IMAGE_FILE_UP_SYSTEM_ONLY(0x4000),
    IMAGE_FILE_BYTES_REVERSED_HI(0x8000),
    ;

    public static final List<CoffFileFlag> values = List.of(values());

    private final int rawValue;

    CoffFileFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    public int rawValue() {
        return rawValue;
    }

    public static Set<CoffFileFlag> fromRawValue(int raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<CoffFileFlag> result = EnumSet.noneOf(CoffFileFlag.class);
        for (CoffFileFlag flag : values) {
            if ((raw & flag.rawValue) != 0) {
                result.add(flag);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public static int toRawValue(Set<CoffFileFlag> flags) {
        int raw = 0;
        for (CoffFileFlag flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
