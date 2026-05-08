package org.qbicc.binfile.elf;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * ELF file class (32-bit or 64-bit).
 */
public enum ElfClass implements RawValued {
    /** 32-bit ELF format. */
    ELFCLASS32(1),
    /** 64-bit ELF format. */
    ELFCLASS64(2),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<ElfClass> values = List.of(values());

    private final int rawValue;

    ElfClass(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw ELF header value for this class}
     */
    public int rawValue() {
        return rawValue;
    }
}
