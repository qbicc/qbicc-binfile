package org.qbicc.binfile.coff;

import org.qbicc.binfile.SectionWriter;

/**
 * A writer for producing a single section within a COFF object file.
 */
public sealed interface CoffSectionWriter extends SectionWriter permits CoffSectionWriterImpl {
}
