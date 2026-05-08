package org.qbicc.binfile.elf;

import org.qbicc.binfile.SectionWriter;

/**
 * A writer for producing sections within an ELF object file.
 * <p>
 * This interface extends {@link SectionWriter} for ELF-specific section writing.
 */
public sealed interface ElfSectionWriter extends SectionWriter permits ElfSectionWriterImpl {
}
