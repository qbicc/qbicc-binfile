package org.qbicc.binfile;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.OptionalLong;

import org.qbicc.binfile.coff.CoffSegment;
import org.qbicc.binfile.elf.ElfSegment;
import org.qbicc.binfile.macho.MachOSegment;
import org.qbicc.binfile.xcoff.XCoffSegment;

/**
 * A loadable segment within a parsed object file.
 * <p>
 * A segment describes a contiguous region of memory that is mapped from the object
 * file into a process's address space at load time. Segments contain one or more
 * sections and carry memory protection attributes (readable, writable, executable).
 */
public sealed interface Segment permits ElfSegment, MachOSegment, CoffSegment, XCoffSegment {

    /**
     * {@return the offset of this segment's data within the object file}
     */
    long fileOffset();

    /**
     * {@return the size of this segment in the object file, in bytes}
     */
    long fileSize();

    /**
     * {@return the virtual address at which this segment is loaded, or empty if not specified}
     */
    OptionalLong virtualAddress();

    /**
     * {@return the size of this segment in memory, which may exceed the file size for zero-filled regions}
     */
    long memorySize();

    /**
     * {@return the required alignment of this segment in bytes (a power of two)}
     */
    int alignment();

    /**
     * {@return {@code true} if this segment is readable}
     */
    boolean isReadable();

    /**
     * {@return {@code true} if this segment is writable}
     */
    boolean isWritable();

    /**
     * {@return {@code true} if this segment is executable}
     */
    boolean isExecutable();

    /**
     * {@return the raw segment data from the file, or {@link MemorySegment#NULL} if the segment has no file content}
     */
    MemorySegment data();

    /**
     * {@return an unmodifiable list of sections contained within this segment}
     */
    List<? extends Section> sections();

    /**
     * {@return the object file that contains this segment}
     */
    BinaryFile objectFile();
}
