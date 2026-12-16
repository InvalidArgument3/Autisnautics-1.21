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

    // Clearance now covers ONLY the solid andesite tank (the one genuinely solid mass):
    // raw model cubes x +/-4.25px, y 7.75..11.5px, z 2.75..8.25px, mapped through the
    // unit pivot scale (pivot y 2.5px, z 5.9px at 1.25x; MODEL_PIXEL already carries the
    // 1.25 factor, so the pivot offsets are -0.0293 in y and -0.0691 in z).
    // The previous box (y -5.1..14.1px) also swallowed the open cage, exhaust stacks,
    // cogs and blaze head: the base renderer's clearFold samples there and pushed every
    // arm sideways (centre arm to its 0.8 cap). Those parts are deliberately not boxed
    // (deviation: arms may pass a cage bar/stack edge; the tank itself is solid).
    // Numeric check (base ArmFolds.pose + Body.clearFold replica): centre and upper
    // arms now fold exactly as the original; the lower pair shoulders (y 0.5) sit
    // inside the tank band, so clearFold still pushes their elbows out by ~0.24.
    private static final double[] BLAZE_CLEARANCE_BOX = new double[] {
            -4.25 * MODEL_PIXEL,  4.25 * MODEL_PIXEL,
             7.75 * MODEL_PIXEL - 0.029296875, 11.50 * MODEL_PIXEL - 0.029296875,
             2.75 * MODEL_PIXEL - 0.069140625,  8.25 * MODEL_PIXEL - 0.069140625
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
