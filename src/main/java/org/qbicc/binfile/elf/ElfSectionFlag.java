package org.qbicc.binfile.elf;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.qbicc.binfile.LongRawValued;

/**
 * ELF section header flags ({@code SHF_*}).
 */
public enum ElfSectionFlag implements LongRawValued {
    SHF_WRITE(0x1L),
    SHF_ALLOC(0x2L),
    SHF_EXECINSTR(0x4L),
    SHF_MERGE(0x10L),
    SHF_STRINGS(0x20L),
    SHF_INFO_LINK(0x40L),
    SHF_LINK_ORDER(0x80L),
    SHF_OS_NONCONFORMING(0x100L),
    SHF_GROUP(0x200L),
    SHF_TLS(0x400L),
    SHF_COMPRESSED(0x800L),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<ElfSectionFlag> values = List.of(values());

    private final long rawValue;

    ElfSectionFlag(long rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw bit value of this flag}
     */
    public long rawValue() {
        return rawValue;
    }

    /**
     * Decode a raw flags value into a set of {@code ElfSectionFlag} values.
     *
     * @param raw the raw flags value
     * @return an unmodifiable set of flags
     */
    public static Set<ElfSectionFlag> fromRawValue(long raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<ElfSectionFlag> result = EnumSet.noneOf(ElfSectionFlag.class);
        for (ElfSectionFlag flag : values) {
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
    public static long toRawValue(Set<ElfSectionFlag> flags) {
        long raw = 0;
        for (ElfSectionFlag flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
