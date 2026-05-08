package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O CPU subtypes for the ARM64 (AArch64) architecture.
 */
public enum MachOArm64CpuSubtype implements MachOCpuSubtype {
    CPU_SUBTYPE_ARM64_ALL(0),
    CPU_SUBTYPE_ARM64_V8(1),
    CPU_SUBTYPE_ARM64E(2),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<MachOArm64CpuSubtype> values = List.of(values());

    private final int rawValue;

    MachOArm64CpuSubtype(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }
}
