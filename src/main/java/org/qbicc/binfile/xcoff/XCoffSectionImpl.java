package org.qbicc.binfile.xcoff;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Relocation;

/**
 * Implementation of {@link XCoffSection} that parses section headers and data
 * from an XCOFF object file.
 */
final class XCoffSectionImpl implements XCoffSection {
    private static final ValueLayout.OfShort SHORT_BE = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);
    private static final ValueLayout.OfInt INT_BE = ValueLayout.JAVA_INT_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);
    private static final ValueLayout.OfLong LONG_BE = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);

    private final XCoffBinaryFileImpl objectFile;
    private final String name;
    private final long physicalAddress;
    private final long virtualAddress;
    private final long size;
    private final long fileOffset;
    private final long pointerToRelocations;
    private final int numberOfRelocations;
    private final Set<XCoffSectionFlag> sectionFlags; // s_flags
    private final int sectionNumber; // 1-based
    private final MemorySegment data;
    private volatile List<XCoffRelocationImpl> relocations;

    XCoffSectionImpl(XCoffBinaryFileImpl objectFile, int sectionNumber, String name,
                     long physicalAddress, long virtualAddress, long size, long fileOffset,
                     long pointerToRelocations, int numberOfRelocations,
                     int sectionType, MemorySegment sectionData) {
        this.objectFile = objectFile;
        this.sectionNumber = sectionNumber;
        this.name = name;
        this.physicalAddress = physicalAddress;
        this.virtualAddress = virtualAddress;
        this.size = size;
        this.fileOffset = fileOffset;
        this.pointerToRelocations = pointerToRelocations;
        this.numberOfRelocations = numberOfRelocations;
        this.sectionFlags = XCoffSectionFlag.fromRawValue(sectionType);
        this.data = sectionData;
    }

    /**
     * Parse all section headers from the XCOFF file data (32-bit).
     */
    static List<XCoffSectionImpl> parseAll32(XCoffBinaryFileImpl objectFile, MemorySegment fileData,
                                              long sectionHeaderOffset, int sectionCount) {
        if (sectionCount == 0) {
            return List.of();
        }
        List<XCoffSectionImpl> sections = new ArrayList<>(sectionCount);
        for (int i = 0; i < sectionCount; i++) {
            long off = sectionHeaderOffset + (long) i * 40;
            String sName = readSectionName(fileData, off);
            long physAddr = Integer.toUnsignedLong(fileData.get(INT_BE, off + 8));
            long virtAddr = Integer.toUnsignedLong(fileData.get(INT_BE, off + 12));
            long rawDataSize = Integer.toUnsignedLong(fileData.get(INT_BE, off + 16));
            long rawDataPtr = Integer.toUnsignedLong(fileData.get(INT_BE, off + 20));
            long relPtr = Integer.toUnsignedLong(fileData.get(INT_BE, off + 24));
            // PointerToLinenumbers at off + 28 (ignored)
            int numRel = Short.toUnsignedInt(fileData.get(SHORT_BE, off + 32));
            // NumberOfLinenumbers at off + 34 (ignored)
            int flags = fileData.get(INT_BE, off + 36);

            MemorySegment secData;
            if (rawDataSize == 0 || rawDataPtr == 0) {
                secData = MemorySegment.NULL;
            } else {
                secData = fileData.asSlice(rawDataPtr, rawDataSize);
            }

            sections.add(new XCoffSectionImpl(objectFile, i + 1, sName, physAddr, virtAddr,
                    rawDataSize, rawDataPtr, relPtr, numRel, flags, secData));
        }
        return Collections.unmodifiableList(sections);
    }

    /**
     * Parse all section headers from the XCOFF file data (64-bit).
     */
    static List<XCoffSectionImpl> parseAll64(XCoffBinaryFileImpl objectFile, MemorySegment fileData,
                                              long sectionHeaderOffset, int sectionCount) {
        if (sectionCount == 0) {
            return List.of();
        }
        List<XCoffSectionImpl> sections = new ArrayList<>(sectionCount);
        for (int i = 0; i < sectionCount; i++) {
            long off = sectionHeaderOffset + (long) i * 72;
            String sName = readSectionName(fileData, off);
            long physAddr = fileData.get(LONG_BE, off + 8);
            long virtAddr = fileData.get(LONG_BE, off + 16);
            long rawDataSize = fileData.get(LONG_BE, off + 24);
            long rawDataPtr = fileData.get(LONG_BE, off + 32);
            long relPtr = fileData.get(LONG_BE, off + 40);
            // PointerToLinenumbers at off + 48 (ignored, 8 bytes)
            int numRel = fileData.get(INT_BE, off + 56);
            // NumberOfLinenumbers at off + 60 (ignored, 4 bytes)
            int flags = fileData.get(INT_BE, off + 64);
            // padding at off + 68 (4 bytes)

            MemorySegment secData;
            if (rawDataSize == 0 || rawDataPtr == 0) {
                secData = MemorySegment.NULL;
            } else {
                secData = fileData.asSlice(rawDataPtr, rawDataSize);
            }

            sections.add(new XCoffSectionImpl(objectFile, i + 1, sName, physAddr, virtAddr,
                    rawDataSize, rawDataPtr, relPtr, numRel, flags, secData));
        }
        return Collections.unmodifiableList(sections);
    }

    /**
     * Parse the relocation entries for this section (32-bit format).
     */
    void parseRelocations32(MemorySegment fileData, List<XCoffSymbolImpl> allSymbols) {
        List<XCoffRelocationImpl> relocs = this.relocations;
        if (relocs != null) return;

        if (numberOfRelocations == 0 || pointerToRelocations == 0) {
            this.relocations = List.of();
            return;
        }

        List<XCoffRelocationImpl> result = new ArrayList<>(numberOfRelocations);
        for (int i = 0; i < numberOfRelocations; i++) {
            long off = pointerToRelocations + (long) i * 10;
            long rVirtualAddress = Integer.toUnsignedLong(fileData.get(INT_BE, off));
            int symIdx = fileData.get(INT_BE, off + 4);
            int rSize = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 8));
            int typeVal = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 9));

            XCoffSymbolImpl sym = symIdx >= 0 && symIdx < allSymbols.size()
                    ? allSymbols.get(symIdx) : null;
            XCoffRelocationType relocType = findRelocationType(typeVal);
            result.add(new XCoffRelocationImpl(rVirtualAddress, sym, relocType, rSize, this));
        }
        this.relocations = Collections.unmodifiableList(result);
    }

    /**
     * Parse the relocation entries for this section (64-bit format).
     */
    void parseRelocations64(MemorySegment fileData, List<XCoffSymbolImpl> allSymbols) {
        List<XCoffRelocationImpl> relocs = this.relocations;
        if (relocs != null) return;

        if (numberOfRelocations == 0 || pointerToRelocations == 0) {
            this.relocations = List.of();
            return;
        }

        List<XCoffRelocationImpl> result = new ArrayList<>(numberOfRelocations);
        for (int i = 0; i < numberOfRelocations; i++) {
            long off = pointerToRelocations + (long) i * 14;
            long rVirtualAddress = fileData.get(LONG_BE, off);
            int symIdx = fileData.get(INT_BE, off + 8);
            int rSize = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 12));
            int typeVal = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 13));

            XCoffSymbolImpl sym = symIdx >= 0 && symIdx < allSymbols.size()
                    ? allSymbols.get(symIdx) : null;
            XCoffRelocationType relocType = findRelocationType(typeVal);
            result.add(new XCoffRelocationImpl(rVirtualAddress, sym, relocType, rSize, this));
        }
        this.relocations = Collections.unmodifiableList(result);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public int alignment() {
        // XCOFF does not encode section alignment in the header; default to 4
        return 4;
    }

    @Override
    public long fileOffset() {
        return fileOffset;
    }

    @Override
    public MemorySegment data() {
        return data;
    }

    @Override
    public int relocationCount() {
        return relocations().size();
    }

    @Override
    public XCoffRelocationImpl relocation(int index) {
        List<XCoffRelocationImpl> r = relocations;
        if (r == null) {
            throw new IndexOutOfBoundsException(index);
        }
        return r.get(index);
    }

    @Override
    public List<? extends Relocation> relocations() {
        List<XCoffRelocationImpl> r = relocations;
        if (r == null) {
            return List.of();
        }
        return r;
    }

    @Override
    public boolean isExecutable() {
        return sectionFlags.contains(XCoffSectionFlag.STYP_TEXT);
    }

    @Override
    public boolean isWritable() {
        return sectionFlags.contains(XCoffSectionFlag.STYP_DATA)
                || sectionFlags.contains(XCoffSectionFlag.STYP_BSS);
    }

    @Override
    public boolean isNoBits() {
        return sectionFlags.contains(XCoffSectionFlag.STYP_BSS);
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    @Override
    public OptionalLong physicalAddress() {
        return physicalAddress != 0 ? OptionalLong.of(physicalAddress) : OptionalLong.empty();
    }

    @Override
    public OptionalLong virtualAddress() {
        return OptionalLong.of(virtualAddress);
    }

    @Override
    public Set<XCoffSectionFlag> sectionFlags() {
        return sectionFlags;
    }

    @Override
    public int sectionNumber() {
        return sectionNumber;
    }

    private static String readSectionName(MemorySegment fileData, long headerOffset) {
        byte[] nameBytes = new byte[8];
        for (int j = 0; j < 8; j++) {
            nameBytes[j] = fileData.get(ValueLayout.JAVA_BYTE, headerOffset + j);
        }
        int len = 0;
        for (int j = 0; j < 8; j++) {
            if (nameBytes[j] == 0) break;
            len++;
        }
        return new String(nameBytes, 0, len);
    }


    private static XCoffRelocationType findRelocationType(int typeVal) {
        for (XCoffPpcRelocationType rt : XCoffPpcRelocationType.values) {
            if (rt.code() == typeVal) return rt;
        }
        return new XCoffUnknownRelocationType(typeVal);
    }
}
