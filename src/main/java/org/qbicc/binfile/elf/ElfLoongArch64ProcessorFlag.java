package org.qbicc.binfile.elf;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * ELF processor-specific flags for the LoongArch 64-bit architecture.
 */
public enum ElfLoongArch64ProcessorFlag implements ElfProcessorFlag {
    EF_LARCH_ABI_SOFT_FLOAT(0x1),
    EF_LARCH_ABI_SINGLE_FLOAT(0x2),
    EF_LARCH_ABI_DOUBLE_FLOAT(0x3),
    EF_LARCH_OBJABI_V1(0x40),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfLoongArch64ProcessorFlag> values = List.of(values());

    private final int rawValue;

    ElfLoongArch64ProcessorFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode raw ELF flags into a set of LoongArch 64-bit processor flags.
     *
     * @param raw the raw flags value from the ELF header
     * @return the decoded flags
     */
    public static Set<ElfProcessorFlag> fromRawValue(int raw) {
        if (raw == 0) return Set.of();
        Set<ElfProcessorFlag> result = new LinkedHashSet<>();
        // ABI modifier (bits 0-2)
        switch (raw & 0x7) {
            case 0x1 -> result.add(EF_LARCH_ABI_SOFT_FLOAT);
            case 0x2 -> result.add(EF_LARCH_ABI_SINGLE_FLOAT);
            case 0x3 -> result.add(EF_LARCH_ABI_DOUBLE_FLOAT);
            default -> {}
        }
        if ((raw & 0x40) != 0) result.add(EF_LARCH_OBJABI_V1);
        if (result.isEmpty()) return Set.of();
        return Collections.unmodifiableSet(result);
    }
}
