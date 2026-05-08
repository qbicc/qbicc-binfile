package org.qbicc.binfile.test;

import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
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
import org.qbicc.binfile.Symbol;
import org.qbicc.binfile.SymbolBinding;
import org.qbicc.binfile.SymbolType;
import org.qbicc.binfile.SymbolVisibility;
import org.qbicc.binfile.Section;
import org.qbicc.binfile.elf.ElfBinaryFile;
import org.qbicc.binfile.elf.ElfDynamicEntry;
import org.qbicc.binfile.elf.ElfDynamicTag;
import org.qbicc.binfile.elf.ElfFileType;
import org.qbicc.binfile.elf.ElfSection;
import org.qbicc.binfile.elf.ElfSectionType;
import org.qbicc.binfile.elf.ElfSegmentType;

import static org.junit.jupiter.api.Assertions.*;

public final class ElfExecutableRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void executableRoundTrip() throws IOException {
        Path path = tempDir.resolve("test_exec");

        byte[] textBytes = new byte[] { 0x55, 0x48, (byte) 0x89, (byte) 0xe5, (byte) 0xc3 };

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF,
                MachineType.X86_64, BinaryFileType.EXECUTABLE)) {
            assertEquals(BinaryFileType.EXECUTABLE, writer.fileType());

            writer.entryPoint(0x401000);
            writer.interpreterPath("/lib64/ld-linux-x86-64.so.2");
            writer.addNeededLibrary("libc.so.6");
            writer.addNeededLibrary("libm.so.6");

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeBytes(textBytes);
                writer.addSymbol("_start", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile file = BinaryFile.of(segment);
            assertEquals(BinaryFileFormat.ELF, file.format());
            assertEquals(BinaryFileType.EXECUTABLE, file.binaryFileType());
            assertEquals(MachineType.X86_64, file.machineType());

            assertInstanceOf(ElfBinaryFile.class, file);
            ElfBinaryFile elf = (ElfBinaryFile) file;

            // File type
            assertEquals(ElfFileType.ET_EXEC, elf.fileType());

            // Entry point
            assertTrue(elf.entryPoint().isPresent());
            assertEquals(0x401000, elf.entryPoint().getAsLong());

            // Interpreter path
            assertTrue(elf.interpreterPath().isPresent());
            assertEquals("/lib64/ld-linux-x86-64.so.2", elf.interpreterPath().get());

            // Needed libraries
            List<String> needed = elf.neededLibraries();
            assertEquals(2, needed.size());
            assertTrue(needed.contains("libc.so.6"), "should contain libc.so.6");
            assertTrue(needed.contains("libm.so.6"), "should contain libm.so.6");

            // Dynamic entries
            List<ElfDynamicEntry> dynEntries = elf.dynamicEntries();
            assertFalse(dynEntries.isEmpty(), "should have dynamic entries");
            // Must have DT_STRTAB, DT_SYMTAB, DT_HASH, DT_NULL
            assertTrue(dynEntries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_STRTAB));
            assertTrue(dynEntries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_SYMTAB));
            assertTrue(dynEntries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_HASH));

            // Dynamic symbols should include _start
            List<? extends Symbol> dynSyms = elf.dynamicSymbols();
            assertTrue(dynSyms.stream().anyMatch(s -> "_start".equals(s.name())),
                    "dynamic symbols should include _start");

            // Program headers
            assertTrue(elf.segmentCount() > 0, "should have program headers");
            // Should have PT_INTERP
            assertTrue(elf.segments().stream()
                    .filter(s -> s instanceof org.qbicc.binfile.elf.ElfSegment)
                    .map(s -> (org.qbicc.binfile.elf.ElfSegment) s)
                    .anyMatch(s -> s.segmentType() == ElfSegmentType.PT_INTERP),
                    "should have PT_INTERP segment");
            // Should have PT_DYNAMIC
            assertTrue(elf.segments().stream()
                    .filter(s -> s instanceof org.qbicc.binfile.elf.ElfSegment)
                    .map(s -> (org.qbicc.binfile.elf.ElfSegment) s)
                    .anyMatch(s -> s.segmentType() == ElfSegmentType.PT_DYNAMIC),
                    "should have PT_DYNAMIC segment");

            // Verify .text section data is intact
            boolean foundText = false;
            for (var sec : elf.sections()) {
                if (".text".equals(sec.name())) {
                    foundText = true;
                    MemorySegment data = sec.data();
                    assertEquals(textBytes.length, data.byteSize());
                    for (int i = 0; i < textBytes.length; i++) {
                        assertEquals(textBytes[i],
                                data.get(java.lang.foreign.ValueLayout.JAVA_BYTE, i));
                    }
                }
            }
            assertTrue(foundText, "should have .text section");
        }
    }

    @Test
    void sharedLibraryRoundTrip() throws IOException {
        Path path = tempDir.resolve("test.so");

        byte[] textBytes = new byte[] { 0x48, 0x31, (byte) 0xc0, (byte) 0xc3 }; // xor rax, rax; ret

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF,
                MachineType.X86_64, BinaryFileType.SHARED_LIBRARY)) {
            assertEquals(BinaryFileType.SHARED_LIBRARY, writer.fileType());

            writer.soname("libtest.so.1");
            writer.addNeededLibrary("libc.so.6");

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeBytes(textBytes);
                writer.addSymbol("my_func", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
            }

            // Add a hidden symbol that should NOT appear in dynamic symbols
            try (SectionWriter dataSection = writer.addSection(".data", SectionFlag.ALLOC, SectionFlag.WRITE)) {
                Marker dataStart = dataSection.mark();
                dataSection.writeInt(42);
                writer.addSymbol("_internal", dataStart, SymbolBinding.GLOBAL, SymbolType.OBJECT, SymbolVisibility.HIDDEN);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            BinaryFile file = BinaryFile.of(segment);
            assertEquals(BinaryFileType.SHARED_LIBRARY, file.binaryFileType());

            ElfBinaryFile elf = (ElfBinaryFile) file;
            assertEquals(ElfFileType.ET_DYN, elf.fileType());

            // Needed libraries
            List<String> needed = elf.neededLibraries();
            assertEquals(1, needed.size());
            assertEquals("libc.so.6", needed.get(0));

            // DT_SONAME
            assertTrue(elf.dynamicEntries().stream()
                    .anyMatch(e -> e.tag() == ElfDynamicTag.DT_SONAME
                            && e.stringValue().isPresent()
                            && "libtest.so.1".equals(e.stringValue().get())),
                    "should have DT_SONAME = libtest.so.1");

            // Dynamic symbols should include my_func but NOT _internal (hidden)
            List<? extends Symbol> dynSyms = elf.dynamicSymbols();
            assertTrue(dynSyms.stream().anyMatch(s -> "my_func".equals(s.name())),
                    "dynamic symbols should include my_func");
            assertFalse(dynSyms.stream().anyMatch(s -> "_internal".equals(s.name())),
                    "dynamic symbols should NOT include _internal (hidden)");

            // _internal should still be in regular symbols
            assertTrue(elf.symbols().stream().anyMatch(s -> "_internal".equals(s.name())),
                    "regular symbols should include _internal");
        }
    }

    @Test
    void dynamicSectionEntrySize64() throws IOException {
        Path path = tempDir.resolve("test_dyn_entsize64");

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF,
                MachineType.X86_64, BinaryFileType.EXECUTABLE)) {
            writer.entryPoint(0x401000);
            writer.addNeededLibrary("libc.so.6");
            writer.soname("test64");

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeByte(0xCC);
                writer.addSymbol("_start", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            ElfBinaryFile elf = (ElfBinaryFile) BinaryFile.of(segment);

            // Find .dynamic section and verify sh_entsize = 16 (64-bit Elf64_Dyn)
            ElfSection dynSection = null;
            for (Section sec : elf.sections()) {
                if (sec instanceof ElfSection es && es.sectionType() == ElfSectionType.SHT_DYNAMIC) {
                    dynSection = es;
                    break;
                }
            }
            assertNotNull(dynSection, "should have SHT_DYNAMIC section");
            assertTrue(dynSection.entrySize().isPresent(), ".dynamic should have sh_entsize set");
            assertEquals(16, dynSection.entrySize().getAsLong(), ".dynamic sh_entsize should be 16 for ELF64");

            // Verify dynamic entries parse correctly using sh_entsize
            List<ElfDynamicEntry> entries = elf.dynamicEntries();
            assertFalse(entries.isEmpty());

            // All expected tags should be present
            assertTrue(entries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_NEEDED));
            assertTrue(entries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_SONAME));
            assertTrue(entries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_STRTAB));
            assertTrue(entries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_STRSZ));
            assertTrue(entries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_SYMTAB));
            assertTrue(entries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_SYMENT));
            assertTrue(entries.stream().anyMatch(e -> e.tag() == ElfDynamicTag.DT_HASH));

            // Verify string-valued entries resolve correctly
            ElfDynamicEntry neededEntry = entries.stream()
                    .filter(e -> e.tag() == ElfDynamicTag.DT_NEEDED).findFirst().orElseThrow();
            assertTrue(neededEntry.stringValue().isPresent());
            assertEquals("libc.so.6", neededEntry.stringValue().get());

            ElfDynamicEntry sonameEntry = entries.stream()
                    .filter(e -> e.tag() == ElfDynamicTag.DT_SONAME).findFirst().orElseThrow();
            assertTrue(sonameEntry.stringValue().isPresent());
            assertEquals("test64", sonameEntry.stringValue().get());

            // DT_SYMENT should equal the ELF64 symbol entry size (24)
            ElfDynamicEntry symentEntry = entries.stream()
                    .filter(e -> e.tag() == ElfDynamicTag.DT_SYMENT).findFirst().orElseThrow();
            assertEquals(24, symentEntry.value());
        }
    }

    @Test
    void dynamicSectionEntrySize32() throws IOException {
        Path path = tempDir.resolve("test_dyn_entsize32");

        try (BinaryFileWriter writer = BinaryFileWriter.create(path, BinaryFileFormat.ELF,
                MachineType.X86, BinaryFileType.EXECUTABLE)) {
            writer.entryPoint(0x08048000);
            writer.addNeededLibrary("libc.so.6");

            try (SectionWriter textSection = writer.addSection(".text", SectionFlag.ALLOC, SectionFlag.EXECINSTR)) {
                Marker start = textSection.mark();
                textSection.writeByte(0xCC);
                writer.addSymbol("_start", start, SymbolBinding.GLOBAL, SymbolType.FUNCTION, SymbolVisibility.DEFAULT);
            }
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment;
            try (FileChannel fc = FileChannel.open(path, StandardOpenOption.READ)) {
                segment = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size(), arena);
            }

            ElfBinaryFile elf = (ElfBinaryFile) BinaryFile.of(segment);

            // Find .dynamic section and verify sh_entsize = 8 (32-bit Elf32_Dyn)
            ElfSection dynSection = null;
            for (Section sec : elf.sections()) {
                if (sec instanceof ElfSection es && es.sectionType() == ElfSectionType.SHT_DYNAMIC) {
                    dynSection = es;
                    break;
                }
            }
            assertNotNull(dynSection, "should have SHT_DYNAMIC section");
            assertTrue(dynSection.entrySize().isPresent(), ".dynamic should have sh_entsize set");
            assertEquals(8, dynSection.entrySize().getAsLong(), ".dynamic sh_entsize should be 8 for ELF32");

            // Verify dynamic entries parse correctly using sh_entsize
            List<ElfDynamicEntry> entries = elf.dynamicEntries();
            assertFalse(entries.isEmpty());

            // DT_NEEDED should resolve to libc.so.6
            assertTrue(entries.stream().anyMatch(e ->
                    e.tag() == ElfDynamicTag.DT_NEEDED
                    && e.stringValue().isPresent()
                    && "libc.so.6".equals(e.stringValue().get())));

            // DT_SYMENT should equal the ELF32 symbol entry size (16)
            ElfDynamicEntry symentEntry = entries.stream()
                    .filter(e -> e.tag() == ElfDynamicTag.DT_SYMENT).findFirst().orElseThrow();
            assertEquals(16, symentEntry.value());
        }
    }
}
