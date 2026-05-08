package org.qbicc.binfile.coff;

/**
 * A PE data directory entry, consisting of a relative virtual address and size.
 *
 * @param virtualAddress the RVA of the data directory entry
 * @param size the size in bytes of the data directory entry
 */
public record PeDataDirectory(long virtualAddress, long size) {
    /**
     * An empty data directory entry.
     */
    public static final PeDataDirectory EMPTY = new PeDataDirectory(0, 0);

    /**
     * {@return {@code true} if this data directory entry is present (non-zero RVA and size)}
     */
    public boolean isPresent() {
        return virtualAddress != 0 || size != 0;
    }
}
