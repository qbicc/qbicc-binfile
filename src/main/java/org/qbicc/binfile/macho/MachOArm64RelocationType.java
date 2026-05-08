package org.qbicc.binfile.macho;

import java.util.List;

/**
 * Mach-O relocation types for the ARM64 (AArch64) architecture.
 */
public enum MachOArm64RelocationType implements MachORelocationType {
    ARM64_RELOC_UNSIGNED(0),
    ARM64_RELOC_SUBTRACTOR(1),
    ARM64_RELOC_BRANCH26(2),
    ARM64_RELOC_PAGE21(3),
    ARM64_RELOC_PAGEOFF12(4),
    ARM64_RELOC_GOT_LOAD_PAGE21(5),
    ARM64_RELOC_GOT_LOAD_PAGEOFF12(6),
    ARM64_RELOC_POINTER_TO_GOT(7),
    ARM64_RELOC_TLVP_LOAD_PAGE21(8),
    ARM64_RELOC_TLVP_LOAD_PAGEOFF12(9),
    ARM64_RELOC_ADDEND(10),
    ARM64_RELOC_AUTHENTICATED_POINTER(11),
    ;

    /** An immutable list of all values of this enum type. */
    public static final List<MachOArm64RelocationType> values = List.of(values());

    private final int code;

    MachOArm64RelocationType(int code) {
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
