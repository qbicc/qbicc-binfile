package org.qbicc.binfile.test;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Set;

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
import org.qbicc.binfile.coff.CoffBinaryFile;
import org.qbicc.binfile.coff.CoffBinaryFileWriter;
import org.qbicc.binfile.coff.CoffFileFlag;
import org.qbicc.binfile.coff.PeDataDirectoryIndex;
import org.qbicc.binfile.coff.PeDllCharacteristic;
import org.qbicc.binfile.coff.PeExportEntry;
import org.qbicc.binfile.coff.PeImportEntry;
import org.qbicc.binfile.coff.PeOptionalHeader;
import org.qbicc.binfile.coff.PeSubsystem;

import static org.junit.jupiter.api.Assertions.*;

public final class PeExecutableRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void executableRoundTrip() throws IOException {
        Path path = tempDir.resolve("test.exe");

        byte[] textBytes = new byte[] { 0x55, 0x48, (byte) 0x89, (byte) 0xe5, (byte) 0xc3 };

        try (CoffBinaryFileWriter writer = (CoffBinaryFileWriter) BinaryFileWriter.create(path,
                BinaryFileFormat.COFF, MachineType.X86_64, BinaryFileType.EXECUTABLE)) {
            assertEquals(BinaryFileType.EXECUTABLE, writer.fileType());

            writer.entryPoint(0x1000);
            writer.subsystem(PeSubsystem.IMAGE_SUBSYSTEM_WINDOWS_CUI);
            writer.dllCharacteristics(Set.of(PeDllCharacteristic.NX_COMPAT, PeDllCharacteristic.DYNAMIC_BASE));
            writer.addImport("KERNEL32.dll", "ExitProcess");
            writer.addImport("KERNEL32.dll", "GetStdHandle");
            writer.addImport("msvcrt.dll", "printf");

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
            assertEquals(BinaryFileFormat.COFF, file.format());
            assertEquals(BinaryFileType.EXECUTABLE, file.binaryFileType());
            assertEquals(MachineType.X86_64, file.machineType());

            assertInstanceOf(CoffBinaryFile.class, file);
            CoffBinaryFile coff = (CoffBinaryFile) file;

            // PE detection
            assertTrue(coff.isPE());
            assertTrue(coff.characteristics().contains(CoffFileFlag.IMAGE_FILE_EXECUTABLE_IMAGE));
            assertFalse(coff.characteristics().contains(CoffFileFlag.IMAGE_FILE_DLL));

            // PE optional header
            assertTrue(coff.peOptionalHeader().isPresent());
            PeOptionalHeader optHdr = coff.peOptionalHeader().get();
            assertTrue(optHdr.isPE32Plus());
            assertEquals(0x140000000L, optHdr.imageBase());
            assertEquals(0x1000, optHdr.entryPointRva());
            assertEquals(PeSubsystem.IMAGE_SUBSYSTEM_WINDOWS_CUI, optHdr.subsystem());
            assertTrue(optHdr.dllCharacteristics().contains(PeDllCharacteristic.NX_COMPAT));
            assertTrue(optHdr.dllCharacteristics().contains(PeDllCharacteristic.DYNAMIC_BASE));

            // Entry point
            assertTrue(coff.entryPoint().isPresent());
            assertEquals(0x140000000L + 0x1000, coff.entryPoint().getAsLong());

            // Import table
            assertTrue(optHdr.dataDirectory(PeDataDirectoryIndex.IMPORT_TABLE).isPresent());
            List<PeImportEntry> imports = coff.imports();
            assertFalse(imports.isEmpty(), "should have imports");
            assertTrue(imports.stream().anyMatch(ie ->
                    "KERNEL32.dll".equals(ie.libraryName()) && "ExitProcess".equals(ie.symbolName())),
                    "should have ExitProcess import");
            assertTrue(imports.stream().anyMatch(ie ->
                    "KERNEL32.dll".equals(ie.libraryName()) && "GetStdHandle".equals(ie.symbolName())),
                    "should have GetStdHandle import");
            assertTrue(imports.stream().anyMatch(ie ->
                    "msvcrt.dll".equals(ie.libraryName()) && "printf".equals(ie.symbolName())),
                    "should have printf import");

            // Needed libraries (from imports)
            List<String> needed = coff.neededLibraries();
            assertEquals(2, needed.size());
            assertTrue(needed.contains("KERNEL32.dll"));
            assertTrue(needed.contains("msvcrt.dll"));

            // Verify .text section data is intact
            boolean foundText = false;
            for (var sec : coff.sections()) {
                if (".text".equals(sec.name())) {
                    foundText = true;
                    MemorySegment data = sec.data();
                    assertEquals(textBytes.length, data.byteSize());
                    for (int i = 0; i < textBytes.length; i++) {
                        assertEquals(textBytes[i],
                                data.get(ValueLayout.JAVA_BYTE, i));
                    }
                }
            }
            assertTrue(foundText, "should have .text section");
        }
    }

    @Test
    void dllRoundTrip() throws IOException {
        Path path = tempDir.resolve("test.dll");

        byte[] textBytes = new byte[] { 0x48, 0x31, (byte) 0xc0, (byte) 0xc3 }; // xor rax, rax; ret

        try (CoffBinaryFileWriter writer = (CoffBinaryFileWriter) BinaryFileWriter.create(path,
                BinaryFileFormat.COFF, MachineType.X86_64, BinaryFileType.SHARED_LIBRARY)) {
            assertEquals(BinaryFileType.SHARED_LIBRARY, writer.fileType());

            writer.soname("test.dll");
            writer.subsystem(PeSubsystem.IMAGE_SUBSYSTEM_WINDOWS_CUI);

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeBytes(textBytes);
                writer.addSymbol("MyFunc", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
                writer.addExport("MyFunc", start, 1);
            }

            try (SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE)) {
                Marker dataStart = dataSection.mark();
                dataSection.writeInt(42);
                writer.addExport("MyData", dataStart, 2);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile file = BinaryFile.of(segment);
            assertEquals(BinaryFileType.SHARED_LIBRARY, file.binaryFileType());

            CoffBinaryFile coff = (CoffBinaryFile) file;
            assertTrue(coff.isPE());
            assertTrue(coff.characteristics().contains(CoffFileFlag.IMAGE_FILE_DLL));
            assertTrue(coff.characteristics().contains(CoffFileFlag.IMAGE_FILE_EXECUTABLE_IMAGE));

            // PE optional header
            PeOptionalHeader optHdr = coff.peOptionalHeader().orElseThrow();
            assertTrue(optHdr.isPE32Plus());

            // Export table
            assertTrue(optHdr.dataDirectory(PeDataDirectoryIndex.EXPORT_TABLE).isPresent());
            List<PeExportEntry> exports = coff.exports();
            assertFalse(exports.isEmpty(), "should have exports");

            assertTrue(exports.stream().anyMatch(e ->
                    e.name().isPresent() && "MyFunc".equals(e.name().get()) && e.ordinal() == 1),
                    "should have MyFunc export with ordinal 1");
            assertTrue(exports.stream().anyMatch(e ->
                    e.name().isPresent() && "MyData".equals(e.name().get()) && e.ordinal() == 2),
                    "should have MyData export with ordinal 2");

            // Export addresses should be non-zero RVAs
            for (PeExportEntry e : exports) {
                assertTrue(e.address() > 0, "export " + e.name().orElse("?") + " should have non-zero address");
            }

            // Verify .text section data is intact
            boolean foundText = false;
            for (var sec : coff.sections()) {
                if (".text".equals(sec.name())) {
                    foundText = true;
                    MemorySegment data = sec.data();
                    assertEquals(textBytes.length, data.byteSize());
                    for (int i = 0; i < textBytes.length; i++) {
                        assertEquals(textBytes[i],
                                data.get(ValueLayout.JAVA_BYTE, i));
                    }
                }
            }
            assertTrue(foundText, "should have .text section");
        }
    }
}
