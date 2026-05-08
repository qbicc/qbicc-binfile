package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * Mach-O CPU types identifying the target architecture.
 */
public enum MachOCpuType implements RawValued {
    CPU_TYPE_X86(7),
    CPU_TYPE_X86_64(0x01000007),
    CPU_TYPE_ARM(12),
    CPU_TYPE_ARM64(0x0100000C),
    CPU_TYPE_ARM64_32(0x0200000C),
    CPU_TYPE_POWERPC(18),
    CPU_TYPE_POWERPC64(0x01000012),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<MachOCpuType> values = List.of(values());

    private final int rawValue;

    MachOCpuType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw integer value of this CPU type as used in the Mach-O header}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a CPU type by its raw value.
     *
     * @param rawValue the raw integer value
     * @return the matching constant, or {@code null} if not found
     */
    public static MachOCpuType forRawValue(int rawValue) {
        return switch (rawValue) {
            case 7 -> CPU_TYPE_X86;
            case 0x01000007 -> CPU_TYPE_X86_64;
            case 12 -> CPU_TYPE_ARM;
            case 0x0100000C -> CPU_TYPE_ARM64;
            case 0x0200000C -> CPU_TYPE_ARM64_32;
            case 18 -> CPU_TYPE_POWERPC;
            case 0x01000012 -> CPU_TYPE_POWERPC64;
            default -> null;
        };
    }
}
