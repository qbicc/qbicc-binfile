package org.qbicc.binfile.coff;

/**
 * An unknown COFF relocation type, used when the relocation code does not match
 * any known architecture-specific relocation type.
 *
 * @param code the raw relocation type code
 */
public record CoffUnknownRelocationType(int code) implements CoffRelocationType {
    @Override
    public String name() {
        return "UNKNOWN(" + code + ")";
    }
}
