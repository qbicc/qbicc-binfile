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
import org.qbicc.binfile.xcoff.XCoffBinaryFile;
import org.qbicc.binfile.xcoff.XCoffPpcRelocationType;

import static org.junit.jupiter.api.Assertions.*;

public final class XCoffRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTrip32Bit() throws IOException {
        Path path = tempDir.resolve("test32.o");

        // Sample PPC32 code bytes (big-endian)
        byte[] textBytes = new byte[] {
            0x7C, 0x08, 0x02, (byte) 0xA6, // mflr r0
            (byte) 0x90, 0x01, 0x00, 0x08, // stw  r0, 8(r1)
            (byte) 0x94, 0x21, (byte) 0xFF, (byte) 0xF0, // stwu r1, -16(r1)
            0x4E, (byte) 0x80, 0x00, 0x20  // blr
        };

        byte[] dataBytes = new byte[] {
            0x48, 0x65, 0x6C, 0x6C, 0x6F, 0x00 // "Hello\0"
        };

        SymbolRef printfRef;
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.XCOFF, MachineType.PPC32)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            try (SymbolDefinition _ = textSection.defineSymbol("main", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                textSection.writeBytes(textBytes);
            }

            printfRef = writer.addUndefinedSymbol("printf", SymbolBinding.GLOBAL);

            Marker relocMarker = new Marker(textSection, 0);
            textSection.addRelocation(relocMarker, printfRef, XCoffPpcRelocationType.R_POS, 0);

            textSection.close();

            try (SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE)) {
                dataSection.writeBytes(dataBytes);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile objFile = BinaryFile.of(segment);

            assertEquals(BinaryFileFormat.XCOFF, objFile.format());
            assertEquals(MachineType.PPC32, objFile.machineType());
            assertEquals(ByteOrder.BIG_ENDIAN, objFile.byteOrder());

            assertInstanceOf(XCoffBinaryFile.class, objFile);
            XCoffBinaryFile xcoff = (XCoffBinaryFile) objFile;
            assertFalse(xcoff.is64Bit());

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

            byte[] readTextBytes = new byte[textBytes.length];
            MemorySegment.copy(textSec.data(), 0, MemorySegment.ofArray(readTextBytes), 0, readTextBytes.length);
            assertArrayEquals(textBytes, readTextBytes, ".text section data should match");

            byte[] readDataBytes = new byte[dataBytes.length];
            MemorySegment.copy(dataSec.data(), 0, MemorySegment.ofArray(readDataBytes), 0, readDataBytes.length);
            assertArrayEquals(dataBytes, readDataBytes, ".data section data should match");

            Symbol mainSymbol = objFile.findSymbol("main");
            assertNotNull(mainSymbol, "Symbol 'main' should exist");
            assertEquals(SymbolBinding.GLOBAL, mainSymbol.binding());
            assertTrue(mainSymbol.isDefined(), "Symbol 'main' should be defined");

            Symbol printfSymbol = objFile.findSymbol("printf");
            assertNotNull(printfSymbol, "Symbol 'printf' should exist");
            assertEquals(SymbolBinding.GLOBAL, printfSymbol.binding());
            assertFalse(printfSymbol.isDefined(), "Symbol 'printf' should be undefined");

            assertTrue(textSec.relocationCount() > 0, ".text section should have at least one relocation");
            Relocation reloc = textSec.relocation(0);
            assertEquals(0L, reloc.offset(), "Relocation offset should be 0");
            assertNotNull(reloc.symbol(), "Relocation should have a target symbol");
            assertEquals("printf", reloc.symbol().name(), "Relocation target should be 'printf'");
            assertEquals(XCoffPpcRelocationType.R_POS.code(), reloc.type().code(),
                    "Relocation type code should match R_POS");
        }
    }

    @Test
    void roundTrip64Bit() throws IOException {
        Path path = tempDir.resolve("test64.o");

        // Sample PPC64 code bytes (big-endian)
        byte[] textBytes = new byte[] {
            0x7C, 0x08, 0x02, (byte) 0xA6, // mflr r0
            (byte) 0xF8, 0x01, 0x00, 0x10, // std  r0, 16(r1)
            (byte) 0xF8, 0x21, (byte) 0xFF, (byte) 0xE1, // stdu r1, -32(r1)
            0x4E, (byte) 0x80, 0x00, 0x20  // blr
        };

        byte[] dataBytes = new byte[] {
            0x57, 0x6F, 0x72, 0x6C, 0x64, 0x00 // "World\0"
        };

        SymbolRef externalRef;
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.XCOFF, MachineType.PPC64)) {
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            try (SymbolDefinition _ = textSection.defineSymbol("myFunc", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                textSection.writeBytes(textBytes);
            }

            externalRef = writer.addUndefinedSymbol("externalFunc", SymbolBinding.GLOBAL);

            Marker relocMarker = new Marker(textSection, 4);
            textSection.addRelocation(relocMarker, externalRef, XCoffPpcRelocationType.R_BR, 0);

            textSection.close();

            try (SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE)) {
                dataSection.writeBytes(dataBytes);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile objFile = BinaryFile.of(segment);

            assertEquals(BinaryFileFormat.XCOFF, objFile.format());
            assertEquals(MachineType.PPC64, objFile.machineType());
            assertEquals(ByteOrder.BIG_ENDIAN, objFile.byteOrder());

            assertInstanceOf(XCoffBinaryFile.class, objFile);
            XCoffBinaryFile xcoff = (XCoffBinaryFile) objFile;
            assertTrue(xcoff.is64Bit());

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

            byte[] readTextBytes = new byte[textBytes.length];
            MemorySegment.copy(textSec.data(), 0, MemorySegment.ofArray(readTextBytes), 0, readTextBytes.length);
            assertArrayEquals(textBytes, readTextBytes, ".text section data should match");

            byte[] readDataBytes = new byte[dataBytes.length];
            MemorySegment.copy(dataSec.data(), 0, MemorySegment.ofArray(readDataBytes), 0, readDataBytes.length);
            assertArrayEquals(dataBytes, readDataBytes, ".data section data should match");

            Symbol funcSymbol = objFile.findSymbol("myFunc");
            assertNotNull(funcSymbol, "Symbol 'myFunc' should exist");
            assertEquals(SymbolBinding.GLOBAL, funcSymbol.binding());
            assertTrue(funcSymbol.isDefined(), "Symbol 'myFunc' should be defined");

            Symbol extSymbol = objFile.findSymbol("externalFunc");
            assertNotNull(extSymbol, "Symbol 'externalFunc' should exist");
            assertEquals(SymbolBinding.GLOBAL, extSymbol.binding());
            assertFalse(extSymbol.isDefined(), "Symbol 'externalFunc' should be undefined");

            assertTrue(textSec.relocationCount() > 0, ".text section should have at least one relocation");
            Relocation reloc = textSec.relocation(0);
            assertEquals(4L, reloc.offset(), "Relocation offset should be 4");
            assertNotNull(reloc.symbol(), "Relocation should have a target symbol");
            assertEquals("externalFunc", reloc.symbol().name());
            assertEquals(XCoffPpcRelocationType.R_BR.code(), reloc.type().code(),
                    "Relocation type code should match R_BR");
        }
    }
}
