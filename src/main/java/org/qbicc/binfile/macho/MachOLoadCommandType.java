package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * Mach-O load command types identifying the kind of load command in a Mach-O file.
 */
public enum MachOLoadCommandType implements RawValued {
    LC_SEGMENT(1),
    LC_SYMTAB(2),
    LC_SYMSEG(3),
    LC_THREAD(4),
    LC_UNIXTHREAD(5),
    LC_LOADFVMLIB(6),
    LC_IDFVMLIB(7),
    LC_IDENT(8),
    LC_FVMFILE(9),
    LC_PREPAGE(10),
    LC_DYSYMTAB(11),
    LC_LOAD_DYLIB(12),
    LC_ID_DYLIB(13),
    LC_LOAD_DYLINKER(14),
    LC_ID_DYLINKER(15),
    LC_PREBOUND_DYLIB(16),
    LC_ROUTINES(17),
    LC_SUB_FRAMEWORK(18),
    LC_SUB_UMBRELLA(19),
    LC_SUB_CLIENT(20),
    LC_SUB_LIBRARY(21),
    LC_TWOLEVEL_HINTS(22),
    LC_PREBIND_CKSUM(23),
    LC_SEGMENT_64(25),
    LC_ROUTINES_64(26),
    LC_UUID(27),
    LC_RPATH(0x8000001C),
    LC_CODE_SIGNATURE(29),
    LC_SEGMENT_SPLIT_INFO(30),
    LC_LAZY_LOAD_DYLIB(0x80000020),
    LC_ENCRYPTION_INFO(33),
    LC_DYLD_INFO(34),
    LC_DYLD_INFO_ONLY(0x80000022),
    LC_VERSION_MIN_MACOSX(36),
    LC_VERSION_MIN_IPHONEOS(37),
    LC_FUNCTION_STARTS(38),
    LC_DYLD_ENVIRONMENT(39),
    LC_MAIN(0x80000028),
    LC_DATA_IN_CODE(41),
    LC_SOURCE_VERSION(42),
    LC_DYLIB_CODE_SIGN_DRS(43),
    LC_ENCRYPTION_INFO_64(44),
    LC_LINKER_OPTION(45),
    LC_LINKER_OPTIMIZATION_HINT(46),
    LC_VERSION_MIN_TVOS(47),
    LC_VERSION_MIN_WATCHOS(48),
    LC_BUILD_VERSION(50),
    LC_DYLD_EXPORTS_TRIE(0x80000033),
    LC_DYLD_CHAINED_FIXUPS(0x80000034),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<MachOLoadCommandType> values = List.of(values());

    private final int rawValue;

    MachOLoadCommandType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw integer value of this load command type}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a load command type by its raw value.
     *
     * @param rawValue the raw integer value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static MachOLoadCommandType forRawValue(int rawValue, MachOLoadCommandType defaultValue) {
        return switch (rawValue) {
            case 1 -> LC_SEGMENT;
            case 2 -> LC_SYMTAB;
            case 3 -> LC_SYMSEG;
            case 4 -> LC_THREAD;
            case 5 -> LC_UNIXTHREAD;
            case 6 -> LC_LOADFVMLIB;
            case 7 -> LC_IDFVMLIB;
            case 8 -> LC_IDENT;
            case 9 -> LC_FVMFILE;
            case 10 -> LC_PREPAGE;
            case 11 -> LC_DYSYMTAB;
            case 12 -> LC_LOAD_DYLIB;
            case 13 -> LC_ID_DYLIB;
            case 14 -> LC_LOAD_DYLINKER;
            case 15 -> LC_ID_DYLINKER;
            case 16 -> LC_PREBOUND_DYLIB;
            case 17 -> LC_ROUTINES;
            case 18 -> LC_SUB_FRAMEWORK;
            case 19 -> LC_SUB_UMBRELLA;
            case 20 -> LC_SUB_CLIENT;
            case 21 -> LC_SUB_LIBRARY;
            case 22 -> LC_TWOLEVEL_HINTS;
            case 23 -> LC_PREBIND_CKSUM;
            case 25 -> LC_SEGMENT_64;
            case 26 -> LC_ROUTINES_64;
            case 27 -> LC_UUID;
            case 0x8000001C -> LC_RPATH;
            case 29 -> LC_CODE_SIGNATURE;
            case 30 -> LC_SEGMENT_SPLIT_INFO;
            case 0x80000020 -> LC_LAZY_LOAD_DYLIB;
            case 33 -> LC_ENCRYPTION_INFO;
            case 34 -> LC_DYLD_INFO;
            case 0x80000022 -> LC_DYLD_INFO_ONLY;
            case 36 -> LC_VERSION_MIN_MACOSX;
            case 37 -> LC_VERSION_MIN_IPHONEOS;
            case 38 -> LC_FUNCTION_STARTS;
            case 39 -> LC_DYLD_ENVIRONMENT;
            case 0x80000028 -> LC_MAIN;
            case 41 -> LC_DATA_IN_CODE;
            case 42 -> LC_SOURCE_VERSION;
            case 43 -> LC_DYLIB_CODE_SIGN_DRS;
            case 44 -> LC_ENCRYPTION_INFO_64;
            case 45 -> LC_LINKER_OPTION;
            case 46 -> LC_LINKER_OPTIMIZATION_HINT;
            case 47 -> LC_VERSION_MIN_TVOS;
            case 48 -> LC_VERSION_MIN_WATCHOS;
            case 50 -> LC_BUILD_VERSION;
            case 0x80000033 -> LC_DYLD_EXPORTS_TRIE;
            case 0x80000034 -> LC_DYLD_CHAINED_FIXUPS;
            default -> defaultValue;
        };
    }
}
