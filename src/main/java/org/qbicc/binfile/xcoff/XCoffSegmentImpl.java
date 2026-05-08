package org.qbicc.binfile.xcoff;

import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;

/**
 * Implementation of {@link XCoffSegment} that wraps an {@link XCoffSectionImpl} as a loadable segment.
 * <p>
 * XCOFF does not have separate segment structures like ELF.
 * Segments are derived from loadable sections (text, data).
 */
final class XCoffSegmentImpl implements XCoffSegment {
    private final XCoffBinaryFileImpl objectFile;
    private final XCoffSectionImpl section;

    XCoffSegmentImpl(XCoffBinaryFileImpl objectFile, XCoffSectionImpl section) {
        this.objectFile = objectFile;
        this.section = section;
    }

    static List<XCoffSegmentImpl> createSegments(XCoffBinaryFileImpl objectFile,
                                                  List<XCoffSectionImpl> sections) {
        List<XCoffSegmentImpl> segments = new ArrayList<>();
        for (XCoffSectionImpl sec : sections) {
            Set<XCoffSectionFlag> flags = sec.sectionFlags();
            if (flags.contains(XCoffSectionFlag.STYP_TEXT)
                    || flags.contains(XCoffSectionFlag.STYP_DATA)
                    || flags.contains(XCoffSectionFlag.STYP_BSS)) {
                segments.add(new XCoffSegmentImpl(objectFile, sec));
            }
        }
        return Collections.unmodifiableList(segments);
    }

    @Override
    public long fileOffset() {
        return section.fileOffset();
    }

    @Override
    public long fileSize() {
        return section.size();
    }

    @Override
    public OptionalLong virtualAddress() {
        return section.virtualAddress();
    }

    @Override
    public long memorySize() {
        return section.size();
    }

    @Override
    public int alignment() {
        return section.alignment();
    }

    @Override
    public boolean isReadable() {
        return true; // all loadable XCOFF sections are readable
    }

    @Override
    public boolean isWritable() {
        Set<XCoffSectionFlag> flags = section.sectionFlags();
        return flags.contains(XCoffSectionFlag.STYP_DATA)
                || flags.contains(XCoffSectionFlag.STYP_BSS);
    }

    @Override
    public boolean isExecutable() {
        return section.sectionFlags().contains(XCoffSectionFlag.STYP_TEXT);
    }

    @Override
    public MemorySegment data() {
        return section.data();
    }

    @Override
    public List<? extends Section> sections() {
        return List.of(section);
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    @Override
    public Set<XCoffSectionFlag> sectionFlags() {
        return section.sectionFlags();
    }
}
