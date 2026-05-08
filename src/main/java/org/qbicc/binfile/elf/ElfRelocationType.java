package org.qbicc.binfile.elf;

import org.qbicc.binfile.RelocationType;

/**
 * A relocation type specific to the ELF object file format.
 * <p>
 * Each permitted implementation represents relocation types for a specific processor architecture.
 */
public sealed interface ElfRelocationType extends RelocationType
        permits ElfX86_64RelocationType, ElfX86RelocationType, ElfAarch64RelocationType, ElfArmRelocationType,
                ElfPpc64RelocationType, ElfPpc32RelocationType, ElfRiscVRelocationType, ElfMipsRelocationType,
                ElfS390xRelocationType, ElfSparcRelocationType, ElfLoongArch64RelocationType,
                ElfUnknownRelocationType {
}
