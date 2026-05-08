package org.qbicc.binfile;

/**
 * An object that carries a raw integer value corresponding to a binary file format constant.
 * <p>
 * This interface is implemented by enum types and records that represent constants
 * defined by binary file formats such as ELF, Mach-O, COFF, and XCOFF.
 */
public interface RawValued {
    /**
     * {@return the raw integer value of this constant}
     */
    int rawValue();
}
