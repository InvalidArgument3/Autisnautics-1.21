package com.mna.effects;

import com.mna.ManaAndArtifice;
import com.mna.effects.interfaces.IDoubleTapEndEarly;
import com.mna.entities.summon.Simulacrum;
import com.mna.tools.SummonUtils;
import java.util.stream.Collectors;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.registries.BuiltInRegistries;

public class EffectHelper {
    public static void removeDoubleTapEvents(Player player) {
        removeDoubleTapEarlyEffects(player);
        SummonUtils.iterateTrackedEntities(player, "mna:simulacrum_ids", e -> {
            if (player.level().getEntity(e) instanceof Simulacrum simulacrum) {
                removeDoubleTapEarlyEffects(simulacrum);
            }
        });
    }

    private static void removeDoubleTapEarlyEffects(LivingEntity living) {
        for (MobEffectInstance inst : living.getActiveEffects()
            .stream()
            .filter(e -> e.getEffect().value() instanceof IDoubleTapEndEarly iee && iee.canEndEarly(living, e))
            .collect(Collectors.toList())) {
            if (inst != null) {
                ((IDoubleTapEndEarly)inst.getEffect().value()).onRemoved(living, inst);
                if (!living.level().isClientSide()) {
                    try {
                        living.removeEffect(inst.getEffect());
                    } catch (Exception e) {
                        ManaAndArtifice.LOGGER
                            .warn(
                                "Attempted to remove potion effect "
                                    + BuiltInRegistries.MOB_EFFECT.getKey(inst.getEffect().value()).toString()
                                    + " early, but it failed.  Recovering and moving on.  The error was: "
                                    + e.getMessage()
                            );
                    }
                }
            }
        }
    }
}
