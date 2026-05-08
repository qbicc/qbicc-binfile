package org.qbicc.binfile;

import java.util.Objects;

/**
 * A lightweight position marker within a section being written.
 * <p>
 * Markers are created via {@link SectionWriter#mark()} and capture the
 * section and byte offset at the time of creation. They are used to
 * identify locations for fixups and relocations.
 */
public final class Marker {
    private final SectionWriter section;
    private final long offset;

    /**
     * Construct a new marker.
     *
     * @param section the section writer this marker belongs to
     * @param offset the byte offset within the section
     */
    public Marker(SectionWriter section, long offset) {
        this.section = Objects.requireNonNull(section, "section");
        this.offset = offset;
    }

    /**
     * {@return the section writer this marker belongs to}
     */
    public SectionWriter section() {
        return section;
    }

    /**
     * {@return the byte offset within the section}
     */
    public long offset() {
        return offset;
    }
}
