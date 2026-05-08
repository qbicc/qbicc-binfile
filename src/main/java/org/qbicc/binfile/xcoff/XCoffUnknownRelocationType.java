package org.qbicc.binfile.xcoff;

/**
 * An unknown XCOFF relocation type, used when the relocation code does not match
 * any known architecture-specific relocation type.
 *
 * @param code the raw relocation type code
 */
public record XCoffUnknownRelocationType(int code) implements XCoffRelocationType {
    @Override
    public String name() {
        return "UNKNOWN(" + code + ")";
    }
}
