package org.qbicc.binfile.elf;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * ELF processor-specific flags for the MIPS architecture.
 */
public enum ElfMipsProcessorFlag implements ElfProcessorFlag {
    EF_MIPS_NOREORDER(0x00000001),
    EF_MIPS_PIC(0x00000002),
    EF_MIPS_CPIC(0x00000004),
    EF_MIPS_XGOT(0x00000008),
    EF_MIPS_ABI_O32(0x00001000),
    EF_MIPS_ABI_O64(0x00002000),
    EF_MIPS_ABI_EABI32(0x00003000),
    EF_MIPS_ABI_EABI64(0x00004000),
    EF_MIPS_ARCH_2(0x10000000),
    EF_MIPS_ARCH_3(0x20000000),
    EF_MIPS_ARCH_4(0x30000000),
    EF_MIPS_ARCH_5(0x40000000),
    EF_MIPS_ARCH_32(0x50000000),
    EF_MIPS_ARCH_64(0x60000000),
    EF_MIPS_ARCH_32R2(0x70000000),
    EF_MIPS_ARCH_64R2(0x80000000),
    EF_MIPS_ARCH_32R6(0x90000000),
    EF_MIPS_ARCH_64R6(0xa0000000),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfMipsProcessorFlag> values = List.of(values());

    private final int rawValue;

    ElfMipsProcessorFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode raw ELF flags into a set of MIPS processor flags.
     *
     * @param raw the raw flags value from the ELF header
     * @return the decoded flags
     */
    public static Set<ElfProcessorFlag> fromRawValue(int raw) {
        if (raw == 0) return Set.of();
        Set<ElfProcessorFlag> result = new LinkedHashSet<>();
        if ((raw & 0x00000001) != 0) result.add(EF_MIPS_NOREORDER);
        if ((raw & 0x00000002) != 0) result.add(EF_MIPS_PIC);
        if ((raw & 0x00000004) != 0) result.add(EF_MIPS_CPIC);
        if ((raw & 0x00000008) != 0) result.add(EF_MIPS_XGOT);
        switch ((raw >> 12) & 0xF) {
            case 0x1 -> result.add(EF_MIPS_ABI_O32);
            case 0x2 -> result.add(EF_MIPS_ABI_O64);
            case 0x3 -> result.add(EF_MIPS_ABI_EABI32);
            case 0x4 -> result.add(EF_MIPS_ABI_EABI64);
        }
        switch (raw >>> 28) {
            case 0x1 -> result.add(EF_MIPS_ARCH_2);
            case 0x2 -> result.add(EF_MIPS_ARCH_3);
            case 0x3 -> result.add(EF_MIPS_ARCH_4);
            case 0x4 -> result.add(EF_MIPS_ARCH_5);
            case 0x5 -> result.add(EF_MIPS_ARCH_32);
            case 0x6 -> result.add(EF_MIPS_ARCH_64);
            case 0x7 -> result.add(EF_MIPS_ARCH_32R2);
            case 0x8 -> result.add(EF_MIPS_ARCH_64R2);
            case 0x9 -> result.add(EF_MIPS_ARCH_32R6);
            case 0xa -> result.add(EF_MIPS_ARCH_64R6);
        }
        if (result.isEmpty()) return Set.of();
        return Collections.unmodifiableSet(result);
    }
}
