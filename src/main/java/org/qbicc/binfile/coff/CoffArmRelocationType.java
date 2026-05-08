package org.qbicc.binfile.coff;

import java.util.List;

/**
 * COFF relocation types for the ARM (32-bit) architecture.
 */
public enum CoffArmRelocationType implements CoffRelocationType {
    IMAGE_REL_ARM_ABSOLUTE(0),
    IMAGE_REL_ARM_ADDR32(1),
    IMAGE_REL_ARM_ADDR32NB(2),
    IMAGE_REL_ARM_BRANCH24(3),
    IMAGE_REL_ARM_BRANCH11(4),
    IMAGE_REL_ARM_TOKEN(5),
    IMAGE_REL_ARM_BLX24(8),
    IMAGE_REL_ARM_BLX11(9),
    IMAGE_REL_ARM_REL32(10),
    IMAGE_REL_ARM_SECTION(14),
    IMAGE_REL_ARM_SECREL(15),
    IMAGE_REL_ARM_MOV32(16),
    IMAGE_REL_ARM_THUMB_MOV32(17),
    IMAGE_REL_ARM_THUMB_BRANCH20(18),
    IMAGE_REL_ARM_THUMB_BRANCH24(20),
    IMAGE_REL_ARM_THUMB_BLX23(21),
    IMAGE_REL_ARM_PAIR(22),
    ;

    /**
     * An immutable list of all ARM relocation type constants.
     */
    public static final List<CoffArmRelocationType> values = List.of(values());

    private final int code;

    CoffArmRelocationType(int code) {
        this.code = code;
    }

    @Override
    public int code() {
        return code;
    }

    /**
     * {@return the raw numeric value of this relocation type}
     */
    public int rawValue() {
        return code;
    }
}
