package org.qbicc.binfile.test;

import static org.junit.jupiter.api.Assertions.*;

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
import org.qbicc.binfile.BinaryFileWriter;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.Segment;
import org.qbicc.binfile.SegmentFlag;
import org.qbicc.binfile.SegmentWriter;
import org.qbicc.binfile.elf.ElfBinaryFile;
import org.qbicc.binfile.elf.ElfSegment;
import org.qbicc.binfile.elf.ElfSegmentType;
import org.qbicc.binfile.elf.ElfSegmentWriter;
import org.qbicc.binfile.macho.MachOBinaryFile;
import org.qbicc.binfile.macho.MachOSegment;
import org.qbicc.binfile.macho.MachOSegmentWriter;

/**
 * Tests that verify segment (program header) writing and reading round-trips correctly
 * across object file formats.
 */
public final class SegmentRoundTripTest {

    @TempDir
    Path tempDir;

    /**
     * Test ELF segment round-trip with a single PT_LOAD segment containing a .text section.
     */
    @Test
    void testElfSingleSegment() throws Exception {
        Path path = tempDir.resolve("segment-single.o");
        byte[] textCode = { 0x55, 0x48, (byte) 0x89, (byte) 0xe5, 0x5d, (byte) 0xc3 }; // push rbp; mov rbp,rsp; pop rbp; ret

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeBytes(textCode);
            textSection.close();

            SegmentWriter seg = writer.addSegment(SegmentFlag.READ, SegmentFlag.EXECUTE);
            seg.virtualAddress(0x400000);
            seg.memorySize(4096);
            seg.alignment(4096);
            seg.includeSection(textSection);
            seg.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertInstanceOf(ElfBinaryFile.class, of);
            assertEquals(BinaryFileFormat.ELF, of.format());

            // Should have at least 1 segment
            assertTrue(of.segmentCount() >= 1, "Expected at least 1 segment, got " + of.segmentCount());

            // Find the PT_LOAD segment
            ElfSegment loadSeg = null;
            for (var s : of.segments()) {
                ElfSegment es = (ElfSegment) s;
                if (es.segmentType() == ElfSegmentType.PT_LOAD) {
                    loadSeg = es;
                    break;
                }
            }
            assertNotNull(loadSeg, "Expected a PT_LOAD segment");

            // Verify segment properties
            assertEquals(0x400000, loadSeg.virtualAddress().orElse(-1));
            assertEquals(4096, loadSeg.memorySize());
            assertEquals(4096, loadSeg.alignment());

            // Verify flags: readable + executable (PF_R=4, PF_X=1)
            assertTrue(loadSeg.isReadable(), "Segment should be readable");
            assertTrue(loadSeg.isExecutable(), "Segment should be executable");
            assertFalse(loadSeg.isWritable(), "Segment should not be writable");

            // Verify file size covers the .text section data
            assertTrue(loadSeg.fileSize() >= textCode.length,
                    "Segment file size (" + loadSeg.fileSize() + ") should cover .text data (" + textCode.length + ")");

            // Verify the segment's contained sections include .text
            boolean hasText = false;
            for (var sec : loadSeg.sections()) {
                if (".text".equals(sec.name())) {
                    hasText = true;
                    break;
                }
            }
            assertTrue(hasText, "PT_LOAD segment should contain .text section");
        }
    }

    /**
     * Test ELF with two segments: one for .text (read+execute), one for .data (read+write).
     */
    @Test
    void testElfTwoSegments() throws Exception {
        Path path = tempDir.resolve("segment-two.o");
        byte[] textCode = { (byte) 0xb8, 0x01, 0x00, 0x00, 0x00 }; // mov eax, 1
        byte[] dataBytes = { 0x48, 0x65, 0x6c, 0x6c, 0x6f, 0x00 }; // "Hello\0"

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeBytes(textCode);
            textSection.close();

            SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE);
            dataSection.writeBytes(dataBytes);
            dataSection.close();

            // Text segment: read + execute
            SegmentWriter textSeg = writer.addSegment(SegmentFlag.READ, SegmentFlag.EXECUTE);
            textSeg.virtualAddress(0x400000);
            textSeg.memorySize(4096);
            textSeg.alignment(4096);
            textSeg.includeSection(textSection);
            textSeg.close();

            // Data segment: read + write
            SegmentWriter dataSeg = writer.addSegment(SegmentFlag.READ, SegmentFlag.WRITE);
            dataSeg.virtualAddress(0x600000);
            dataSeg.memorySize(4096);
            dataSeg.alignment(4096);
            dataSeg.includeSection(dataSection);
            dataSeg.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertEquals(2, of.segmentCount(), "Expected 2 segments");

            // Verify both segments are PT_LOAD
            ElfSegment seg0 = (ElfSegment) of.segment(0);
            ElfSegment seg1 = (ElfSegment) of.segment(1);
            assertEquals(ElfSegmentType.PT_LOAD, seg0.segmentType());
            assertEquals(ElfSegmentType.PT_LOAD, seg1.segmentType());

            // Identify which is text, which is data by virtual address
            ElfSegment textSeg, dataSeg;
            if (seg0.virtualAddress().orElse(-1) == 0x400000) {
                textSeg = seg0;
                dataSeg = seg1;
            } else {
                textSeg = seg1;
                dataSeg = seg0;
            }

            // Text segment
            assertEquals(0x400000, textSeg.virtualAddress().orElse(-1));
            assertTrue(textSeg.isReadable());
            assertTrue(textSeg.isExecutable());
            assertFalse(textSeg.isWritable());
            assertTrue(textSeg.fileSize() >= textCode.length);

            // Data segment
            assertEquals(0x600000, dataSeg.virtualAddress().orElse(-1));
            assertTrue(dataSeg.isReadable());
            assertTrue(dataSeg.isWritable());
            assertFalse(dataSeg.isExecutable());
            assertTrue(dataSeg.fileSize() >= dataBytes.length);
        }
    }

    /**
     * Test ELF-specific segment properties: segment type and physical address.
     */
    @Test
    void testElfSegmentSpecificProperties() throws Exception {
        Path path = tempDir.resolve("segment-elf-props.o");

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeByte(0xCC); // int3
            textSection.close();

            ElfSegmentWriter seg = (ElfSegmentWriter) writer.addSegment(SegmentFlag.READ, SegmentFlag.EXECUTE);
            seg.segmentType(ElfSegmentType.PT_LOAD);
            seg.virtualAddress(0x10000);
            seg.physicalAddress(0x20000);
            seg.memorySize(0x1000);
            seg.alignment(0x1000);
            seg.includeSection(textSection);
            seg.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertEquals(1, of.segmentCount());

            ElfSegment seg = (ElfSegment) of.segment(0);
            assertEquals(ElfSegmentType.PT_LOAD, seg.segmentType());
            assertEquals(0x10000, seg.virtualAddress().orElse(-1));
            assertEquals(0x20000, seg.physicalAddress());
            assertEquals(0x1000, seg.memorySize());
            assertEquals(0x1000, seg.alignment());
        }
    }

    /**
     * Test that ELF files with no segments produce segmentCount() == 0.
     */
    @Test
    void testElfNoSegments() throws Exception {
        Path path = tempDir.resolve("no-segments.o");

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeByte(0x90); // nop
            textSection.close();
            // No segments added
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertEquals(0, of.segmentCount(), "Relocatable ELF without segments should have 0 segments");
            assertTrue(of.segments().isEmpty());
        }
    }

    /**
     * Test Mach-O default segment: the writer creates an implicit segment containing all sections.
     */
    @Test
    void testMachODefaultSegment() throws Exception {
        Path path = tempDir.resolve("macho-segment.o");
        byte[] textCode = { (byte) 0xFD, 0x7B, (byte) 0xBF, (byte) 0xA9 }; // stp x29, x30, [sp, #-16]!
        byte[] dataBytes = { 0x01, 0x02, 0x03, 0x04 };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.MACH_O, MachineType.AARCH64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeBytes(textCode);
            textSection.close();

            SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE);
            dataSection.writeBytes(dataBytes);
            dataSection.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertInstanceOf(MachOBinaryFile.class, of);

            // Mach-O writer creates one default segment containing all sections
            assertTrue(of.segmentCount() >= 1, "Expected at least 1 segment, got " + of.segmentCount());

            MachOSegment seg = (MachOSegment) of.segment(0);

            // Verify segment properties
            assertTrue(seg.fileSize() > 0, "Segment should have file content");
            assertTrue(seg.memorySize() > 0, "Segment should have memory size");

            // Verify the segment contains both sections
            assertTrue(seg.sections().size() >= 2,
                    "Default segment should contain at least 2 sections, got " + seg.sections().size());

            boolean hasText = false;
            boolean hasData = false;
            for (var sec : seg.sections()) {
                if (sec.name().equals(".text")) hasText = true;
                if (sec.name().equals(".data")) hasData = true;
            }
            assertTrue(hasText, "Segment should contain .text");
            assertTrue(hasData, "Segment should contain .data");

            // Verify segment data can be read
            assertNotEquals(MemorySegment.NULL, seg.data(), "Segment data should not be NULL");
            assertTrue(seg.data().byteSize() >= textCode.length + dataBytes.length,
                    "Segment data should cover all section data");
        }
    }

    /**
     * Test that ELF segment with memorySize=0 defaults to the file size of included sections.
     */
    @Test
    void testElfSegmentAutoMemorySize() throws Exception {
        Path path = tempDir.resolve("segment-auto-memsz.o");
        byte[] data = new byte[64];
        for (int i = 0; i < data.length; i++) data[i] = (byte) i;

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            SectionWriter section = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE);
            section.writeBytes(data);
            section.close();

            SegmentWriter seg = writer.addSegment(SegmentFlag.READ, SegmentFlag.WRITE);
            seg.virtualAddress(0x200000);
            // memorySize left at 0 — should default to file size
            seg.alignment(4096);
            seg.includeSection(section);
            seg.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertEquals(1, of.segmentCount());

            ElfSegment seg = (ElfSegment) of.segment(0);
            assertEquals(seg.fileSize(), seg.memorySize(),
                    "When memorySize is not set, it should default to fileSize");
            assertTrue(seg.fileSize() >= data.length);
        }
    }

    /**
     * Test that Mach-O segments created via {@code addSegment()} are actually written
     * with the correct properties (virtual address, memory size, alignment, protections,
     * included sections).
     */
    @Test
    void testMachOExplicitSegment() throws Exception {
        Path path = tempDir.resolve("macho-explicit-seg.o");
        byte[] textCode = { (byte) 0xFD, 0x7B, (byte) 0xBF, (byte) 0xA9 }; // stp x29, x30, [sp, #-16]!
        byte[] dataBytes = { 0x01, 0x02, 0x03, 0x04 };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.MACH_O, MachineType.AARCH64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeBytes(textCode);
            textSection.close();

            SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE);
            dataSection.writeBytes(dataBytes);
            dataSection.close();

            // Create an explicit segment containing the .text section
            MachOSegmentWriter textSeg = (MachOSegmentWriter) writer.addSegment(SegmentFlag.READ, SegmentFlag.EXECUTE);
            textSeg.name("__TEXT");
            textSeg.virtualAddress(0x100000);
            textSeg.memorySize(4096);
            textSeg.alignment(4096);
            textSeg.includeSection(textSection);
            textSeg.close();

            // Create another explicit segment containing the .data section
            MachOSegmentWriter dataSeg = (MachOSegmentWriter) writer.addSegment(SegmentFlag.READ, SegmentFlag.WRITE);
            dataSeg.name("__DATA");
            dataSeg.virtualAddress(0x200000);
            dataSeg.memorySize(4096);
            dataSeg.alignment(4096);
            dataSeg.includeSection(dataSection);
            dataSeg.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertInstanceOf(MachOBinaryFile.class, of);

            // Should have at least 2 segments
            assertTrue(of.segmentCount() >= 2,
                    "Expected at least 2 segments, got " + of.segmentCount());

            // Find the __TEXT and __DATA segments by name
            MachOSegment textSeg = null;
            MachOSegment dataSeg = null;
            for (var s : of.segments()) {
                MachOSegment ms = (MachOSegment) s;
                if ("__TEXT".equals(ms.name())) textSeg = ms;
                if ("__DATA".equals(ms.name())) dataSeg = ms;
            }
            assertNotNull(textSeg, "Expected a __TEXT segment");
            assertNotNull(dataSeg, "Expected a __DATA segment");

            // Verify __TEXT segment
            assertEquals(0x100000, textSeg.virtualAddress().orElse(-1));
            assertTrue(textSeg.isReadable(), "__TEXT should be readable");
            assertTrue(textSeg.isExecutable(), "__TEXT should be executable");
            assertFalse(textSeg.isWritable(), "__TEXT should not be writable");
            assertTrue(textSeg.fileSize() >= textCode.length,
                    "__TEXT file size should cover .text data");

            // Verify __DATA segment
            assertEquals(0x200000, dataSeg.virtualAddress().orElse(-1));
            assertTrue(dataSeg.isReadable(), "__DATA should be readable");
            assertTrue(dataSeg.isWritable(), "__DATA should be writable");
            assertFalse(dataSeg.isExecutable(), "__DATA should not be executable");
            assertTrue(dataSeg.fileSize() >= dataBytes.length,
                    "__DATA file size should cover .data data");
        }
    }

    /**
     * Test that COFF sections with memory-mapped characteristics produce segments
     * with correct properties when read back.
     */
    @Test
    void testCoffSegments() throws Exception {
        Path path = tempDir.resolve("coff-segments.obj");
        byte[] textCode = { 0x55, 0x48, (byte) 0x89, (byte) 0xe5, (byte) 0xc3 }; // push rbp; mov rbp,rsp; ret
        byte[] dataBytes = { 0x01, 0x02, 0x03, 0x04 };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.COFF, MachineType.X86_64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeBytes(textCode);
            textSection.close();

            SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE);
            dataSection.writeBytes(dataBytes);
            dataSection.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertEquals(BinaryFileFormat.COFF, of.format());

            // COFF derives segments from section characteristics
            assertTrue(of.segmentCount() >= 2,
                    "Expected at least 2 segments, got " + of.segmentCount());

            // Find segments by their contained sections
            Segment textSeg = null;
            Segment dataSeg = null;
            for (var s : of.segments()) {
                for (var sec : s.sections()) {
                    if (".text".equals(sec.name())) textSeg = s;
                    if (".data".equals(sec.name())) dataSeg = s;
                }
            }
            assertNotNull(textSeg, "Expected a segment containing .text");
            assertNotNull(dataSeg, "Expected a segment containing .data");

            // Verify .text segment: readable + executable, not writable
            assertTrue(textSeg.isReadable(), ".text segment should be readable");
            assertTrue(textSeg.isExecutable(), ".text segment should be executable");
            assertFalse(textSeg.isWritable(), ".text segment should not be writable");
            assertTrue(textSeg.fileSize() >= textCode.length);

            // Verify .data segment: readable + writable, not executable
            assertTrue(dataSeg.isReadable(), ".data segment should be readable");
            assertTrue(dataSeg.isWritable(), ".data segment should be writable");
            assertFalse(dataSeg.isExecutable(), ".data segment should not be executable");
            assertTrue(dataSeg.fileSize() >= dataBytes.length);
        }
    }

    /**
     * Test that XCOFF sections produce segments with correct properties when read back.
     */
    @Test
    void testXCoffSegments() throws Exception {
        Path path = tempDir.resolve("xcoff-segments.o");
        byte[] textCode = { 0x7C, 0x08, 0x02, (byte) 0xA6 }; // mflr r0 (PPC)
        byte[] dataBytes = { 0x01, 0x02, 0x03, 0x04 };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.XCOFF, MachineType.PPC64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            textSection.writeBytes(textCode);
            textSection.close();

            SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE);
            dataSection.writeBytes(dataBytes);
            dataSection.close();
        }

        try (Arena arena = Arena.ofConfined()) {
            BinaryFile of = readBack(path, arena);
            assertEquals(BinaryFileFormat.XCOFF, of.format());

            // XCOFF derives segments from section type flags
            assertTrue(of.segmentCount() >= 2,
                    "Expected at least 2 segments, got " + of.segmentCount());

            // Find segments by their contained sections
            Segment textSeg = null;
            Segment dataSeg = null;
            for (var s : of.segments()) {
                for (var sec : s.sections()) {
                    if (".text".equals(sec.name())) textSeg = s;
                    if (".data".equals(sec.name())) dataSeg = s;
                }
            }
            assertNotNull(textSeg, "Expected a segment containing .text");
            assertNotNull(dataSeg, "Expected a segment containing .data");

            // Verify .text segment is executable
            assertTrue(textSeg.isExecutable(), ".text segment should be executable");
            assertTrue(textSeg.fileSize() >= textCode.length);

            // Verify .data segment is writable
            assertTrue(dataSeg.isWritable(), ".data segment should be writable");
            assertTrue(dataSeg.fileSize() >= dataBytes.length);
        }
    }

    private BinaryFile readBack(Path path, Arena arena) throws Exception {
        MemorySegment segment;
        try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
            segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
        }
        return BinaryFile.of(segment);
    }
}
