package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Mach-O VM protection flags ({@code VM_PROT_*}).
 */
public enum MachOVmProtection implements RawValued {
    VM_PROT_READ(0x01),
    VM_PROT_WRITE(0x02),
    VM_PROT_EXECUTE(0x04),
    ;

    public static final List<MachOVmProtection> values = List.of(values());

    private final int rawValue;

    MachOVmProtection(int rawValue) {
        this.rawValue = rawValue;
    }

    public int rawValue() {
        return rawValue;
    }

    public static Set<MachOVmProtection> fromRawValue(int raw) {
        if (raw == 0) {
            return Set.of();
        }
        EnumSet<MachOVmProtection> result = EnumSet.noneOf(MachOVmProtection.class);
        for (MachOVmProtection flag : values) {
            if ((raw & flag.rawValue) != 0) {
                result.add(flag);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public static int toRawValue(Set<MachOVmProtection> flags) {
        int raw = 0;
        for (MachOVmProtection flag : flags) {
            raw |= flag.rawValue;
        }
        return raw;
    }
}
