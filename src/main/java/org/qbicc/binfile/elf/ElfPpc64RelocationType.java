package org.qbicc.binfile.elf;

import java.util.List;

/**
 * ELF relocation types for the PowerPC 64-bit architecture.
 */
public enum ElfPpc64RelocationType implements ElfRelocationType {
    R_PPC64_NONE(0),
    R_PPC64_ADDR32(1),
    R_PPC64_ADDR24(2),
    R_PPC64_ADDR16(3),
    R_PPC64_ADDR16_LO(4),
    R_PPC64_ADDR16_HI(5),
    R_PPC64_ADDR16_HA(6),
    R_PPC64_ADDR14(7),
    R_PPC64_REL24(10),
    R_PPC64_REL14(11),
    R_PPC64_GOT16(14),
    R_PPC64_GOT16_LO(15),
    R_PPC64_GOT16_HI(16),
    R_PPC64_GOT16_HA(17),
    R_PPC64_COPY(19),
    R_PPC64_GLOB_DAT(20),
    R_PPC64_JMP_SLOT(21),
    R_PPC64_RELATIVE(22),
    R_PPC64_REL32(26),
    R_PPC64_ADDR64(38),
    R_PPC64_ADDR16_HIGHER(39),
    R_PPC64_ADDR16_HIGHERA(40),
    R_PPC64_ADDR16_HIGHEST(41),
    R_PPC64_ADDR16_HIGHESTA(42),
    R_PPC64_REL64(44),
    R_PPC64_TOC16(47),
    R_PPC64_TOC16_LO(48),
    R_PPC64_TOC16_HI(49),
    R_PPC64_TOC16_HA(50),
    R_PPC64_TOC(51),
    R_PPC64_ADDR16_DS(56),
    R_PPC64_ADDR16_LO_DS(57),
    R_PPC64_GOT16_DS(58),
    R_PPC64_GOT16_LO_DS(59),
    R_PPC64_TOC16_DS(63),
    R_PPC64_TOC16_LO_DS(64),
    R_PPC64_TLS(67),
    R_PPC64_DTPMOD64(68),
    R_PPC64_TPREL16(69),
    R_PPC64_DTPREL16(74),
    R_PPC64_GOT_TLSGD16(79),
    R_PPC64_GOT_TLSLD16(83),
    R_PPC64_GOT_TPREL16_DS(87),
    R_PPC64_GOT_DTPREL16_DS(91),
    R_PPC64_TPREL64(73),
    R_PPC64_DTPREL64(78),
    R_PPC64_REL16(249),
    R_PPC64_REL16_LO(250),
    R_PPC64_REL16_HI(251),
    R_PPC64_REL16_HA(252),
    R_PPC64_IRELATIVE(248),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfPpc64RelocationType> values = List.of(values());

    private final int code;

    ElfPpc64RelocationType(int code) {
        this.code = code;
    }

    @Override
    public int code() {
        return code;
    }

    /** {@return the raw numeric value of this relocation type} */
    public int rawValue() {
        return code;
    }
}
