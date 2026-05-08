package org.qbicc.binfile.macho;

/**
 * An unknown Mach-O CPU subtype, used when the subtype code does not match
 * any known architecture-specific CPU subtype.
 *
 * @param rawValue the raw CPU subtype code
 */
public record MachOUnknownCpuSubtype(int rawValue) implements MachOCpuSubtype {
}
