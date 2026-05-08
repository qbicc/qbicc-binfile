package org.qbicc.binfile.elf;

import java.util.List;
import java.util.Set;

/**
 * ELF processor-specific flags for the PowerPC 64-bit architecture.
 */
public enum ElfPpc64ProcessorFlag implements ElfProcessorFlag {
    EF_PPC64_ABI_V1(1),
    EF_PPC64_ABI_V2(2),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfPpc64ProcessorFlag> values = List.of(values());

    private final int rawValue;

    ElfPpc64ProcessorFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode raw ELF flags into a set of PPC64 processor flags.
     *
     * @param raw the raw flags value from the ELF header
     * @return the decoded flags
     */
    public static Set<ElfProcessorFlag> fromRawValue(int raw) {
        if (raw == 0) return Set.of();
        return switch (raw & 0x3) {
            case 1 -> Set.of(EF_PPC64_ABI_V1);
            case 2 -> Set.of(EF_PPC64_ABI_V2);
            default -> Set.of();
        };
    }
}
