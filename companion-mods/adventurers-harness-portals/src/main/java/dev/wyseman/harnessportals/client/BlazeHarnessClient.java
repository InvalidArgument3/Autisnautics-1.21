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

    private static final double[] BLAZE_CLEARANCE_BOX = new double[] {
            -5.30 * MODEL_PIXEL,  5.30 * MODEL_PIXEL,
            -3.60 * MODEL_PIXEL, 11.60 * MODEL_PIXEL,
             2.40 * MODEL_PIXEL,  8.70 * MODEL_PIXEL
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
