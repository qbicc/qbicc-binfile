package org.qbicc.binfile.coff;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Relocation;

/**
 * Implementation of {@link CoffSection} that parses section headers and data
 * from a COFF/PE object file.
 */
final class CoffSectionImpl implements CoffSection {
    private final CoffBinaryFileImpl objectFile;
    private final String name;
    private final long physicalAddressOrVirtualSize;
    private final long virtualAddress;
    private final long size;
    private final long fileOffset;
    private final long pointerToRelocations;
    private final int numberOfRelocations;
    private final int rawCharacteristics;
    private final Set<CoffSectionFlag> characteristics;
    private final int sectionNumber; // 1-based
    private final MemorySegment data;
    private volatile List<CoffRelocationImpl> relocations;

    CoffSectionImpl(CoffBinaryFileImpl objectFile, int sectionNumber, String name,
                    long physicalAddressOrVirtualSize, long virtualAddress, long size, long fileOffset,
                    long pointerToRelocations, int numberOfRelocations,
                    int characteristics, MemorySegment sectionData) {
        this.objectFile = objectFile;
        this.sectionNumber = sectionNumber;
        this.name = name;
        this.physicalAddressOrVirtualSize = physicalAddressOrVirtualSize;
        this.virtualAddress = virtualAddress;
        this.size = size;
        this.fileOffset = fileOffset;
        this.pointerToRelocations = pointerToRelocations;
        this.numberOfRelocations = numberOfRelocations;
        this.rawCharacteristics = characteristics;
        this.characteristics = CoffSectionFlag.fromRawValue(characteristics);
        this.data = sectionData;
    }

    /**
     * Parse all section headers from the COFF file data.
     *
     * @param objectFile the parent object file
     * @param fileData the raw file data
     * @param sectionHeaderOffset the byte offset of the first section header
     * @param sectionCount the number of sections to parse
     * @return an unmodifiable list of parsed sections
     */
    static List<CoffSectionImpl> parseAll(CoffBinaryFileImpl objectFile, MemorySegment fileData,
                                           long sectionHeaderOffset, int sectionCount) {
        if (sectionCount == 0) {
            return List.of();
        }
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(java.nio.ByteOrder.LITTLE_ENDIAN);
        ValueLayout.OfShort SHORT = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(java.nio.ByteOrder.LITTLE_ENDIAN);

        // String table for long section names (names starting with '/')
        long symTabPtr = objectFile.pointerToSymbolTable();
        int numSymbols = objectFile.numberOfSymbols();
        MemorySegment stringTable = MemorySegment.NULL;
        if (symTabPtr > 0 && numSymbols >= 0) {
            long stringTableOffset = symTabPtr + (long) numSymbols * 18;
            if (stringTableOffset + 4 <= fileData.byteSize()) {
                int stringTableSize = fileData.get(INT, stringTableOffset);
                if (stringTableSize > 4 && stringTableOffset + stringTableSize <= fileData.byteSize()) {
                    stringTable = fileData.asSlice(stringTableOffset, stringTableSize);
                }
            }
        }

        List<CoffSectionImpl> sections = new ArrayList<>(sectionCount);
        for (int i = 0; i < sectionCount; i++) {
            long off = sectionHeaderOffset + (long) i * 40;
            // Name: 8 bytes
            String sName = readSectionName(fileData, off, stringTable);
            long virtSize = Integer.toUnsignedLong(fileData.get(INT, off + 8));
            long virtAddr = Integer.toUnsignedLong(fileData.get(INT, off + 12));
            long rawDataSize = Integer.toUnsignedLong(fileData.get(INT, off + 16));
            long rawDataPtr = Integer.toUnsignedLong(fileData.get(INT, off + 20));
            long relPtr = Integer.toUnsignedLong(fileData.get(INT, off + 24));
            // PointerToLinenumbers at off + 28 (ignored)
            int numRel = Short.toUnsignedInt(fileData.get(SHORT, off + 32));
            // NumberOfLinenumbers at off + 34 (ignored)
            int chars = fileData.get(INT, off + 36);

            MemorySegment secData;
            if (rawDataSize == 0 || rawDataPtr == 0) {
                secData = MemorySegment.NULL;
            } else {
                // For PE files, VirtualSize may be smaller than SizeOfRawData
                // (SizeOfRawData is file-aligned). Use the smaller of the two for data.
                long dataSize = rawDataSize;
                if (virtSize > 0 && virtSize < rawDataSize) {
                    dataSize = virtSize;
                }
                secData = fileData.asSlice(rawDataPtr, dataSize);
            }

            sections.add(new CoffSectionImpl(objectFile, i + 1, sName, virtSize, virtAddr,
                    rawDataSize, rawDataPtr, relPtr, numRel, chars, secData));
        }
        return Collections.unmodifiableList(sections);
    }

    /**
     * Parse the relocation entries for this section.
     *
     * @param fileData the raw file data
     * @param allSymbols the list of all parsed symbols in the object file
     */
    void parseRelocations(MemorySegment fileData, List<CoffSymbolImpl> allSymbols) {
        List<CoffRelocationImpl> relocs = this.relocations;
        if (relocs != null) return;

        if (numberOfRelocations == 0 || pointerToRelocations == 0) {
            this.relocations = List.of();
            return;
        }

        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(java.nio.ByteOrder.LITTLE_ENDIAN);
        ValueLayout.OfShort SHORT = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(java.nio.ByteOrder.LITTLE_ENDIAN);

        MachineType mt = objectFile.machineType();
        List<CoffRelocationImpl> result = new ArrayList<>(numberOfRelocations);
        for (int i = 0; i < numberOfRelocations; i++) {
            long off = pointerToRelocations + (long) i * 10;
            long rVirtualAddress = Integer.toUnsignedLong(fileData.get(INT, off));
            int symIdx = fileData.get(INT, off + 4);
            int typeVal = Short.toUnsignedInt(fileData.get(SHORT, off + 8));

            CoffSymbolImpl sym = symIdx >= 0 && symIdx < allSymbols.size()
                    ? allSymbols.get(symIdx) : null;
            CoffRelocationType relocType = mapRelocationType(mt, typeVal);
            result.add(new CoffRelocationImpl(rVirtualAddress, sym, relocType, this));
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
        // COFF section alignment is encoded in characteristics bits 20-23
        // Value 0 means default (no alignment specified), 1 = 1 byte, 2 = 2 bytes, etc.
        int alignBits = (rawCharacteristics >> 20) & 0xF;
        if (alignBits == 0) {
            return 1;
        }
        return 1 << (alignBits - 1);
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
    public CoffRelocationImpl relocation(int index) {
        List<CoffRelocationImpl> r = relocations;
        if (r == null) {
            throw new IndexOutOfBoundsException(index);
        }
        return r.get(index);
    }

    @Override
    public List<? extends Relocation> relocations() {
        List<CoffRelocationImpl> r = relocations;
        if (r == null) {
            return List.of();
        }
        return r;
    }

    @Override
    public boolean isExecutable() {
        return characteristics.contains(CoffSectionFlag.IMAGE_SCN_CNT_CODE)
                || characteristics.contains(CoffSectionFlag.IMAGE_SCN_MEM_EXECUTE);
    }

    @Override
    public boolean isWritable() {
        return characteristics.contains(CoffSectionFlag.IMAGE_SCN_MEM_WRITE);
    }

    @Override
    public boolean isNoBits() {
        return characteristics.contains(CoffSectionFlag.IMAGE_SCN_CNT_UNINITIALIZED_DATA);
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    @Override
    public OptionalLong virtualSize() {
        return objectFile.isPE() ? OptionalLong.of(physicalAddressOrVirtualSize) : OptionalLong.empty();
    }

    @Override
    public OptionalLong physicalAddress() {
        return objectFile.isPE() ? OptionalLong.empty() : OptionalLong.of(physicalAddressOrVirtualSize);
    }

    long physicalAddressOrVirtualSize() {
        return physicalAddressOrVirtualSize;
    }

    @Override
    public OptionalLong virtualAddress() {
        return OptionalLong.of(virtualAddress);
    }

    @Override
    public int sectionNumber() {
        return sectionNumber;
    }

    @Override
    public Set<CoffSectionFlag> characteristics() {
        return characteristics;
    }

    private static String readSectionName(MemorySegment fileData, long headerOffset,
                                          MemorySegment stringTable) {
        // Read 8 bytes of name
        byte[] nameBytes = new byte[8];
        for (int j = 0; j < 8; j++) {
            nameBytes[j] = fileData.get(ValueLayout.JAVA_BYTE, headerOffset + j);
        }
        // If name starts with '/', it's an offset into the string table
        if (nameBytes[0] == '/' && !stringTable.equals(MemorySegment.NULL)) {
            // Parse decimal offset from bytes 1..7
            StringBuilder sb = new StringBuilder();
            for (int j = 1; j < 8; j++) {
                if (nameBytes[j] == 0 || nameBytes[j] == ' ') break;
                sb.append((char) nameBytes[j]);
            }
            try {
                long strOff = Long.parseLong(sb.toString());
                return stringTable.getString(strOff, StandardCharsets.UTF_8);
            } catch (NumberFormatException e) {
                // Fall through to regular name
            }
        }
        // Regular null-terminated or space-padded name
        int len = 0;
        for (int j = 0; j < 8; j++) {
            if (nameBytes[j] == 0) break;
            len++;
        }
        return new String(nameBytes, 0, len);
    }


    private static CoffRelocationType mapRelocationType(MachineType mt, int typeVal) {
        return switch (mt) {
            case X86_64 -> findInEnum(CoffAmd64RelocationType.values, typeVal);
            case X86 -> findInEnum(CoffI386RelocationType.values, typeVal);
            case AARCH64 -> findInEnum(CoffArm64RelocationType.values, typeVal);
            case ARM -> findInEnum(CoffArmRelocationType.values, typeVal);
            default -> new CoffUnknownRelocationType(typeVal);
        };
    }

    private static <E extends CoffRelocationType> CoffRelocationType findInEnum(
            List<E> values, int code) {
        for (E e : values) {
            if (e.code() == code) return e;
        }
        return new CoffUnknownRelocationType(code);
    }
}
