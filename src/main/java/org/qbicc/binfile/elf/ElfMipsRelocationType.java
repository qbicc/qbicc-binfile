package org.qbicc.binfile.elf;

import java.util.List;

/**
 * ELF relocation types for the MIPS architecture.
 */
public enum ElfMipsRelocationType implements ElfRelocationType {
    R_MIPS_NONE(0),
    R_MIPS_16(1),
    R_MIPS_32(2),
    R_MIPS_REL32(3),
    R_MIPS_26(4),
    R_MIPS_HI16(5),
    R_MIPS_LO16(6),
    R_MIPS_GPREL16(7),
    R_MIPS_LITERAL(8),
    R_MIPS_GOT16(9),
    R_MIPS_PC16(10),
    R_MIPS_CALL16(11),
    R_MIPS_GPREL32(12),
    R_MIPS_GOT_HI16(22),
    R_MIPS_GOT_LO16(23),
    R_MIPS_CALL_HI16(30),
    R_MIPS_CALL_LO16(31),
    R_MIPS_JALR(37),
    R_MIPS_TLS_DTPMOD32(38),
    R_MIPS_TLS_DTPREL32(39),
    R_MIPS_TLS_DTPMOD64(40),
    R_MIPS_TLS_DTPREL64(41),
    R_MIPS_TLS_GD(42),
    R_MIPS_TLS_LDM(43),
    R_MIPS_TLS_DTPREL_HI16(44),
    R_MIPS_TLS_DTPREL_LO16(45),
    R_MIPS_TLS_GOTTPREL(46),
    R_MIPS_TLS_TPREL32(47),
    R_MIPS_TLS_TPREL64(48),
    R_MIPS_TLS_TPREL_HI16(49),
    R_MIPS_TLS_TPREL_LO16(50),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfMipsRelocationType> values = List.of(values());

    private final int code;

    ElfMipsRelocationType(int code) {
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
