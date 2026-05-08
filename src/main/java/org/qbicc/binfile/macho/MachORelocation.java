package org.qbicc.binfile.macho;

import org.qbicc.binfile.Relocation;

/**
 * A relocation entry within a Mach-O object file.
 * <p>
 * This interface extends {@link Relocation} with Mach-O-specific relocation attributes
 * such as PC-relativity, encoded length, and extern flag.
 */
public sealed interface MachORelocation extends Relocation permits MachORelocationImpl {
    /**
     * {@return {@code true} if this relocation is PC-relative}
     */
    boolean isPcRelative();

    /**
     * {@return the encoded length of the relocation (0=byte, 1=short, 2=int, 3=long)}
     */
    int length();

    /**
     * {@return {@code true} if this relocation references an external symbol rather than a section}
     */
    boolean isExtern();
}
