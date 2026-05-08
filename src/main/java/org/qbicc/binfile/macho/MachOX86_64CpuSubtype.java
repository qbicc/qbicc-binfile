package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O CPU subtypes for the x86-64 architecture.
 */
public enum MachOX86_64CpuSubtype implements MachOCpuSubtype {
    CPU_SUBTYPE_X86_64_ALL(3),
    CPU_SUBTYPE_X86_64_H(8),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<MachOX86_64CpuSubtype> values = List.of(values());

    private final int rawValue;

    MachOX86_64CpuSubtype(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }
}
