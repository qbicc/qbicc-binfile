package org.qbicc.binfile.elf;

import java.util.List;
import java.util.Set;

/**
 * ELF processor-specific flags for the s390x (z/Architecture) platform.
 */
public enum ElfS390xProcessorFlag implements ElfProcessorFlag {
    EF_S390_HIGH_GPRS(0x00000001),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfS390xProcessorFlag> values = List.of(values());

    private final int rawValue;

    ElfS390xProcessorFlag(int rawValue) {
        this.rawValue = rawValue;
    }

    @Override
    public int rawValue() {
        return rawValue;
    }

    /**
     * Decode raw ELF flags into a set of s390x processor flags.
     *
     * @param raw the raw flags value from the ELF header
     * @return the decoded flags
     */
    public static Set<ElfProcessorFlag> fromRawValue(int raw) {
        return (raw & 0x00000001) != 0 ? Set.of(EF_S390_HIGH_GPRS) : Set.of();
    }
}
