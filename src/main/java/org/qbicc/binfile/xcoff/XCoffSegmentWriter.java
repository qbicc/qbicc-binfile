package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.SegmentWriter;

/**
 * A writer for producing a loadable segment within an XCOFF object file.
 */
public sealed interface XCoffSegmentWriter extends SegmentWriter permits XCoffSegmentWriterImpl {
}
