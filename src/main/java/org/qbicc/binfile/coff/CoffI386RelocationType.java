package org.qbicc.binfile.coff;

import java.util.List;

/**
 * COFF relocation types for the i386 (x86) architecture.
 */
public enum CoffI386RelocationType implements CoffRelocationType {
    IMAGE_REL_I386_ABSOLUTE(0),
    IMAGE_REL_I386_DIR16(1),
    IMAGE_REL_I386_REL16(2),
    IMAGE_REL_I386_DIR32(6),
    IMAGE_REL_I386_DIR32NB(7),
    IMAGE_REL_I386_SEG12(9),
    IMAGE_REL_I386_SECTION(10),
    IMAGE_REL_I386_SECREL(11),
    IMAGE_REL_I386_TOKEN(12),
    IMAGE_REL_I386_SECREL7(13),
    IMAGE_REL_I386_REL32(20),
    ;

    /**
     * An immutable list of all i386 relocation type constants.
     */
    public static final List<CoffI386RelocationType> values = List.of(values());

    private final int code;

    CoffI386RelocationType(int code) {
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
