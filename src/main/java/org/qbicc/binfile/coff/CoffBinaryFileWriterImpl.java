package org.qbicc.binfile.coff;

import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
 * Implementation of {@link CoffBinaryFileWriter} that writes COFF object files
 * using a {@link BufferedFile}.
 */
final class CoffBinaryFileWriterImpl implements CoffBinaryFileWriter {
    private final MachineType machineType;
    private final BinaryFileType fileType;
    final BufferedFile bfw;
    private final List<CoffSectionWriterImpl> sectionWriters = new ArrayList<>();
    private final List<CoffSegmentWriterImpl> segmentWriters = new ArrayList<>();
    private final List<SymbolEntry> symbols = new ArrayList<>();
    private final List<String> neededLibraries = new ArrayList<>();
    private final List<ImportRecord> importRecords = new ArrayList<>();
    private final List<ExportRecord> exportRecords = new ArrayList<>();
    private long entryPoint;
    private String interpreterPath;
    private String soname;
    private PeSubsystem subsystem = PeSubsystem.IMAGE_SUBSYSTEM_WINDOWS_CUI;
    private Set<PeDllCharacteristic> dllCharacteristics = Set.of();
    private long imageBase = -1; // -1 means use default
    private boolean closed;

    record SymbolEntry(String name, Marker location, SymbolBinding binding, SymbolType type, boolean undefined) {
    }

    record ImportRecord(String dllName, String symbolName) {
    }

    record ExportRecord(String name, Marker location, int ordinal) {
    }

    /**
     * Create a new COFF binary file writer.
     *
     * @param outputPath the file path to write the COFF file to
     * @param machineType the target machine type
     * @param fileType the type of binary to produce
     * @throws IOException if the output file cannot be created
     */
    public CoffBinaryFileWriterImpl(Path outputPath, MachineType machineType, BinaryFileType fileType) throws IOException {
        Objects.requireNonNull(outputPath, "outputPath");
        this.machineType = Objects.requireNonNull(machineType, "machineType");
        this.fileType = Objects.requireNonNull(fileType, "fileType");
        this.bfw = Files2.openBuffered(outputPath,
                StandardOpenOption.READ, StandardOpenOption.WRITE, StandardOpenOption.CREATE,
                ByteOrderOption.of(byteOrder()));
        // Reserve space for COFF header (20 bytes)
        bfw.setLength(20);
        bfw.seek(20);
    }

    @Override
    public BinaryFileFormat format() {
        return BinaryFileFormat.COFF;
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
        return ByteOrder.LITTLE_ENDIAN;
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
    public void subsystem(PeSubsystem subsystem) {
        this.subsystem = Objects.requireNonNull(subsystem, "subsystem");
    }

    @Override
    public void dllCharacteristics(Set<PeDllCharacteristic> characteristics) {
        this.dllCharacteristics = Set.copyOf(Objects.requireNonNull(characteristics, "characteristics"));
    }

    @Override
    public void imageBase(long imageBase) {
        this.imageBase = imageBase;
    }

    @Override
    public void addImport(String dllName, String symbolName) {
        importRecords.add(new ImportRecord(
                Objects.requireNonNull(dllName, "dllName"),
                Objects.requireNonNull(symbolName, "symbolName")));
    }

    @Override
    public void addExport(String name, Marker location, int ordinal) {
        exportRecords.add(new ExportRecord(
                Objects.requireNonNull(name, "name"),
                Objects.requireNonNull(location, "location"),
                ordinal));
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
        CoffSectionWriterImpl writer = new CoffSectionWriterImpl(this, name, flags, bfw,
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
        CoffSegmentWriterImpl writer = new CoffSegmentWriterImpl();
        segmentWriters.add(writer);
        return writer;
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        try {
            // Close all section writers
            for (CoffSectionWriterImpl sw : sectionWriters) {
                sw.close();
            }
            // Close all segment writers
            for (CoffSegmentWriterImpl sw : segmentWriters) {
                sw.close();
            }
            assemble();
        } finally {
            bfw.close();
        }
    }

    private void assemble() throws IOException {
        if (isPE()) {
            assemblePE();
        } else {
            assembleCoff();
        }
    }

    private boolean isPE() {
        return fileType == BinaryFileType.EXECUTABLE || fileType == BinaryFileType.SHARED_LIBRARY;
    }

    private long defaultImageBase() {
        if (imageBase >= 0) return imageBase;
        return machineType.is64Bit() ? 0x140000000L : 0x00400000L;
    }

    private record GeneratedSection(String name, byte[] data, int characteristics) {}

    private void assemblePE() throws IOException {
        boolean is64 = machineType.is64Bit();
        long imgBase = defaultImageBase();

        // Read section data that was written to file starting at offset 20
        bfw.flush();
        long rawDataEnd = bfw.length();
        byte[] sectionDataBuffer = null;
        if (rawDataEnd > 20) {
            sectionDataBuffer = new byte[(int) (rawDataEnd - 20)];
            bfw.seek(20);
            bfw.readFully(sectionDataBuffer);
        }

        // Build generated sections (import/export tables)
        // We need to know VAs to build them, but VAs depend on total section count.
        // Use a two-pass approach: first compute layout, then build content.
        List<GeneratedSection> generatedSections = new ArrayList<>();
        boolean hasImports = !importRecords.isEmpty();
        boolean hasExports = !exportRecords.isEmpty();

        int numUserSections = sectionWriters.size();
        int numGenSections = (hasImports ? 1 : 0) + (hasExports ? 1 : 0);
        int totalSections = numUserSections + numGenSections;

        int sectionAlignment = 0x1000;
        int fileAlignment = 0x200;

        int numDataDirs = 16;
        int optionalHeaderSize = is64 ? (112 + numDataDirs * 8) : (96 + numDataDirs * 8);
        int dosStubSize = 128;
        int peSignatureSize = 4;
        int coffHeaderSize = 20;
        long headersRawSize = dosStubSize + peSignatureSize + coffHeaderSize + optionalHeaderSize
                + (long) totalSections * 40;
        long headersAligned = alignUp(headersRawSize, fileAlignment);

        // Compute user section file offsets and VAs
        long[] userSectionFileOffsets = new long[numUserSections];
        long[] userSectionVAs = new long[numUserSections];
        long[] userSectionFileSizes = new long[numUserSections];
        long currentVA = alignUp(headersAligned, sectionAlignment);
        long currentFileOff = headersAligned;
        for (int i = 0; i < numUserSections; i++) {
            long rawSize = sectionWriters.get(i).dataSize();
            userSectionVAs[i] = currentVA;
            userSectionFileOffsets[i] = currentFileOff;
            userSectionFileSizes[i] = alignUp(Math.max(rawSize, 1), fileAlignment);
            currentVA += alignUp(Math.max(rawSize, 1), sectionAlignment);
            currentFileOff += userSectionFileSizes[i];
        }

        // Build .idata section
        long idataVA = currentVA;
        long idataFileOff = currentFileOff;
        byte[] idataData = null;
        if (hasImports) {
            idataData = buildImportTable(idataVA, is64);
            long idataFileSize = alignUp(idataData.length, fileAlignment);
            generatedSections.add(new GeneratedSection(".idata", idataData,
                    0x40000040)); // IMAGE_SCN_CNT_INITIALIZED_DATA | IMAGE_SCN_MEM_READ
            currentVA += alignUp(idataData.length, sectionAlignment);
            currentFileOff += idataFileSize;
        }

        // Build .edata section
        long edataVA = currentVA;
        long edataFileOff = currentFileOff;
        byte[] edataData = null;
        if (hasExports) {
            edataData = buildExportTable(edataVA, userSectionVAs);
            long edataFileSize = alignUp(edataData.length, fileAlignment);
            generatedSections.add(new GeneratedSection(".edata", edataData,
                    0x40000040)); // IMAGE_SCN_CNT_INITIALIZED_DATA | IMAGE_SCN_MEM_READ
            currentVA += alignUp(edataData.length, sectionAlignment);
            currentFileOff += edataFileSize;
        }

        long sizeOfImage = currentVA;

        // COFF characteristics
        int chars = CoffFileFlag.IMAGE_FILE_EXECUTABLE_IMAGE.rawValue()
                | CoffFileFlag.IMAGE_FILE_LARGE_ADDRESS_AWARE.rawValue();
        if (fileType == BinaryFileType.SHARED_LIBRARY) {
            chars |= CoffFileFlag.IMAGE_FILE_DLL.rawValue();
        }

        long entryPointRva = this.entryPoint;

        // Start writing
        bfw.setLength(0);
        bfw.seek(0);

        // Write DOS stub
        writeDosStub(bfw);

        // Write PE signature
        bfw.writeInt(0x00004550); // "PE\0\0"

        // Write COFF header
        bfw.writeShort(coffMachineCode());
        bfw.writeShort(totalSections);
        bfw.writeInt((int) (System.currentTimeMillis() / 1000));
        bfw.writeInt(0); // PointerToSymbolTable
        bfw.writeInt(0); // NumberOfSymbols
        bfw.writeShort(optionalHeaderSize);
        bfw.writeShort(chars);

        // Write PE optional header
        bfw.writeShort(is64 ? 0x20b : 0x10b);
        bfw.writeByte(0); // MajorLinkerVersion
        bfw.writeByte(0); // MinorLinkerVersion
        bfw.writeInt(0); // SizeOfCode
        bfw.writeInt(0); // SizeOfInitializedData
        bfw.writeInt(0); // SizeOfUninitializedData
        bfw.writeInt((int) entryPointRva);
        bfw.writeInt(0); // BaseOfCode
        if (!is64) {
            bfw.writeInt(0); // BaseOfData
        }

        if (is64) {
            bfw.writeLong(imgBase);
        } else {
            bfw.writeInt((int) imgBase);
        }
        bfw.writeInt(sectionAlignment);
        bfw.writeInt(fileAlignment);
        bfw.writeShort(6); // MajorOperatingSystemVersion
        bfw.writeShort(0);
        bfw.writeShort(0); // MajorImageVersion
        bfw.writeShort(0);
        bfw.writeShort(6); // MajorSubsystemVersion
        bfw.writeShort(0);
        bfw.writeInt(0); // Win32VersionValue
        bfw.writeInt((int) sizeOfImage);
        bfw.writeInt((int) headersAligned);
        bfw.writeInt(0); // CheckSum
        bfw.writeShort(subsystem.rawValue());
        bfw.writeShort(PeDllCharacteristic.toRawValue(dllCharacteristics));
        if (is64) {
            bfw.writeLong(0x100000); // SizeOfStackReserve
            bfw.writeLong(0x1000); // SizeOfStackCommit
            bfw.writeLong(0x100000); // SizeOfHeapReserve
            bfw.writeLong(0x1000); // SizeOfHeapCommit
        } else {
            bfw.writeInt(0x100000);
            bfw.writeInt(0x1000);
            bfw.writeInt(0x100000);
            bfw.writeInt(0x1000);
        }
        bfw.writeInt(0); // LoaderFlags
        bfw.writeInt(numDataDirs);

        // Record data directory offset for patching later
        long dataDirOffset = bfw.filePosition();

        // Write empty data directories (will patch below)
        for (int i = 0; i < numDataDirs; i++) {
            bfw.writeInt(0);
            bfw.writeInt(0);
        }

        // Write user section headers
        for (int i = 0; i < numUserSections; i++) {
            CoffSectionWriterImpl sw = sectionWriters.get(i);
            writeSectionHeader8Name(bfw, sw.name());
            long rawSize = sw.dataSize();
            bfw.writeInt((int) rawSize); // VirtualSize
            bfw.writeInt((int) userSectionVAs[i]); // VirtualAddress
            bfw.writeInt((int) userSectionFileSizes[i]); // SizeOfRawData
            bfw.writeInt(rawSize > 0 ? (int) userSectionFileOffsets[i] : 0); // PointerToRawData
            bfw.writeInt(0); // PointerToRelocations
            bfw.writeInt(0); // PointerToLinenumbers
            bfw.writeShort(0); // NumberOfRelocations
            bfw.writeShort(0); // NumberOfLinenumbers
            bfw.writeInt(sw.computeCoffCharacteristics()); // Characteristics
        }

        // Write generated section headers
        long genVA = hasImports ? idataVA : (hasExports ? edataVA : currentVA);
        long genFileOff = hasImports ? idataFileOff : (hasExports ? edataFileOff : currentFileOff);
        for (GeneratedSection gs : generatedSections) {
            writeSectionHeader8Name(bfw, gs.name());
            bfw.writeInt(gs.data().length); // VirtualSize
            bfw.writeInt((int) genVA); // VirtualAddress
            long genFileSize = alignUp(gs.data().length, fileAlignment);
            bfw.writeInt((int) genFileSize); // SizeOfRawData
            bfw.writeInt((int) genFileOff); // PointerToRawData
            bfw.writeInt(0); bfw.writeInt(0); // PointerToRelocations, PointerToLinenumbers
            bfw.writeShort(0); bfw.writeShort(0); // NumberOfRelocations, NumberOfLinenumbers
            bfw.writeInt(gs.characteristics());
            genVA += alignUp(gs.data().length, sectionAlignment);
            genFileOff += genFileSize;
        }

        // Pad headers to file alignment
        long pos = bfw.filePosition();
        if (pos < headersAligned) {
            bfw.writeZeros(headersAligned - pos);
        }

        // Write user section data at aligned file offsets
        if (sectionDataBuffer != null) {
            int srcPos = 0;
            for (int i = 0; i < numUserSections; i++) {
                int dataLen = (int) sectionWriters.get(i).dataSize();
                bfw.seek(userSectionFileOffsets[i]);
                if (dataLen > 0 && srcPos + dataLen <= sectionDataBuffer.length) {
                    bfw.write(sectionDataBuffer, srcPos, dataLen);
                }
                long padLen = userSectionFileSizes[i] - dataLen;
                if (padLen > 0) bfw.writeZeros(padLen);
                srcPos += dataLen;
            }
        }

        // Write generated section data
        if (hasImports) {
            bfw.seek(idataFileOff);
            bfw.write(idataData);
            long pad = alignUp(idataData.length, fileAlignment) - idataData.length;
            if (pad > 0) bfw.writeZeros(pad);
        }
        if (hasExports) {
            bfw.seek(edataFileOff);
            bfw.write(edataData);
            long pad = alignUp(edataData.length, fileAlignment) - edataData.length;
            if (pad > 0) bfw.writeZeros(pad);
        }

        // Patch data directories
        if (hasExports) {
            // EXPORT_TABLE is data directory index 0
            bfw.writeInt(dataDirOffset, (int) edataVA);
            bfw.writeInt(dataDirOffset + 4, edataData.length);
        }
        if (hasImports) {
            // IMPORT_TABLE is data directory index 1
            bfw.writeInt(dataDirOffset + 8, (int) idataVA);
            bfw.writeInt(dataDirOffset + 12, idataData.length);
        }

        bfw.flush();
    }

    private void writeSectionHeader8Name(BufferedFile bfw, String name) throws IOException {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        byte[] name8 = new byte[8];
        System.arraycopy(nameBytes, 0, name8, 0, Math.min(nameBytes.length, 8));
        bfw.write(name8);
    }

    /**
     * Build the .idata (import table) section content.
     *
     * Layout:
     * - Import Directory Table (20 bytes per DLL + terminating null entry)
     * - Import Lookup Tables (one per DLL, each terminated by null entry)
     * - Hint/Name Table entries
     * - DLL name strings
     */
    private byte[] buildImportTable(long sectionVA, boolean is64) {
        // Group imports by DLL
        List<String> dllNames = new ArrayList<>();
        java.util.Map<String, List<String>> byDll = new java.util.LinkedHashMap<>();
        for (ImportRecord ir : importRecords) {
            byDll.computeIfAbsent(ir.dllName(), k -> {
                dllNames.add(k);
                return new ArrayList<>();
            }).add(ir.symbolName());
        }

        int numDlls = dllNames.size();
        int entrySize = is64 ? 8 : 4;

        // Phase 1: compute sizes
        int idtSize = (numDlls + 1) * 20; // +1 for terminating null entry
        int totalIltEntries = 0;
        for (String dll : dllNames) {
            totalIltEntries += byDll.get(dll).size() + 1; // +1 for null terminator
        }
        int iltSize = totalIltEntries * entrySize;

        // Hint/Name Table: for each import, 2-byte hint + null-terminated name + padding
        int hntOffset = idtSize + iltSize;
        List<Integer> hntEntryOffsets = new ArrayList<>();
        int hntSize = 0;
        for (String dll : dllNames) {
            for (String sym : byDll.get(dll)) {
                hntEntryOffsets.add(hntOffset + hntSize);
                int entryLen = 2 + sym.length() + 1; // hint(2) + name + null
                if (entryLen % 2 != 0) entryLen++; // pad to even
                hntSize += entryLen;
            }
        }

        // DLL name strings
        int dllNamesOffset = hntOffset + hntSize;
        int[] dllNameOffsets = new int[numDlls];
        int dllNamesSize = 0;
        for (int i = 0; i < numDlls; i++) {
            dllNameOffsets[i] = dllNamesOffset + dllNamesSize;
            dllNamesSize += dllNames.get(i).length() + 1;
        }

        int totalSize = dllNamesOffset + dllNamesSize;
        byte[] data = new byte[totalSize];

        // Phase 2: fill in the data
        // Write Import Directory Table entries
        int iltStart = idtSize;
        int iltOff = iltStart;
        int hntIdx = 0;
        for (int i = 0; i < numDlls; i++) {
            int idtOff = i * 20;
            List<String> symbols = byDll.get(dllNames.get(i));

            // OriginalFirstThunk (ILT RVA)
            writeIntLE(data, idtOff, (int) (sectionVA + iltOff));
            // TimeDateStamp
            writeIntLE(data, idtOff + 4, 0);
            // ForwarderChain
            writeIntLE(data, idtOff + 8, 0);
            // Name RVA
            writeIntLE(data, idtOff + 12, (int) (sectionVA + dllNameOffsets[i]));
            // FirstThunk (IAT RVA) - point to same ILT for simplicity
            writeIntLE(data, idtOff + 16, (int) (sectionVA + iltOff));

            // Write ILT entries
            for (String sym : symbols) {
                long hntRva = sectionVA + hntEntryOffsets.get(hntIdx);
                if (is64) {
                    writeLongLE(data, iltOff, hntRva);
                } else {
                    writeIntLE(data, iltOff, (int) hntRva);
                }
                iltOff += entrySize;
                hntIdx++;
            }
            // Null terminator for this ILT
            iltOff += entrySize;
        }

        // Write Hint/Name Table entries
        hntIdx = 0;
        for (String dll : dllNames) {
            for (String sym : byDll.get(dll)) {
                int off = hntEntryOffsets.get(hntIdx);
                writeShortLE(data, off, 0); // hint = 0
                byte[] nameBytes = sym.getBytes(StandardCharsets.UTF_8);
                System.arraycopy(nameBytes, 0, data, off + 2, nameBytes.length);
                // null terminator already zero from array init
                hntIdx++;
            }
        }

        // Write DLL name strings
        for (int i = 0; i < numDlls; i++) {
            byte[] nameBytes = dllNames.get(i).getBytes(StandardCharsets.UTF_8);
            System.arraycopy(nameBytes, 0, data, dllNameOffsets[i], nameBytes.length);
        }

        return data;
    }

    /**
     * Build the .edata (export table) section content.
     *
     * Layout:
     * - Export Directory Table (40 bytes)
     * - Export Address Table (4 bytes per export)
     * - Name Pointer Table (4 bytes per named export)
     * - Ordinal Table (2 bytes per named export)
     * - Export name strings
     * - DLL name string
     */
    private byte[] buildExportTable(long sectionVA, long[] userSectionVAs) {
        int numExports = exportRecords.size();

        // Sort exports by name for the name pointer table
        List<ExportRecord> sortedByName = new ArrayList<>(exportRecords);
        sortedByName.sort(Comparator.comparing(ExportRecord::name));

        int ordinalBase = exportRecords.stream().mapToInt(ExportRecord::ordinal).min().orElse(1);
        int maxOrdinal = exportRecords.stream().mapToInt(ExportRecord::ordinal).max().orElse(1);
        int numFunctions = maxOrdinal - ordinalBase + 1;
        int numNames = numExports; // all exports are named

        // Layout
        int edtSize = 40;
        int eatOffset = edtSize;
        int eatSize = numFunctions * 4;
        int nptOffset = eatOffset + eatSize;
        int nptSize = numNames * 4;
        int otOffset = nptOffset + nptSize;
        int otSize = numNames * 2;
        int stringsOffset = otOffset + otSize;

        // Compute string sizes
        int stringsSize = 0;
        int[] nameStringOffsets = new int[numNames];
        for (int i = 0; i < numNames; i++) {
            nameStringOffsets[i] = stringsOffset + stringsSize;
            stringsSize += sortedByName.get(i).name().length() + 1;
        }

        // DLL name (use soname if set, otherwise empty)
        int dllNameOffset = stringsOffset + stringsSize;
        String dllName = soname != null ? soname : "";
        stringsSize += dllName.length() + 1;

        int totalSize = stringsOffset + stringsSize;
        byte[] data = new byte[totalSize];

        // Write Export Directory Table
        writeIntLE(data, 0, 0); // Characteristics
        writeIntLE(data, 4, 0); // TimeDateStamp
        writeShortLE(data, 8, 0); // MajorVersion
        writeShortLE(data, 10, 0); // MinorVersion
        writeIntLE(data, 12, (int) (sectionVA + dllNameOffset)); // Name RVA
        writeIntLE(data, 16, ordinalBase); // OrdinalBase
        writeIntLE(data, 20, numFunctions); // NumberOfFunctions
        writeIntLE(data, 24, numNames); // NumberOfNames
        writeIntLE(data, 28, (int) (sectionVA + eatOffset)); // AddressOfFunctions RVA
        writeIntLE(data, 32, (int) (sectionVA + nptOffset)); // AddressOfNames RVA
        writeIntLE(data, 36, (int) (sectionVA + otOffset)); // AddressOfNameOrdinals RVA

        // Write Export Address Table (indexed by ordinal - ordinalBase)
        for (ExportRecord er : exportRecords) {
            int eatIdx = er.ordinal() - ordinalBase;
            // Compute RVA: find which section the marker is in and add section VA + offset
            long rva = computeExportRva(er, userSectionVAs);
            writeIntLE(data, eatOffset + eatIdx * 4, (int) rva);
        }

        // Write Name Pointer Table and Ordinal Table (sorted by name)
        for (int i = 0; i < numNames; i++) {
            ExportRecord er = sortedByName.get(i);
            writeIntLE(data, nptOffset + i * 4, (int) (sectionVA + nameStringOffsets[i]));
            writeShortLE(data, otOffset + i * 2, er.ordinal() - ordinalBase);
        }

        // Write name strings
        for (int i = 0; i < numNames; i++) {
            byte[] nameBytes = sortedByName.get(i).name().getBytes(StandardCharsets.UTF_8);
            System.arraycopy(nameBytes, 0, data, nameStringOffsets[i], nameBytes.length);
        }

        // Write DLL name
        byte[] dllNameBytes = dllName.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(dllNameBytes, 0, data, dllNameOffset, dllNameBytes.length);

        return data;
    }

    private long computeExportRva(ExportRecord er, long[] userSectionVAs) {
        if (er.location() == null) return 0;
        for (int i = 0; i < sectionWriters.size(); i++) {
            if (sectionWriters.get(i) == er.location().section()) {
                return userSectionVAs[i] + er.location().offset();
            }
        }
        return 0;
    }

    private static void writeIntLE(byte[] data, int offset, int value) {
        data[offset] = (byte) value;
        data[offset + 1] = (byte) (value >> 8);
        data[offset + 2] = (byte) (value >> 16);
        data[offset + 3] = (byte) (value >> 24);
    }

    private static void writeLongLE(byte[] data, int offset, long value) {
        writeIntLE(data, offset, (int) value);
        writeIntLE(data, offset + 4, (int) (value >> 32));
    }

    private static void writeShortLE(byte[] data, int offset, int value) {
        data[offset] = (byte) value;
        data[offset + 1] = (byte) (value >> 8);
    }

    private void writeDosStub(BufferedFile bfw) throws IOException {
        // Minimal DOS stub: "MZ" header + "This program cannot be run in DOS mode" message
        // e_lfanew at offset 0x3C points to PE signature at offset 128
        byte[] dosStub = new byte[128];
        dosStub[0] = 'M';
        dosStub[1] = 'Z';
        // e_lfanew = 128 (0x80) at offset 0x3C
        dosStub[0x3C] = (byte) 0x80;
        dosStub[0x3D] = 0;
        dosStub[0x3E] = 0;
        dosStub[0x3F] = 0;
        bfw.write(dosStub);
    }

    private void assembleCoff() throws IOException {
        // Build string table for symbol names > 8 bytes
        StringBuilder strTab = new StringBuilder();
        // String table starts with its own size (4 bytes), positions are relative to the start
        // We'll compute positions starting at offset 4
        int strTabHeaderSize = 4;
        int[] symNameOffsets = new int[symbols.size()];
        byte[][] symNameBytes = new byte[symbols.size()][];
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            byte[] nameBytes = se.name().getBytes(StandardCharsets.UTF_8);
            symNameBytes[i] = nameBytes;
            if (nameBytes.length <= 8) {
                symNameOffsets[i] = -1; // inline name
            } else {
                symNameOffsets[i] = strTabHeaderSize + strTab.length();
                strTab.append(se.name());
                strTab.append('\0');
            }
        }

        // Also build a string table for section names > 8 bytes
        int[] secNameOffsets = new int[sectionWriters.size()];
        byte[][] secNameBytesList = new byte[sectionWriters.size()][];
        for (int i = 0; i < sectionWriters.size(); i++) {
            CoffSectionWriterImpl sw = sectionWriters.get(i);
            byte[] nameBytes = sw.name().getBytes(StandardCharsets.UTF_8);
            secNameBytesList[i] = nameBytes;
            if (nameBytes.length <= 8) {
                secNameOffsets[i] = -1;
            } else {
                secNameOffsets[i] = strTabHeaderSize + strTab.length();
                strTab.append(sw.name());
                strTab.append('\0');
            }
        }

        int totalStringTableSize = strTabHeaderSize + strTab.length();

        // Write relocation data for each section (after the section data in the file)
        long[] relaOffsets = new long[sectionWriters.size()];
        for (int i = 0; i < sectionWriters.size(); i++) {
            var relocs = sectionWriters.get(i).relocations();
            if (!relocs.isEmpty()) {
                relaOffsets[i] = bfw.filePosition();
                for (var reloc : relocs) {
                    writeRelocationEntry(bfw, reloc);
                }
            }
        }

        // Write symbol table
        long symtabOffset = bfw.filePosition();
        int totalSymbolEntries = 0;
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            writeSymbolEntry(bfw, se, symNameBytes[i], symNameOffsets[i]);
            totalSymbolEntries++;
        }

        // Write string table
        bfw.writeInt(totalStringTableSize);
        if (! strTab.isEmpty()) {
            bfw.writeString(strTab.toString(), StandardCharsets.ISO_8859_1);
        }

        // Flush before doing the data shuffle
        bfw.flush();

        // Phase 2: Shuffle data to insert section headers after the COFF header
        // COFF layout is:
        //   [COFF Header 20 bytes]
        //   [Section Headers: numSections * 40 bytes]
        //   [Section Data...]
        //   [Relocation Data...]
        //   [Symbol Table...]
        //   [String Table...]
        //
        // We already wrote section data starting at offset 20, but it should start
        // at offset 20 + numSections * 40. We need to shift everything.

        int numSections = sectionWriters.size();
        long sectionHeadersSize = (long) numSections * 40;
        long headerAndSHSize = 20 + sectionHeadersSize;

        // Read back all written data (section data + relocs + symtab + strtab)
        long totalWrittenAfterHeader = bfw.filePosition() - 20;
        byte[] allData = new byte[(int) totalWrittenAfterHeader];
        bfw.seek(20);
        bfw.readFully(allData);

        // Rewrite: shift all data by sectionHeadersSize to make room for section headers
        bfw.setLength(headerAndSHSize + totalWrittenAfterHeader);

        // Write section data at the correct offset
        bfw.seek(headerAndSHSize);
        bfw.write(allData);

        // Phase 3: Write section headers and COFF header using a fresh BFW
        // Adjust all offsets by sectionHeadersSize
        for (int i = 0; i < sectionWriters.size(); i++) {
            if (relaOffsets[i] != 0) {
                relaOffsets[i] += sectionHeadersSize;
            }
        }
        symtabOffset += sectionHeadersSize;

        // Compute section data offsets
        long[] sectionDataOffsets = new long[numSections];
        long currentOff = headerAndSHSize;
        for (int i = 0; i < numSections; i++) {
            sectionDataOffsets[i] = currentOff;
            currentOff += sectionWriters.get(i).dataSize();
        }

        // Write section headers at offset 20
        bfw.seek(20);
        for (int i = 0; i < numSections; i++) {
            CoffSectionWriterImpl sw = sectionWriters.get(i);

            // Section name (8 bytes)
            writeSectionName(bfw, secNameBytesList[i], secNameOffsets[i]);

            int coffChars = sw.computeCoffCharacteristics();

            bfw.writeInt(0); // VirtualSize
            bfw.writeInt(0); // VirtualAddress
            bfw.writeInt((int) sw.dataSize()); // SizeOfRawData
            bfw.writeInt(sw.dataSize() > 0 ? (int) sectionDataOffsets[i] : 0); // PointerToRawData
            var relocs = sw.relocations();
            bfw.writeInt(relocs.isEmpty() ? 0 : (int) relaOffsets[i]); // PointerToRelocations
            bfw.writeInt(0); // PointerToLinenumbers
            bfw.writeShort(relocs.size()); // NumberOfRelocations
            bfw.writeShort(0); // NumberOfLinenumbers
            bfw.writeInt(coffChars); // Characteristics
        }

        // Write COFF header at offset 0
        bfw.seek(0);
        bfw.writeShort(coffMachineCode()); // Machine
        bfw.writeShort(numSections); // NumberOfSections
        bfw.writeInt((int) (System.currentTimeMillis() / 1000)); // TimeDateStamp
        bfw.writeInt((int) symtabOffset); // PointerToSymbolTable
        bfw.writeInt(totalSymbolEntries); // NumberOfSymbols
        bfw.writeShort(0); // SizeOfOptionalHeader
        bfw.writeShort(0); // Characteristics
        bfw.flush();
    }

    private void writeSymbolEntry(BufferedFile bfw, SymbolEntry se, byte[] nameBytes, int stringTableOffset)
            throws IOException {
        // Name: 8 bytes
        if (stringTableOffset >= 0) {
            // Long name: first 4 bytes = 0, next 4 bytes = offset into string table
            bfw.writeInt(0);
            bfw.writeInt(stringTableOffset);
        } else {
            // Short name: up to 8 bytes, null-padded
            byte[] name8 = new byte[8];
            System.arraycopy(nameBytes, 0, name8, 0, Math.min(nameBytes.length, 8));
            bfw.write(name8);
        }

        // Value: 4 bytes
        long value = 0;
        int shndx = 0; // 0 = IMAGE_SYM_UNDEFINED
        if (!se.undefined() && se.location() != null) {
            for (int i = 0; i < sectionWriters.size(); i++) {
                if (sectionWriters.get(i) == se.location().section()) {
                    shndx = i + 1; // 1-based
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
        int storageClass = switch (se.binding()) {
            case LOCAL -> 3;  // IMAGE_SYM_CLASS_STATIC
            case GLOBAL -> 2; // IMAGE_SYM_CLASS_EXTERNAL
            case WEAK -> 105; // IMAGE_SYM_CLASS_WEAK_EXTERNAL
        };
        bfw.writeByte(storageClass);

        // NumberOfAuxSymbols: 1 byte
        bfw.writeByte(0);
    }

    private void writeRelocationEntry(BufferedFile bfw, CoffSectionWriterImpl.RelocationEntry re) throws IOException {
        int symIdx = findSymbolIndex(re.symbolName());
        bfw.writeInt((int) re.offset()); // VirtualAddress
        bfw.writeInt(symIdx); // SymbolTableIndex
        bfw.writeShort(re.typeCode()); // Type
    }

    private int findSymbolIndex(String name) {
        for (int i = 0; i < symbols.size(); i++) {
            if (symbols.get(i).name().equals(name)) return i;
        }
        return 0;
    }

    private void writeSectionName(BufferedFile bfw, byte[] nameBytes, int stringTableOffset) throws IOException {
        byte[] name8 = new byte[8];
        if (stringTableOffset >= 0) {
            // Write '/' followed by decimal offset, null-padded to 8 bytes
            name8[0] = '/';
            byte[] offsetStr = Integer.toString(stringTableOffset).getBytes(StandardCharsets.US_ASCII);
            System.arraycopy(offsetStr, 0, name8, 1, Math.min(offsetStr.length, 7));
        } else {
            // Short name: up to 8 bytes, null-padded
            System.arraycopy(nameBytes, 0, name8, 0, Math.min(nameBytes.length, 8));
        }
        bfw.write(name8);
    }

    private static long alignUp(long value, int alignment) {
        return (value + alignment - 1) & ~((long) alignment - 1);
    }

    private int coffMachineCode() {
        return switch (machineType) {
            case X86 -> CoffMachineType.IMAGE_FILE_MACHINE_I386.rawValue();
            case X86_64 -> CoffMachineType.IMAGE_FILE_MACHINE_AMD64.rawValue();
            case ARM -> CoffMachineType.IMAGE_FILE_MACHINE_ARMNT.rawValue();
            case AARCH64 -> CoffMachineType.IMAGE_FILE_MACHINE_ARM64.rawValue();
            case PPC32 -> CoffMachineType.IMAGE_FILE_MACHINE_POWERPC.rawValue();
            case RISCV32 -> CoffMachineType.IMAGE_FILE_MACHINE_RISCV32.rawValue();
            case RISCV64 -> CoffMachineType.IMAGE_FILE_MACHINE_RISCV64.rawValue();
            case LOONGARCH64 -> CoffMachineType.IMAGE_FILE_MACHINE_LOONGARCH64.rawValue();
            default -> CoffMachineType.IMAGE_FILE_MACHINE_UNKNOWN.rawValue();
        };
    }
}
