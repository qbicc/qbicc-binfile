package org.qbicc.binfile;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import org.qbicc.binfile.coff.CoffBinaryFile;
import org.qbicc.binfile.elf.ElfBinaryFile;
import org.qbicc.binfile.macho.MachOBinaryFile;
import org.qbicc.binfile.xcoff.XCoffBinaryFile;

/**
 * Package-private helper that detects the object file format from magic bytes
 * and delegates to the appropriate format-specific parser.
 */
final class BinaryFileReader {
    private BinaryFileReader() {}

    /**
     * Read and parse an object file from the given memory segment.
     *
     * @param segment the memory segment containing the object file data
     * @param expectedFormat the expected format, or {@code null} to auto-detect
     * @return the parsed object file
     * @throws BinaryFileFormatException if the format cannot be detected, does not match,
     *         or the data is invalid
     */
    static BinaryFile read(MemorySegment segment, BinaryFileFormat expectedFormat) throws BinaryFileFormatException {
        if (segment.byteSize() < 4) {
            throw new BinaryFileFormatException("Data too small to be a valid object file");
        }
        BinaryFileFormat detected = detectFormat(segment);
        if (detected == null) {
            throw new BinaryFileFormatException("Unrecognized object file format");
        }
        if (expectedFormat != null && expectedFormat != detected) {
            throw new BinaryFileFormatException(
                "Expected " + expectedFormat + " but detected " + detected);
        }
        return switch (detected) {
            case ELF -> ElfBinaryFile.parse(segment);
            case MACH_O -> MachOBinaryFile.parse(segment);
            case COFF -> CoffBinaryFile.parse(segment);
            case XCOFF -> XCoffBinaryFile.parse(segment);
        };
    }

    private static BinaryFileFormat detectFormat(MemorySegment segment) {
        long size = segment.byteSize();
        // Read magic as big-endian so comparisons match the on-disk byte sequence
        int magic = segment.get(ValueLayout.JAVA_INT_UNALIGNED.withOrder(java.nio.ByteOrder.BIG_ENDIAN), 0);
        // ELF: \x7fELF
        if (magic == 0x7f454C46) {
            return BinaryFileFormat.ELF;
        }
        // Mach-O: 32-bit and 64-bit, both byte orders
        if (magic == 0xFEEDFACE || magic == 0xFEEDFACF
                || magic == 0xCEFAEDFE || magic == 0xCFFAEDFE) {
            return BinaryFileFormat.MACH_O;
        }
        // XCOFF: check first two bytes as a big-endian magic number
        // Must be checked before COFF since both check first 2 bytes
        int xcoffMagic = (magic >>> 16) & 0xFFFF;
        if (xcoffMagic == 0x01DF || xcoffMagic == 0x01F7) {
            return BinaryFileFormat.XCOFF;
        }
        // PE: starts with "MZ" DOS stub
        if (size >= 64) {
            int mz = Short.toUnsignedInt(segment.get(ValueLayout.JAVA_SHORT_UNALIGNED, 0));
            if (mz == 0x5A4D) { // "MZ" in little-endian
                return BinaryFileFormat.COFF;
            }
        }
        // COFF: check first two bytes as a little-endian machine type
        if (size >= 20) {
            int machine = Short.toUnsignedInt(segment.get(ValueLayout.JAVA_SHORT_UNALIGNED, 0));
            if (isCoffMachineType(machine)) {
                return BinaryFileFormat.COFF;
            }
        }
        return null;
    }

    private static boolean isCoffMachineType(int machine) {
        return switch (machine) {
            case 0x014C, // I386
                 0x8664, // AMD64
                 0xAA64, // ARM64
                 0x01C0, // ARM
                 0x01C4, // ARMNT
                 0x01F0, // POWERPC
                 0x01F1, // POWERPCFP
                 0x0200, // IA64
                 0x5032, // RISCV32
                 0x5064, // RISCV64
                 0x6232, // LOONGARCH32
                 0x6264  // LOONGARCH64
                -> true;
            default -> false;
        };
    }
}
