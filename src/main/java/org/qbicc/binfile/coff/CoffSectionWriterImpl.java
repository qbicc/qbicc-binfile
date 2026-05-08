package org.qbicc.binfile.coff;

import java.io.IOException;
import java.lang.foreign.MemorySegment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.function.LongUnaryOperator;

import io.smallrye.common.io.BufferedFile;
import io.smallrye.common.io.ByteOrderOption;
import io.smallrye.common.io.Files2;
import org.qbicc.binfile.Marker;
import org.qbicc.binfile.RelocationType;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolDefinition;
import org.qbicc.binfile.SymbolRef;
import org.qbicc.binfile.SymbolType;

/**
 * Implementation of {@link CoffSectionWriter} that writes section data to a
 * {@link BufferedFile}, either directly to the main output file or to a
 * temporary file that is merged on close.
 */
final class CoffSectionWriterImpl implements CoffSectionWriter {
    private final CoffBinaryFileWriterImpl writer;
    private final String name;
    private final Set<SectionFlag> flags;
    private final BufferedFile bfw;
    private final boolean usesMainFile;
    private final Path tempFile;
    private long dataOffsetInFile; // offset where this section's data starts in the main file
    private final List<RelocationEntry> relocations = new ArrayList<>();
    private int sectionAlignment = 1;
    private long cachedPosition;
    private boolean closed;

    record RelocationEntry(long offset, String symbolName, int typeCode, long addend) {}

    CoffSectionWriterImpl(CoffBinaryFileWriterImpl writer, String name, SectionFlag[] flags,
                          BufferedFile mainFile, boolean first) throws IOException {
        this.writer = writer;
        this.name = name;
        this.flags = Set.of(flags);
        if (first) {
            // First section writes directly to the main file
            this.bfw = mainFile;
            this.usesMainFile = true;
            this.tempFile = null;
            this.dataOffsetInFile = mainFile.filePosition();
        } else {
            // Additional sections use temp files
            this.tempFile = Files.createTempFile("qbicc-coff-section-", ".tmp");
            this.bfw = Files2.openBuffered(tempFile,
                    StandardOpenOption.READ, StandardOpenOption.WRITE,
                    ByteOrderOption.of(writer.byteOrder()));
            this.usesMainFile = false;
            this.dataOffsetInFile = -1;
        }
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public long position() {
        if (closed) {
            return cachedPosition;
        }
        try {
            return usesMainFile ? bfw.filePosition() - dataOffsetInFile : bfw.filePosition();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to get file position", e);
        }
    }

    @Override
    public Marker mark() {
        return new Marker(this, position());
    }

    @Override
    public SymbolDefinition defineSymbol(String name, SymbolBinding binding, SymbolType type) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(binding, "binding");
        Objects.requireNonNull(type, "type");
        Marker marker = mark();
        writer.addSymbol(name, marker, binding, type);
        return new SymbolDefinition(name, this, position(), _ -> {});
    }

    @Override
    public void writeByte(int value) throws IOException {
        bfw.writeByte(value);
    }

    @Override
    public void writeShort(int value) throws IOException {
        bfw.writeShort(value);
    }

    @Override
    public void writeInt(int value) throws IOException {
        bfw.writeInt(value);
    }

    @Override
    public void writeLong(long value) throws IOException {
        bfw.writeLong(value);
    }

    @Override
    public void writeBytes(byte[] data) throws IOException {
        bfw.write(data);
    }

    @Override
    public void writeBytes(byte[] data, int offset, int length) throws IOException {
        bfw.write(data, offset, length);
    }

    @Override
    public void writeBytes(MemorySegment segment) throws IOException {
        writeBytes(segment, 0, segment.byteSize());
    }

    @Override
    public void writeBytes(MemorySegment segment, long offset, long length) throws IOException {
        bfw.write(segment.asSlice(offset, length).asByteBuffer());
    }

    @Override
    public void writeZeroes(long count) throws IOException {
        bfw.writeZeros(count);
    }

    @Override
    public void align(int alignment) throws IOException {
        if (alignment <= 1) return;
        if (Integer.bitCount(alignment) != 1) {
            throw new IllegalArgumentException("Alignment must be a power of two: " + alignment);
        }
        long pos = position();
        long pad = (alignment - (pos % alignment)) % alignment;
        if (pad > 0) {
            writeZeroes(pad);
        }
        if (alignment > sectionAlignment) {
            sectionAlignment = alignment;
        }
    }

    @Override
    public void addRelocation(Marker location, SymbolRef symbol, RelocationType type, long addend) {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(type, "type");
        if (!(type instanceof CoffRelocationType)) {
            throw new IllegalArgumentException("Relocation type must be a COFF relocation type");
        }
        relocations.add(new RelocationEntry(location.offset(), symbol.name(), type.code(), addend));
    }

    @Override
    public void addRelocation(SymbolRef symbol, RelocationType type, long addend) {
        addRelocation(mark(), symbol, type, addend);
    }

    @Override
    public void fixupByte(Marker location, IntUnaryOperator fixupOperation) throws IOException {
        long off = filePosition(location);
        bfw.writeByte(off, fixupOperation.applyAsInt(bfw.readByte(off)));
    }

    @Override
    public void fixupByte(Marker location, int value) throws IOException {
        bfw.writeByte(filePosition(location), value);
    }

    @Override
    public void fixupShort(Marker location, IntUnaryOperator fixupOperation) throws IOException {
        long off = filePosition(location);
        bfw.writeShort(off, fixupOperation.applyAsInt(bfw.readUnsignedShort(off)));
    }

    @Override
    public void fixupShort(Marker location, int value) throws IOException {
        bfw.writeShort(filePosition(location), value);
    }

    @Override
    public void fixupInt(Marker location, IntUnaryOperator fixupOperation) throws IOException {
        long off = filePosition(location);
        bfw.writeInt(off, fixupOperation.applyAsInt(bfw.readInt(off)));
    }

    @Override
    public void fixupInt(Marker location, int value) throws IOException {
        bfw.writeInt(filePosition(location), value);
    }

    @Override
    public void fixupLong(Marker location, LongUnaryOperator fixupOperation) throws IOException {
        long off = filePosition(location);
        bfw.writeLong(off, fixupOperation.applyAsLong(bfw.readLong(off)));
    }

    @Override
    public void fixupLong(Marker location, long value) throws IOException {
        bfw.writeLong(filePosition(location), value);
    }

    @Override
    public void close() throws IOException {
        if (! closed) {
            cachedPosition = position();
            closed = true;
            if (! usesMainFile) {
                // Merge temp file data into main file
                dataOffsetInFile = writer.bfw.filePosition();
                bfw.seek(0);
                bfw.transferTo(writer.bfw.outputStream());
                bfw.close();
                if (tempFile != null) {
                    Files.deleteIfExists(tempFile);
                }
            } else {
                bfw.flush();
            }
        }
    }

    List<RelocationEntry> relocations() {
        return Collections.unmodifiableList(relocations);
    }

    long dataSize() {
        return position();
    }

    int computeCoffCharacteristics() {
        int chars = 0;
        for (SectionFlag flag : flags) {
            chars |= switch (flag) {
                case ALLOC -> CoffSectionFlag.IMAGE_SCN_MEM_READ.rawValue();
                case WRITE -> CoffSectionFlag.IMAGE_SCN_MEM_WRITE.rawValue();
                case EXECINSTR -> CoffSectionFlag.IMAGE_SCN_MEM_EXECUTE.rawValue()
                        | CoffSectionFlag.IMAGE_SCN_CNT_CODE.rawValue();
                case DEBUG -> CoffSectionFlag.IMAGE_SCN_MEM_DISCARDABLE.rawValue();
                default -> 0;
            };
        }
        // Encode alignment in characteristics bits 20-23
        if (sectionAlignment > 1) {
            int alignLog = Integer.numberOfTrailingZeros(sectionAlignment) + 1;
            if (alignLog > 14) alignLog = 14;
            chars |= (alignLog << 20);
        } else {
            chars |= (1 << 20); // 1-byte alignment
        }
        // If section has data, mark as initialized data (unless it's code)
        if ((chars & CoffSectionFlag.IMAGE_SCN_CNT_CODE.rawValue()) == 0 && position() > 0) {
            chars |= CoffSectionFlag.IMAGE_SCN_CNT_INITIALIZED_DATA.rawValue();
        }
        return chars;
    }

    private long filePosition(Marker location) {
        if (usesMainFile) {
            return dataOffsetInFile + location.offset();
        } else {
            return location.offset();
        }
    }
}
