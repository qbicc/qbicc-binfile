package org.qbicc.binfile.coff;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * COFF machine type constants identifying the target architecture.
 */
public enum CoffMachineType implements RawValued {
    IMAGE_FILE_MACHINE_UNKNOWN(0),
    IMAGE_FILE_MACHINE_AM33(0x01D3),
    IMAGE_FILE_MACHINE_AMD64(0x8664),
    IMAGE_FILE_MACHINE_ARM(0x01C0),
    IMAGE_FILE_MACHINE_ARM64(0xAA64),
    IMAGE_FILE_MACHINE_ARMNT(0x01C4),
    IMAGE_FILE_MACHINE_EBC(0x0EBC),
    IMAGE_FILE_MACHINE_I386(0x014C),
    IMAGE_FILE_MACHINE_IA64(0x0200),
    IMAGE_FILE_MACHINE_M32R(0x9041),
    IMAGE_FILE_MACHINE_MIPS16(0x0266),
    IMAGE_FILE_MACHINE_MIPSFPU(0x0366),
    IMAGE_FILE_MACHINE_MIPSFPU16(0x0466),
    IMAGE_FILE_MACHINE_POWERPC(0x01F0),
    IMAGE_FILE_MACHINE_POWERPCFP(0x01F1),
    IMAGE_FILE_MACHINE_R4000(0x0166),
    IMAGE_FILE_MACHINE_RISCV32(0x5032),
    IMAGE_FILE_MACHINE_RISCV64(0x5064),
    IMAGE_FILE_MACHINE_RISCV128(0x5128),
    IMAGE_FILE_MACHINE_SH3(0x01A2),
    IMAGE_FILE_MACHINE_SH3DSP(0x01A3),
    IMAGE_FILE_MACHINE_SH4(0x01A6),
    IMAGE_FILE_MACHINE_SH5(0x01A8),
    IMAGE_FILE_MACHINE_THUMB(0x01C2),
    IMAGE_FILE_MACHINE_WCEMIPSV2(0x0169),
    IMAGE_FILE_MACHINE_LOONGARCH32(0x6232),
    IMAGE_FILE_MACHINE_LOONGARCH64(0x6264),
    ;

    /**
     * An immutable list of all machine type constants.
     */
    public static final List<CoffMachineType> values = List.of(values());

    private final int rawValue;

    CoffMachineType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw numeric value of this machine type constant}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a machine type constant by its raw value.
     *
     * @param rawValue the raw numeric value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static CoffMachineType forRawValue(int rawValue, CoffMachineType defaultValue) {
        return switch (rawValue) {
            case 0 -> IMAGE_FILE_MACHINE_UNKNOWN;
            case 0x01D3 -> IMAGE_FILE_MACHINE_AM33;
            case 0x8664 -> IMAGE_FILE_MACHINE_AMD64;
            case 0x01C0 -> IMAGE_FILE_MACHINE_ARM;
            case 0xAA64 -> IMAGE_FILE_MACHINE_ARM64;
            case 0x01C4 -> IMAGE_FILE_MACHINE_ARMNT;
            case 0x0EBC -> IMAGE_FILE_MACHINE_EBC;
            case 0x014C -> IMAGE_FILE_MACHINE_I386;
            case 0x0200 -> IMAGE_FILE_MACHINE_IA64;
            case 0x9041 -> IMAGE_FILE_MACHINE_M32R;
            case 0x0266 -> IMAGE_FILE_MACHINE_MIPS16;
            case 0x0366 -> IMAGE_FILE_MACHINE_MIPSFPU;
            case 0x0466 -> IMAGE_FILE_MACHINE_MIPSFPU16;
            case 0x01F0 -> IMAGE_FILE_MACHINE_POWERPC;
            case 0x01F1 -> IMAGE_FILE_MACHINE_POWERPCFP;
            case 0x0166 -> IMAGE_FILE_MACHINE_R4000;
            case 0x5032 -> IMAGE_FILE_MACHINE_RISCV32;
            case 0x5064 -> IMAGE_FILE_MACHINE_RISCV64;
            case 0x5128 -> IMAGE_FILE_MACHINE_RISCV128;
            case 0x01A2 -> IMAGE_FILE_MACHINE_SH3;
            case 0x01A3 -> IMAGE_FILE_MACHINE_SH3DSP;
            case 0x01A6 -> IMAGE_FILE_MACHINE_SH4;
            case 0x01A8 -> IMAGE_FILE_MACHINE_SH5;
            case 0x01C2 -> IMAGE_FILE_MACHINE_THUMB;
            case 0x0169 -> IMAGE_FILE_MACHINE_WCEMIPSV2;
            case 0x6232 -> IMAGE_FILE_MACHINE_LOONGARCH32;
            case 0x6264 -> IMAGE_FILE_MACHINE_LOONGARCH64;
            default -> defaultValue;
        };
    }
}
