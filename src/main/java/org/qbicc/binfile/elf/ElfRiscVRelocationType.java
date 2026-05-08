package org.qbicc.binfile.elf;

import java.util.List;

/**
 * ELF relocation types for the RISC-V architecture.
 */
public enum ElfRiscVRelocationType implements ElfRelocationType {
    R_RISCV_NONE(0),
    R_RISCV_32(1),
    R_RISCV_64(2),
    R_RISCV_RELATIVE(3),
    R_RISCV_COPY(4),
    R_RISCV_JUMP_SLOT(5),
    R_RISCV_TLS_DTPMOD32(6),
    R_RISCV_TLS_DTPMOD64(7),
    R_RISCV_TLS_DTPREL32(8),
    R_RISCV_TLS_DTPREL64(9),
    R_RISCV_TLS_TPREL32(10),
    R_RISCV_TLS_TPREL64(11),
    R_RISCV_BRANCH(16),
    R_RISCV_JAL(17),
    R_RISCV_CALL(18),
    R_RISCV_CALL_PLT(19),
    R_RISCV_GOT_HI20(20),
    R_RISCV_TLS_GOT_HI20(21),
    R_RISCV_TLS_GD_HI20(22),
    R_RISCV_PCREL_HI20(23),
    R_RISCV_PCREL_LO12_I(24),
    R_RISCV_PCREL_LO12_S(25),
    R_RISCV_HI20(26),
    R_RISCV_LO12_I(27),
    R_RISCV_LO12_S(28),
    R_RISCV_TPREL_HI20(29),
    R_RISCV_TPREL_LO12_I(30),
    R_RISCV_TPREL_LO12_S(31),
    R_RISCV_TPREL_ADD(32),
    R_RISCV_ADD8(33),
    R_RISCV_ADD16(34),
    R_RISCV_ADD32(35),
    R_RISCV_ADD64(36),
    R_RISCV_SUB8(37),
    R_RISCV_SUB16(38),
    R_RISCV_SUB32(39),
    R_RISCV_SUB64(40),
    R_RISCV_ALIGN(43),
    R_RISCV_RVC_BRANCH(44),
    R_RISCV_RVC_JUMP(45),
    R_RISCV_RELAX(51),
    R_RISCV_SET6(52),
    R_RISCV_SET8(53),
    R_RISCV_SET16(54),
    R_RISCV_SET32(55),
    R_RISCV_32_PCREL(57),
    R_RISCV_IRELATIVE(58),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfRiscVRelocationType> values = List.of(values());

    private final int code;

    ElfRiscVRelocationType(int code) {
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
