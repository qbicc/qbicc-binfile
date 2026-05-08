package org.qbicc.binfile;

import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.OptionalLong;

import org.qbicc.binfile.coff.CoffSection;
import org.qbicc.binfile.elf.ElfSection;
import org.qbicc.binfile.macho.MachOSection;
import org.qbicc.binfile.xcoff.XCoffSection;

/**
 * A section within a parsed object file.
 * <p>
 * A section is a contiguous block of data within an object file, such as
 * executable code ({@code .text}), initialized data ({@code .data}), or
 * uninitialized data ({@code .bss}).
 */
public sealed interface Section permits ElfSection, MachOSection, CoffSection, XCoffSection {

    /**
     * {@return the name of this section (e.g. {@code ".text"}, {@code ".data"})}
     */
    String name();

    /**
     * {@return the size of this section in bytes}
     */
    long size();

    /**
     * {@return the required alignment of this section in bytes (a power of two)}
     */
    int alignment();

    /**
     * {@return the offset of this section's data within the object file}
     */
    long fileOffset();

    /**
     * {@return the raw section data, or {@link MemorySegment#NULL} for sections with no file content}
     */
    MemorySegment data();

    /**
     * {@return the number of relocations targeting this section}
     */
    int relocationCount();

    /**
     * Return the relocation at the given index.
     *
     * @param index the zero-based relocation index
     * @return the relocation
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    Relocation relocation(int index);

    /**
     * {@return an unmodifiable list of all relocations targeting this section}
     */
    List<? extends Relocation> relocations();

    /**
     * {@return {@code true} if this section contains executable code}
     */
    boolean isExecutable();

    /**
     * {@return {@code true} if this section is writable at runtime}
     */
    boolean isWritable();

    /**
     * {@return {@code true} if this section occupies no space in the file (e.g. {@code .bss})}
     */
    boolean isNoBits();

    /**
     * {@return the virtual memory address of this section, or empty if the section
     * is not loaded into memory}
     */
    OptionalLong virtualAddress();

    /**
     * {@return the physical address of this section, or empty if the section format
     * does not define a physical address}
     */
    OptionalLong physicalAddress();

    /**
     * {@return the object file that contains this section}
     */
    BinaryFile objectFile();
}
