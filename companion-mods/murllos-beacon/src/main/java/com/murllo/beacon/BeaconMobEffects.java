package com.murllo.beacon;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Custom beacon mob effects registered by Murllo's Beacons.
 */
public final class BeaconMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
        DeferredRegister.create(Registries.MOB_EFFECT, MurlloSBeacon.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> REACH = MOB_EFFECTS.register(
        "reach",
        () -> new ReachMobEffect()
            .addAttributeModifier(
                Attributes.BLOCK_INTERACTION_RANGE,
                ResourceLocation.fromNamespaceAndPath(MurlloSBeacon.MOD_ID, "effect.reach.block_range"),
                AttributeModifier.Operation.ADD_VALUE,
                amplifier -> (amplifier + 1) * BeaconConfig.reachBlockRangePerLevel()
            )
            .addAttributeModifier(
                Attributes.ENTITY_INTERACTION_RANGE,
                ResourceLocation.fromNamespaceAndPath(MurlloSBeacon.MOD_ID, "effect.reach.entity_range"),
                AttributeModifier.Operation.ADD_VALUE,
                amplifier -> (amplifier + 1) * BeaconConfig.reachEntityRangePerLevel()
            )
    );

    private BeaconMobEffects() {
    }

    private static final class ReachMobEffect extends MobEffect {
        ReachMobEffect() {
            super(MobEffectCategory.BENEFICIAL, 0x45D9E8);
        }
    }
}
