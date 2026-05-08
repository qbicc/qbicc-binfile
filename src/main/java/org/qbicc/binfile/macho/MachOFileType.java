package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * Mach-O file types identifying the kind of Mach-O file (object, executable, dylib, etc.).
 */
public enum MachOFileType implements RawValued {
    MH_OBJECT(1),
    MH_EXECUTE(2),
    MH_FVMLIB(3),
    MH_CORE(4),
    MH_PRELOAD(5),
    MH_DYLIB(6),
    MH_DYLINKER(7),
    MH_BUNDLE(8),
    MH_DYLIB_STUB(9),
    MH_DSYM(10),
    MH_KEXT_BUNDLE(11),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<MachOFileType> values = List.of(values());

    private final int rawValue;

    MachOFileType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw integer value of this file type as used in the Mach-O header}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a file type by its raw value.
     *
     * @param rawValue the raw integer value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static MachOFileType forRawValue(int rawValue, MachOFileType defaultValue) {
        return switch (rawValue) {
            case 1 -> MH_OBJECT;
            case 2 -> MH_EXECUTE;
            case 3 -> MH_FVMLIB;
            case 4 -> MH_CORE;
            case 5 -> MH_PRELOAD;
            case 6 -> MH_DYLIB;
            case 7 -> MH_DYLINKER;
            case 8 -> MH_BUNDLE;
            case 9 -> MH_DYLIB_STUB;
            case 10 -> MH_DSYM;
            case 11 -> MH_KEXT_BUNDLE;
            default -> defaultValue;
        };
    }
}
