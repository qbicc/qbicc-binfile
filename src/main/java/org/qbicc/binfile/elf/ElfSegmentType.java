package org.qbicc.binfile.elf;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * ELF program header segment type, identifying how a segment should be interpreted.
 */
public enum ElfSegmentType implements RawValued {
    /** Unused program header entry. */
    PT_NULL(0),
    /** Loadable segment. */
    PT_LOAD(1),
    /** Dynamic linking information. */
    PT_DYNAMIC(2),
    /** Program interpreter path. */
    PT_INTERP(3),
    /** Auxiliary information. */
    PT_NOTE(4),
    /** Reserved. */
    PT_SHLIB(5),
    /** Program header table. */
    PT_PHDR(6),
    /** Thread-local storage template. */
    PT_TLS(7),
    /** GNU exception handling frame. */
    PT_GNU_EH_FRAME(0x6474e550),
    /** GNU stack executability. */
    PT_GNU_STACK(0x6474e551),
    /** GNU read-only after relocation. */
    PT_GNU_RELRO(0x6474e552),
    /** GNU property. */
    PT_GNU_PROPERTY(0x6474e553),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<ElfSegmentType> values = List.of(values());

    private final int rawValue;

    ElfSegmentType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw ELF program header value for this segment type}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a segment type by its raw value.
     *
     * @param rawValue the raw numeric value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static ElfSegmentType forRawValue(int rawValue, ElfSegmentType defaultValue) {
        return switch (rawValue) {
            case 0 -> PT_NULL;
            case 1 -> PT_LOAD;
            case 2 -> PT_DYNAMIC;
            case 3 -> PT_INTERP;
            case 4 -> PT_NOTE;
            case 5 -> PT_SHLIB;
            case 6 -> PT_PHDR;
            case 7 -> PT_TLS;
            case 0x6474e550 -> PT_GNU_EH_FRAME;
            case 0x6474e551 -> PT_GNU_STACK;
            case 0x6474e552 -> PT_GNU_RELRO;
            case 0x6474e553 -> PT_GNU_PROPERTY;
            default -> defaultValue;
        };
    }
}
