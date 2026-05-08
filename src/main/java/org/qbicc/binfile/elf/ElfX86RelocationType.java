package org.qbicc.binfile.elf;

import java.util.List;

/**
 * ELF relocation types for the x86 (i386) architecture.
 */
public enum ElfX86RelocationType implements ElfRelocationType {
    R_386_NONE(0),
    R_386_32(1),
    R_386_PC32(2),
    R_386_GOT32(3),
    R_386_PLT32(4),
    R_386_COPY(5),
    R_386_GLOB_DAT(6),
    R_386_JMP_SLOT(7),
    R_386_RELATIVE(8),
    R_386_GOTOFF(9),
    R_386_GOTPC(10),
    R_386_32PLT(11),
    R_386_TLS_TPOFF(14),
    R_386_TLS_IE(15),
    R_386_TLS_GOTIE(16),
    R_386_TLS_LE(17),
    R_386_TLS_GD(18),
    R_386_TLS_LDM(19),
    R_386_TLS_GD_32(24),
    R_386_TLS_GD_PUSH(25),
    R_386_TLS_GD_CALL(26),
    R_386_TLS_GD_POP(27),
    R_386_TLS_LDM_32(28),
    R_386_TLS_LDM_PUSH(29),
    R_386_TLS_LDM_CALL(30),
    R_386_TLS_LDM_POP(31),
    R_386_TLS_LDO_32(32),
    R_386_TLS_IE_32(33),
    R_386_TLS_LE_32(34),
    R_386_TLS_DTPMOD32(35),
    R_386_TLS_DTPOFF32(36),
    R_386_TLS_TPOFF32(37),
    R_386_IRELATIVE(42),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<ElfX86RelocationType> values = List.of(values());

    private final int code;

    ElfX86RelocationType(int code) {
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
