package dev.wyseman.harnessportals.client;

import com.kompot.adventurersharness.client.HarnessRenderHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.wyseman.harnessportals.AdventurersHarnessPortals;
import dev.wyseman.harnessportals.BlazeHarnessItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Registers the blaze burner back unit of the Blaze Burner Adventurer's Harness. */
@EventBusSubscriber(modid = AdventurersHarnessPortals.MOD_ID, value = Dist.CLIENT)
public final class BlazeHarnessClient {
    private static final double MODEL_PIXEL = 0.9375 / 16.0;

    // Exact bounds of the solid main burner unit (model cubes x +/-4.25px, z 2.75..8.5px).
    // Was x +/-8.9px / z ..10.3px: the inflated slab swallowed the stowed fold (z 0.24..0.56)
    // and the base renderer's clearFold pushed every arm sideways. The small side pods at
    // x +/-6.5..8.25px are deliberately not boxed (deviation: arms may pass a pod edge).
    private static final double[] BLAZE_CLEARANCE_BOX = new double[] {
            -4.25 * MODEL_PIXEL,  4.25 * MODEL_PIXEL,
            -5.10 * MODEL_PIXEL, 14.10 * MODEL_PIXEL,
             2.75 * MODEL_PIXEL,  8.50 * MODEL_PIXEL
    };

    private static BlazeHarnessModel blazeModel;

    private BlazeHarnessClient() {
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BlazeHarnessModel.LAYER, BlazeHarnessModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        blazeModel = new BlazeHarnessModel(event.getContext().getModelSet().bakeLayer(BlazeHarnessModel.LAYER));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            HarnessRenderHooks.bodyExtra(BlazeHarnessClient::renderExtras);
            HarnessRenderHooks.bodyBlock(BlazeHarnessClient::clearanceBox);
        });
    }

    private static void renderExtras(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            LivingEntity entity,
            ItemStack harness,
            float partialTick
    ) {
        if (harness.getItem() instanceof BlazeHarnessItem && blazeModel != null) {
            blazeModel.render(poseStack, buffer, packedLight, entity, harness, partialTick);
        }
    }

    private static double[] clearanceBox(LivingEntity entity, ItemStack harness) {
        return harness.getItem() instanceof BlazeHarnessItem ? BLAZE_CLEARANCE_BOX : null;
    }
}
