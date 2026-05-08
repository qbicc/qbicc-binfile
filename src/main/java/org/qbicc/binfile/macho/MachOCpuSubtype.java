package org.qbicc.binfile.macho;

import org.qbicc.binfile.RawValued;

/**
 * A Mach-O CPU subtype identifying a specific processor variant.
 * <p>
 * Each permitted implementation represents subtypes for a specific CPU type.
 */
public sealed interface MachOCpuSubtype extends RawValued
        permits MachOX86CpuSubtype, MachOX86_64CpuSubtype, MachOArmCpuSubtype,
                MachOArm64CpuSubtype, MachOPpcCpuSubtype, MachOUnknownCpuSubtype {
    /**
     * {@return the raw integer value of this CPU subtype}
     */
    int rawValue();
}
