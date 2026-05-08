package org.qbicc.binfile.macho;

/**
 * An unknown Mach-O relocation type, used when the relocation code does not match
 * any known architecture-specific relocation type.
 *
 * @param code the raw relocation type code
 */
public record MachOUnknownRelocationType(int code) implements MachORelocationType {
    @Override
    public String name() {
        return "UNKNOWN(" + code + ")";
    }
}
