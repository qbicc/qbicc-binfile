package org.qbicc.binfile.elf;

import java.util.List;

/**
 * ELF relocation types for the ARM (32-bit) architecture.
 */
public enum ElfArmRelocationType implements ElfRelocationType {
    R_ARM_NONE(0),
    R_ARM_PC24(1),
    R_ARM_ABS32(2),
    R_ARM_REL32(3),
    R_ARM_LDR_PC_G0(4),
    R_ARM_ABS16(5),
    R_ARM_ABS12(6),
    R_ARM_THM_ABS5(7),
    R_ARM_ABS8(8),
    R_ARM_SBREL32(9),
    R_ARM_THM_CALL(10),
    R_ARM_THM_PC8(11),
    R_ARM_BREL_ADJ(12),
    R_ARM_TLS_DESC(13),
    R_ARM_THM_SWI8(14),
    R_ARM_XPC25(15),
    R_ARM_THM_XPC22(16),
    R_ARM_TLS_DTPMOD32(17),
    R_ARM_TLS_DTPOFF32(18),
    R_ARM_TLS_TPOFF32(19),
    R_ARM_COPY(20),
    R_ARM_GLOB_DAT(21),
    R_ARM_JUMP_SLOT(22),
    R_ARM_RELATIVE(23),
    R_ARM_GOTOFF32(24),
    R_ARM_BASE_PREL(25),
    R_ARM_GOT_BREL(26),
    R_ARM_PLT32(27),
    R_ARM_CALL(28),
    R_ARM_JUMP24(29),
    R_ARM_THM_JUMP24(30),
    R_ARM_BASE_ABS(31),
    R_ARM_V4BX(40),
    R_ARM_PREL31(42),
    R_ARM_MOVW_ABS_NC(43),
    R_ARM_MOVT_ABS(44),
    R_ARM_MOVW_PREL_NC(45),
    R_ARM_MOVT_PREL(46),
    R_ARM_THM_MOVW_ABS_NC(47),
    R_ARM_THM_MOVT_ABS(48),
    R_ARM_THM_MOVW_PREL_NC(49),
    R_ARM_THM_MOVT_PREL(50),
    R_ARM_THM_JUMP19(51),
    R_ARM_GOT_PREL(96),
    R_ARM_IRELATIVE(160),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfArmRelocationType> values = List.of(values());

    private final int code;

    ElfArmRelocationType(int code) {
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
