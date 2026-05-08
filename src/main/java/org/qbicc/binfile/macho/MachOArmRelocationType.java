package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O relocation types for the 32-bit ARM architecture.
 */
public enum MachOArmRelocationType implements MachORelocationType {
    ARM_RELOC_VANILLA(0),
    ARM_RELOC_PAIR(1),
    ARM_RELOC_SECTDIFF(2),
    ARM_RELOC_LOCAL_SECTDIFF(3),
    ARM_RELOC_PB_LA_PTR(4),
    ARM_RELOC_BR24(5),
    ARM_THUMB_RELOC_BR22(6),
    ARM_THUMB_32BIT_BRANCH(7),
    ARM_RELOC_HALF(8),
    ARM_RELOC_HALF_SECTDIFF(9),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<MachOArmRelocationType> values = List.of(values());

    private final int code;

    MachOArmRelocationType(int code) {
        this.code = code;
    }

    @Override
    public int code() {
        return code;
    }

    /**
     * {@return the raw integer value of this relocation type}
     */
    public int rawValue() {
        return code;
    }
}
