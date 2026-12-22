package dev.wyseman.harnessportals;

/** Implemented (by mixin) on the harness menu's filtered slots so the Blaze Burner Harness can restrict them. */
public interface BlazeSlotControl {
    /** Weapon slots take only Create potato cannons and ammo slots only potato cannon ammo. */
    void harnessportals$cannonsOnly();
}
