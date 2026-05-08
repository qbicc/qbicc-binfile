package org.qbicc.binfile.coff;

import java.util.List;

/**
 * COFF relocation types for the AMD64 (x86-64) architecture.
 */
public enum CoffAmd64RelocationType implements CoffRelocationType {
    IMAGE_REL_AMD64_ABSOLUTE(0),
    IMAGE_REL_AMD64_ADDR64(1),
    IMAGE_REL_AMD64_ADDR32(2),
    IMAGE_REL_AMD64_ADDR32NB(3),
    IMAGE_REL_AMD64_REL32(4),
    IMAGE_REL_AMD64_REL32_1(5),
    IMAGE_REL_AMD64_REL32_2(6),
    IMAGE_REL_AMD64_REL32_3(7),
    IMAGE_REL_AMD64_REL32_4(8),
    IMAGE_REL_AMD64_REL32_5(9),
    IMAGE_REL_AMD64_SECTION(10),
    IMAGE_REL_AMD64_SECREL(11),
    IMAGE_REL_AMD64_SECREL7(12),
    IMAGE_REL_AMD64_TOKEN(13),
    IMAGE_REL_AMD64_SREL32(14),
    IMAGE_REL_AMD64_PAIR(15),
    IMAGE_REL_AMD64_SSPAN32(16),
    ;

    /**
     * An immutable list of all AMD64 relocation type constants.
     */
    public static final List<CoffAmd64RelocationType> values = List.of(values());

    private final int code;

    CoffAmd64RelocationType(int code) {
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
