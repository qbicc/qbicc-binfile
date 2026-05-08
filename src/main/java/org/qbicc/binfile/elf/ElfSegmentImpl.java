package org.qbicc.binfile.elf;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;

/**
 * Implementation of {@link ElfSegment} that parses ELF program header entries from a {@link MemorySegment}.
 */
final class ElfSegmentImpl implements ElfSegment {
    private final ElfBinaryFileImpl objectFile;
    private final ElfSegmentType segmentType;
    private final long fileOffset;
    private final long fileSize;
    private final long virtualAddress;
    private final long physicalAddress;
    private final long memorySize;
    private final Set<ElfSegmentFlag> elfFlags;
    private final long alignment;
    private final MemorySegment data;
    private final List<ElfSectionImpl> containedSections;

    ElfSegmentImpl(ElfBinaryFileImpl objectFile, ElfSegmentType segmentType,
                   long fileOffset, long fileSize, long virtualAddress, long physicalAddress,
                   long memorySize, int elfFlags, long alignment, MemorySegment data,
                   List<ElfSectionImpl> containedSections) {
        this.objectFile = objectFile;
        this.segmentType = segmentType;
        this.fileOffset = fileOffset;
        this.fileSize = fileSize;
        this.virtualAddress = virtualAddress;
        this.physicalAddress = physicalAddress;
        this.memorySize = memorySize;
        this.elfFlags = ElfSegmentFlag.fromRawValue(elfFlags);
        this.alignment = alignment;
        this.data = data;
        this.containedSections = containedSections;
    }

    /**
     * Parse all program header (segment) entries from the given ELF file data.
     *
     * @param objectFile the owning ELF object file
     * @param fileData the raw file data
     * @param is64 {@code true} for ELF64 format, {@code false} for ELF32
     * @param bo the byte order of the file
     * @param phOff the file offset of the program header table
     * @param phEntSize the size of each program header entry
     * @param phNum the number of program header entries
     * @param allSections all parsed sections (used to determine which sections fall within each segment)
     * @return an unmodifiable list of parsed segments
     */
    static List<ElfSegmentImpl> parseAll(ElfBinaryFileImpl objectFile, MemorySegment fileData,
                                          boolean is64, ByteOrder bo, long phOff,
                                          int phEntSize, int phNum,
                                          List<ElfSectionImpl> allSections) {
        if (phNum == 0 || phOff == 0) {
            return List.of();
        }
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(bo);
        ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(bo);

        List<ElfSegmentImpl> segments = new ArrayList<>(phNum);
        for (int i = 0; i < phNum; i++) {
            long off = phOff + (long) i * phEntSize;
            int typeVal = fileData.get(INT, off);
            long offset;
            long vaddr;
            long paddr;
            long filesz;
            long memsz;
            int flags;
            long align;
            if (is64) {
                flags = fileData.get(INT, off + 4);
                offset = fileData.get(LONG, off + 8);
                vaddr = fileData.get(LONG, off + 16);
                paddr = fileData.get(LONG, off + 24);
                filesz = fileData.get(LONG, off + 32);
                memsz = fileData.get(LONG, off + 40);
                align = fileData.get(LONG, off + 48);
            } else {
                offset = Integer.toUnsignedLong(fileData.get(INT, off + 4));
                vaddr = Integer.toUnsignedLong(fileData.get(INT, off + 8));
                paddr = Integer.toUnsignedLong(fileData.get(INT, off + 12));
                filesz = Integer.toUnsignedLong(fileData.get(INT, off + 16));
                memsz = Integer.toUnsignedLong(fileData.get(INT, off + 20));
                flags = fileData.get(INT, off + 24);
                align = Integer.toUnsignedLong(fileData.get(INT, off + 28));
            }
            ElfSegmentType segType = findSegmentType(typeVal);
            MemorySegment segData = filesz > 0 ? fileData.asSlice(offset, filesz) : MemorySegment.NULL;

            // Find sections within this segment
            List<ElfSectionImpl> contained = new ArrayList<>();
            for (ElfSectionImpl sec : allSections) {
                if (sec.sectionType() == ElfSectionType.SHT_NULL) continue;
                long secStart = sec.fileOffset();
                long secEnd = secStart + sec.size();
                if (secStart >= offset && secEnd <= offset + filesz) {
                    contained.add(sec);
                }
            }
            segments.add(new ElfSegmentImpl(objectFile, segType, offset, filesz, vaddr, paddr,
                    memsz, flags, align, segData, Collections.unmodifiableList(contained)));
        }
        return Collections.unmodifiableList(segments);
    }

    @Override
    public ElfSegmentType segmentType() {
        return segmentType;
    }

    @Override
    public long physicalAddress() {
        return physicalAddress;
    }

    @Override
    public Set<ElfSegmentFlag> elfFlags() {
        return elfFlags;
    }

    @Override
    public long fileOffset() {
        return fileOffset;
    }

    @Override
    public long fileSize() {
        return fileSize;
    }

    @Override
    public OptionalLong virtualAddress() {
        return OptionalLong.of(virtualAddress);
    }

    @Override
    public long memorySize() {
        return memorySize;
    }

    @Override
    public int alignment() {
        return (int) Math.min(alignment, Integer.MAX_VALUE);
    }

    @Override
    public boolean isReadable() {
        return elfFlags.contains(ElfSegmentFlag.PF_R);
    }

    @Override
    public boolean isWritable() {
        return elfFlags.contains(ElfSegmentFlag.PF_W);
    }

    @Override
    public boolean isExecutable() {
        return elfFlags.contains(ElfSegmentFlag.PF_X);
    }

    @Override
    public MemorySegment data() {
        return data;
    }

    @Override
    public List<? extends Section> sections() {
        return containedSections;
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    private static ElfSegmentType findSegmentType(int val) {
        return ElfSegmentType.forRawValue(val, ElfSegmentType.PT_NULL);
    }
}
