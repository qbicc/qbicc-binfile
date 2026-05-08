package org.qbicc.binfile.coff;

import org.qbicc.binfile.SegmentWriter;

/**
 * A writer for producing a loadable segment within a COFF object file.
 */
public sealed interface CoffSegmentWriter extends SegmentWriter permits CoffSegmentWriterImpl {
}
