package org.qbicc.binfile.elf;

/**
 * An unknown ELF processor flag, used for architectures without specific flag definitions
 * or when the raw value doesn't match any known flag.
 *
 * @param rawValue the raw flag value from the ELF header
 */
public record ElfUnknownProcessorFlag(int rawValue) implements ElfProcessorFlag {
}
