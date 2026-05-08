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
import org.qbicc.binfile.Marker;
import org.qbicc.binfile.BinaryFile;
import org.qbicc.binfile.BinaryFileFormat;
import org.qbicc.binfile.BinaryFileWriter;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.Symbol;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolDefinition;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.macho.MachOBinaryFile;

import static org.junit.jupiter.api.Assertions.*;

public final class MachORoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTrip() throws IOException {
        Path path = tempDir.resolve("test.o");

        // ARM64 instruction: stp x29, x30, [sp, #-16]!
        byte[] textBytes = new byte[]{(byte) 0xFD, 0x7B, (byte) 0xBF, (byte) 0xA9};
        byte[] dataBytes = new byte[]{0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08};

        // Write the Mach-O object file
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.MACH_O, MachineType.AARCH64)) {
            // Add .text section and write code
            SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR);
            try (SymbolDefinition _ = textSection.defineSymbol("_main", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                textSection.writeBytes(textBytes);
            }
            textSection.close();

            // Add .data section and write data
            SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE);
            Marker dataMarker = dataSection.mark();
            dataSection.writeBytes(dataBytes);
            dataSection.close();

            // Add a local symbol pointing into the data section
            writer.addSymbol("localVar", dataMarker, SymbolBinding.LOCAL, SymbolType.OBJECT);

            // Add an undefined (external) symbol
            writer.addUndefinedSymbol("_printf", SymbolBinding.GLOBAL);
        }

        // Read the file back
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile objFile = BinaryFile.of(segment);

            // Verify format is MACH_O
            assertEquals(BinaryFileFormat.MACH_O, objFile.format(), "object file format");

            // Verify machine type is AARCH64
            assertEquals(MachineType.AARCH64, objFile.machineType(), "machine type");

            // Verify the object file is a MachOBinaryFile
            assertInstanceOf(MachOBinaryFile.class, objFile, "object file should be MachOBinaryFile");

            // Verify sections exist (Mach-O sections include the writer-generated sections)
            assertTrue(objFile.sectionCount() >= 2, "should have at least 2 sections, got " + objFile.sectionCount());

            // Find .text and .data sections by name
            // The writer preserves the original section names passed to addSection()
            Section textSec = null;
            Section dataSec = null;
            for (Section sec : objFile.sections()) {
                if (sec.name().equals(".text")) {
                    textSec = sec;
                } else if (sec.name().equals(".data")) {
                    dataSec = sec;
                }
            }
            assertNotNull(textSec, "should have a .text section");
            assertNotNull(dataSec, "should have a .data section");

            // Verify text section properties
            assertTrue(textSec.isExecutable(), "text section should be executable");
            assertEquals(textBytes.length, textSec.size(), "text section size");

            // Verify data section properties
            assertTrue(dataSec.isWritable(), "data section should be writable");
            assertEquals(dataBytes.length, dataSec.size(), "data section size");

            // Verify symbols exist
            assertTrue(objFile.symbolCount() >= 3, "should have at least 3 symbols, got " + objFile.symbolCount());

            // Find _main symbol: should be GLOBAL, FUNCTION, defined
            Symbol mainSymbol = objFile.findSymbol("_main");
            assertNotNull(mainSymbol, "should find _main symbol");
            assertEquals(SymbolBinding.GLOBAL, mainSymbol.binding(), "_main binding");
            assertEquals(SymbolType.FUNCTION, mainSymbol.type(), "_main type");
            assertTrue(mainSymbol.isDefined(), "_main should be defined");

            // Find localVar symbol: should be LOCAL, OBJECT, defined
            Symbol localVarSymbol = objFile.findSymbol("localVar");
            assertNotNull(localVarSymbol, "should find localVar symbol");
            assertEquals(SymbolBinding.LOCAL, localVarSymbol.binding(), "localVar binding");
            assertEquals(SymbolType.OBJECT, localVarSymbol.type(), "localVar type");
            assertTrue(localVarSymbol.isDefined(), "localVar should be defined");

            // Find _printf symbol: should be GLOBAL, undefined
            Symbol printfSymbol = objFile.findSymbol("_printf");
            assertNotNull(printfSymbol, "should find _printf symbol");
            assertEquals(SymbolBinding.GLOBAL, printfSymbol.binding(), "_printf binding");
            assertFalse(printfSymbol.isDefined(), "_printf should be undefined");

            // Note: Mach-O doesn't have symbol sizes, so don't assert on size
        }
    }
}
