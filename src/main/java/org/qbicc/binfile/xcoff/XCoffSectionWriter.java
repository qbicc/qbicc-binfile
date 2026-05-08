package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.SectionWriter;

/**
 * A writer for producing a single section within an XCOFF object file.
 */
public sealed interface XCoffSectionWriter extends SectionWriter permits XCoffSectionWriterImpl {
}
