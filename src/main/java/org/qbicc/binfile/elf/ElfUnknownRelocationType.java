package org.qbicc.binfile.elf;

/**
 * An unknown ELF relocation type, used when the relocation code does not match
 * any known architecture-specific relocation type.
 *
 * @param code the raw relocation type code
 */
public record ElfUnknownRelocationType(int code) implements ElfRelocationType {
    @Override
    public String name() {
        return "UNKNOWN(" + code + ")";
    }
}
