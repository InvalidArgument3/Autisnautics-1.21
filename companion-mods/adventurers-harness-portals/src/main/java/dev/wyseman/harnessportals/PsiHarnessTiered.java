package dev.wyseman.harnessportals;

/**
 * Common contract for the 3-tier Psi Adventurer's Harness line:
 * - Tier 1: Psidust Adventurer's Harness (Starter, 3 arms)
 * - Tier 2: Psimetal Adventurer's Harness (Standard, Diamond tier, 5 arms)
 * - Tier 3: Ebony-Ivory Psimetal Exosuit Battle Harness (Combat Warrior, Netherite tier, 6 arms)
 *
 * Each tier grants modest baseline Psi integration to all wearers and meaningful,
 * balanced extra effects when worn by a player with the autisorigins:daemon origin.
 */
public interface PsiHarnessTiered {
    int psiTier();

    /** Flat bonus to psi:total_psi for all wearers. */
    double baseMaxPsiBonus();

    /** Additional flat bonus to psi:total_psi for Daemon origin wearers. */
    double daemonMaxPsiBonus();

    /** Flat bonus to psi:regen (Psi/tick) for all wearers. */
    double baseRegenBonus();

    /** Additional flat bonus to psi:regen (Psi/tick) for Daemon origin wearers. */
    double daemonRegenBonus();

    /** Spell Psi cost reduction (0.0 - 1.0) for all wearers. */
    float baseSpellCostReduction();

    /** Additional spell Psi cost reduction (0.0 - 1.0) for Daemon origin wearers. */
    float daemonSpellCostReduction();

    /** Psi regen cooldown reduction (0.0 - 1.0) for Daemon origin wearers. */
    float daemonRegenCooldownReduction();

    /** Extra overflow recovery multiplier (e.g. 0.50 = +50% regen while overflowed) for Daemon wearers. */
    float daemonOverflowRecoveryBonus();

    /** Flat bonus to generic.max_health (2.0 = 1 heart) for Daemon wearers to stabilize Weak Flesh. */
    double daemonMaxHealthBonus();

    /** ADD_MULTIPLIED_BASE melee damage compensation for Daemon wearers (offsets Weak Flesh -50%). */
    double daemonMeleeCompensation();

    /** Incoming magic & explosion damage reduction (0.0 - 1.0) for Daemon wearers. */
    float daemonVectorWard();

    /** Internal Psi Capacitor charge buffer ceiling (in furnace burn ticks). */
    int capacitorCap();

    /** Furnace burn ticks added per second when drawing surplus Psi. */
    int capacitorGainPerSec();

    /** Psi drained per second by the capacitor (standard wearer). */
    int baseCapacitorPsiCost();

    /** Psi drained per second by the capacitor (Daemon wearer). */
    int daemonCapacitorPsiCost();

    /** Minimum fraction of total Psi pool required before capacitor draws energy. */
    float capacitorPsiThreshold();
}
