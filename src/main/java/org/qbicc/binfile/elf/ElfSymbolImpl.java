package org.qbicc.binfile.elf;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;

/**
 * Implementation of {@link ElfSymbol} that parses ELF symbol table entries from a {@link MemorySegment}.
 */
final class ElfSymbolImpl implements ElfSymbol {
    private final ElfBinaryFileImpl objectFile;
    private final String name;
    private final long value;
    private final long size;
    private final SymbolBinding binding;
    private final SymbolType type;
    private final SymbolVisibility visibility;
    private final ElfSectionImpl section; // null if undefined/absolute

    ElfSymbolImpl(ElfBinaryFileImpl objectFile, String name, long value, long size,
                  SymbolBinding binding, SymbolType type, SymbolVisibility visibility,
                  ElfSectionImpl section) {
        this.objectFile = objectFile;
        this.name = name;
        this.value = value;
        this.size = size;
        this.binding = binding;
        this.type = type;
        this.visibility = visibility;
        this.section = section;
    }

    /**
     * Parse all symbols from the symbol table sections in the given ELF file data.
     *
     * @param objectFile the owning ELF object file
     * @param fileData the raw file data
     * @param is64 {@code true} for ELF64 format, {@code false} for ELF32
     * @param bo the byte order of the file
     * @param sections the parsed sections (used to locate symbol and string table sections)
     * @return an unmodifiable list of parsed symbols
     */
    static List<ElfSymbolImpl> parseFromSectionType(ElfBinaryFileImpl objectFile, MemorySegment fileData,
                                                    boolean is64, ByteOrder bo,
                                                    List<ElfSectionImpl> sections,
                                                    ElfSectionType sectionType) {
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(bo);
        ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(bo);
        ValueLayout.OfShort SHORT = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(bo);

        List<ElfSymbolImpl> allSymbols = new ArrayList<>();
        for (ElfSectionImpl sec : sections) {
            if (sec.sectionType() != sectionType) {
                continue;
            }
            parseSymbolSection(objectFile, fileData, is64, sections, sec, INT, LONG, SHORT, allSymbols);
        }
        return Collections.unmodifiableList(allSymbols);
    }

    static List<ElfSymbolImpl> parseAll(ElfBinaryFileImpl objectFile, MemorySegment fileData,
                                        boolean is64, ByteOrder bo,
                                        List<ElfSectionImpl> sections) {
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(bo);
        ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(bo);
        ValueLayout.OfShort SHORT = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(bo);

        List<ElfSymbolImpl> allSymbols = new ArrayList<>();
        for (ElfSectionImpl sec : sections) {
            if (sec.sectionType() != ElfSectionType.SHT_SYMTAB
                    && sec.sectionType() != ElfSectionType.SHT_DYNSYM) {
                continue;
            }
            parseSymbolSection(objectFile, fileData, is64, sections, sec, INT, LONG, SHORT, allSymbols);
        }
        return Collections.unmodifiableList(allSymbols);
    }

    private static void parseSymbolSection(ElfBinaryFileImpl objectFile, MemorySegment fileData,
                                           boolean is64, List<ElfSectionImpl> sections,
                                           ElfSectionImpl sec,
                                           ValueLayout.OfInt INT, ValueLayout.OfLong LONG,
                                           ValueLayout.OfShort SHORT,
                                           List<ElfSymbolImpl> out) {
        long entSize = sec.entrySize().orElse(0);
        if (entSize == 0) return;
        long numEntries = sec.size() / entSize;
        int strTabIdx = sec.link();
        MemorySegment strTab = MemorySegment.NULL;
        if (strTabIdx >= 0 && strTabIdx < sections.size()) {
            strTab = sections.get(strTabIdx).data();
        }
        for (long i = 0; i < numEntries; i++) {
            long off = sec.fileOffset() + i * entSize;
            int nameIdx;
            long value;
            long size;
            int infoByte;
            int otherByte;
            int sectionIndex;
            if (is64) {
                nameIdx = fileData.get(INT, off);
                infoByte = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 4));
                otherByte = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 5));
                sectionIndex = Short.toUnsignedInt(fileData.get(SHORT, off + 6));
                value = fileData.get(LONG, off + 8);
                size = fileData.get(LONG, off + 16);
            } else {
                nameIdx = fileData.get(INT, off);
                value = Integer.toUnsignedLong(fileData.get(INT, off + 4));
                size = Integer.toUnsignedLong(fileData.get(INT, off + 8));
                infoByte = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 12));
                otherByte = Byte.toUnsignedInt(fileData.get(ValueLayout.JAVA_BYTE, off + 13));
                sectionIndex = Short.toUnsignedInt(fileData.get(SHORT, off + 14));
            }
            String symName = !strTab.equals(MemorySegment.NULL)
                    ? strTab.getString(Integer.toUnsignedLong(nameIdx), StandardCharsets.UTF_8) : "";
            SymbolBinding binding = mapBinding(infoByte >> 4);
            SymbolType type = mapType(infoByte & 0xF);
            SymbolVisibility vis = mapVisibility(otherByte & 0x3);
            ElfSectionImpl symSection = null;
            if (sectionIndex > 0 && sectionIndex < 0xFF00 && sectionIndex < sections.size()) {
                symSection = sections.get(sectionIndex);
            }
            out.add(new ElfSymbolImpl(objectFile, symName, value, size,
                    binding, type, vis, symSection));
        }
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public long value() {
        return value;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public Section section() {
        return section;
    }

    @Override
    public SymbolBinding binding() {
        return binding;
    }

    @Override
    public SymbolType type() {
        return type;
    }

    @Override
    public SymbolVisibility visibility() {
        return visibility;
    }

    @Override
    public BinaryFile objectFile() {
        return objectFile;
    }

    private static SymbolBinding mapBinding(int val) {
        return switch (val) {
            case 1 -> SymbolBinding.GLOBAL;
            case 2 -> SymbolBinding.WEAK;
            default -> SymbolBinding.LOCAL;
        };
    }

    private static SymbolType mapType(int val) {
        return switch (val) {
            case 1 -> SymbolType.OBJECT;
            case 2 -> SymbolType.FUNCTION;
            case 3 -> SymbolType.SECTION;
            case 4 -> SymbolType.FILE;
            case 5 -> SymbolType.COMMON;
            case 6 -> SymbolType.TLS;
            default -> SymbolType.NONE;
        };
    }

    private static SymbolVisibility mapVisibility(int val) {
        return switch (val) {
            case 1 -> SymbolVisibility.INTERNAL;
            case 2 -> SymbolVisibility.HIDDEN;
            case 3 -> SymbolVisibility.PROTECTED;
            default -> SymbolVisibility.DEFAULT;
        };
    }
}
