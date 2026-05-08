package org.qbicc.binfile.coff;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * COFF symbol storage class constants.
 */
public enum CoffStorageClass implements RawValued {
    IMAGE_SYM_CLASS_END_OF_FUNCTION(0xFF),
    IMAGE_SYM_CLASS_NULL(0),
    IMAGE_SYM_CLASS_AUTOMATIC(1),
    IMAGE_SYM_CLASS_EXTERNAL(2),
    IMAGE_SYM_CLASS_STATIC(3),
    IMAGE_SYM_CLASS_REGISTER(4),
    IMAGE_SYM_CLASS_EXTERNAL_DEF(5),
    IMAGE_SYM_CLASS_LABEL(6),
    IMAGE_SYM_CLASS_UNDEFINED_LABEL(7),
    IMAGE_SYM_CLASS_MEMBER_OF_STRUCT(8),
    IMAGE_SYM_CLASS_ARGUMENT(9),
    IMAGE_SYM_CLASS_STRUCT_TAG(10),
    IMAGE_SYM_CLASS_MEMBER_OF_UNION(11),
    IMAGE_SYM_CLASS_UNION_TAG(12),
    IMAGE_SYM_CLASS_TYPE_DEFINITION(13),
    IMAGE_SYM_CLASS_UNDEFINED_STATIC(14),
    IMAGE_SYM_CLASS_ENUM_TAG(15),
    IMAGE_SYM_CLASS_MEMBER_OF_ENUM(16),
    IMAGE_SYM_CLASS_REGISTER_PARAM(17),
    IMAGE_SYM_CLASS_BIT_FIELD(18),
    IMAGE_SYM_CLASS_BLOCK(100),
    IMAGE_SYM_CLASS_FUNCTION(101),
    IMAGE_SYM_CLASS_END_OF_STRUCT(102),
    IMAGE_SYM_CLASS_FILE(103),
    IMAGE_SYM_CLASS_SECTION(104),
    IMAGE_SYM_CLASS_WEAK_EXTERNAL(105),
    IMAGE_SYM_CLASS_CLR_TOKEN(107),
    ;

    /**
     * An immutable list of all storage class constants.
     */
    public static final List<CoffStorageClass> values = List.of(values());

    private final int rawValue;

    CoffStorageClass(int rawValue) {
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
    public static CoffStorageClass forRawValue(int rawValue, CoffStorageClass defaultValue) {
        return switch (rawValue) {
            case 0xFF -> IMAGE_SYM_CLASS_END_OF_FUNCTION;
            case 0 -> IMAGE_SYM_CLASS_NULL;
            case 1 -> IMAGE_SYM_CLASS_AUTOMATIC;
            case 2 -> IMAGE_SYM_CLASS_EXTERNAL;
            case 3 -> IMAGE_SYM_CLASS_STATIC;
            case 4 -> IMAGE_SYM_CLASS_REGISTER;
            case 5 -> IMAGE_SYM_CLASS_EXTERNAL_DEF;
            case 6 -> IMAGE_SYM_CLASS_LABEL;
            case 7 -> IMAGE_SYM_CLASS_UNDEFINED_LABEL;
            case 8 -> IMAGE_SYM_CLASS_MEMBER_OF_STRUCT;
            case 9 -> IMAGE_SYM_CLASS_ARGUMENT;
            case 10 -> IMAGE_SYM_CLASS_STRUCT_TAG;
            case 11 -> IMAGE_SYM_CLASS_MEMBER_OF_UNION;
            case 12 -> IMAGE_SYM_CLASS_UNION_TAG;
            case 13 -> IMAGE_SYM_CLASS_TYPE_DEFINITION;
            case 14 -> IMAGE_SYM_CLASS_UNDEFINED_STATIC;
            case 15 -> IMAGE_SYM_CLASS_ENUM_TAG;
            case 16 -> IMAGE_SYM_CLASS_MEMBER_OF_ENUM;
            case 17 -> IMAGE_SYM_CLASS_REGISTER_PARAM;
            case 18 -> IMAGE_SYM_CLASS_BIT_FIELD;
            case 100 -> IMAGE_SYM_CLASS_BLOCK;
            case 101 -> IMAGE_SYM_CLASS_FUNCTION;
            case 102 -> IMAGE_SYM_CLASS_END_OF_STRUCT;
            case 103 -> IMAGE_SYM_CLASS_FILE;
            case 104 -> IMAGE_SYM_CLASS_SECTION;
            case 105 -> IMAGE_SYM_CLASS_WEAK_EXTERNAL;
            case 107 -> IMAGE_SYM_CLASS_CLR_TOKEN;
            default -> defaultValue;
        };
    }
}
