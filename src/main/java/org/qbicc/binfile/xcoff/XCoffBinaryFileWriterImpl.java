package org.qbicc.binfile.xcoff;

import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import io.smallrye.common.io.BufferedFile;
import io.smallrye.common.io.ByteOrderOption;
import io.smallrye.common.io.Files2;
import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.Marker;
import org.qbicc.binfile.BinaryFileFormat;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.SegmentFlag;
import org.qbicc.binfile.SegmentWriter;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolRef;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;

/**
 * Implementation of {@link XCoffBinaryFileWriter} that writes XCOFF object files
 * using a {@link BufferedFile}.
 */
final class XCoffBinaryFileWriterImpl implements XCoffBinaryFileWriter {
    private final MachineType machineType;
    private final BinaryFileType fileType;
    private final boolean is64Bit;
    final BufferedFile bfw;
    private final List<XCoffSectionWriterImpl> sectionWriters = new ArrayList<>();
    private final List<XCoffSegmentWriterImpl> segmentWriters = new ArrayList<>();
    private final List<SymbolEntry> symbols = new ArrayList<>();
    private final List<String> neededLibraries = new ArrayList<>();
    private long entryPoint;
    private String interpreterPath;
    private String soname;
    private boolean closed;

    // File header sizes
    private static final int HEADER_SIZE_32 = 20;
    private static final int HEADER_SIZE_64 = 24;
    // Section header sizes
    private static final int SECTION_HEADER_SIZE_32 = 40;
    private static final int SECTION_HEADER_SIZE_64 = 72;

    record SymbolEntry(String name, Marker location, SymbolBinding binding, SymbolType type, boolean undefined) {
    }

    public XCoffBinaryFileWriterImpl(Path outputPath, MachineType machineType, BinaryFileType fileType) throws IOException {
        Objects.requireNonNull(outputPath, "outputPath");
        this.machineType = Objects.requireNonNull(machineType, "machineType");
        this.fileType = Objects.requireNonNull(fileType, "fileType");
        this.is64Bit = machineType.is64Bit();
        this.bfw = Files2.openBuffered(outputPath,
                StandardOpenOption.READ, StandardOpenOption.WRITE, StandardOpenOption.CREATE,
                ByteOrderOption.of(ByteOrder.BIG_ENDIAN));
        int headerSize = is64Bit ? HEADER_SIZE_64 : HEADER_SIZE_32;
        bfw.setLength(headerSize);
        bfw.seek(headerSize);
    }

    @Override
    public BinaryFileFormat format() {
        return BinaryFileFormat.XCOFF;
    }

    @Override
    public MachineType machineType() {
        return machineType;
    }

    @Override
    public BinaryFileType fileType() {
        return fileType;
    }

    @Override
    public ByteOrder byteOrder() {
        return ByteOrder.BIG_ENDIAN;
    }

    @Override
    public void entryPoint(long address) {
        this.entryPoint = address;
    }

    @Override
    public void interpreterPath(String path) {
        this.interpreterPath = Objects.requireNonNull(path, "path");
    }

    @Override
    public void addNeededLibrary(String name) {
        neededLibraries.add(Objects.requireNonNull(name, "name"));
    }

    @Override
    public void soname(String name) {
        this.soname = Objects.requireNonNull(name, "name");
    }

    @Override
    public SymbolRef addSymbol(String name, Marker location, SymbolBinding binding, SymbolType type,
                               SymbolVisibility visibility) {
        return addSymbol(name, location, 0, binding, type);
    }

    @Override
    public SectionWriter addSection(String name, SectionFlag... flags) throws IOException {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(flags, "flags");
        XCoffSectionWriterImpl writer = new XCoffSectionWriterImpl(this, name, flags, bfw,
                sectionWriters.isEmpty());
        sectionWriters.add(writer);
        return writer;
    }

    @Override
    public SymbolRef addSymbol(String name, Marker location, SymbolBinding binding, SymbolType type) {
        return addSymbol(name, location, 0, binding, type);
    }

    @Override
    public SymbolRef addSymbol(String name, Marker location, long size, SymbolBinding binding,
                               SymbolType type) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(binding, "binding");
        Objects.requireNonNull(type, "type");
        symbols.add(new SymbolEntry(name, location, binding, type, false));
        return new SymbolRef(name);
    }

    @Override
    public SymbolRef addUndefinedSymbol(String name, SymbolBinding binding) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(binding, "binding");
        symbols.add(new SymbolEntry(name, null, binding, SymbolType.NONE, true));
        return new SymbolRef(name);
    }

    @Override
    public SegmentWriter addSegment(SegmentFlag... flags) {
        Objects.requireNonNull(flags, "flags");
        XCoffSegmentWriterImpl writer = new XCoffSegmentWriterImpl();
        segmentWriters.add(writer);
        return writer;
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        try {
            for (XCoffSectionWriterImpl sw : sectionWriters) {
                sw.close();
            }
            for (XCoffSegmentWriterImpl sw : segmentWriters) {
                sw.close();
            }
            assemble();
        } finally {
            bfw.close();
        }
    }

    // XCOFF 32-bit auxiliary header size
    private static final int AUX_HEADER_SIZE_32 = 72;
    // XCOFF 64-bit auxiliary header size
    private static final int AUX_HEADER_SIZE_64 = 120;

    private boolean isPE() {
        return fileType == BinaryFileType.EXECUTABLE || fileType == BinaryFileType.SHARED_LIBRARY;
    }

    private int computeFileFlags() {
        int flags = 0;
        if (fileType == BinaryFileType.EXECUTABLE) {
            flags |= XCoffFileFlag.F_EXEC.rawValue();
        } else if (fileType == BinaryFileType.SHARED_LIBRARY) {
            flags |= XCoffFileFlag.F_SHROBJ.rawValue() | XCoffFileFlag.F_DYNLOAD.rawValue();
        }
        return flags;
    }

    private byte[] buildLoaderSection() {
        if (neededLibraries.isEmpty()) return null;

        // Build the import file ID string table.
        // Entry 0: the file itself (three empty strings: path="", base="", member="")
        // Entries 1..N: one per needed library (path="", base=libname, member="")
        byte[] importStrings = buildImportFileIDStrings();

        int nimpid = 1 + neededLibraries.size(); // entry 0 + one per library

        if (is64Bit) {
            // 64-bit loader header: 56 bytes
            int headerSize = 56;
            int totalSize = headerSize + importStrings.length;
            byte[] loaderData = new byte[totalSize];

            // l_version = 2 (64-bit loader version)
            writeIntBE(loaderData, 0, 2);
            // l_nsyms = 0
            writeIntBE(loaderData, 4, 0);
            // l_nreloc = 0
            writeIntBE(loaderData, 8, 0);
            // l_istlen = length of import string table
            writeIntBE(loaderData, 12, importStrings.length);
            // l_nimpid
            writeIntBE(loaderData, 16, nimpid);
            // l_stlen = 0 (no loader string table beyond import IDs)
            writeIntBE(loaderData, 20, 0);
            // l_impoff (8 bytes) = offset from section start to import file IDs
            writeLongBE(loaderData, 24, headerSize);
            // l_stoff (8 bytes) = 0
            writeLongBE(loaderData, 32, 0);
            // l_symoff (8 bytes) = 0
            writeLongBE(loaderData, 40, 0);
            // l_rldoff (8 bytes) = 0
            writeLongBE(loaderData, 48, 0);

            System.arraycopy(importStrings, 0, loaderData, headerSize, importStrings.length);
            return loaderData;
        } else {
            // 32-bit loader header: 32 bytes
            int headerSize = 32;
            int totalSize = headerSize + importStrings.length;
            byte[] loaderData = new byte[totalSize];

            // l_version = 1
            writeIntBE(loaderData, 0, 1);
            // l_nsyms = 0
            writeIntBE(loaderData, 4, 0);
            // l_nreloc = 0
            writeIntBE(loaderData, 8, 0);
            // l_istlen = length of import string table
            writeIntBE(loaderData, 12, importStrings.length);
            // l_nimpid
            writeIntBE(loaderData, 16, nimpid);
            // l_impoff (4 bytes) = offset from section start to import file IDs
            writeIntBE(loaderData, 20, headerSize);
            // l_stlen = 0
            writeIntBE(loaderData, 24, 0);
            // l_stoff = 0
            writeIntBE(loaderData, 28, 0);

            System.arraycopy(importStrings, 0, loaderData, headerSize, importStrings.length);
            return loaderData;
        }
    }

    private byte[] buildImportFileIDStrings() {
        // Each entry is three null-terminated strings: path, base, member
        // Entry 0: "", "", "" (the file itself)
        // Entry 1..N: "", libname, ""
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        // Entry 0
        baos.write(0); // path = ""
        baos.write(0); // base = ""
        baos.write(0); // member = ""
        // Entries 1..N
        for (String lib : neededLibraries) {
            baos.write(0); // path = ""
            byte[] libBytes = lib.getBytes(StandardCharsets.UTF_8);
            baos.write(libBytes, 0, libBytes.length);
            baos.write(0); // null terminator for base
            baos.write(0); // member = ""
        }
        return baos.toByteArray();
    }

    private static void writeIntBE(byte[] buf, int off, int value) {
        buf[off]     = (byte) (value >> 24);
        buf[off + 1] = (byte) (value >> 16);
        buf[off + 2] = (byte) (value >> 8);
        buf[off + 3] = (byte) value;
    }

    private static void writeLongBE(byte[] buf, int off, long value) {
        buf[off]     = (byte) (value >> 56);
        buf[off + 1] = (byte) (value >> 48);
        buf[off + 2] = (byte) (value >> 40);
        buf[off + 3] = (byte) (value >> 32);
        buf[off + 4] = (byte) (value >> 24);
        buf[off + 5] = (byte) (value >> 16);
        buf[off + 6] = (byte) (value >> 8);
        buf[off + 7] = (byte) value;
    }

    private static void writeShortBE(byte[] buf, int off, int value) {
        buf[off]     = (byte) (value >> 8);
        buf[off + 1] = (byte) value;
    }

    /**
     * Internal record for a generated section (like .loader).
     */
    private record GeneratedSection(String name, byte[] data, int sectionType) {}

    private void assemble() throws IOException {
        // Auto-generate .loader section if we have needed libraries
        List<GeneratedSection> generatedSections = new ArrayList<>();
        byte[] loaderData = buildLoaderSection();
        if (loaderData != null) {
            generatedSections.add(new GeneratedSection(".loader", loaderData,
                    XCoffSectionFlag.STYP_LOADER.rawValue()));
        }

        int fileHeaderSize = is64Bit ? HEADER_SIZE_64 : HEADER_SIZE_32;
        int sectionHeaderSize = is64Bit ? SECTION_HEADER_SIZE_64 : SECTION_HEADER_SIZE_32;
        int auxHdrSize = isPE() ? (is64Bit ? AUX_HEADER_SIZE_64 : AUX_HEADER_SIZE_32) : 0;
        int fileFlags = computeFileFlags();

        // Build string table for symbol names
        StringBuilder strTab = new StringBuilder();
        int strTabHeaderSize = 4;
        int[] symNameOffsets = new int[symbols.size()];
        byte[][] symNameBytes = new byte[symbols.size()][];
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            byte[] nameBytes = se.name().getBytes(StandardCharsets.UTF_8);
            symNameBytes[i] = nameBytes;
            if (!is64Bit && nameBytes.length <= 8) {
                symNameOffsets[i] = -1; // inline name (32-bit only)
            } else {
                symNameOffsets[i] = strTabHeaderSize + strTab.length();
                strTab.append(se.name());
                strTab.append('\0');
            }
        }

        int totalStringTableSize = strTabHeaderSize + strTab.length();

        // Write relocation data for each section
        long[] relaOffsets = new long[sectionWriters.size()];
        for (int i = 0; i < sectionWriters.size(); i++) {
            var relocs = sectionWriters.get(i).relocations();
            if (!relocs.isEmpty()) {
                relaOffsets[i] = bfw.filePosition();
                for (var reloc : relocs) {
                    if (is64Bit) {
                        writeRelocationEntry64(bfw, reloc);
                    } else {
                        writeRelocationEntry32(bfw, reloc);
                    }
                }
            }
        }

        // Write symbol table
        long symtabOffset = bfw.filePosition();
        int totalSymbolEntries = 0;
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            if (is64Bit) {
                writeSymbolEntry64(bfw, se, symNameOffsets[i]);
            } else {
                writeSymbolEntry32(bfw, se, symNameBytes[i], symNameOffsets[i]);
            }
            totalSymbolEntries++;
        }

        // Write string table
        bfw.writeInt(totalStringTableSize);
        if (! strTab.isEmpty()) {
            bfw.writeString(strTab.toString(), StandardCharsets.ISO_8859_1);
        }

        bfw.flush();

        // Phase 2: Shuffle data to insert aux header + section headers after the file header
        int numUserSections = sectionWriters.size();
        int numGeneratedSections = generatedSections.size();
        int numSections = numUserSections + numGeneratedSections;
        long sectionHeadersSize = (long) numSections * sectionHeaderSize;
        long headerAndSHSize = fileHeaderSize + auxHdrSize + sectionHeadersSize;

        // Read back all written data (section data + relocs + symtab + strtab)
        long totalWrittenAfterHeader = bfw.filePosition() - fileHeaderSize;
        byte[] allData = new byte[(int) totalWrittenAfterHeader];
        bfw.seek(fileHeaderSize);
        bfw.readFully(allData);

        // Compute total generated section data size
        long generatedDataSize = 0;
        for (GeneratedSection gs : generatedSections) {
            generatedDataSize += gs.data().length;
        }

        // Rewrite: shift all data by (auxHdrSize + sectionHeadersSize) to make room
        bfw.setLength(headerAndSHSize + totalWrittenAfterHeader + generatedDataSize);

        // Write user section data at the correct offset
        bfw.seek(headerAndSHSize);
        bfw.write(allData);

        // Write generated section data after user data
        long generatedDataOffset = headerAndSHSize + totalWrittenAfterHeader;
        for (GeneratedSection gs : generatedSections) {
            bfw.seek(generatedDataOffset);
            bfw.write(gs.data());
            generatedDataOffset += gs.data().length;
        }

        // Phase 3: Adjust offsets for the shift amount
        long shiftAmount = auxHdrSize + sectionHeadersSize;
        for (int i = 0; i < sectionWriters.size(); i++) {
            if (relaOffsets[i] != 0) {
                relaOffsets[i] += shiftAmount;
            }
        }
        symtabOffset += shiftAmount;

        // Compute user section data offsets
        long[] sectionDataOffsets = new long[numUserSections];
        long currentOff = headerAndSHSize;
        for (int i = 0; i < numUserSections; i++) {
            sectionDataOffsets[i] = currentOff;
            currentOff += sectionWriters.get(i).dataSize();
        }

        // Compute generated section data offsets
        long[] generatedDataOffsets = new long[numGeneratedSections];
        long genOff = headerAndSHSize + totalWrittenAfterHeader;
        for (int i = 0; i < numGeneratedSections; i++) {
            generatedDataOffsets[i] = genOff;
            genOff += generatedSections.get(i).data().length;
        }

        // Find section numbers for the auxiliary header
        int snText = 0, snData = 0, snBss = 0, snLoader = 0, snEntry = 0;
        for (int i = 0; i < numUserSections; i++) {
            int sType = sectionWriters.get(i).computeXCoffSectionType();
            if ((sType & XCoffSectionFlag.STYP_TEXT.rawValue()) != 0) {
                if (snText == 0) snText = i + 1;
                if (snEntry == 0) snEntry = i + 1;
            }
            if ((sType & XCoffSectionFlag.STYP_DATA.rawValue()) != 0) {
                if (snData == 0) snData = i + 1;
            }
            if ((sType & XCoffSectionFlag.STYP_BSS.rawValue()) != 0) {
                if (snBss == 0) snBss = i + 1;
            }
        }
        for (int i = 0; i < numGeneratedSections; i++) {
            if ((generatedSections.get(i).sectionType() & XCoffSectionFlag.STYP_LOADER.rawValue()) != 0) {
                snLoader = numUserSections + i + 1;
            }
        }

        // Write section headers and file header

        // Write auxiliary header if needed
        if (auxHdrSize > 0) {
            bfw.seek(fileHeaderSize);
            writeAuxHeader(bfw, snEntry, snText, snData, snBss, snLoader);
        }

        // Write user section headers
        bfw.seek(fileHeaderSize + auxHdrSize);
        for (int i = 0; i < numUserSections; i++) {
            XCoffSectionWriterImpl sw = sectionWriters.get(i);
            if (is64Bit) {
                writeSectionHeader64(bfw, sw, sectionDataOffsets[i], relaOffsets[i]);
            } else {
                writeSectionHeader32(bfw, sw, sectionDataOffsets[i], relaOffsets[i]);
            }
        }

        // Write generated section headers
        for (int i = 0; i < numGeneratedSections; i++) {
            GeneratedSection gs = generatedSections.get(i);
            if (is64Bit) {
                writeGeneratedSectionHeader64(bfw, gs, generatedDataOffsets[i]);
            } else {
                writeGeneratedSectionHeader32(bfw, gs, generatedDataOffsets[i]);
            }
        }

        // Write file header at offset 0
        bfw.seek(0);
        if (is64Bit) {
            writeFileHeader64(bfw, numSections, symtabOffset, totalSymbolEntries, auxHdrSize, fileFlags);
        } else {
            writeFileHeader32(bfw, numSections, symtabOffset, totalSymbolEntries, auxHdrSize, fileFlags);
        }
        bfw.flush();
    }

    private void writeAuxHeader(BufferedFile bfw, int snEntry, int snText,
                                 int snData, int snBss, int snLoader) throws IOException {
        // Compute text and data sizes from sections
        long textSize = 0, dataSize = 0;
        for (XCoffSectionWriterImpl sw : sectionWriters) {
            int sType = sw.computeXCoffSectionType();
            if ((sType & XCoffSectionFlag.STYP_TEXT.rawValue()) != 0) {
                textSize += sw.dataSize();
            } else if ((sType & XCoffSectionFlag.STYP_DATA.rawValue()) != 0) {
                dataSize += sw.dataSize();
            }
        }

        if (is64Bit) {
            writeAuxHeader64(bfw, textSize, dataSize, snEntry, snText, snData, snBss, snLoader);
        } else {
            writeAuxHeader32(bfw, textSize, dataSize, snEntry, snText, snData, snBss, snLoader);
        }
    }

    private void writeAuxHeader32(BufferedFile bfw, long textSize, long dataSize,
                                   int snEntry, int snText, int snData, int snBss,
                                   int snLoader) throws IOException {
        bfw.writeShort(0x010B);             // o_mflag (magic)
        bfw.writeShort(1);                  // o_vstamp (version)
        bfw.writeInt((int) textSize);       // o_tsize
        bfw.writeInt((int) dataSize);       // o_dsize
        bfw.writeInt(0);                    // o_bsize
        bfw.writeInt((int) entryPoint);     // o_entry
        bfw.writeInt(0);                    // o_text_start
        bfw.writeInt(0);                    // o_data_start
        bfw.writeInt(0);                    // o_toc
        bfw.writeShort(snEntry);            // o_snentry
        bfw.writeShort(snText);             // o_sntext
        bfw.writeShort(snData);             // o_sndata
        bfw.writeShort(0);                  // o_sntoc
        bfw.writeShort(snLoader);           // o_snloader
        bfw.writeShort(snBss);              // o_snbss
        bfw.writeShort(0);                  // o_algntext
        bfw.writeShort(0);                  // o_algndata
        bfw.writeShort(0x5245);             // o_modtype ("RE" = regular executable)
        bfw.writeByte(0);                   // o_cpuflag
        bfw.writeByte(0);                   // o_cputype
        bfw.writeInt(0);                    // o_maxstack
        bfw.writeInt(0);                    // o_maxdata
        bfw.writeInt(0);                    // o_debugger
        bfw.writeByte(0);                   // o_textpsize
        bfw.writeByte(0);                   // o_datapsize
        bfw.writeByte(0);                   // o_stackpsize
        bfw.writeByte(0);                   // o_flags
        bfw.writeShort(0);                  // o_sntdata
        bfw.writeShort(0);                  // o_sntbss
        // Total: 72 bytes
    }

    private void writeAuxHeader64(BufferedFile bfw, long textSize, long dataSize,
                                   int snEntry, int snText, int snData, int snBss,
                                   int snLoader) throws IOException {
        bfw.writeShort(0x010B);             // o_mflag (magic)
        bfw.writeShort(1);                  // o_vstamp (version)
        bfw.writeInt(0);                    // o_debugger
        bfw.writeLong(0);                   // o_text_start
        bfw.writeLong(0);                   // o_data_start
        bfw.writeLong(0);                   // o_toc
        bfw.writeShort(snEntry);            // o_snentry
        bfw.writeShort(snText);             // o_sntext
        bfw.writeShort(snData);             // o_sndata
        bfw.writeShort(0);                  // o_sntoc
        bfw.writeShort(snLoader);           // o_snloader
        bfw.writeShort(snBss);              // o_snbss
        bfw.writeShort(0);                  // o_algntext
        bfw.writeShort(0);                  // o_algndata
        bfw.writeShort(0x5245);             // o_modtype ("RE")
        bfw.writeByte(0);                   // o_cpuflag
        bfw.writeByte(0);                   // o_cputype
        bfw.writeByte(0);                   // o_textpsize
        bfw.writeByte(0);                   // o_datapsize
        bfw.writeByte(0);                   // o_stackpsize
        bfw.writeByte(0);                   // o_flags
        bfw.writeLong(textSize);            // o_tsize
        bfw.writeLong(dataSize);            // o_dsize
        bfw.writeLong(0);                   // o_bsize
        bfw.writeLong(entryPoint);          // o_entry
        bfw.writeLong(0);                   // o_maxstack
        bfw.writeLong(0);                   // o_maxdata
        bfw.writeShort(0);                  // o_sntdata
        bfw.writeShort(0);                  // o_sntbss
        bfw.writeShort(0);                  // o_x64flags
        bfw.writeShort(0);                  // reserved
        // Total: 120 bytes
    }

    private void writeGeneratedSectionHeader32(BufferedFile bfw, GeneratedSection gs,
                                                long dataOffset) throws IOException {
        writeSectionName(bfw, gs.name());
        bfw.writeInt(0);                    // s_paddr
        bfw.writeInt(0);                    // s_vaddr
        bfw.writeInt(gs.data().length);     // s_size
        bfw.writeInt((int) dataOffset);     // s_scnptr
        bfw.writeInt(0);                    // s_relptr
        bfw.writeInt(0);                    // s_lnnoptr
        bfw.writeShort(0);                  // s_nreloc
        bfw.writeShort(0);                  // s_nlnno
        bfw.writeInt(gs.sectionType());     // s_flags
    }

    private void writeGeneratedSectionHeader64(BufferedFile bfw, GeneratedSection gs,
                                                long dataOffset) throws IOException {
        writeSectionName(bfw, gs.name());
        bfw.writeLong(0);                   // s_paddr
        bfw.writeLong(0);                   // s_vaddr
        bfw.writeLong(gs.data().length);    // s_size
        bfw.writeLong(dataOffset);          // s_scnptr
        bfw.writeLong(0);                   // s_relptr
        bfw.writeLong(0);                   // s_lnnoptr
        bfw.writeInt(0);                    // s_nreloc
        bfw.writeInt(0);                    // s_nlnno
        bfw.writeInt(gs.sectionType());     // s_flags
        bfw.writeInt(0);                    // pad
    }

    private void writeFileHeader32(BufferedFile bfw, int numSections,
                                    long symtabOffset, int numSymbols,
                                    int optHdrSize, int fileFlags) throws IOException {
        bfw.writeShort(XCoffMagic.XCOFF32.rawValue());   // f_magic
        bfw.writeShort(numSections);                       // f_nscns
        bfw.writeInt((int) (System.currentTimeMillis() / 1000)); // f_timdat
        bfw.writeInt((int) symtabOffset);                  // f_symptr
        bfw.writeInt(numSymbols);                          // f_nsyms
        bfw.writeShort(optHdrSize);                        // f_opthdr
        bfw.writeShort(fileFlags);                         // f_flags
    }

    private void writeFileHeader64(BufferedFile bfw, int numSections,
                                    long symtabOffset, int numSymbols,
                                    int optHdrSize, int fileFlags) throws IOException {
        bfw.writeShort(XCoffMagic.XCOFF64.rawValue());    // f_magic
        bfw.writeShort(numSections);                       // f_nscns
        bfw.writeInt((int) (System.currentTimeMillis() / 1000)); // f_timdat
        bfw.writeLong(symtabOffset);                       // f_symptr (8 bytes in 64-bit)
        bfw.writeShort(optHdrSize);                        // f_opthdr
        bfw.writeShort(fileFlags);                         // f_flags
        bfw.writeInt(numSymbols);                          // f_nsyms (4 bytes, after flags in 64-bit)
    }

    private void writeSectionHeader32(BufferedFile bfw, XCoffSectionWriterImpl sw,
                                       long dataOffset, long relaOffset) throws IOException {
        // s_name: 8 bytes
        writeSectionName(bfw, sw.name());
        // s_paddr: 4 bytes
        bfw.writeInt(0);
        // s_vaddr: 4 bytes
        bfw.writeInt(0);
        // s_size: 4 bytes
        bfw.writeInt((int) sw.dataSize());
        // s_scnptr: 4 bytes
        bfw.writeInt(sw.dataSize() > 0 ? (int) dataOffset : 0);
        // s_relptr: 4 bytes
        var relocs = sw.relocations();
        bfw.writeInt(relocs.isEmpty() ? 0 : (int) relaOffset);
        // s_lnnoptr: 4 bytes
        bfw.writeInt(0);
        // s_nreloc: 2 bytes
        bfw.writeShort(relocs.size());
        // s_nlnno: 2 bytes
        bfw.writeShort(0);
        // s_flags: 4 bytes
        bfw.writeInt(sw.computeXCoffSectionType());
    }

    private void writeSectionHeader64(BufferedFile bfw, XCoffSectionWriterImpl sw,
                                       long dataOffset, long relaOffset) throws IOException {
        // s_name: 8 bytes
        writeSectionName(bfw, sw.name());
        // s_paddr: 8 bytes
        bfw.writeLong(0);
        // s_vaddr: 8 bytes
        bfw.writeLong(0);
        // s_size: 8 bytes
        bfw.writeLong(sw.dataSize());
        // s_scnptr: 8 bytes
        var relocs = sw.relocations();
        bfw.writeLong(sw.dataSize() > 0 ? dataOffset : 0);
        // s_relptr: 8 bytes
        bfw.writeLong(relocs.isEmpty() ? 0 : relaOffset);
        // s_lnnoptr: 8 bytes
        bfw.writeLong(0);
        // s_nreloc: 4 bytes
        bfw.writeInt(relocs.size());
        // s_nlnno: 4 bytes
        bfw.writeInt(0);
        // s_flags: 4 bytes
        bfw.writeInt(sw.computeXCoffSectionType());
        // pad: 4 bytes
        bfw.writeInt(0);
    }

    private void writeSymbolEntry32(BufferedFile bfw, SymbolEntry se,
                                     byte[] nameBytes, int stringTableOffset) throws IOException {
        // Name: 8 bytes
        if (stringTableOffset >= 0) {
            bfw.writeInt(0);
            bfw.writeInt(stringTableOffset);
        } else {
            byte[] name8 = new byte[8];
            System.arraycopy(nameBytes, 0, name8, 0, Math.min(nameBytes.length, 8));
            bfw.write(name8);
        }

        // Value: 4 bytes
        long value = 0;
        int shndx = 0;
        if (!se.undefined() && se.location() != null) {
            for (int i = 0; i < sectionWriters.size(); i++) {
                if (sectionWriters.get(i) == se.location().section()) {
                    shndx = i + 1;
                    value = se.location().offset();
                    break;
                }
            }
        }
        bfw.writeInt((int) value);

        // SectionNumber: 2 bytes (1-based)
        bfw.writeShort(shndx);

        // Type: 2 bytes
        int symType = se.type() == SymbolType.FUNCTION ? 0x20 : 0;
        bfw.writeShort(symType);

        // StorageClass: 1 byte
        int storageClass = mapStorageClass(se);
        bfw.writeByte(storageClass);

        // NumberOfAuxEntries: 1 byte
        bfw.writeByte(0);
    }

    private void writeSymbolEntry64(BufferedFile bfw, SymbolEntry se, int stringTableOffset) throws IOException {
        // Value: 8 bytes (value comes first in 64-bit XCOFF)
        long value = 0;
        int shndx = 0;
        if (!se.undefined() && se.location() != null) {
            for (int i = 0; i < sectionWriters.size(); i++) {
                if (sectionWriters.get(i) == se.location().section()) {
                    shndx = i + 1;
                    value = se.location().offset();
                    break;
                }
            }
        }
        bfw.writeLong(value);

        // Offset into string table: 4 bytes (64-bit always uses string table)
        // For short names in 64-bit, still need a string table entry
        // But we'll handle this by writing a 0 offset if name fits inline
        bfw.writeInt(Math.max(stringTableOffset, 0));

        // SectionNumber: 2 bytes (1-based)
        bfw.writeShort(shndx);

        // Type: 2 bytes
        int symType = se.type() == SymbolType.FUNCTION ? 0x20 : 0;
        bfw.writeShort(symType);

        // StorageClass: 1 byte
        int storageClass = mapStorageClass(se);
        bfw.writeByte(storageClass);

        // NumberOfAuxEntries: 1 byte
        bfw.writeByte(0);
    }

    private void writeRelocationEntry32(BufferedFile bfw,
                                         XCoffSectionWriterImpl.RelocationEntry re) throws IOException {
        int symIdx = findSymbolIndex(re.symbolName());
        bfw.writeInt((int) re.offset());   // r_vaddr: 4 bytes
        bfw.writeInt(symIdx);               // r_symndx: 4 bytes
        bfw.writeByte(0x1F);               // r_rsize: 1 byte (31 = 32-bit)
        bfw.writeByte(re.typeCode());      // r_rtype: 1 byte
    }

    private void writeRelocationEntry64(BufferedFile bfw,
                                         XCoffSectionWriterImpl.RelocationEntry re) throws IOException {
        int symIdx = findSymbolIndex(re.symbolName());
        bfw.writeLong(re.offset());        // r_vaddr: 8 bytes
        bfw.writeInt(symIdx);               // r_symndx: 4 bytes
        bfw.writeByte(0x3F);               // r_rsize: 1 byte (63 = 64-bit)
        bfw.writeByte(re.typeCode());      // r_rtype: 1 byte
    }

    private int findSymbolIndex(String name) {
        for (int i = 0; i < symbols.size(); i++) {
            if (symbols.get(i).name().equals(name)) return i;
        }
        return 0;
    }

    private void writeSectionName(BufferedFile bfw, String name) throws IOException {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        byte[] name8 = new byte[8];
        System.arraycopy(nameBytes, 0, name8, 0, Math.min(nameBytes.length, 8));
        bfw.write(name8);
    }

    private static int mapStorageClass(SymbolEntry se) {
        return switch (se.binding()) {
            case LOCAL -> XCoffStorageClass.C_STAT.rawValue();
            case GLOBAL -> XCoffStorageClass.C_EXT.rawValue();
            case WEAK -> XCoffStorageClass.C_WEAKEXT.rawValue();
        };
    }
}
