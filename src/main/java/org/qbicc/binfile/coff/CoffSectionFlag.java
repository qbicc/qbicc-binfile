package org.qbicc.binfile.coff;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * COFF/PE section characteristic flags ({@code IMAGE_SCN_*}).
 * <p>
 * Note that the alignment field (bits 20-23 of the characteristics word) is not
 * represented here; it is handled separately by {@link CoffSection#alignment()}.
 */
public enum CoffSectionFlag implements RawValued {
    IMAGE_SCN_TYPE_NO_PAD(0x00000008),
    IMAGE_SCN_CNT_CODE(0x00000020),
    IMAGE_SCN_CNT_INITIALIZED_DATA(0x00000040),
    IMAGE_SCN_CNT_UNINITIALIZED_DATA(0x00000080),
    IMAGE_SCN_LNK_INFO(0x00000200),
    IMAGE_SCN_LNK_REMOVE(0x00000400),
    IMAGE_SCN_LNK_COMDAT(0x00001000),
    IMAGE_SCN_GPREL(0x00008000),
    IMAGE_SCN_LNK_NRELOC_OVFL(0x01000000),
    IMAGE_SCN_MEM_DISCARDABLE(0x02000000),
    IMAGE_SCN_MEM_NOT_CACHED(0x04000000),
    IMAGE_SCN_MEM_NOT_PAGED(0x08000000),
    IMAGE_SCN_MEM_SHARED(0x10000000),
    IMAGE_SCN_MEM_EXECUTE(0x20000000),
    IMAGE_SCN_MEM_READ(0x40000000),
    IMAGE_SCN_MEM_WRITE(0x80000000),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<CoffSectionFlag> values = List.of(values());

    private final int rawValue;

    CoffSectionFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw bit value of this flag}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode a raw characteristics value into a set of {@code CoffSectionFlag} values.
     * <p>
     * The alignment field (bits 20-23) is ignored during decoding.
     *
     * @param raw the raw characteristics value
     * @return an unmodifiable set of flags
     */
    public static Set<CoffSectionFlag> fromRawValue(int raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<CoffSectionFlag> result = EnumSet.noneOf(CoffSectionFlag.class);
        for (CoffSectionFlag flag : values) {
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
     * @return the raw characteristics value (without alignment bits)
     */
    public static int toRawValue(Set<CoffSectionFlag> flags) {
        int raw = 0;
        for (CoffSectionFlag flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
