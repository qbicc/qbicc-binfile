package org.qbicc.binfile.test;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.qbicc.binfile.MachineType;
import org.qbicc.binfile.Marker;
import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormat;
import org.qbicc.binfile.BinaryFileWriter;
import org.qbicc.binfile.Relocation;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.Symbol;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolDefinition;
import org.qbicc.binfile.SymbolRef;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.coff.CoffAmd64RelocationType;
import org.qbicc.binfile.coff.CoffBinaryFile;

import static org.junit.jupiter.api.Assertions.*;

public final class CoffRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTrip() throws IOException {
        Path path = tempDir.resolve("test.obj");

        // Sample x86-64 bytes (a small function: push rbp; mov rbp,rsp; ... ret)
        byte[] textBytes = new byte[] {
            0x55,                               // push rbp
            0x48, (byte) 0x89, (byte) 0xE5,    // mov rbp, rsp
            0x48, (byte) 0x83, (byte) 0xEC, 0x20, // sub rsp, 0x20
            (byte) 0xE8, 0x00, 0x00, 0x00, 0x00, // call rel32 (placeholder for printf)
            0x48, (byte) 0x83, (byte) 0xC4, 0x20, // add rsp, 0x20
            0x5D,                               // pop rbp
            (byte) 0xC3                         // ret
        };

        // Sample data bytes
        byte[] dataBytes = new byte[] {
            0x48, 0x65, 0x6C, 0x6C, 0x6F, 0x00 // "Hello\0"
        };

        // --- Write the COFF object file ---
        SymbolRef printfRef;
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.COFF, MachineType.X86_64)) {
            // Add .text section
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            try (SymbolDefinition _ = textSection.defineSymbol("main", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                textSection.writeBytes(textBytes);
            }

            // Add an undefined symbol for printf
            printfRef = writer.addUndefinedSymbol("printf", SymbolBinding.GLOBAL);

            // Add a relocation on .text at the call instruction's rel32 operand (offset 9)
            Marker relocMarker = new Marker(textSection, 9);
            textSection.addRelocation(relocMarker, printfRef, CoffAmd64RelocationType.IMAGE_REL_AMD64_REL32, 0);

            textSection.close();

            // Add .data section
            try (SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE)) {
                dataSection.writeBytes(dataBytes);
            }
        }

        // --- Read the COFF object file back ---
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile objFile = BinaryFile.of(segment);

            // Verify format, machine type, byte order
            assertEquals(BinaryFileFormat.COFF, objFile.format());
            assertEquals(MachineType.X86_64, objFile.machineType());
            assertEquals(ByteOrder.LITTLE_ENDIAN, objFile.byteOrder());

            // Verify it is a CoffBinaryFile
            assertInstanceOf(CoffBinaryFile.class, objFile);

            // Verify sections exist with correct names
            Section textSec = null;
            Section dataSec = null;
            for (Section sec : objFile.sections()) {
                if (".text".equals(sec.name())) {
                    textSec = sec;
                } else if (".data".equals(sec.name())) {
                    dataSec = sec;
                }
            }
            assertNotNull(textSec, ".text section should exist");
            assertNotNull(dataSec, ".data section should exist");

            // Verify section data matches
            byte[] readTextBytes = new byte[textBytes.length];
            MemorySegment.copy(textSec.data(), 0, MemorySegment.ofArray(readTextBytes), 0, readTextBytes.length);
            assertArrayEquals(textBytes, readTextBytes, ".text section data should match");

            byte[] readDataBytes = new byte[dataBytes.length];
            MemorySegment.copy(dataSec.data(), 0, MemorySegment.ofArray(readDataBytes), 0, readDataBytes.length);
            assertArrayEquals(dataBytes, readDataBytes, ".data section data should match");

            // Verify symbols
            Symbol mainSymbol = objFile.findSymbol("main");
            assertNotNull(mainSymbol, "Symbol 'main' should exist");
            assertEquals(SymbolBinding.GLOBAL, mainSymbol.binding());
            assertTrue(mainSymbol.isDefined(), "Symbol 'main' should be defined");

            Symbol printfSymbol = objFile.findSymbol("printf");
            assertNotNull(printfSymbol, "Symbol 'printf' should exist");
            assertEquals(SymbolBinding.GLOBAL, printfSymbol.binding());
            assertFalse(printfSymbol.isDefined(), "Symbol 'printf' should be undefined");

            // Verify relocation on the .text section
            assertTrue(textSec.relocationCount() > 0, ".text section should have at least one relocation");
            Relocation reloc = textSec.relocation(0);
            assertEquals(9L, reloc.offset(), "Relocation offset should be 9");
            assertNotNull(reloc.symbol(), "Relocation should have a target symbol");
            assertEquals("printf", reloc.symbol().name(), "Relocation target should be 'printf'");
            assertEquals(CoffAmd64RelocationType.IMAGE_REL_AMD64_REL32.code(), reloc.type().code(),
                    "Relocation type code should match IMAGE_REL_AMD64_REL32");
        }
    }
}
