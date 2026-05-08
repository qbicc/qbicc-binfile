package org.qbicc.binfile.coff;

import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;

/**
 * Implementation of {@link CoffSegment} that wraps a {@link CoffSectionImpl} as a loadable segment.
 * <p>
 * COFF/PE does not have separate segment (program header) structures like ELF.
 * Segments are derived from sections that have memory-mapped characteristics
 * (readable, writable, or executable).
 */
final class CoffSegmentImpl implements CoffSegment {
    private final CoffBinaryFileImpl objectFile;
    private final CoffSectionImpl section;
    private final Set<CoffSectionFlag> sectionCharacteristics;

    CoffSegmentImpl(CoffBinaryFileImpl objectFile, CoffSectionImpl section) {
        this.objectFile = objectFile;
        this.section = section;
        this.sectionCharacteristics = section.characteristics();
    }

    static List<CoffSegmentImpl> createSegments(CoffBinaryFileImpl objectFile,
                                                 List<CoffSectionImpl> sections) {
        List<CoffSegmentImpl> segments = new ArrayList<>();
        for (CoffSectionImpl sec : sections) {
            Set<CoffSectionFlag> chars = sec.characteristics();
            if (chars.contains(CoffSectionFlag.IMAGE_SCN_MEM_READ)
                    || chars.contains(CoffSectionFlag.IMAGE_SCN_MEM_WRITE)
                    || chars.contains(CoffSectionFlag.IMAGE_SCN_MEM_EXECUTE)) {
                segments.add(new CoffSegmentImpl(objectFile, sec));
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
        // In PE images, virtualSize gives the in-memory size; in plain COFF objects, fall back to raw data size
        return section.virtualSize().orElse(section.size());
    }

    @Override
    public int alignment() {
        return section.alignment();
    }

    @Override
    public boolean isReadable() {
        return sectionCharacteristics.contains(CoffSectionFlag.IMAGE_SCN_MEM_READ);
    }

    @Override
    public boolean isWritable() {
        return sectionCharacteristics.contains(CoffSectionFlag.IMAGE_SCN_MEM_WRITE);
    }

    @Override
    public boolean isExecutable() {
        return sectionCharacteristics.contains(CoffSectionFlag.IMAGE_SCN_MEM_EXECUTE);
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
    public Set<CoffSectionFlag> characteristics() {
        return sectionCharacteristics;
    }
}
