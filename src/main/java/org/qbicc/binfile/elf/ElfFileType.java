package org.qbicc.binfile.elf;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * ELF file type, identifying the object file type (e.g. relocatable, executable, shared object).
 */
public enum ElfFileType implements RawValued {
    /** No file type. */
    ET_NONE(0),
    /** Relocatable object file. */
    ET_REL(1),
    /** Executable file. */
    ET_EXEC(2),
    /** Shared object file. */
    ET_DYN(3),
    /** Core dump file. */
    ET_CORE(4),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<ElfFileType> values = List.of(values());

    private final int rawValue;

    ElfFileType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw ELF header value for this file type}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a file type by its raw value.
     *
     * @param rawValue the raw numeric value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static ElfFileType forRawValue(int rawValue, ElfFileType defaultValue) {
        return switch (rawValue) {
            case 0 -> ET_NONE;
            case 1 -> ET_REL;
            case 2 -> ET_EXEC;
            case 3 -> ET_DYN;
            case 4 -> ET_CORE;
            default -> defaultValue;
        };
    }
}
