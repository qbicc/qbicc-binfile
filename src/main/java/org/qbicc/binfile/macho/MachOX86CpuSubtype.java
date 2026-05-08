package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O CPU subtypes for the x86 (32-bit) architecture.
 */
public enum MachOX86CpuSubtype implements MachOCpuSubtype {
    CPU_SUBTYPE_X86_ALL(3),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<MachOX86CpuSubtype> values = List.of(values());

    private final int rawValue;

    MachOX86CpuSubtype(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }
}
