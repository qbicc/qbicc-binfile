package org.qbicc.binfile.elf;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.RelocationType;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.Symbol;

/**
 * Implementation of {@link ElfRelocation} that parses ELF relocation entries from a {@link MemorySegment}.
 */
final class ElfRelocationImpl implements ElfRelocation {
    private final long offset;
    private final ElfSymbolImpl symbol;
    private final ElfRelocationType type;
    private final long addend;
    private final ElfSectionImpl section;

    ElfRelocationImpl(long offset, ElfSymbolImpl symbol, ElfRelocationType type,
                      long addend, ElfSectionImpl section) {
        this.offset = offset;
        this.symbol = symbol;
        this.type = type;
        this.addend = addend;
        this.section = section;
    }

    /**
     * Parse all relocation entries that target the given section.
     *
     * @param targetSection the section whose relocations are to be parsed
     * @param fileData the raw file data
     * @param is64 {@code true} for ELF64 format, {@code false} for ELF32
     * @param bo the byte order of the file
     * @param allSections all parsed sections (scanned for relocation sections)
     * @param allSymbols all parsed symbols (used to resolve symbol indices)
     * @return an unmodifiable list of parsed relocations
     */
    static List<ElfRelocationImpl> parseForSection(ElfSectionImpl targetSection,
                                                    MemorySegment fileData, boolean is64,
                                                    ByteOrder bo,
                                                    List<ElfSectionImpl> allSections,
                                                    List<ElfSymbolImpl> allSymbols) {
        ValueLayout.OfInt INT = ValueLayout.JAVA_INT_UNALIGNED.withOrder(bo);
        ValueLayout.OfLong LONG = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(bo);

        MachineType mt = targetSection.objectFile().machineType();
        List<ElfRelocationImpl> relocs = new ArrayList<>();
        for (ElfSectionImpl sec : allSections) {
            boolean isRela = sec.sectionType() == ElfSectionType.SHT_RELA;
            boolean isRel = sec.sectionType() == ElfSectionType.SHT_REL;
            if (!isRela && !isRel) continue;
            // The info field of a relocation section points to the target section
            if (sec.info() != targetSection.index) continue;
            long entSize = sec.entrySize().orElse(0);
            if (entSize == 0) continue;
            long numEntries = sec.size() / entSize;
            for (long i = 0; i < numEntries; i++) {
                long off = sec.fileOffset() + i * entSize;
                long rOffset;
                long rInfo;
                long rAddend = 0;
                if (is64) {
                    rOffset = fileData.get(LONG, off);
                    rInfo = fileData.get(LONG, off + 8);
                    if (isRela) {
                        rAddend = fileData.get(LONG, off + 16);
                    }
                } else {
                    rOffset = Integer.toUnsignedLong(fileData.get(INT, off));
                    rInfo = Integer.toUnsignedLong(fileData.get(INT, off + 4));
                    if (isRela) {
                        rAddend = fileData.get(INT, off + 8);
                    }
                }
                int symIdx;
                int typeVal;
                if (is64) {
                    symIdx = (int) (rInfo >>> 32);
                    typeVal = (int) (rInfo & 0xFFFFFFFFL);
                } else {
                    symIdx = (int) (rInfo >>> 8);
                    typeVal = (int) (rInfo & 0xFF);
                }
                ElfSymbolImpl sym = symIdx >= 0 && symIdx < allSymbols.size()
                        ? allSymbols.get(symIdx) : null;
                ElfRelocationType relocType = mapRelocationType(mt, typeVal);
                relocs.add(new ElfRelocationImpl(rOffset, sym, relocType, rAddend, targetSection));
            }
        }
        return Collections.unmodifiableList(relocs);
    }

    @Override
    public long offset() {
        return offset;
    }

    @Override
    public Symbol symbol() {
        return symbol;
    }

    @Override
    public RelocationType type() {
        return type;
    }

    @Override
    public long addend() {
        return addend;
    }

    @Override
    public Section section() {
        return section;
    }

    private static ElfRelocationType mapRelocationType(MachineType mt, int typeVal) {
        return switch (mt) {
            case X86_64 -> findInEnum(ElfX86_64RelocationType.values, typeVal);
            case X86 -> findInEnum(ElfX86RelocationType.values, typeVal);
            case AARCH64, AARCH64BE -> findInEnum(ElfAarch64RelocationType.values, typeVal);
            case ARM, ARMBE -> findInEnum(ElfArmRelocationType.values, typeVal);
            case PPC64, PPC64LE -> findInEnum(ElfPpc64RelocationType.values, typeVal);
            case PPC32, PPC32LE -> findInEnum(ElfPpc32RelocationType.values, typeVal);
            case RISCV32, RISCV64 -> findInEnum(ElfRiscVRelocationType.values, typeVal);
            case MIPS, MIPSEL, MIPS64, MIPS64EL -> findInEnum(ElfMipsRelocationType.values, typeVal);
            case S390, S390X -> findInEnum(ElfS390xRelocationType.values, typeVal);
            case SPARC, SPARC64 -> findInEnum(ElfSparcRelocationType.values, typeVal);
            case LOONGARCH64 -> findInEnum(ElfLoongArch64RelocationType.values, typeVal);
        };
    }

    private static <E extends ElfRelocationType> ElfRelocationType findInEnum(
            List<E> values, int code) {
        for (E e : values) {
            if (e.code() == code) return e;
        }
        return new ElfUnknownRelocationType(code);
    }
}
