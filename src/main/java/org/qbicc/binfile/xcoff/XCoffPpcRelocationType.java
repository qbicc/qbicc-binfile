package org.qbicc.binfile.xcoff;

import java.util.List;

/**
 * XCOFF relocation types for the PowerPC architecture.
 */
public enum XCoffPpcRelocationType implements XCoffRelocationType {
    /** Positive relocation. */
    R_POS(0x00),
    /** Negative relocation. */
    R_NEG(0x01),
    /** Relative to self. */
    R_REL(0x02),
    /** TOC relative indirect load. */
    R_TOC(0x03),
    /** TOC relative load address. */
    R_TRL(0x12),
    /** External TOC relative load address. */
    R_TRLA(0x13),
    /** Global linkage-external TOC address. */
    R_GL(0x05),
    /** Local TOC relative. */
    R_TCL(0x06),
    /** Branch absolute. */
    R_BA(0x08),
    /** Branch relative. */
    R_BR(0x0A),
    /** Branch absolute register. */
    R_RBA(0x18),
    /** Branch relative register. */
    R_RBR(0x1A),
    /** TOC address low. */
    R_TOCL(0x31),
    /** TOC address high. */
    R_TOCU(0x30),
    /** Reference to TOC. */
    R_REF(0x0F),
    ;

    /**
     * An immutable list of all XCOFF PowerPC relocation type constants.
     */
    public static final List<XCoffPpcRelocationType> values = List.of(values());

    private final int code;

    XCoffPpcRelocationType(int code) {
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
