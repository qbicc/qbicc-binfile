package org.qbicc.binfile.macho;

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
 * Implementation of {@link MachOBinaryFileWriter} that writes Mach-O object files
 * using a {@link BufferedFile}.
 * <p>
 * Sections, symbols, and segments are collected during writing and assembled into the
 * final Mach-O layout (header, load commands, section data, relocations, symbol table,
 * and string table) when the writer is {@linkplain #close() closed}.
 */
final class MachOBinaryFileWriterImpl implements MachOBinaryFileWriter {
    private final MachineType machineType;
    private final BinaryFileType fileType;
    private final ByteOrder byteOrder;
    private final boolean is64;
    final BufferedFile bfw;
    private final List<MachOSectionWriterImpl> sectionWriters = new ArrayList<>();
    private final List<MachOSegmentWriterImpl> segmentWriters = new ArrayList<>();
    private final List<SymbolEntry> symbols = new ArrayList<>();
    private final List<String> neededLibraries = new ArrayList<>();
    private long entryPoint;
    private String interpreterPath;
    private String soname;
    private boolean closed;

    static final class SymbolEntry {
        private final String name;
        private final Marker location;
        private final SymbolBinding binding;
        private final boolean undefined;

        SymbolEntry(String name, Marker location, SymbolBinding binding,
            boolean undefined) {
            this.name = name;
            this.location = location;
            this.binding = binding;
            this.undefined = undefined;
        }

        String name() { return name; }
        Marker location() { return location; }
        SymbolBinding binding() { return binding; }
        boolean undefined() { return undefined; }
    }

    /**
     * Construct a new Mach-O binary file writer.
     *
     * @param outputPath  the file path to write the Mach-O file to
     * @param machineType the target machine type
     * @param fileType the type of binary to produce
     * @throws IOException if the output file cannot be created or the machine type is unsupported
     */
    public MachOBinaryFileWriterImpl(Path outputPath, MachineType machineType, BinaryFileType fileType) throws IOException {
        Objects.requireNonNull(outputPath, "outputPath");
        this.machineType = Objects.requireNonNull(machineType, "machineType");
        this.fileType = Objects.requireNonNull(fileType, "fileType");
        validateMachineType(machineType);
        this.byteOrder = machineType.byteOrder();
        this.is64 = machineType.is64Bit();
        this.bfw = Files2.openBuffered(outputPath,
                StandardOpenOption.READ, StandardOpenOption.WRITE, StandardOpenOption.CREATE,
                ByteOrderOption.of(byteOrder));
        // Reserve space for Mach-O header
        long headerSize = is64 ? 32 : 28;
        bfw.setLength(headerSize);
        bfw.seek(headerSize);
    }

    private static void validateMachineType(MachineType mt) throws IOException {
        switch (mt) {
            case X86, X86_64, ARM, AARCH64, PPC32, PPC64 -> {}
            default -> throw new IOException("Unsupported machine type for Mach-O: " + mt);
        }
    }

    @Override
    public BinaryFileFormat format() {
        return BinaryFileFormat.MACH_O;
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
        return byteOrder;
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
        MachOSectionWriterImpl writer = new MachOSectionWriterImpl(this, name, flags, bfw,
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
        symbols.add(new SymbolEntry(name, location, binding, false));
        return new SymbolRef(name);
    }

    @Override
    public SymbolRef addUndefinedSymbol(String name, SymbolBinding binding) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(binding, "binding");
        symbols.add(new SymbolEntry(name, null, binding, true));
        return new SymbolRef(name);
    }

    @Override
    public SegmentWriter addSegment(SegmentFlag... flags) {
        Objects.requireNonNull(flags, "flags");
        MachOSegmentWriterImpl writer = new MachOSegmentWriterImpl(flags);
        segmentWriters.add(writer);
        return writer;
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        try {
            // Close all section writers
            for (MachOSectionWriterImpl sw : sectionWriters) {
                sw.close();
            }
            // Close all segment writers
            for (MachOSegmentWriterImpl sw : segmentWriters) {
                sw.close();
            }
            assemble();
        } finally {
            bfw.close();
        }
    }

    private record SegmentDesc(String name, int[] sectionIndices, boolean inferSectionSegNames,
                               long virtualAddress, long memorySize, int alignment,
                               int maxProtection, int initialProtection) {}

    private void assemble() throws IOException {
        // Mach-O object file layout:
        // 1. Header (28 or 32 bytes)
        // 2. Load commands (LC_SEGMENT/LC_SEGMENT_64 with section headers, LC_SYMTAB)
        // 3. Section data
        // 4. Relocation entries
        // 5. Symbol table
        // 6. String table

        long headerSize = is64 ? 32 : 28;

        // Save section data that was written to the file (starting at headerSize)
        // because load commands will be written over that region
        bfw.flush();
        long rawDataEnd = bfw.length();
        byte[] sectionDataBuffer = null;
        if (rawDataEnd > headerSize) {
            sectionDataBuffer = new byte[(int) (rawDataEnd - headerSize)];
            bfw.seek(headerSize);
            bfw.readFully(sectionDataBuffer);
        }

        // Build segment descriptors: either from explicit segment writers or a single default
        List<SegmentDesc> segments = buildSegmentDescriptors();

        // Calculate load command sizes
        int sectionHeaderSize = is64 ? 80 : 68;
        int segBaseCmdSize = is64 ? 72 : 56;
        int totalSegmentCmdSize = 0;
        for (SegmentDesc seg : segments) {
            totalSegmentCmdSize += segBaseCmdSize + seg.sectionIndices().length * sectionHeaderSize;
        }
        int symtabCmdSize = 24; // cmd(4) + cmdsize(4) + symoff(4) + nsyms(4) + stroff(4) + strsize(4)
        int dynamicCmdSize = 0;
        int dynamicCmdCount = 0;
        if (isDynamic()) {
            if (fileType == BinaryFileType.EXECUTABLE) {
                dynamicCmdSize += 24; // LC_MAIN: cmd(4)+cmdsize(4)+entryoff(8)+stacksize(8)
                dynamicCmdCount++;
            }
            if (interpreterPath != null) {
                dynamicCmdSize += (int) alignUp(12 + interpreterPath.length() + 1, 4);
                dynamicCmdCount++;
            }
            for (String lib : neededLibraries) {
                dynamicCmdSize += (int) alignUp(24 + lib.length() + 1, 4);
                dynamicCmdCount++;
            }
            if (fileType == BinaryFileType.SHARED_LIBRARY && soname != null) {
                dynamicCmdSize += (int) alignUp(24 + soname.length() + 1, 4);
                dynamicCmdCount++;
            }
        }
        int totalLoadCommandSize = totalSegmentCmdSize + symtabCmdSize + dynamicCmdSize;
        int ncmds = segments.size() + 1 + dynamicCmdCount; // segments + LC_SYMTAB + dynamic cmds

        // Section data starts after header + load commands, aligned
        long sectionDataStart = headerSize + totalLoadCommandSize;
        // Align to pointer size boundary
        int ptrAlign = is64 ? 8 : 4;
        sectionDataStart = alignUp(sectionDataStart, ptrAlign);

        // Compute section offsets and total section data size
        long[] sectionOffsets = new long[sectionWriters.size()];
        long[] sectionSizes = new long[sectionWriters.size()];
        long currentOffset = sectionDataStart;
        for (int i = 0; i < sectionWriters.size(); i++) {
            MachOSectionWriterImpl sw = sectionWriters.get(i);
            int align = sw.sectionAlignment();
            currentOffset = alignUp(currentOffset, align);
            sectionOffsets[i] = currentOffset;
            sectionSizes[i] = sw.dataSize();
            currentOffset += sw.dataSize();
        }
        long sectionDataEnd = currentOffset;

        // Relocation entries follow section data
        long[] relocOffsets = new long[sectionWriters.size()];
        int[] relocCounts = new int[sectionWriters.size()];
        long currentRelocOffset = sectionDataEnd;
        for (int i = 0; i < sectionWriters.size(); i++) {
            var relocs = sectionWriters.get(i).relocations();
            relocCounts[i] = relocs.size();
            if (!relocs.isEmpty()) {
                relocOffsets[i] = currentRelocOffset;
                currentRelocOffset += (long) relocs.size() * 8;
            }
        }

        // Symbol table follows relocations
        long symtabOffset = currentRelocOffset;
        int nlistSize = is64 ? 16 : 12;
        // Count symbols: local first, then external
        int localCount = 0;
        int externalCount = 0;
        for (SymbolEntry se : symbols) {
            if (se.binding() == SymbolBinding.LOCAL) {
                localCount++;
            } else {
                externalCount++;
            }
        }
        int totalSymbols = localCount + externalCount;
        long symtabSize = (long) totalSymbols * nlistSize;

        // String table follows symbol table
        long strtabOffset = symtabOffset + symtabSize;
        StringBuilder strTab = new StringBuilder();
        strTab.append('\0'); // Index 0 is always a null byte
        int[] symNameOffsets = new int[symbols.size()];
        for (int i = 0; i < symbols.size(); i++) {
            symNameOffsets[i] = strTab.length();
            strTab.append(symbols.get(i).name());
            strTab.append('\0');
        }
        int strtabSize = strTab.length();

        // Now write everything

        // Seek past the header to write load commands
        bfw.seek(headerSize);

        // Write LC_SEGMENT / LC_SEGMENT_64 for each segment
        int segCmd = is64 ? 25 : 1;
        for (SegmentDesc seg : segments) {
            int[] indices = seg.sectionIndices();
            int segCmdSize = segBaseCmdSize + indices.length * sectionHeaderSize;
            bfw.writeInt(segCmd);
            bfw.writeInt(segCmdSize);
            writeFixedString(bfw, seg.name(), 16);

            // Compute file offset and file size from included sections
            long segFileOff = 0;
            long segFileSize = 0;
            if (indices.length > 0) {
                long minOff = Long.MAX_VALUE;
                long maxEnd = 0;
                for (int idx : indices) {
                    long off = sectionOffsets[idx];
                    long end = off + sectionSizes[idx];
                    if (off < minOff) minOff = off;
                    if (end > maxEnd) maxEnd = end;
                }
                segFileOff = minOff;
                segFileSize = maxEnd - minOff;
            }
            long segVmSize = seg.memorySize() > 0 ? seg.memorySize() : segFileSize;

            if (is64) {
                bfw.writeLong(seg.virtualAddress()); // vmaddr
                bfw.writeLong(segVmSize); // vmsize
                bfw.writeLong(segFileOff); // fileoff
                bfw.writeLong(segFileSize); // filesize
            } else {
                bfw.writeInt((int) seg.virtualAddress()); // vmaddr
                bfw.writeInt((int) segVmSize); // vmsize
                bfw.writeInt((int) segFileOff); // fileoff
                bfw.writeInt((int) segFileSize); // filesize
            }
            bfw.writeInt(seg.maxProtection()); // maxprot
            bfw.writeInt(seg.initialProtection()); // initprot
            bfw.writeInt(indices.length); // nsects
            bfw.writeInt(0); // flags

            // Write section headers for this segment's sections
            long vmAddr = seg.virtualAddress();
            for (int idx : indices) {
                MachOSectionWriterImpl sw = sectionWriters.get(idx);
                String secSegName = seg.inferSectionSegNames() ? inferSegmentName(sw) : seg.name();
                writeFixedString(bfw, sw.name(), 16);  // sectname
                writeFixedString(bfw, secSegName, 16); // segname
                if (is64) {
                    bfw.writeLong(vmAddr); // addr
                    bfw.writeLong(sectionSizes[idx]); // size
                } else {
                    bfw.writeInt((int) vmAddr); // addr
                    bfw.writeInt((int) sectionSizes[idx]); // size
                }
                bfw.writeInt((int) sectionOffsets[idx]); // offset
                bfw.writeInt(Integer.numberOfTrailingZeros(sw.sectionAlignment())); // align (log2)
                bfw.writeInt(relocCounts[idx] > 0 ? (int) relocOffsets[idx] : 0); // reloff
                bfw.writeInt(relocCounts[idx]); // nreloc
                bfw.writeInt(sw.computeMachOSectionFlags()); // flags
                bfw.writeInt(0); // reserved1
                bfw.writeInt(0); // reserved2
                if (is64) {
                    bfw.writeInt(0); // reserved3 (64-bit only)
                }
                vmAddr += sectionSizes[idx];
            }
        }

        // Write LC_SYMTAB
        bfw.writeInt(2); // LC_SYMTAB
        bfw.writeInt(symtabCmdSize);
        bfw.writeInt((int) symtabOffset);
        bfw.writeInt(totalSymbols);
        bfw.writeInt((int) strtabOffset);
        bfw.writeInt(strtabSize);

        // Write dynamic load commands for executables/dylibs
        if (isDynamic()) {
            // LC_MAIN for executables
            if (fileType == BinaryFileType.EXECUTABLE) {
                bfw.writeInt(MachOLoadCommandType.LC_MAIN.rawValue());
                bfw.writeInt(24); // cmdsize
                bfw.writeLong(entryPoint); // entryoff
                bfw.writeLong(0); // stacksize (default)
            }
            // LC_LOAD_DYLINKER
            if (interpreterPath != null) {
                writeLcString(bfw, MachOLoadCommandType.LC_LOAD_DYLINKER.rawValue(), interpreterPath);
            }
            // LC_LOAD_DYLIB for each needed library
            for (String lib : neededLibraries) {
                writeLcDylib(bfw, MachOLoadCommandType.LC_LOAD_DYLIB.rawValue(), lib);
            }
            // LC_ID_DYLIB for shared libraries
            if (fileType == BinaryFileType.SHARED_LIBRARY && soname != null) {
                writeLcDylib(bfw, MachOLoadCommandType.LC_ID_DYLIB.rawValue(), soname);
            }
        }

        // Write section data from saved buffer at correct file offsets
        // The buffer contains section data written sequentially starting from position 0
        if (sectionDataBuffer != null) {
            int bufferPos = 0;
            for (int i = 0; i < sectionWriters.size(); i++) {
                int dataLen = (int) sectionSizes[i];
                // Pad from current position to this section's target offset
                bfw.seek(sectionOffsets[i]);
                bfw.write(sectionDataBuffer, bufferPos, dataLen);
                bufferPos += dataLen;
            }
        }
        bfw.seek(sectionDataEnd);

        // Write relocation entries
        for (MachOSectionWriterImpl sectionWriter : sectionWriters) {
            for (var reloc : sectionWriter.relocations()) {
                writeRelocationEntry(bfw, reloc);
            }
        }

        // Write symbol table entries
        // Local symbols first
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            if (se.binding() == SymbolBinding.LOCAL) {
                writeSymbolEntry(bfw, se, symNameOffsets[i]);
            }
        }
        // Then external symbols
        for (int i = 0; i < symbols.size(); i++) {
            SymbolEntry se = symbols.get(i);
            if (se.binding() != SymbolBinding.LOCAL) {
                writeSymbolEntry(bfw, se, symNameOffsets[i]);
            }
        }

        // Write string table
        bfw.writeString(strTab.toString(), StandardCharsets.ISO_8859_1);

        // Now write the Mach-O header at the beginning
        bfw.seek(0);
        int magic = is64
                ? (byteOrder == ByteOrder.LITTLE_ENDIAN ? 0xCFFAEDFE : 0xFEEDFACF)
                : (byteOrder == ByteOrder.LITTLE_ENDIAN ? 0xCEFAEDFE : 0xFEEDFACE);
        bfw.writeInt(magic);
        bfw.writeInt(machOCpuType());     // cputype
        bfw.writeInt(machOCpuSubtype());  // cpusubtype
        bfw.writeInt(machOFileType());
        bfw.writeInt(ncmds);              // ncmds
        bfw.writeInt(totalLoadCommandSize); // sizeofcmds
        bfw.writeInt(0);                  // flags
        if (is64) {
            bfw.writeInt(0);              // reserved
        }
        bfw.flush();
    }

    private List<SegmentDesc> buildSegmentDescriptors() {
        if (segmentWriters.isEmpty()) {
            // Default: single unnamed segment containing all sections, with per-section segname inference
            int[] allIndices = new int[sectionWriters.size()];
            for (int i = 0; i < allIndices.length; i++) {
                allIndices[i] = i;
            }
            return List.of(new SegmentDesc("", allIndices, true, 0, 0, 1, 0x07, 0x07));
        }
        List<SegmentDesc> segments = new ArrayList<>();
        for (MachOSegmentWriterImpl sw : segmentWriters) {
            List<SectionWriter> included = sw.includedSections();
            int[] indices = new int[included.size()];
            int idx = 0;
            for (SectionWriter sec : included) {
                for (int i = 0; i < sectionWriters.size(); i++) {
                    if (sectionWriters.get(i) == sec) {
                        indices[idx++] = i;
                        break;
                    }
                }
            }
            segments.add(new SegmentDesc(sw.segmentName(), indices, false,
                    sw.virtualAddress(), sw.memorySize(), sw.alignment(),
                    sw.maxProt(), sw.initProt()));
        }
        return segments;
    }

    private String inferSegmentName(MachOSectionWriterImpl sw) {
        if (sw.hasExecInstr()) {
            return "__TEXT";
        }
        var flags = sw.sectionFlags();
        if (flags.contains(SectionFlag.WRITE)) return "__DATA";
        if (flags.contains(SectionFlag.DEBUG)) return "__DWARF";
        return "__TEXT";
    }

    private void writeSymbolEntry(BufferedFile bfw, SymbolEntry se, int nameOffset) throws IOException {
        int n_type = 0;
        int n_sect = 0;
        int n_desc = 0;
        long n_value = 0;

        if (se.undefined()) {
            // N_UNDF | N_EXT
            n_type = 0x01; // N_EXT
        } else if (se.location() != null) {
            // N_SECT (defined in a section)
            n_type = 0x0E; // N_SECT
            // Find section index (1-based)
            for (int i = 0; i < sectionWriters.size(); i++) {
                if (sectionWriters.get(i) == se.location().section()) {
                    n_sect = i + 1;
                    n_value = se.location().offset();
                    break;
                }
            }
        }

        // Set N_EXT for global/weak symbols
        if (se.binding() == SymbolBinding.GLOBAL || se.binding() == SymbolBinding.WEAK) {
            n_type |= 0x01; // N_EXT
        }

        // Set N_WEAK_DEF for weak symbols
        if (se.binding() == SymbolBinding.WEAK) {
            n_desc |= 0x0080; // N_WEAK_DEF
        }

        bfw.writeInt(nameOffset);                            // n_strx
        bfw.writeByte(n_type);                               // n_type
        bfw.writeByte(n_sect);                               // n_sect
        bfw.writeShort(n_desc);                              // n_desc
        if (is64) {
            bfw.writeLong(n_value);                          // n_value
        } else {
            bfw.writeInt((int) n_value);                     // n_value
        }
    }

    private void writeRelocationEntry(BufferedFile bfw, MachOSectionWriterImpl.RelocationEntry re) throws IOException {
        int symIdx = findSymbolIndex(re.symbolName());
        bfw.writeInt((int) re.offset()); // r_address
        // r_info: symbolnum(24), pcrel(1), length(2), extern(1), type(4)
        int r_info = (symIdx & 0x00FFFFFF)
                | ((re.pcRelative() ? 1 : 0) << 24)
                | ((re.length() & 0x3) << 25)
                | (1 << 27)  // extern = true (symbol-based relocation)
                | ((re.typeCode() & 0xF) << 28);
        bfw.writeInt(r_info);
    }

    private int findSymbolIndex(String name) {
        // Local symbols first, then external
        int idx = 0;
        for (SymbolEntry se : symbols) {
            if (se.binding() == SymbolBinding.LOCAL) {
                if (se.name().equals(name)) return idx;
                idx++;
            }
        }
        for (SymbolEntry se : symbols) {
            if (se.binding() != SymbolBinding.LOCAL) {
                if (se.name().equals(name)) return idx;
                idx++;
            }
        }
        return 0;
    }

    private boolean isDynamic() {
        return fileType == BinaryFileType.EXECUTABLE || fileType == BinaryFileType.SHARED_LIBRARY;
    }

    private int machOFileType() {
        return switch (fileType) {
            case OBJECT -> MachOFileType.MH_OBJECT.rawValue();
            case EXECUTABLE -> MachOFileType.MH_EXECUTE.rawValue();
            case SHARED_LIBRARY -> MachOFileType.MH_DYLIB.rawValue();
            case CORE_DUMP -> MachOFileType.MH_CORE.rawValue();
        };
    }

    private void writeLcString(BufferedFile bfw, int cmd, String value) throws IOException {
        byte[] strBytes = value.getBytes(StandardCharsets.UTF_8);
        int cmdsize = (int) alignUp(12 + strBytes.length + 1, 4);
        bfw.writeInt(cmd);
        bfw.writeInt(cmdsize);
        bfw.writeInt(12); // name offset (after cmd + cmdsize + offset fields)
        bfw.write(strBytes);
        bfw.writeByte(0); // null terminator
        // Pad to 4-byte alignment
        int written = 12 + strBytes.length + 1;
        int pad = cmdsize - written;
        if (pad > 0) bfw.writeZeros(pad);
    }

    private void writeLcDylib(BufferedFile bfw, int cmd, String name) throws IOException {
        byte[] strBytes = name.getBytes(StandardCharsets.UTF_8);
        int cmdsize = (int) alignUp(24 + strBytes.length + 1, 4);
        bfw.writeInt(cmd);
        bfw.writeInt(cmdsize);
        bfw.writeInt(24); // name offset (after cmd+cmdsize+offset+timestamp+currentVersion+compatVersion)
        bfw.writeInt(0); // timestamp
        bfw.writeInt(0x00010000); // current_version: 1.0.0
        bfw.writeInt(0x00010000); // compatibility_version: 1.0.0
        bfw.write(strBytes);
        bfw.writeByte(0); // null terminator
        int written = 24 + strBytes.length + 1;
        int pad = cmdsize - written;
        if (pad > 0) bfw.writeZeros(pad);
    }

    private int machOCpuType() {
        return switch (machineType) {
            case X86 -> MachOCpuType.CPU_TYPE_X86.rawValue();
            case X86_64 -> MachOCpuType.CPU_TYPE_X86_64.rawValue();
            case ARM -> MachOCpuType.CPU_TYPE_ARM.rawValue();
            case AARCH64 -> MachOCpuType.CPU_TYPE_ARM64.rawValue();
            case PPC32 -> MachOCpuType.CPU_TYPE_POWERPC.rawValue();
            case PPC64 -> MachOCpuType.CPU_TYPE_POWERPC64.rawValue();
            default -> 0;
        };
    }

    private int machOCpuSubtype() {
        return switch (machineType) {
            case X86 -> MachOX86CpuSubtype.CPU_SUBTYPE_X86_ALL.rawValue();
            case X86_64 -> MachOX86_64CpuSubtype.CPU_SUBTYPE_X86_64_ALL.rawValue();
            case ARM -> MachOArmCpuSubtype.CPU_SUBTYPE_ARM_ALL.rawValue();
            case AARCH64 -> MachOArm64CpuSubtype.CPU_SUBTYPE_ARM64_ALL.rawValue();
            case PPC32, PPC64 -> MachOPpcCpuSubtype.CPU_SUBTYPE_POWERPC_ALL.rawValue();
            default -> 0;
        };
    }

    private static long alignUp(long value, int alignment) {
        return (value + alignment - 1) & ~((long) alignment - 1);
    }

    private static void writeFixedString(BufferedFile bfw, String s, int length) throws IOException {
        byte[] bytes = new byte[length];
        byte[] strBytes = s.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(strBytes, 0, bytes, 0, Math.min(strBytes.length, length));
        bfw.write(bytes);
    }
}
