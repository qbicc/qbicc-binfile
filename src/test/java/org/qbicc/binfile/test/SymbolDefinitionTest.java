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
import org.qbicc.binfile.BinaryFileWriter;
import org.qbicc.binfile.SectionFlag;
import org.qbicc.binfile.SectionWriter;
import org.qbicc.binfile.Symbol;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolDefinition;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.elf.ElfX86_64RelocationType;

import static org.junit.jupiter.api.Assertions.*;

public final class SymbolDefinitionTest {

    @TempDir
    Path tempDir;

    @Test
    void testAutoSize() throws IOException {
        Path path = tempDir.resolve("auto_size.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                try (SymbolDefinition _ = section.defineSymbol("my_func", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                    section.writeBytes(new byte[16]);
                }
            }
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }
            BinaryFile objFile = BinaryFile.of(segment);
            Symbol sym = objFile.findSymbol("my_func");
            assertNotNull(sym, "Symbol 'my_func' should be found");
            assertEquals(16, sym.size());
        }
    }

    @Test
    void testExplicitSize() throws IOException {
        Path path = tempDir.resolve("explicit_size.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                try (SymbolDefinition def = section.defineSymbol("my_func", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                    section.writeBytes(new byte[16]);
                    def.setSize(42);
                }
            }
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }
            BinaryFile objFile = BinaryFile.of(segment);
            Symbol sym = objFile.findSymbol("my_func");
            assertNotNull(sym, "Symbol 'my_func' should be found");
            assertEquals(42, sym.size());
        }
    }

    @Test
    void testSetSizeTwiceThrows() throws IOException {
        Path path = tempDir.resolve("set_size_twice.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                SymbolDefinition def = section.defineSymbol("my_func", SymbolBinding.GLOBAL, SymbolType.FUNCTION);
                def.setSize(10);
                assertThrows(IllegalStateException.class, () -> def.setSize(20));
                def.close();
            }
        }
    }

    @Test
    void testCloseIdempotent() throws IOException {
        Path path = tempDir.resolve("close_twice.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                SymbolDefinition def = section.defineSymbol("my_func", SymbolBinding.GLOBAL, SymbolType.FUNCTION);
                section.writeBytes(new byte[8]);
                def.close();
                assertDoesNotThrow(def::close);
            }
        }
    }

    @Test
    void testSymbolRefUsage() throws IOException {
        Path path = tempDir.resolve("sym_ref.o");
        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF, MachineType.X86_64)) {
            try (SectionWriter section = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                try (SymbolDefinition def = section.defineSymbol("target", SymbolBinding.GLOBAL, SymbolType.FUNCTION)) {
                    section.writeBytes(new byte[4]);
                    // SymbolDefinition extends SymbolRef, so it can be used directly
                    assertDoesNotThrow(() -> section.addRelocation(def, ElfX86_64RelocationType.R_X86_64_PC32, 0));
                    section.writeBytes(new byte[4]);
                }
            }
        }
    }
}
