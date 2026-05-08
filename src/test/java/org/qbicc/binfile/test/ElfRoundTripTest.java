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
import org.qbicc.binfile.elf.ElfBinaryFile;
import org.qbicc.binfile.elf.ElfX86_64RelocationType;

import static org.junit.jupiter.api.Assertions.*;

public final class ElfRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTrip() throws IOException {
        Path path = tempDir.resolve("test.o");

        // Sample x86-64 code: push rbp; mov rbp, rsp
        byte[] textBytes = new byte[] { 0x55, 0x48, (byte) 0x89, (byte) 0xe5 };
        // Some data bytes
        byte[] dataBytes = new byte[] { 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08 };

        // ---- Write the object file ----
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {

            // Add .text section
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);

            // Define the "main" symbol at the current position; size is auto-computed on close
            try (SymbolDefinition _ = textSection.defineSymbol("main", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                textSection.writeBytes(textBytes);

                // Place a marker for the relocation site, then write a 4-byte placeholder
                Marker relocMarker = textSection.mark();
                textSection.writeInt(0); // placeholder for the relocation

                // Add an undefined symbol "printf"
                SymbolRef printfRef = writer.addUndefinedSymbol("printf", SymbolBinding.GLOBAL);

                // Add relocation at the marker position targeting "printf"
                textSection.addRelocation(relocMarker, printfRef, ElfX86_64RelocationType.R_X86_64_PLT32, -4);
            }

            textSection.close();

            // Add .data section
            try (SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE)) {
                dataSection.writeBytes(dataBytes);
            }
        }

        // ---- Read the object file back ----
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile objFile = BinaryFile.of(segment);

            // Verify format, machine type, byte order
            assertEquals(BinaryFileFormat.ELF, objFile.format(), "format should be ELF");
            assertEquals(MachineType.X86_64, objFile.machineType(), "machine type should be X86_64");
            assertEquals(ByteOrder.LITTLE_ENDIAN, objFile.byteOrder(), "byte order should be little-endian");

            // Verify it is an ElfBinaryFile
            assertInstanceOf(ElfBinaryFile.class, objFile, "object file should be an ElfBinaryFile");

            // ---- Verify sections ----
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

            // Verify .text section data: the first 4 bytes should match textBytes,
            // followed by 4 zero bytes (the placeholder for the relocation)
            MemorySegment textData = textSec.data();
            assertEquals(textBytes.length + 4, textData.byteSize(), ".text section size");
            for (int i = 0; i < textBytes.length; i++) {
                assertEquals(textBytes[i], textData.get(java.lang.foreign.ValueLayout.JAVA_BYTE, i),
                        "text byte at offset " + i);
            }

            // Verify .data section data matches what was written
            MemorySegment dataData = dataSec.data();
            assertEquals(dataBytes.length, dataData.byteSize(), ".data section size");
            for (int i = 0; i < dataBytes.length; i++) {
                assertEquals(dataBytes[i], dataData.get(java.lang.foreign.ValueLayout.JAVA_BYTE, i),
                        "data byte at offset " + i);
            }

            // ---- Verify symbols ----
            Symbol mainSymbol = null;
            Symbol printfSymbol = null;
            for (Symbol sym : objFile.symbols()) {
                if ("main".equals(sym.name())) {
                    mainSymbol = sym;
                } else if ("printf".equals(sym.name())) {
                    printfSymbol = sym;
                }
            }

            // "main" symbol checks
            assertNotNull(mainSymbol, "symbol 'main' should exist");
            assertEquals(SymbolBinding.GLOBAL, mainSymbol.binding(), "main binding should be GLOBAL");
            assertEquals(SymbolType.FUNCTION, mainSymbol.type(), "main type should be FUNCTION");
            assertTrue(mainSymbol.isDefined(), "main should be defined");
            // Size should equal textBytes.length + 4 (the bytes written while the SymbolDefinition was open)
            assertTrue(mainSymbol.size() > 0, "main size should be > 0");
            assertEquals(textBytes.length + 4, mainSymbol.size(), "main size should match bytes written");

            // "printf" symbol checks
            assertNotNull(printfSymbol, "symbol 'printf' should exist");
            assertEquals(SymbolBinding.GLOBAL, printfSymbol.binding(), "printf binding should be GLOBAL");
            assertFalse(printfSymbol.isDefined(), "printf should be undefined");

            // ---- Verify relocation ----
            assertTrue(textSec.relocationCount() > 0, ".text section should have relocations");
            Relocation reloc = textSec.relocation(0);
            assertNotNull(reloc, "relocation should not be null");
            assertEquals(textBytes.length, reloc.offset(), "relocation offset should be after the initial code bytes");
            assertEquals(ElfX86_64RelocationType.R_X86_64_PLT32.code(), reloc.type().code(),
                    "relocation type code should match R_X86_64_PLT32");
            assertEquals(-4, reloc.addend(), "relocation addend should be -4");
            assertNotNull(reloc.symbol(), "relocation symbol should not be null");
            assertEquals("printf", reloc.symbol().name(), "relocation symbol should be 'printf'");
        }
    }
}
