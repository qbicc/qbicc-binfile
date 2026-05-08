package org.qbicc.binfile.elf;

import java.util.Set;

import org.qbicc.binfile.RawValued;

/**
 * Processor-specific flags from the ELF header.
 * <p>
 * Each permitted implementation represents flags for a specific processor architecture.
 */
public sealed interface ElfProcessorFlag extends RawValued
        permits ElfArmProcessorFlag, ElfRiscVProcessorFlag, ElfMipsProcessorFlag,
                ElfPpc64ProcessorFlag, ElfSparcProcessorFlag, ElfLoongArch64ProcessorFlag,
                ElfS390xProcessorFlag, ElfUnknownProcessorFlag {
    /**
     * {@return the raw integer value of this processor flag}
     */
    int rawValue();

    /**
     * Combine a set of processor flags into a raw integer value.
     *
     * @param flags the flags to combine
     * @return the combined raw value
     */
    static int toRawValue(Set<? extends ElfProcessorFlag> flags) {
        int result = 0;
        for (ElfProcessorFlag f : flags) {
            result |= f.rawValue();
        }
        return result;
    }
}
