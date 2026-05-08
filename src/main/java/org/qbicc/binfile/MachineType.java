package org.qbicc.binfile;

import java.nio.ByteOrder;
import java.util.List;

/**
 * The target machine architecture of an object file.
 * Each constant carries fixed properties including pointer size, address width,
 * byte order, and whether the architecture is 64-bit.
 */
public enum MachineType {
    /** Intel x86 (32-bit, little-endian). */
    X86(4, 32, ByteOrder.LITTLE_ENDIAN),
    /** AMD/Intel x86-64 (64-bit, little-endian). */
    X86_64(8, 64, ByteOrder.LITTLE_ENDIAN),
    /** ARM (32-bit, little-endian). */
    ARM(4, 32, ByteOrder.LITTLE_ENDIAN),
    /** ARM (32-bit, big-endian). */
    ARMBE(4, 32, ByteOrder.BIG_ENDIAN),
    /** AArch64/ARM64 (64-bit, little-endian). */
    AARCH64(8, 64, ByteOrder.LITTLE_ENDIAN),
    /** AArch64/ARM64 (64-bit, big-endian). */
    AARCH64BE(8, 64, ByteOrder.BIG_ENDIAN),
    /** PowerPC (32-bit, big-endian). */
    PPC32(4, 32, ByteOrder.BIG_ENDIAN),
    /** PowerPC (32-bit, little-endian). */
    PPC32LE(4, 32, ByteOrder.LITTLE_ENDIAN),
    /** PowerPC (64-bit, big-endian). */
    PPC64(8, 64, ByteOrder.BIG_ENDIAN),
    /** PowerPC (64-bit, little-endian). */
    PPC64LE(8, 64, ByteOrder.LITTLE_ENDIAN),
    /** RISC-V (32-bit, little-endian). */
    RISCV32(4, 32, ByteOrder.LITTLE_ENDIAN),
    /** RISC-V (64-bit, little-endian). */
    RISCV64(8, 64, ByteOrder.LITTLE_ENDIAN),
    /** MIPS (32-bit, big-endian). */
    MIPS(4, 32, ByteOrder.BIG_ENDIAN),
    /** MIPS (32-bit, little-endian). */
    MIPSEL(4, 32, ByteOrder.LITTLE_ENDIAN),
    /** MIPS (64-bit, big-endian). */
    MIPS64(8, 64, ByteOrder.BIG_ENDIAN),
    /** MIPS (64-bit, little-endian). */
    MIPS64EL(8, 64, ByteOrder.LITTLE_ENDIAN),
    /** SPARC (32-bit, big-endian). */
    SPARC(4, 32, ByteOrder.BIG_ENDIAN),
    /** SPARC V9 (64-bit, big-endian). */
    SPARC64(8, 64, ByteOrder.BIG_ENDIAN),
    /** IBM System/390 (32-bit, big-endian). */
    S390(4, 32, ByteOrder.BIG_ENDIAN),
    /** IBM z/Architecture (64-bit, big-endian). */
    S390X(8, 64, ByteOrder.BIG_ENDIAN),
    /** LoongArch (64-bit, little-endian). */
    LOONGARCH64(8, 64, ByteOrder.LITTLE_ENDIAN),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<MachineType> values = List.of(values());

    private final int pointerSize;
    private final int addressBits;
    private final ByteOrder byteOrder;

    MachineType(int pointerSize, int addressBits, ByteOrder byteOrder) {
        this.pointerSize = pointerSize;
        this.addressBits = addressBits;
        this.byteOrder = byteOrder;
    }

    /**
     * {@return the size of a pointer in bytes (4 or 8)}
     */
    public int pointerSize() {
        return pointerSize;
    }

    /**
     * {@return the address width in bits (32 or 64)}
     */
    public int addressBits() {
        return addressBits;
    }

    /**
     * {@return the native byte order of this architecture}
     */
    public ByteOrder byteOrder() {
        return byteOrder;
    }

    /**
     * {@return {@code true} if this is a 64-bit architecture}
     */
    public boolean is64Bit() {
        return addressBits == 64;
    }
}
