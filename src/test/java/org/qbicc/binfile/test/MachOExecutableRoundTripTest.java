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
import org.qbicc.binfile.macho.MachOBinaryFile;
import org.qbicc.binfile.macho.MachODylibCommand;
import org.qbicc.binfile.macho.MachODylinkerCommand;
import org.qbicc.binfile.macho.MachOEntryPointCommand;
import org.qbicc.binfile.macho.MachOFileType;
import org.qbicc.binfile.macho.MachOLoadCommand;
import org.qbicc.binfile.macho.MachOLoadCommandType;

import static org.junit.jupiter.api.Assertions.*;

public final class MachOExecutableRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void executableRoundTrip() throws IOException {
        Path path = tempDir.resolve("test_exec");

        byte[] textBytes = new byte[] { 0x55, 0x48, (byte) 0x89, (byte) 0xe5, (byte) 0xc3 };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.MACH_O,
                MachineType.X86_64, BinaryFileType.EXECUTABLE)) {
            assertEquals(BinaryFileType.EXECUTABLE, writer.fileType());

            writer.entryPoint(0x1000);
            writer.interpreterPath("/usr/lib/dyld");
            writer.addNeededLibrary("/usr/lib/libSystem.B.dylib");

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
            assertEquals(BinaryFileFormat.MACH_O, file.format());
            assertEquals(BinaryFileType.EXECUTABLE, file.binaryFileType());
            assertEquals(MachineType.X86_64, file.machineType());

            assertInstanceOf(MachOBinaryFile.class, file);
            MachOBinaryFile macho = (MachOBinaryFile) file;

            // File type
            assertEquals(MachOFileType.MH_EXECUTE, macho.fileType());

            // Entry point via LC_MAIN
            assertTrue(macho.entryPoint().isPresent());
            assertEquals(0x1000, macho.entryPoint().getAsLong());

            // Interpreter path via LC_LOAD_DYLINKER
            assertTrue(macho.interpreterPath().isPresent());
            assertEquals("/usr/lib/dyld", macho.interpreterPath().get());

            // Needed libraries via LC_LOAD_DYLIB
            List<String> needed = macho.neededLibraries();
            assertEquals(1, needed.size());
            assertEquals("/usr/lib/libSystem.B.dylib", needed.get(0));

            // Verify typed load commands
            List<MachOLoadCommand> lcs = macho.loadCommands();
            assertTrue(lcs.stream().anyMatch(lc -> lc instanceof MachOEntryPointCommand),
                    "should have MachOEntryPointCommand");
            assertTrue(lcs.stream().anyMatch(lc -> lc instanceof MachODylinkerCommand),
                    "should have MachODylinkerCommand");
            assertTrue(lcs.stream().anyMatch(lc -> lc instanceof MachODylibCommand),
                    "should have MachODylibCommand");

            // Verify MachOEntryPointCommand fields
            MachOEntryPointCommand epc = lcs.stream()
                    .filter(lc -> lc instanceof MachOEntryPointCommand)
                    .map(lc -> (MachOEntryPointCommand) lc)
                    .findFirst().orElseThrow();
            assertEquals(0x1000, epc.entryOffset());
            assertEquals(0, epc.stackSize());

            // Verify MachODylinkerCommand fields
            MachODylinkerCommand dlc = lcs.stream()
                    .filter(lc -> lc instanceof MachODylinkerCommand)
                    .map(lc -> (MachODylinkerCommand) lc)
                    .findFirst().orElseThrow();
            assertEquals("/usr/lib/dyld", dlc.name());
            assertEquals(MachOLoadCommandType.LC_LOAD_DYLINKER, dlc.type());

            // Verify MachODylibCommand fields
            MachODylibCommand dc = lcs.stream()
                    .filter(lc -> lc instanceof MachODylibCommand)
                    .map(lc -> (MachODylibCommand) lc)
                    .findFirst().orElseThrow();
            assertEquals("/usr/lib/libSystem.B.dylib", dc.name());
            assertEquals(MachOLoadCommandType.LC_LOAD_DYLIB, dc.type());

            // Verify .text section data is intact
            boolean foundText = false;
            for (var sec : macho.sections()) {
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

            // Verify _main symbol
            var mainSym = macho.findSymbol("_main");
            assertNotNull(mainSym, "should have _main symbol");
            assertEquals(SymbolBinding.GLOBAL, mainSym.binding());
        }
    }

    @Test
    void dylibRoundTrip() throws IOException {
        Path path = tempDir.resolve("test.dylib");

        byte[] textBytes = new byte[] { 0x48, 0x31, (byte) 0xc0, (byte) 0xc3 }; // xor rax, rax; ret

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.MACH_O,
                MachineType.X86_64, BinaryFileType.SHARED_LIBRARY)) {
            assertEquals(BinaryFileType.SHARED_LIBRARY, writer.fileType());

            writer.soname("libtest.1.dylib");
            writer.addNeededLibrary("/usr/lib/libSystem.B.dylib");

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeBytes(textBytes);
                writer.addSymbol("_my_func", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile file = BinaryFile.of(segment);
            assertEquals(BinaryFileType.SHARED_LIBRARY, file.binaryFileType());

            MachOBinaryFile macho = (MachOBinaryFile) file;
            assertEquals(MachOFileType.MH_DYLIB, macho.fileType());

            // Needed libraries
            List<String> needed = macho.neededLibraries();
            assertEquals(1, needed.size());
            assertEquals("/usr/lib/libSystem.B.dylib", needed.get(0));

            // Install name via LC_ID_DYLIB
            assertTrue(macho.installName().isPresent());
            assertEquals("libtest.1.dylib", macho.installName().get());

            // Verify LC_ID_DYLIB command details
            MachODylibCommand idDylib = macho.loadCommands().stream()
                    .filter(lc -> lc instanceof MachODylibCommand dc
                            && dc.type() == MachOLoadCommandType.LC_ID_DYLIB)
                    .map(lc -> (MachODylibCommand) lc)
                    .findFirst().orElseThrow();
            assertEquals("libtest.1.dylib", idDylib.name());
            assertEquals(MachOLoadCommandType.LC_ID_DYLIB, idDylib.type());

            // Should NOT have LC_MAIN (dylibs don't have entry points)
            assertTrue(macho.entryPoint().isEmpty(), "dylib should not have entry point");

            // Verify symbol
            var sym = macho.findSymbol("_my_func");
            assertNotNull(sym, "should have _my_func symbol");
            assertEquals(SymbolBinding.GLOBAL, sym.binding());

            // Verify .text section data is intact
            boolean foundText = false;
            for (var sec : macho.sections()) {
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
