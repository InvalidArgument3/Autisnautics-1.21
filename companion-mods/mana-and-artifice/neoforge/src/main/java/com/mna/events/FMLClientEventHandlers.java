package com.mna.events;

import com.mna.entities.renderers.player.HandParticleLayer;
import com.mna.entities.renderers.player.SpectralElytraLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD, value = Dist.CLIENT)
public class FMLClientEventHandlers {
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void onRegisterRenderers(AddLayers event) {
        LivingEntityRenderer<Player, PlayerModel<Player>> playerRenderer = event.getSkin(net.minecraft.client.resources.PlayerSkin.Model.WIDE);
        LivingEntityRenderer<Player, PlayerModel<Player>> slimRenderer = event.getSkin(net.minecraft.client.resources.PlayerSkin.Model.SLIM);
        if (playerRenderer != null) {
            playerRenderer.addLayer(new SpectralElytraLayer<>(playerRenderer, event.getEntityModels()));
            playerRenderer.addLayer(new HandParticleLayer<>(playerRenderer));
        }

        if (slimRenderer != null) {
            slimRenderer.addLayer(new SpectralElytraLayer<>(slimRenderer, event.getEntityModels()));
            slimRenderer.addLayer(new HandParticleLayer<>(slimRenderer));
        }
    }
}
