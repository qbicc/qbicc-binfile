package org.qbicc.binfile.elf;

import java.util.List;

/**
 * ELF relocation types for the PowerPC 32-bit architecture.
 */
public enum ElfPpc32RelocationType implements ElfRelocationType {
    R_PPC_NONE(0),
    R_PPC_ADDR32(1),
    R_PPC_ADDR24(2),
    R_PPC_ADDR16(3),
    R_PPC_ADDR16_LO(4),
    R_PPC_ADDR16_HI(5),
    R_PPC_ADDR16_HA(6),
    R_PPC_ADDR14(7),
    R_PPC_REL24(10),
    R_PPC_REL14(11),
    R_PPC_GOT16(14),
    R_PPC_GOT16_LO(15),
    R_PPC_GOT16_HI(16),
    R_PPC_GOT16_HA(17),
    R_PPC_PLTREL24(18),
    R_PPC_COPY(19),
    R_PPC_GLOB_DAT(20),
    R_PPC_JMP_SLOT(21),
    R_PPC_RELATIVE(22),
    R_PPC_LOCAL24PC(23),
    R_PPC_REL32(26),
    R_PPC_TLS(67),
    R_PPC_DTPMOD32(68),
    R_PPC_TPREL16(69),
    R_PPC_TPREL16_LO(70),
    R_PPC_TPREL16_HI(71),
    R_PPC_TPREL16_HA(72),
    R_PPC_TPREL32(73),
    R_PPC_DTPREL16(74),
    R_PPC_DTPREL16_LO(75),
    R_PPC_DTPREL16_HI(76),
    R_PPC_DTPREL16_HA(77),
    R_PPC_DTPREL32(78),
    R_PPC_GOT_TLSGD16(79),
    R_PPC_GOT_TLSLD16(83),
    R_PPC_GOT_TPREL16(87),
    R_PPC_GOT_DTPREL16(91),
    R_PPC_IRELATIVE(248),
    R_PPC_REL16(249),
    R_PPC_REL16_LO(250),
    R_PPC_REL16_HI(251),
    R_PPC_REL16_HA(252),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfPpc32RelocationType> values = List.of(values());

    private final int code;

    ElfPpc32RelocationType(int code) {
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
