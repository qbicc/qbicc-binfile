package org.qbicc.binfile.coff;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.util.Set;

import org.qbicc.binfile.BinaryFileFormatException;

/**
 * Package-private implementation of {@link PeOptionalHeader} that lazily reads
 * from the raw memory segment.
 */
final class PeOptionalHeaderImpl implements PeOptionalHeader {
    private static final ValueLayout.OfShort SHORT_LE = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);
    private static final ValueLayout.OfInt INT_LE = ValueLayout.JAVA_INT_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);
    private static final ValueLayout.OfLong LONG_LE = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);

    private final boolean isPE32Plus;
    private final long imageBase;
    private final int sectionAlignment;
    private final int fileAlignment;
    private final long entryPointRva;
    private final PeSubsystem subsystem;
    private final Set<PeDllCharacteristic> dllCharacteristics;
    private final long sizeOfImage;
    private final long sizeOfHeaders;
    private final long sizeOfStackReserve;
    private final long sizeOfStackCommit;
    private final long sizeOfHeapReserve;
    private final long sizeOfHeapCommit;
    private final int majorOsVersion;
    private final int minorOsVersion;
    private final int majorImageVersion;
    private final int minorImageVersion;
    private final int majorSubsystemVersion;
    private final int minorSubsystemVersion;
    private final PeDataDirectory[] dataDirectories;

    private PeOptionalHeaderImpl(boolean isPE32Plus, long imageBase, int sectionAlignment, int fileAlignment,
                                  long entryPointRva, PeSubsystem subsystem, Set<PeDllCharacteristic> dllCharacteristics,
                                  long sizeOfImage, long sizeOfHeaders,
                                  long sizeOfStackReserve, long sizeOfStackCommit,
                                  long sizeOfHeapReserve, long sizeOfHeapCommit,
                                  int majorOsVersion, int minorOsVersion,
                                  int majorImageVersion, int minorImageVersion,
                                  int majorSubsystemVersion, int minorSubsystemVersion,
                                  PeDataDirectory[] dataDirectories) {
        this.isPE32Plus = isPE32Plus;
        this.imageBase = imageBase;
        this.sectionAlignment = sectionAlignment;
        this.fileAlignment = fileAlignment;
        this.entryPointRva = entryPointRva;
        this.subsystem = subsystem;
        this.dllCharacteristics = dllCharacteristics;
        this.sizeOfImage = sizeOfImage;
        this.sizeOfHeaders = sizeOfHeaders;
        this.sizeOfStackReserve = sizeOfStackReserve;
        this.sizeOfStackCommit = sizeOfStackCommit;
        this.sizeOfHeapReserve = sizeOfHeapReserve;
        this.sizeOfHeapCommit = sizeOfHeapCommit;
        this.majorOsVersion = majorOsVersion;
        this.minorOsVersion = minorOsVersion;
        this.majorImageVersion = majorImageVersion;
        this.minorImageVersion = minorImageVersion;
        this.majorSubsystemVersion = majorSubsystemVersion;
        this.minorSubsystemVersion = minorSubsystemVersion;
        this.dataDirectories = dataDirectories;
    }

    /**
     * Parse the PE optional header from the given memory segment.
     *
     * @param data the full file data
     * @param optionalHeaderOffset the offset to the optional header
     * @param sizeOfOptionalHeader the size of the optional header in bytes
     * @return the parsed optional header
     * @throws BinaryFileFormatException if the optional header is invalid
     */
    static PeOptionalHeaderImpl parse(MemorySegment data, long optionalHeaderOffset, int sizeOfOptionalHeader) throws BinaryFileFormatException {
        if (sizeOfOptionalHeader < 2) {
            throw new BinaryFileFormatException("PE optional header too small");
        }

        int magic = Short.toUnsignedInt(data.get(SHORT_LE, optionalHeaderOffset));
        boolean isPE32Plus;
        if (magic == 0x10b) {
            isPE32Plus = false;
        } else if (magic == 0x20b) {
            isPE32Plus = true;
        } else {
            throw new BinaryFileFormatException("Unknown PE optional header magic: 0x" + Integer.toHexString(magic));
        }

        long off = optionalHeaderOffset;

        // Standard fields (PE32: 28 bytes, PE32+: 24 bytes)
        long entryPointRva = Integer.toUnsignedLong(data.get(INT_LE, off + 16));

        // Windows-specific fields
        long imageBase;
        int sectionAlignment;
        int fileAlignment;
        int majorOsVersion;
        int minorOsVersion;
        int majorImageVersion;
        int minorImageVersion;
        int majorSubsystemVersion;
        int minorSubsystemVersion;
        long sizeOfImage;
        long sizeOfHeaders;
        PeSubsystem subsystem;
        Set<PeDllCharacteristic> dllChars;
        long sizeOfStackReserve;
        long sizeOfStackCommit;
        long sizeOfHeapReserve;
        long sizeOfHeapCommit;
        int numberOfRvaAndSizes;

        if (isPE32Plus) {
            // PE32+: ImageBase at offset 24 (8 bytes)
            imageBase = data.get(LONG_LE, off + 24);
            sectionAlignment = data.get(INT_LE, off + 32);
            fileAlignment = data.get(INT_LE, off + 36);
            majorOsVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 40));
            minorOsVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 42));
            majorImageVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 44));
            minorImageVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 46));
            majorSubsystemVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 48));
            minorSubsystemVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 50));
            // Win32VersionValue at off+52 (reserved)
            sizeOfImage = Integer.toUnsignedLong(data.get(INT_LE, off + 56));
            sizeOfHeaders = Integer.toUnsignedLong(data.get(INT_LE, off + 60));
            // Checksum at off+64
            subsystem = PeSubsystem.forRawValue(Short.toUnsignedInt(data.get(SHORT_LE, off + 68)));
            dllChars = PeDllCharacteristic.fromRawValue(Short.toUnsignedInt(data.get(SHORT_LE, off + 70)));
            sizeOfStackReserve = data.get(LONG_LE, off + 72);
            sizeOfStackCommit = data.get(LONG_LE, off + 80);
            sizeOfHeapReserve = data.get(LONG_LE, off + 88);
            sizeOfHeapCommit = data.get(LONG_LE, off + 96);
            // LoaderFlags at off+104
            numberOfRvaAndSizes = data.get(INT_LE, off + 108);
            off += 112; // data directories start here
        } else {
            // PE32: ImageBase at offset 28 (4 bytes)
            imageBase = Integer.toUnsignedLong(data.get(INT_LE, off + 28));
            sectionAlignment = data.get(INT_LE, off + 32);
            fileAlignment = data.get(INT_LE, off + 36);
            majorOsVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 40));
            minorOsVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 42));
            majorImageVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 44));
            minorImageVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 46));
            majorSubsystemVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 48));
            minorSubsystemVersion = Short.toUnsignedInt(data.get(SHORT_LE, off + 50));
            // Win32VersionValue at off+52
            sizeOfImage = Integer.toUnsignedLong(data.get(INT_LE, off + 56));
            sizeOfHeaders = Integer.toUnsignedLong(data.get(INT_LE, off + 60));
            // Checksum at off+64
            subsystem = PeSubsystem.forRawValue(Short.toUnsignedInt(data.get(SHORT_LE, off + 68)));
            dllChars = PeDllCharacteristic.fromRawValue(Short.toUnsignedInt(data.get(SHORT_LE, off + 70)));
            sizeOfStackReserve = Integer.toUnsignedLong(data.get(INT_LE, off + 72));
            sizeOfStackCommit = Integer.toUnsignedLong(data.get(INT_LE, off + 76));
            sizeOfHeapReserve = Integer.toUnsignedLong(data.get(INT_LE, off + 80));
            sizeOfHeapCommit = Integer.toUnsignedLong(data.get(INT_LE, off + 84));
            // LoaderFlags at off+88
            numberOfRvaAndSizes = data.get(INT_LE, off + 92);
            off += 96; // data directories start here
        }

        // Parse data directories
        int numDirs = Math.min(numberOfRvaAndSizes, 16);
        PeDataDirectory[] dirs = new PeDataDirectory[numDirs];
        for (int i = 0; i < numDirs; i++) {
            long rva = Integer.toUnsignedLong(data.get(INT_LE, off + (long) i * 8));
            long size = Integer.toUnsignedLong(data.get(INT_LE, off + (long) i * 8 + 4));
            dirs[i] = new PeDataDirectory(rva, size);
        }

        return new PeOptionalHeaderImpl(isPE32Plus, imageBase, sectionAlignment, fileAlignment,
                entryPointRva, subsystem, dllChars, sizeOfImage, sizeOfHeaders,
                sizeOfStackReserve, sizeOfStackCommit, sizeOfHeapReserve, sizeOfHeapCommit,
                majorOsVersion, minorOsVersion, majorImageVersion, minorImageVersion,
                majorSubsystemVersion, minorSubsystemVersion, dirs);
    }

    @Override public boolean isPE32Plus() { return isPE32Plus; }
    @Override public long imageBase() { return imageBase; }
    @Override public int sectionAlignment() { return sectionAlignment; }
    @Override public int fileAlignment() { return fileAlignment; }
    @Override public long entryPointRva() { return entryPointRva; }
    @Override public PeSubsystem subsystem() { return subsystem; }
    @Override public Set<PeDllCharacteristic> dllCharacteristics() { return dllCharacteristics; }
    @Override public long sizeOfImage() { return sizeOfImage; }
    @Override public long sizeOfHeaders() { return sizeOfHeaders; }
    @Override public long sizeOfStackReserve() { return sizeOfStackReserve; }
    @Override public long sizeOfStackCommit() { return sizeOfStackCommit; }
    @Override public long sizeOfHeapReserve() { return sizeOfHeapReserve; }
    @Override public long sizeOfHeapCommit() { return sizeOfHeapCommit; }
    @Override public int majorOperatingSystemVersion() { return majorOsVersion; }
    @Override public int minorOperatingSystemVersion() { return minorOsVersion; }
    @Override public int majorImageVersion() { return majorImageVersion; }
    @Override public int minorImageVersion() { return minorImageVersion; }
    @Override public int majorSubsystemVersion() { return majorSubsystemVersion; }
    @Override public int minorSubsystemVersion() { return minorSubsystemVersion; }
    @Override public int numberOfDataDirectories() { return dataDirectories.length; }

    @Override
    public PeDataDirectory dataDirectory(PeDataDirectoryIndex index) {
        return dataDirectory(index.index());
    }

    @Override
    public PeDataDirectory dataDirectory(int index) {
        if (index < 0 || index >= dataDirectories.length) {
            return PeDataDirectory.EMPTY;
        }
        return dataDirectories[index];
    }
}
