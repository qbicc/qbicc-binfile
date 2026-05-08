package org.qbicc.binfile.macho;

import org.qbicc.binfile.SectionWriter;

/**
 * A writer for producing sections within a Mach-O object file.
 */
public sealed interface MachOSectionWriter extends SectionWriter permits MachOSectionWriterImpl {
}
