package dev.wyseman.autisnauticsrifts.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Fixes NoSuchFieldError in elytraslot 9.0.2+1.21.1's Deeper and Darker integration:
 * SoulElytraBoostPayload reads static int DeeperDarkerConfig.soulElytraCooldown,
 * which was moved to instance ModConfigSpec.IntValue DeeperDarkerConfig.CONFIG.soulElytraCooldown
 * in Deeper and Darker 1.4.1.
 */
@Mixin(targets = "com.illusivesoulworks.elytraslot.common.integration.deeperdarker.SoulElytraBoostPayload", remap = false)
public abstract class SoulElytraCooldownMixin {
    @Unique
    private static final int DEFAULT_COOLDOWN = 600;

    @Redirect(
        method = "lambda$handle$0",
        at = @At(
            value = "FIELD",
            target = "Lcom/kyanite/deeperdarker/DeeperDarkerConfig;soulElytraCooldown:I",
            opcode = Opcodes.GETSTATIC
        ),
        remap = false,
        require = 0
    )
    private static int autisnautics$getSoulElytraCooldown() {
        try {
            Class<?> cfgClass = Class.forName("com.kyanite.deeperdarker.DeeperDarkerConfig");
            Object cfg = cfgClass.getField("CONFIG").get(null);
            if (cfg != null) {
                Field f = cfgClass.getField("soulElytraCooldown");
                Object intValue = f.get(cfg);
                if (intValue != null) {
                    Method get = intValue.getClass().getMethod("get");
                    Object val = get.invoke(intValue);
                    if (val instanceof Number num) {
                        return num.intValue();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return DEFAULT_COOLDOWN;
    }
}
