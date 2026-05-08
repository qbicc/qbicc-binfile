package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Mach-O section attributes (upper 24 bits of the section flags field).
 */
public enum MachOSectionAttribute implements RawValued {
    S_ATTR_LOC_RELOC(0x00000100),
    S_ATTR_EXT_RELOC(0x00000200),
    S_ATTR_SOME_INSTRUCTIONS(0x00000400),
    S_ATTR_DEBUG(0x02000000),
    S_ATTR_SELF_MODIFYING_CODE(0x04000000),
    S_ATTR_LIVE_SUPPORT(0x08000000),
    S_ATTR_NO_DEAD_STRIP(0x10000000),
    S_ATTR_STRIP_STATIC_SYMS(0x20000000),
    S_ATTR_NO_TOC(0x40000000),
    S_ATTR_PURE_INSTRUCTIONS(0x80000000),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<MachOSectionAttribute> values = List.of(values());

    private final int rawValue;

    MachOSectionAttribute(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw bit value of this attribute}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode the attribute bits from a raw section flags value into a set of attributes.
     *
     * @param rawFlags the raw section flags value (type in low 8 bits, attributes in upper 24 bits)
     * @return an unmodifiable set of attributes
     */
    public static Set<MachOSectionAttribute> fromRawFlags(int rawFlags) {
        int attrBits = rawFlags & ~0xFF;
        if (attrBits == 0) {
            return Set.of();
        }
        EnumSet<MachOSectionAttribute> result = EnumSet.noneOf(MachOSectionAttribute.class);
        for (MachOSectionAttribute attr : values) {
            if ((attrBits & attr.rawValue) != 0) {
                result.add(attr);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * Encode a set of attributes into a raw value.
     *
     * @param attrs the set of attributes
     * @return the raw attribute bits
     */
    public static int toRawValue(Set<MachOSectionAttribute> attrs) {
        int raw = 0;
        for (MachOSectionAttribute attr : attrs) {
            raw |= attr.rawValue;
        }
        return raw;
    }
}
