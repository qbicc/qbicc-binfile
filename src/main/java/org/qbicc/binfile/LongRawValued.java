package org.qbicc.binfile;

/**
 * An object that carries a raw long integer value corresponding to a binary file format constant.
 * <p>
 * This interface is implemented by enum types and records that represent constants
 * defined by binary file formats whose raw values require more than 32 bits.
 *
 * @see RawValued
 */
public interface LongRawValued {
    /**
     * {@return the raw long integer value of this constant}
     */
    long rawValue();
}
