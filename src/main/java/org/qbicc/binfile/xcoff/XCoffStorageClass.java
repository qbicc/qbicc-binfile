package org.qbicc.binfile.xcoff;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * XCOFF symbol storage class constants.
 */
public enum XCoffStorageClass implements RawValued {
    C_NULL(0),
    C_AUTO(1),
    C_EXT(2),
    C_STAT(3),
    C_REG(4),
    C_EXTDEF(5),
    C_LABEL(6),
    C_ULABEL(7),
    C_MOS(8),
    C_ARG(9),
    C_STRTAG(10),
    C_MOU(11),
    C_UNTAG(12),
    C_TPDEF(13),
    C_USTATIC(14),
    C_ENTAG(15),
    C_MOE(16),
    C_REGPARM(17),
    C_FIELD(18),
    C_BLOCK(100),
    C_FCN(101),
    C_EOS(102),
    C_FILE(103),
    C_LINE(104),
    C_ALIAS(105),
    C_HIDDEN(106),
    C_HIDEXT(107),
    C_BINCL(108),
    C_EINCL(109),
    C_INFO(110),
    C_WEAKEXT(111),
    C_DWARF(112),
    C_GSYM(128),
    C_LSYM(129),
    C_PSYM(130),
    C_RSYM(131),
    C_RPSYM(132),
    C_STSYM(133),
    C_TCSYM(134),
    C_BCOMM(135),
    C_ECOML(136),
    C_ECOMM(137),
    C_DECL(140),
    C_ENTRY(141),
    C_FUN(142),
    C_BSTAT(143),
    C_ESTAT(144),
    ;

    /**
     * An immutable list of all storage class constants.
     */
    public static final List<XCoffStorageClass> values = List.of(values());

    private final int rawValue;

    XCoffStorageClass(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw numeric value of this storage class constant}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Look up a storage class constant by its raw value.
     *
     * @param rawValue the raw numeric value
     * @param defaultValue the value to return if no match is found
     * @return the matching constant, or {@code defaultValue} if not found
     */
    public static XCoffStorageClass forRawValue(int rawValue, XCoffStorageClass defaultValue) {
        return switch (rawValue) {
            case 0 -> C_NULL;
            case 1 -> C_AUTO;
            case 2 -> C_EXT;
            case 3 -> C_STAT;
            case 4 -> C_REG;
            case 5 -> C_EXTDEF;
            case 6 -> C_LABEL;
            case 7 -> C_ULABEL;
            case 8 -> C_MOS;
            case 9 -> C_ARG;
            case 10 -> C_STRTAG;
            case 11 -> C_MOU;
            case 12 -> C_UNTAG;
            case 13 -> C_TPDEF;
            case 14 -> C_USTATIC;
            case 15 -> C_ENTAG;
            case 16 -> C_MOE;
            case 17 -> C_REGPARM;
            case 18 -> C_FIELD;
            case 100 -> C_BLOCK;
            case 101 -> C_FCN;
            case 102 -> C_EOS;
            case 103 -> C_FILE;
            case 104 -> C_LINE;
            case 105 -> C_ALIAS;
            case 106 -> C_HIDDEN;
            case 107 -> C_HIDEXT;
            case 108 -> C_BINCL;
            case 109 -> C_EINCL;
            case 110 -> C_INFO;
            case 111 -> C_WEAKEXT;
            case 112 -> C_DWARF;
            case 128 -> C_GSYM;
            case 129 -> C_LSYM;
            case 130 -> C_PSYM;
            case 131 -> C_RSYM;
            case 132 -> C_RPSYM;
            case 133 -> C_STSYM;
            case 134 -> C_TCSYM;
            case 135 -> C_BCOMM;
            case 136 -> C_ECOML;
            case 137 -> C_ECOMM;
            case 140 -> C_DECL;
            case 141 -> C_ENTRY;
            case 142 -> C_FUN;
            case 143 -> C_BSTAT;
            case 144 -> C_ESTAT;
            default -> defaultValue;
        };
    }
}
