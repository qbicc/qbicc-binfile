package org.qbicc.binfile.test;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormat;
import org.qbicc.binfile.BinaryFileFormatException;
import org.qbicc.binfile.BinaryFileWriter;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;

import static org.junit.jupiter.api.Assertions.*;

public final class FormatDetectionTest {

    @TempDir
    Path tempDir;

    @Test
    void testDetectElf() throws IOException {
        Path path = tempDir.resolve("test.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                section.writeByte(0xCC);
            }
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }
            BinaryFile objFile = BinaryFile.of(segment);
            assertEquals(BinaryFileFormat.ELF, objFile.format());
        }
    }

    @Test
    void testDetectMachO() throws IOException {
        Path path = tempDir.resolve("test.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.MACH_O, MachineType.AARCH64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                section.writeByte(0xCC);
            }
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }
            BinaryFile objFile = BinaryFile.of(segment);
            assertEquals(BinaryFileFormat.MACH_O, objFile.format());
        }
    }

    @Test
    void testDetectCoff() throws IOException {
        Path path = tempDir.resolve("test.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.COFF, MachineType.X86_64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                section.writeByte(0xCC);
            }
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }
            BinaryFile objFile = BinaryFile.of(segment);
            assertEquals(BinaryFileFormat.COFF, objFile.format());
        }
    }

    @Test
    void testTooSmallSegmentThrows() {
        MemorySegment tooSmall = MemorySegment.ofArray(new byte[]{0x00, 0x01});
        assertThrows(BinaryFileFormatException.class, () -> BinaryFile.of(tooSmall));
    }

    @Test
    void testDetectXCoff32() throws IOException {
        Path path = tempDir.resolve("test.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.XCOFF, MachineType.PPC32)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                section.writeByte(0x60); // nop (PPC)
            }
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }
            BinaryFile objFile = BinaryFile.of(segment);
            assertEquals(BinaryFileFormat.XCOFF, objFile.format());
        }
    }

    @Test
    void testDetectXCoff64() throws IOException {
        Path path = tempDir.resolve("test.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.XCOFF, MachineType.PPC64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                section.writeByte(0x60); // nop (PPC)
            }
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }
            BinaryFile objFile = BinaryFile.of(segment);
            assertEquals(BinaryFileFormat.XCOFF, objFile.format());
        }
    }

    @Test
    void testGarbageDataThrows() {
        byte[] garbage = new byte[256];
        for (int i = 0; i < garbage.length; i++) {
            garbage[i] = (byte) (0xDE + i);
        }
        MemorySegment segment = MemorySegment.ofArray(garbage);
        assertThrows(BinaryFileFormatException.class, () -> BinaryFile.of(segment));
    }
}
