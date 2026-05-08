package org.qbicc.binfile.macho;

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
 * Implementation of {@link MachOSectionWriter} that writes Mach-O section data
 * using a {@link BufferedFile}.
 */
final class MachOSectionWriterImpl implements MachOSectionWriter {
    private final MachOBinaryFileWriterImpl writer;
    private final String name;
    private final Set<SectionFlag> flags;
    private final BufferedFile bfw;
    private final boolean usesMainFile;
    private final Path tempFile;
    private long dataOffsetInFile;
    private final List<RelocationEntry> relocations = new ArrayList<>();
    private int sectionAlignment = 1;
    private long cachedPosition;
    private boolean closed;

    record RelocationEntry(long offset, String symbolName, int typeCode, long addend,
                           boolean pcRelative, int length) {}

    MachOSectionWriterImpl(MachOBinaryFileWriterImpl writer, String name, SectionFlag[] flags,
                           BufferedFile mainFile, boolean first) throws IOException {
        this.writer = writer;
        this.name = name;
        this.flags = Set.of(flags);
        if (first) {
            this.bfw = mainFile;
            this.usesMainFile = true;
            this.tempFile = null;
            this.dataOffsetInFile = mainFile.filePosition();
        } else {
            this.tempFile = Files.createTempFile("qbicc-macho-section-", ".tmp");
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
        if (!(type instanceof MachORelocationType)) {
            throw new IllegalArgumentException("Relocation type must be a Mach-O relocation type");
        }
        relocations.add(new RelocationEntry(location.offset(), symbol.name(), type.code(), addend,
                false, 2)); // length=2 means 4 bytes (1<<2)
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

    int sectionAlignment() {
        return sectionAlignment;
    }

    Set<SectionFlag> sectionFlags() {
        return flags;
    }

    int computeMachOSectionFlags() {
        int f = 0;
        for (SectionFlag flag : flags) {
            f |= switch (flag) {
                case EXECINSTR -> MachOSectionAttribute.S_ATTR_PURE_INSTRUCTIONS.rawValue();
                case DEBUG -> MachOSectionAttribute.S_ATTR_DEBUG.rawValue();
                default -> 0;
            };
        }
        return f;
    }

    boolean hasExecInstr() {
        return flags.contains(SectionFlag.EXECINSTR);
    }

    private long filePosition(Marker location) {
        if (usesMainFile) {
            return dataOffsetInFile + location.offset();
        } else {
            return location.offset();
        }
    }
}
