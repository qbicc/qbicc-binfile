package org.qbicc.binfile.elf;

import java.util.List;

/**
 * ELF relocation types for the LoongArch 64-bit architecture.
 */
public enum ElfLoongArch64RelocationType implements ElfRelocationType {
    R_LARCH_NONE(0),
    R_LARCH_32(1),
    R_LARCH_64(2),
    R_LARCH_RELATIVE(3),
    R_LARCH_COPY(4),
    R_LARCH_JUMP_SLOT(5),
    R_LARCH_TLS_DTPMOD32(6),
    R_LARCH_TLS_DTPMOD64(7),
    R_LARCH_TLS_DTPREL32(8),
    R_LARCH_TLS_DTPREL64(9),
    R_LARCH_TLS_TPREL32(10),
    R_LARCH_TLS_TPREL64(11),
    R_LARCH_IRELATIVE(12),
    R_LARCH_MARK_LA(20),
    R_LARCH_MARK_PCREL(21),
    R_LARCH_SOP_PUSH_PCREL(22),
    R_LARCH_SOP_PUSH_ABSOLUTE(23),
    R_LARCH_B16(64),
    R_LARCH_B21(65),
    R_LARCH_B26(66),
    R_LARCH_ABS_HI20(67),
    R_LARCH_ABS_LO12(68),
    R_LARCH_ABS64_LO20(69),
    R_LARCH_ABS64_HI12(70),
    R_LARCH_PCALA_HI20(71),
    R_LARCH_PCALA_LO12(72),
    R_LARCH_PCALA64_LO20(73),
    R_LARCH_PCALA64_HI12(74),
    R_LARCH_GOT_PC_HI20(75),
    R_LARCH_GOT_PC_LO12(76),
    R_LARCH_GOT64_PC_LO20(77),
    R_LARCH_GOT64_PC_HI12(78),
    R_LARCH_TLS_LE_HI20(79),
    R_LARCH_TLS_LE_LO12(80),
    R_LARCH_TLS_LE64_LO20(81),
    R_LARCH_TLS_LE64_HI12(82),
    R_LARCH_TLS_IE_PC_HI20(83),
    R_LARCH_TLS_IE_PC_LO12(84),
    R_LARCH_TLS_IE64_PC_LO20(85),
    R_LARCH_TLS_IE64_PC_HI12(86),
    R_LARCH_TLS_LD_PC_HI20(87),
    R_LARCH_TLS_GD_PC_HI20(98),
    R_LARCH_RELAX(100),
    R_LARCH_ADD8(105),
    R_LARCH_ADD16(106),
    R_LARCH_ADD32(107),
    R_LARCH_ADD64(108),
    R_LARCH_SUB8(109),
    R_LARCH_SUB16(110),
    R_LARCH_SUB32(111),
    R_LARCH_SUB64(112),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfLoongArch64RelocationType> values = List.of(values());

    private final int code;

    ElfLoongArch64RelocationType(int code) {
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
