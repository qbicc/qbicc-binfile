package org.qbicc.binfile.elf;

import java.util.Optional;

/**
 * Implementation of {@link ElfDynamicEntry}.
 */
final class ElfDynamicEntryImpl implements ElfDynamicEntry {
    private final ElfDynamicTag tag;
    private final long value;
    private final String stringValue;

    ElfDynamicEntryImpl(ElfDynamicTag tag, long value, String stringValue) {
        this.tag = tag;
        this.value = value;
        this.stringValue = stringValue;
    }

    @Override
    public ElfDynamicTag tag() {
        return tag;
    }

    @Override
    public long value() {
        return value;
    }

    @Override
    public Optional<String> stringValue() {
        return Optional.ofNullable(stringValue);
    }

    @Override
    public String toString() {
        if (stringValue != null) {
            return tag + "(" + stringValue + ")";
        }
        return tag + "(0x" + Long.toHexString(value) + ")";
    }
}
