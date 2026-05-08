package org.qbicc.binfile.elf;

import java.util.List;

import org.qbicc.binfile.LongRawValued;

/**
 * Tags for ELF dynamic section entries, identifying the kind of information each entry carries.
 */
public enum ElfDynamicTag implements LongRawValued {
    DT_NULL(0),
    DT_NEEDED(1),
    DT_PLTRELSZ(2),
    DT_PLTGOT(3),
    DT_HASH(4),
    DT_STRTAB(5),
    DT_SYMTAB(6),
    DT_RELA(7),
    DT_RELASZ(8),
    DT_RELAENT(9),
    DT_STRSZ(10),
    DT_SYMENT(11),
    DT_INIT(12),
    DT_FINI(13),
    DT_SONAME(14),
    DT_RPATH(15),
    DT_SYMBOLIC(16),
    DT_REL(17),
    DT_RELSZ(18),
    DT_RELENT(19),
    DT_PLTREL(20),
    DT_DEBUG(21),
    DT_TEXTREL(22),
    DT_JMPREL(23),
    DT_BIND_NOW(24),
    DT_INIT_ARRAY(25),
    DT_FINI_ARRAY(26),
    DT_INIT_ARRAYSZ(27),
    DT_FINI_ARRAYSZ(28),
    DT_RUNPATH(29),
    DT_FLAGS(30),
    DT_PREINIT_ARRAY(32),
    DT_PREINIT_ARRAYSZ(33),
    DT_FLAGS_1(0x6ffffffb),
    DT_GNU_HASH(0x6ffffef5),
    DT_VERSYM(0x6ffffff0),
    DT_RELACOUNT(0x6ffffff9),
    DT_RELCOUNT(0x6ffffffa),
    DT_VERDEF(0x6ffffffc),
    DT_VERDEFNUM(0x6ffffffd),
    DT_VERNEED(0x6ffffffe),
    DT_VERNEEDNUM(0x6fffffff),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfDynamicTag> values = List.of(values());

    private final long rawValue;

    ElfDynamicTag(long rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw numeric value of this tag}
     */
    public long rawValue() {
        return rawValue;
    }

    /**
     * Look up a tag by its raw value.
     *
     * @param rawValue the raw numeric value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static ElfDynamicTag forRawValue(long rawValue, ElfDynamicTag defaultValue) {
        for (ElfDynamicTag tag : values) {
            if (tag.rawValue == rawValue) return tag;
        }
        return defaultValue;
    }
}
