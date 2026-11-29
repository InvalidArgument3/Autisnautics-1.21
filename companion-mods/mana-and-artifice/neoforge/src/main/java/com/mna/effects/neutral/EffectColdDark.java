package com.mna.effects.neutral;


import com.mna.port.IMobEffectLifecycle;
import com.mna.ManaAndArtifice;
import com.mna.api.capabilities.resource.CastingResourceIDs;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.effects.interfaces.INoCreeperLingering;
import com.mna.factions.Factions;
import java.lang.reflect.Field;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class EffectColdDark extends MobEffect implements IMobEffectLifecycle, INoCreeperLingering {
    private static final Field SLEEP_TIMER = ObfuscationReflectionHelper.findField(Player.class, "sleepCounter");
    public static final String PD_KEY = "coldDarkPos";

    public EffectColdDark() {
        super(MobEffectCategory.NEUTRAL, 0);
    }

    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    private void trySetSleepTimer(Player player) {
        try {
            SLEEP_TIMER.setInt(player, 0);
        } catch (Exception ex) {
            ManaAndArtifice.LOGGER.error("Error setting player sleep timer");
        }
    }

    public void onEffectStarted(LivingEntity entityLivingBaseIn, int amplifier) {
        super.onEffectStarted(entityLivingBaseIn, amplifier);
        if (entityLivingBaseIn instanceof Player && entityLivingBaseIn.getPersistentData().contains("coldDarkPos")) {
            long lpos = entityLivingBaseIn.getPersistentData().getLong("coldDarkPos");
            ((Player)entityLivingBaseIn).startSleeping(BlockPos.of(lpos));
            this.trySetSleepTimer((Player)entityLivingBaseIn);
        }
    }

    @Override
    public void onEffectRemoved(LivingEntity entityLivingBaseIn, int amplifier) {
        if (entityLivingBaseIn instanceof Player && entityLivingBaseIn.getPersistentData().contains("coldDarkPos")) {
            com.mna.port.capabilities.Opt.of(PlayerProgressionProvider.get(((Player)entityLivingBaseIn)))
                .ifPresent(
                    p -> {
                        if (p.getAlliedFaction() == null) {
                            p.setAlliedFaction(Factions.UNDEAD, (Player)entityLivingBaseIn);
                            ((Player)entityLivingBaseIn).sendSystemMessage(Component.translatable("event.mna.faction_ally_undead").withStyle(ChatFormatting.AQUA));
                        }

                        if (p.getAlliedFaction() == Factions.UNDEAD) {
                            p.setTier(p.getTier() + 1, (Player)entityLivingBaseIn);
                            ((Player)entityLivingBaseIn)
                                .sendSystemMessage(Component.translatable("mna:progresscondition.advanced", new Object[]{p.getTier()}).withStyle(ChatFormatting.AQUA));
                        }
                    }
                );
            Opt.of(PlayerMagicProvider.get(((Player)entityLivingBaseIn))).ifPresent(m -> m.setCastingResourceType(CastingResourceIDs.SOULS));
            entityLivingBaseIn.getPersistentData().remove("coldDarkPos");
            entityLivingBaseIn.stopSleeping();
        }
    }

    public boolean applyEffectTick(LivingEntity entityLivingBaseIn, int amplifier) {
        if (entityLivingBaseIn instanceof Player && entityLivingBaseIn.getPersistentData().contains("coldDarkPos")) {
            this.trySetSleepTimer((Player)entityLivingBaseIn);
        }
            return true;
    }
}
