package com.mna.gui;

import com.mna.ManaAndArtifice;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.config.ClientConfigValues;
import com.mna.api.items.IShowHud;
import com.mna.api.tools.RLoc;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.effects.EffectInit;
import com.mna.items.artifice.SpectralElytra;
import com.mna.items.manaweaving.ItemManaweaverWand;
import com.mna.tools.math.MathUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import com.mna.port.capabilities.Opt;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import com.mna.port.Effects;

@EventBusSubscriber(value = Dist.CLIENT, modid = "mna", bus = Bus.MOD)
public class HudOverlayRegistration {
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void onRegistrGuiOverlays(RegisterGuiLayersEvent event) {
        event.registerAboveAll(RLoc.create("mna_overlays"), (mStack, deltaTracker) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.hasEffect(Effects.holder(EffectInit.MIST_FORM.get()))) {
                HUDOverlayRenderer.instance.renderTextureOverlay(GuiTextures.Overlay.MIST_FORM, 0.8F);
            }
        });
        event.registerAboveAll(RLoc.create("mna_main_hud"), (mStack, deltaTracker) -> {
            if (ClientConfigValues.ShowHudMode == ClientConfigValues.HudMode.AlwaysShow || shouldConditionalShow()) {
                HUDOverlayRenderer.instance.renderHUD(mStack, mStack.guiWidth(), mStack.guiHeight(), deltaTracker.getGameTimeDeltaPartialTick(true));
            }
        });
        event.registerAboveAll(RLoc.create("mna_pinned_recipe"), (mStack, deltaTracker) -> {
            HUDOverlayRenderer.instance.renderPinnedRecipe(mStack, mStack.guiWidth(), mStack.guiHeight());
            HUDOverlayRenderer.instance.renderPinnedDiagnostics(mStack, mStack.guiWidth(), mStack.guiHeight());
        });
        event.registerAboveAll(RLoc.create("mna_cantrip_timer"), (mStack, deltaTracker) -> {
            HUDOverlayRenderer.instance.renderCantripTimer(mStack, mStack.guiWidth(), mStack.guiHeight(), deltaTracker.getGameTimeDeltaPartialTick(true));
        });
        event.registerAboveAll(RLoc.create("mna_manaweave_timer"), (mStack, deltaTracker) -> {
            Minecraft mc = Minecraft.getInstance();
            Player player = mc.player;
            if (player != null && player.getUseItem().getItem() instanceof ItemManaweaverWand && ItemManaweaverWand.getStoredPattern(mc.level, player.getUseItem()) != null) {
                IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(player)).orElse(null);
                float ticksNeeded = ItemManaweaverWand.getAutoweaveTicks(player);
                float pct = MathUtils.clamp01(player.getTicksUsingItem() / ticksNeeded);
                if (pct < 1.0F) {
                    int[] color = new int[]{50, 0, 128};
                    if (progression != null && progression.getAlliedFaction() != null) {
                        color = progression.getAlliedFaction().getManaweaveRGB();
                    }

                    if (color == null) {
                        color = new int[]{50, 0, 128};
                    }

                    HUDOverlayRenderer.instance.renderCenteredTimer(mStack, pct, 255, mStack.guiWidth(), mStack.guiHeight(), 50, color[0], color[1], color[2]);
                } else {
                    HUDOverlayRenderer.instance.renderCenteredTimer(mStack, pct, 255, mStack.guiWidth(), mStack.guiHeight(), 50, 0, 255, 0);
                }
            }
        });
        event.registerAboveAll(RLoc.create("mna_spellbook_chord_hud"), (mStack, deltaTracker) -> {
            Minecraft mc = Minecraft.getInstance();
            Player player = mc.player;
            HUDOverlayRenderer.instance.renderSpellBookChordsHud(player, mStack);
        });
    }

    private static boolean shouldConditionalShow() {
        if (ClientConfigValues.ShowHudMode != ClientConfigValues.HudMode.ConditionalShow) {
            return false;
        }

        Player entityPlayer = ManaAndArtifice.instance.proxy.getClientPlayer();
        return entityPlayer == null
            ? false
            : entityPlayer.getMainHandItem().getItem() instanceof IShowHud
                || entityPlayer.getOffhandItem().getItem() instanceof IShowHud
                || entityPlayer.isFallFlying() && entityPlayer.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SpectralElytra;
    }
}
