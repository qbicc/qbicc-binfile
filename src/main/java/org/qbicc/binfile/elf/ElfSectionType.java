package org.qbicc.binfile.elf;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * ELF section header type, identifying the kind of data a section contains.
 */
public enum ElfSectionType implements RawValued {
    /** Inactive section header. */
    SHT_NULL(0),
    /** Program-defined data. */
    SHT_PROGBITS(1),
    /** Symbol table. */
    SHT_SYMTAB(2),
    /** String table. */
    SHT_STRTAB(3),
    /** Relocation entries with explicit addends. */
    SHT_RELA(4),
    /** Symbol hash table. */
    SHT_HASH(5),
    /** Dynamic linking information. */
    SHT_DYNAMIC(6),
    /** Notes. */
    SHT_NOTE(7),
    /** Section occupies no space in the file (e.g. {@code .bss}). */
    SHT_NOBITS(8),
    /** Relocation entries without explicit addends. */
    SHT_REL(9),
    /** Reserved. */
    SHT_SHLIB(10),
    /** Dynamic linker symbol table. */
    SHT_DYNSYM(11),
    /** Array of constructors. */
    SHT_INIT_ARRAY(14),
    /** Array of destructors. */
    SHT_FINI_ARRAY(15),
    /** Array of pre-constructors. */
    SHT_PREINIT_ARRAY(16),
    /** Section group. */
    SHT_GROUP(17),
    /** Extended section indices for the symbol table. */
    SHT_SYMTAB_SHNDX(18),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<ElfSectionType> values = List.of(values());

    private final int rawValue;

    ElfSectionType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw ELF section header value for this section type}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a section type by its raw value.
     *
     * @param rawValue the raw numeric value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static ElfSectionType forRawValue(int rawValue, ElfSectionType defaultValue) {
        return switch (rawValue) {
            case 0 -> SHT_NULL;
            case 1 -> SHT_PROGBITS;
            case 2 -> SHT_SYMTAB;
            case 3 -> SHT_STRTAB;
            case 4 -> SHT_RELA;
            case 5 -> SHT_HASH;
            case 6 -> SHT_DYNAMIC;
            case 7 -> SHT_NOTE;
            case 8 -> SHT_NOBITS;
            case 9 -> SHT_REL;
            case 10 -> SHT_SHLIB;
            case 11 -> SHT_DYNSYM;
            case 14 -> SHT_INIT_ARRAY;
            case 15 -> SHT_FINI_ARRAY;
            case 16 -> SHT_PREINIT_ARRAY;
            case 17 -> SHT_GROUP;
            case 18 -> SHT_SYMTAB_SHNDX;
            default -> defaultValue;
        };
    }
}
