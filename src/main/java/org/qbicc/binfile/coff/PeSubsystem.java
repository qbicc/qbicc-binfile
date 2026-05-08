package org.qbicc.binfile.coff;

import org.qbicc.binfile.RawValued;
import java.util.List;

/**
 * PE optional header subsystem values ({@code IMAGE_SUBSYSTEM_*}).
 */
public enum PeSubsystem implements RawValued {
    IMAGE_SUBSYSTEM_UNKNOWN(0),
    IMAGE_SUBSYSTEM_NATIVE(1),
    IMAGE_SUBSYSTEM_WINDOWS_GUI(2),
    IMAGE_SUBSYSTEM_WINDOWS_CUI(3),
    IMAGE_SUBSYSTEM_OS2_CUI(5),
    IMAGE_SUBSYSTEM_POSIX_CUI(7),
    IMAGE_SUBSYSTEM_NATIVE_WINDOWS(8),
    IMAGE_SUBSYSTEM_WINDOWS_CE_GUI(9),
    IMAGE_SUBSYSTEM_EFI_APPLICATION(10),
    IMAGE_SUBSYSTEM_EFI_BOOT_SERVICE_DRIVER(11),
    IMAGE_SUBSYSTEM_EFI_RUNTIME_DRIVER(12),
    IMAGE_SUBSYSTEM_EFI_ROM(13),
    IMAGE_SUBSYSTEM_XBOX(14),
    IMAGE_SUBSYSTEM_WINDOWS_BOOT_APPLICATION(16),
    ;

    public static final List<PeSubsystem> values = List.of(values());

    private final int rawValue;

    PeSubsystem(int rawValue) {
        this.rawValue = rawValue;
    }

    public int rawValue() {
        return rawValue;
    }

    public static PeSubsystem forRawValue(int raw) {
        for (PeSubsystem s : values) {
            if (s.rawValue == raw) return s;
        }
        return IMAGE_SUBSYSTEM_UNKNOWN;
    }
}
