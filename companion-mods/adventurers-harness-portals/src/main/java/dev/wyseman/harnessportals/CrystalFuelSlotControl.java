package dev.wyseman.harnessportals;

/**
 * Duck interface on HarnessMenu.Filtered allowing Thaumaturge-line harnesses
 * to accept energy/fire Vis crystals and Psi-line harnesses to accept Psi catalysts
 * in their fuel slots.
 */
public interface CrystalFuelSlotControl {
    void harnessportals$allowCrystalFuel();

    void harnessportals$allowPsiFuel();
}
