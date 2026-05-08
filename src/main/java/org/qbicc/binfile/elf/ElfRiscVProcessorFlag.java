package org.qbicc.binfile.elf;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * ELF processor-specific flags for the RISC-V architecture.
 */
public enum ElfRiscVProcessorFlag implements ElfProcessorFlag {
    EF_RISCV_RVC(0x0001),
    EF_RISCV_FLOAT_ABI_SINGLE(0x0002),
    EF_RISCV_FLOAT_ABI_DOUBLE(0x0004),
    EF_RISCV_FLOAT_ABI_QUAD(0x0006),
    EF_RISCV_RVE(0x0008),
    EF_RISCV_TSO(0x0010),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfRiscVProcessorFlag> values = List.of(values());

    private final int rawValue;

    ElfRiscVProcessorFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode raw ELF flags into a set of RISC-V processor flags.
     *
     * @param raw the raw flags value from the ELF header
     * @return the decoded flags
     */
    public static Set<ElfProcessorFlag> fromRawValue(int raw) {
        if (raw == 0) return Set.of();
        EnumSet<ElfRiscVProcessorFlag> result = EnumSet.noneOf(ElfRiscVProcessorFlag.class);
        if ((raw & 0x0001) != 0) result.add(EF_RISCV_RVC);
        switch (raw & 0x0006) {
            case 0x0002 -> result.add(EF_RISCV_FLOAT_ABI_SINGLE);
            case 0x0004 -> result.add(EF_RISCV_FLOAT_ABI_DOUBLE);
            case 0x0006 -> result.add(EF_RISCV_FLOAT_ABI_QUAD);
            default -> {}
        }
        if ((raw & 0x0008) != 0) result.add(EF_RISCV_RVE);
        if ((raw & 0x0010) != 0) result.add(EF_RISCV_TSO);
        if (result.isEmpty()) return Set.of();
        return Collections.unmodifiableSet(result);
    }
}
