package dev.wyseman.autisnauticsrifts;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Field;

/** Reads Truly Modular's Teleport Block effect and its config gate without a compile-time dependency on Miapi. */
public final class MiapiTeleportBlock {
    private static final ResourceLocation EFFECT_ID = ResourceLocation.fromNamespaceAndPath("miapi", "teleport_block");
    private static volatile Boolean configCache;

    private MiapiTeleportBlock() {}

    public static boolean blocks(LivingEntity entity) {
        if (!blockAllTeleportsEnabled()) {
            return false;
        }
        Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.getHolder(EFFECT_ID).orElse(null);
        return effect != null && entity.hasEffect(effect);
    }

    /** Mirrors Miapi's gate, MiapiConfig.getServerConfig().other.blockAllTeleportsEffect; true if unreadable. */
    private static boolean blockAllTeleportsEnabled() {
        Boolean cached = configCache;
        if (cached != null) {
            return cached;
        }
        try {
            Object server = Class.forName("smartin.miapi.config.MiapiConfig").getMethod("getServerConfig").invoke(null);
            Object other = server.getClass().getField("other").get(server);
            Field flag = other.getClass().getField("blockAllTeleportsEffect");
            boolean enabled = flag.getBoolean(other);
            configCache = enabled;
            return enabled;
        } catch (Throwable ignored) {
            return true;
        }
    }
}
