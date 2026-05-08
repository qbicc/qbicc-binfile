package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O relocation types for the x86-64 architecture.
 */
public enum MachOX86_64RelocationType implements MachORelocationType {
    X86_64_RELOC_UNSIGNED(0),
    X86_64_RELOC_SIGNED(1),
    X86_64_RELOC_BRANCH(2),
    X86_64_RELOC_GOT_LOAD(3),
    X86_64_RELOC_GOT(4),
    X86_64_RELOC_SUBTRACTOR(5),
    X86_64_RELOC_SIGNED_1(6),
    X86_64_RELOC_SIGNED_2(7),
    X86_64_RELOC_SIGNED_4(8),
    X86_64_RELOC_TLV(9),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<MachOX86_64RelocationType> values = List.of(values());

    private final int code;

    MachOX86_64RelocationType(int code) {
        this.code = code;
    }

    @Override
    public int code() {
        return code;
    }

    /**
     * {@return the raw integer value of this relocation type}
     */
    public int rawValue() {
        return code;
    }
}
