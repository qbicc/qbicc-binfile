package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O CPU subtypes for the PowerPC architecture.
 */
public enum MachOPpcCpuSubtype implements MachOCpuSubtype {
    CPU_SUBTYPE_POWERPC_ALL(0),
    CPU_SUBTYPE_POWERPC_601(1),
    CPU_SUBTYPE_POWERPC_603(3),
    CPU_SUBTYPE_POWERPC_604(6),
    CPU_SUBTYPE_POWERPC_750(9),
    CPU_SUBTYPE_POWERPC_7400(10),
    CPU_SUBTYPE_POWERPC_7450(11),
    CPU_SUBTYPE_POWERPC_970(100),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<MachOPpcCpuSubtype> values = List.of(values());

    private final int rawValue;

    MachOPpcCpuSubtype(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }
}
