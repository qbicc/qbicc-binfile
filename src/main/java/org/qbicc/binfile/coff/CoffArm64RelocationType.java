package org.qbicc.binfile.coff;

import java.util.List;

/**
 * COFF relocation types for the ARM64 (AArch64) architecture.
 */
public enum CoffArm64RelocationType implements CoffRelocationType {
    IMAGE_REL_ARM64_ABSOLUTE(0),
    IMAGE_REL_ARM64_ADDR32(1),
    IMAGE_REL_ARM64_ADDR32NB(2),
    IMAGE_REL_ARM64_BRANCH26(3),
    IMAGE_REL_ARM64_PAGEBASE_REL21(4),
    IMAGE_REL_ARM64_REL21(5),
    IMAGE_REL_ARM64_PAGEOFFSET_12A(6),
    IMAGE_REL_ARM64_PAGEOFFSET_12L(7),
    IMAGE_REL_ARM64_SECREL(8),
    IMAGE_REL_ARM64_SECREL_LOW12A(9),
    IMAGE_REL_ARM64_SECREL_HIGH12A(10),
    IMAGE_REL_ARM64_SECREL_LOW12L(11),
    IMAGE_REL_ARM64_TOKEN(12),
    IMAGE_REL_ARM64_SECTION(13),
    IMAGE_REL_ARM64_ADDR64(14),
    IMAGE_REL_ARM64_BRANCH19(15),
    IMAGE_REL_ARM64_BRANCH14(16),
    IMAGE_REL_ARM64_REL32(17),
    ;

    /**
     * An immutable list of all ARM64 relocation type constants.
     */
    public static final List<CoffArm64RelocationType> values = List.of(values());

    private final int code;

    CoffArm64RelocationType(int code) {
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
