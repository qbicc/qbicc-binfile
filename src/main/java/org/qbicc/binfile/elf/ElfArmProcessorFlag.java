package org.qbicc.binfile.elf;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * ELF processor-specific flags for the ARM (32-bit) architecture.
 */
public enum ElfArmProcessorFlag implements ElfProcessorFlag {
    EF_ARM_ABI_FLOAT_SOFT(0x00000200),
    EF_ARM_ABI_FLOAT_HARD(0x00000400),
    EF_ARM_BE8(0x00800000),
    EF_ARM_EABI_VER1(0x01000000),
    EF_ARM_EABI_VER2(0x02000000),
    EF_ARM_EABI_VER3(0x03000000),
    EF_ARM_EABI_VER4(0x04000000),
    EF_ARM_EABI_VER5(0x05000000),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfArmProcessorFlag> values = List.of(values());

    private final int rawValue;

    ElfArmProcessorFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode raw ELF flags into a set of ARM processor flags.
     *
     * @param raw the raw flags value from the ELF header
     * @return the decoded flags
     */
    public static Set<ElfProcessorFlag> fromRawValue(int raw) {
        if (raw == 0) return Set.of();
        Set<ElfArmProcessorFlag> result = EnumSet.noneOf(ElfArmProcessorFlag.class);
        if ((raw & 0x00000200) != 0) result.add(EF_ARM_ABI_FLOAT_SOFT);
        if ((raw & 0x00000400) != 0) result.add(EF_ARM_ABI_FLOAT_HARD);
        if ((raw & 0x00800000) != 0) result.add(EF_ARM_BE8);
        switch (raw >>> 24) {
            case 0x01 -> result.add(EF_ARM_EABI_VER1);
            case 0x02 -> result.add(EF_ARM_EABI_VER2);
            case 0x03 -> result.add(EF_ARM_EABI_VER3);
            case 0x04 -> result.add(EF_ARM_EABI_VER4);
            case 0x05 -> result.add(EF_ARM_EABI_VER5);
        }
        if (result.isEmpty()) return Set.of();
        return Collections.unmodifiableSet(result);
    }
}
