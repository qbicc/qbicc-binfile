package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Mach-O header flags ({@code MH_*}).
 */
public enum MachOHeaderFlag implements RawValued {
    MH_NOUNDEFS(0x1),
    MH_INCRLINK(0x2),
    MH_DYLDLINK(0x4),
    MH_BINDATLOAD(0x8),
    MH_PREBOUND(0x10),
    MH_SPLIT_SEGS(0x20),
    MH_LAZY_INIT(0x40),
    MH_TWOLEVEL(0x80),
    MH_FORCE_FLAT(0x100),
    MH_NOMULTIDEFS(0x200),
    MH_NOFIXPREBINDING(0x400),
    MH_PREBINDABLE(0x800),
    MH_ALLMODSBOUND(0x1000),
    MH_SUBSECTIONS_VIA_SYMBOLS(0x2000),
    MH_CANONICAL(0x4000),
    MH_WEAK_DEFINES(0x8000),
    MH_BINDS_TO_WEAK(0x10000),
    MH_ALLOW_STACK_EXECUTION(0x20000),
    MH_ROOT_SAFE(0x40000),
    MH_SETUID_SAFE(0x80000),
    MH_NO_REEXPORTED_DYLIBS(0x100000),
    MH_PIE(0x200000),
    MH_DEAD_STRIPPABLE_DYLIB(0x400000),
    MH_HAS_TLV_DESCRIPTORS(0x800000),
    MH_NO_HEAP_EXECUTION(0x1000000),
    MH_APP_EXTENSION_SAFE(0x2000000),
    ;

    public static final List<MachOHeaderFlag> values = List.of(values());

    private final int rawValue;

    MachOHeaderFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    public int rawValue() {
        return rawValue;
    }

    public static Set<MachOHeaderFlag> fromRawValue(int raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<MachOHeaderFlag> result = EnumSet.noneOf(MachOHeaderFlag.class);
        for (MachOHeaderFlag flag : values) {
            if ((raw & flag.rawValue) != 0) {
                result.add(flag);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public static int toRawValue(Set<MachOHeaderFlag> flags) {
        int raw = 0;
        for (MachOHeaderFlag flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
