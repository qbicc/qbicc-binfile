package org.qbicc.binfile.test;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormat;
import org.qbicc.binfile.BinaryFileType;
import org.qbicc.binfile.BinaryFileWriter;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.Marker;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;
import org.qbicc.binfile.xcoff.XCoffBinaryFile;
import org.qbicc.binfile.xcoff.XCoffFileFlag;

import static org.junit.jupiter.api.Assertions.*;

public final class XCoffExecutableRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void executableRoundTrip() throws IOException {
        Path path = tempDir.resolve("test.xcoff");

        // PPC64 code bytes (big-endian): mflr r0; std r0,16(r1); stdu r1,-32(r1); blr
        byte[] textBytes = new byte[] {
            0x7C, 0x08, 0x02, (byte) 0xA6,
            (byte) 0xF8, 0x01, 0x00, 0x10,
            (byte) 0xF8, 0x21, (byte) 0xFF, (byte) 0xE1,
            0x4E, (byte) 0x80, 0x00, 0x20
        };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path,
                BinaryFileFormat.XCOFF, MachineType.PPC64, BinaryFileType.EXECUTABLE)) {
            assertEquals(BinaryFileType.EXECUTABLE, writer.fileType());

            writer.entryPoint(0x10000000L);
            writer.addNeededLibrary("libc.a");
            writer.addNeededLibrary("libpthread.a");

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeBytes(textBytes);
                writer.addSymbol("_main", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile file = BinaryFile.of(segment);
            assertEquals(BinaryFileFormat.XCOFF, file.format());
            assertEquals(BinaryFileType.EXECUTABLE, file.binaryFileType());
            assertEquals(MachineType.PPC64, file.machineType());

            assertInstanceOf(XCoffBinaryFile.class, file);
            XCoffBinaryFile xcoff = (XCoffBinaryFile) file;

            assertTrue(xcoff.is64Bit());
            assertTrue(xcoff.flags().contains(XCoffFileFlag.F_EXEC));

            // Entry point from auxiliary header
            assertTrue(xcoff.entryPoint().isPresent());
            assertEquals(0x10000000L, xcoff.entryPoint().getAsLong());

            // Needed libraries from loader section
            List<String> needed = xcoff.neededLibraries();
            assertEquals(2, needed.size());
            assertTrue(needed.contains("libc.a"));
            assertTrue(needed.contains("libpthread.a"));

            // Verify .text section data
            boolean foundText = false;
            for (var sec : xcoff.sections()) {
                if (".text".equals(sec.name())) {
                    foundText = true;
                    MemorySegment data = sec.data();
                    assertEquals(textBytes.length, data.byteSize());
                    for (int i = 0; i < textBytes.length; i++) {
                        assertEquals(textBytes[i], data.get(ValueLayout.JAVA_BYTE, i));
                    }
                }
            }
            assertTrue(foundText, "should have .text section");
        }
    }

    @Test
    void sharedLibraryRoundTrip() throws IOException {
        Path path = tempDir.resolve("test_shared.xcoff");

        byte[] textBytes = new byte[] {
            0x4E, (byte) 0x80, 0x00, 0x20  // blr (return)
        };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path,
                BinaryFileFormat.XCOFF, MachineType.PPC64, BinaryFileType.SHARED_LIBRARY)) {
            assertEquals(BinaryFileType.SHARED_LIBRARY, writer.fileType());

            writer.soname("libtest.a");
            writer.addNeededLibrary("libc.a");

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeBytes(textBytes);
                writer.addSymbol("myFunc", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
            }

            try (SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE)) {
                dataSection.writeInt(42);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile file = BinaryFile.of(segment);
            assertEquals(BinaryFileType.SHARED_LIBRARY, file.binaryFileType());

            XCoffBinaryFile xcoff = (XCoffBinaryFile) file;
            assertTrue(xcoff.is64Bit());
            assertTrue(xcoff.flags().contains(XCoffFileFlag.F_SHROBJ));
            assertTrue(xcoff.flags().contains(XCoffFileFlag.F_DYNLOAD));

            // Needed libraries
            List<String> needed = xcoff.neededLibraries();
            assertEquals(1, needed.size());
            assertEquals("libc.a", needed.get(0));

            // Verify .text section data
            boolean foundText = false;
            for (var sec : xcoff.sections()) {
                if (".text".equals(sec.name())) {
                    foundText = true;
                    MemorySegment data = sec.data();
                    assertEquals(textBytes.length, data.byteSize());
                    for (int i = 0; i < textBytes.length; i++) {
                        assertEquals(textBytes[i], data.get(ValueLayout.JAVA_BYTE, i));
                    }
                }
            }
            assertTrue(foundText, "should have .text section");
        }
    }
}
