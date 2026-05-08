package org.qbicc.binfile.elf;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * ELF processor-specific flags for the SPARC architecture.
 */
public enum ElfSparcProcessorFlag implements ElfProcessorFlag {
    EF_SPARCV9_PSO(0x000001),
    EF_SPARCV9_RMO(0x000002),
    EF_SPARC_32PLUS(0x000100),
    EF_SPARC_SUN_US1(0x000200),
    EF_SPARC_HAL_R1(0x000400),
    EF_SPARC_SUN_US3(0x000800),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfSparcProcessorFlag> values = List.of(values());

    private final int rawValue;

    ElfSparcProcessorFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode raw ELF flags into a set of SPARC processor flags.
     *
     * @param raw the raw flags value from the ELF header
     * @return the decoded flags
     */
    public static Set<ElfProcessorFlag> fromRawValue(int raw) {
        if (raw == 0) return Set.of();
        Set<ElfSparcProcessorFlag> result = EnumSet.noneOf(ElfSparcProcessorFlag.class);
        // Memory model (bits 0-1): TSO = 0 (default), PSO = 1, RMO = 2
        switch (raw & 0x3) {
            case 1 -> result.add(EF_SPARCV9_PSO);
            case 2 -> result.add(EF_SPARCV9_RMO);
            default -> {}
        }
        if ((raw & 0x000100) != 0) result.add(EF_SPARC_32PLUS);
        if ((raw & 0x000200) != 0) result.add(EF_SPARC_SUN_US1);
        if ((raw & 0x000400) != 0) result.add(EF_SPARC_HAL_R1);
        if ((raw & 0x000800) != 0) result.add(EF_SPARC_SUN_US3);
        if (result.isEmpty()) return Set.of();
        return Collections.unmodifiableSet(result);
    }
}
