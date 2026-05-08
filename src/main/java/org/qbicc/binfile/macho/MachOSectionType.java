package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * Mach-O section types identifying the content and semantics of a section.
 */
public enum MachOSectionType implements RawValued {
    S_REGULAR(0),
    S_ZEROFILL(1),
    S_CSTRING_LITERALS(2),
    S_4BYTE_LITERALS(3),
    S_8BYTE_LITERALS(4),
    S_LITERAL_POINTERS(5),
    S_NON_LAZY_SYMBOL_POINTERS(6),
    S_LAZY_SYMBOL_POINTERS(7),
    S_SYMBOL_STUBS(8),
    S_MOD_INIT_FUNC_POINTERS(9),
    S_MOD_TERM_FUNC_POINTERS(10),
    S_COALESCED(11),
    S_GB_ZEROFILL(12),
    S_INTERPOSING(13),
    S_16BYTE_LITERALS(14),
    S_DTRACE_DOF(15),
    S_LAZY_DYLIB_SYMBOL_POINTERS(16),
    S_THREAD_LOCAL_REGULAR(17),
    S_THREAD_LOCAL_ZEROFILL(18),
    S_THREAD_LOCAL_VARIABLES(19),
    S_THREAD_LOCAL_VARIABLE_POINTERS(20),
    S_THREAD_LOCAL_INIT_FUNCTION_POINTERS(21),
    ;

    /**
     * An immutable list of all values of this enum type.
     */
    public static final List<MachOSectionType> values = List.of(values());

    private final int rawValue;

    MachOSectionType(int rawValue) {
        this.rawValue = rawValue;
    }

    /**
     * {@return the raw integer value of this section type}
     */
    public int rawValue() {
        return rawValue;
    }

    /**
     * Find the section type for the given raw value.
     *
     * @param rawValue the raw value
     * @param defaultValue the default value to return if not found
     * @return the section type, or {@code defaultValue} if not found
     */
    public static MachOSectionType forRawValue(int rawValue, MachOSectionType defaultValue) {
        for (MachOSectionType type : values) {
            if (type.rawValue == rawValue) return type;
        }
        return defaultValue;
    }
}
