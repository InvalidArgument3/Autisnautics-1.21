package com.mna.progression;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.recipes.progression.ProgressionCondition;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class ProgressionEventHandler {
    @SubscribeEvent
    public static void onPlayerSleep(CanPlayerSleepEvent event) {
        IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(event.getEntity())).orElse(null);
        if (progression != null && progression.getTier() == 1 && progression.getTierProgress(event.getEntity().level()) >= 1.0F) {
            progression.setTier(progression.getTier() + 1, event.getEntity());
            event.getEntity().sendSystemMessage(Component.translatable("mna:progresscondition.advanced", new Object[]{progression.getTier()}));
        }
    }

    @SubscribeEvent
    public static void onPlayerAdvancement(AdvancementEarnEvent event) {
        Player player = event.getEntity();
        if (player != null) {
            if (player.level().isClientSide()) {
                confirmExistingAdvancements(event.getEntity());
            } else {
                IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(player)).orElse(null);
                if (progression == null || progression.getTier() >= 5) {
                    return;
                }

                List<ProgressionCondition> conditions = ProgressionCondition.get(
                    player.level(), progression.getTier(), progression.getCompletedProgressionSteps()
                );
                boolean advanced = false;

                for (ProgressionCondition condition : conditions) {
                    if (condition.getAdvancementID().equals(event.getAdvancement().id())) {
                        advanced = true;
                        progression.addTierProgressionComplete(condition.getId());
                    }
                }

                if (advanced && progression.getTierProgress(player.level()) >= 1.0F) {
                    player.sendSystemMessage(Component.translatable("mna:progresscondition.ready"));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerLoggedInEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            confirmExistingAdvancements(event.getEntity());
        }
    }

    public static void confirmExistingAdvancements(Player player) {
        IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(player)).orElse(null);
        if (progression != null && progression.getTier() < 5) {
            List<ProgressionCondition> conditions = ProgressionCondition.get(
                player.level(), progression.getTier(), progression.getCompletedProgressionSteps()
            );
            PlayerAdvancements advancements = ((ServerLevel)player.level()).getServer().getPlayerList().getPlayerAdvancements((ServerPlayer)player);
            ServerAdvancementManager advancementMgr = ((ServerLevel)player.level()).getServer().getAdvancements();

            for (ProgressionCondition condition : conditions) {
                for (net.minecraft.advancements.AdvancementHolder adv : advancementMgr.getAllAdvancements()) {
                    if (advancements.getOrStartProgress(adv).isDone() && condition.getAdvancementID().equals(adv.id())) {
                        progression.addTierProgressionComplete(condition.getId());
                    }
                }
            }
        }
    }
}
