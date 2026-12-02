package com.classroombooking.application.equipment;

/** Reports that a requested equipment item is not in the registered catalog. */
public final class EquipmentNotRegisteredException extends IllegalArgumentException {
    public EquipmentNotRegisteredException() {
        super("Equipment not registered");
    }
}
