package org.qbicc.binfile.coff;

import org.qbicc.binfile.Relocation;

/**
 * A relocation entry within a COFF/PE object file.
 */
public sealed interface CoffRelocation extends Relocation permits CoffRelocationImpl {
}
