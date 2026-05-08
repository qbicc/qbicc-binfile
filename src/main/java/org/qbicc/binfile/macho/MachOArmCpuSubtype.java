package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O CPU subtypes for the ARM (32-bit) architecture.
 */
public enum MachOArmCpuSubtype implements MachOCpuSubtype {
    CPU_SUBTYPE_ARM_ALL(0),
    CPU_SUBTYPE_ARM_V4T(5),
    CPU_SUBTYPE_ARM_V6(6),
    CPU_SUBTYPE_ARM_V5TEJ(7),
    CPU_SUBTYPE_ARM_XSCALE(8),
    CPU_SUBTYPE_ARM_V7(9),
    CPU_SUBTYPE_ARM_V7F(10),
    CPU_SUBTYPE_ARM_V7S(11),
    CPU_SUBTYPE_ARM_V7K(12),
    CPU_SUBTYPE_ARM_V8(13),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<MachOArmCpuSubtype> values = List.of(values());

    private final int rawValue;

    MachOArmCpuSubtype(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }
}
