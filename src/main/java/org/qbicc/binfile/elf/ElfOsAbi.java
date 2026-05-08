package org.qbicc.binfile.elf;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * ELF OS/ABI identification values from the ELF header.
 */
public enum ElfOsAbi implements RawValued {
    /** No OS/ABI specific extensions. */
    ELFOSABI_NONE(0),
    /** HP-UX. */
    ELFOSABI_HPUX(1),
    /** NetBSD. */
    ELFOSABI_NETBSD(2),
    /** GNU/Linux. */
    ELFOSABI_GNU(3),
    /** Sun Solaris. */
    ELFOSABI_SOLARIS(6),
    /** IBM AIX. */
    ELFOSABI_AIX(7),
    /** SGI IRIX. */
    ELFOSABI_IRIX(8),
    /** FreeBSD. */
    ELFOSABI_FREEBSD(9),
    /** Compaq TRU64 UNIX. */
    ELFOSABI_TRU64(10),
    /** Novell Modesto. */
    ELFOSABI_MODESTO(11),
    /** OpenBSD. */
    ELFOSABI_OPENBSD(12),
    /** ARM EABI. */
    ELFOSABI_ARM_AEABI(64),
    /** ARM. */
    ELFOSABI_ARM(97),
    /** Standalone (embedded) application. */
    ELFOSABI_STANDALONE(255),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<ElfOsAbi> values = List.of(values());

    private final int rawValue;

    ElfOsAbi(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw ELF header value for this OS/ABI constant}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up an OS/ABI constant by its raw value.
     *
     * @param rawValue the raw numeric value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static ElfOsAbi forRawValue(int rawValue, ElfOsAbi defaultValue) {
        return switch (rawValue) {
            case 0 -> ELFOSABI_NONE;
            case 1 -> ELFOSABI_HPUX;
            case 2 -> ELFOSABI_NETBSD;
            case 3 -> ELFOSABI_GNU;
            case 6 -> ELFOSABI_SOLARIS;
            case 7 -> ELFOSABI_AIX;
            case 8 -> ELFOSABI_IRIX;
            case 9 -> ELFOSABI_FREEBSD;
            case 10 -> ELFOSABI_TRU64;
            case 11 -> ELFOSABI_MODESTO;
            case 12 -> ELFOSABI_OPENBSD;
            case 64 -> ELFOSABI_ARM_AEABI;
            case 97 -> ELFOSABI_ARM;
            case 255 -> ELFOSABI_STANDALONE;
            default -> defaultValue;
        };
    }
}
