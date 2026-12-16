package dev.wyseman.harnessportals.client;

import com.kompot.adventurersharness.client.HarnessRenderHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.wyseman.harnessportals.AdventurersHarnessPortals;
import dev.wyseman.harnessportals.GreatwoodHarnessItem;
import dev.wyseman.harnessportals.ThaumaturgeHarnessItem;
import dev.wyseman.harnessportals.ThaumaturgeWarriorHarnessItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Registers the 3D body extras for all three Thaumaturge harness tiers
 * (Greatwood starter, standard Thaumaturge, and Void-Robe Combat) with
 * Adventurer's Harness's HarnessRenderHooks.
 */
@EventBusSubscriber(modid = AdventurersHarnessPortals.MOD_ID, value = Dist.CLIENT)
public final class ThaumaturgeHarnessClient {
    private static final double MODEL_PIXEL = 0.9375 / 16.0;

    // Clearance boxes now cover only the model clusters that actually protrude behind the
    // torso (centre unit + side spires/phials), mirroring the base mod's own BOXES pattern
    // (side back boxes with a centre gap) and the Create addon's narrow tank box. The old
    // single full-width slabs spanned the empty x ranges between clusters, so the base
    // renderer's clearFold/exit pushed stowed and ready arms sideways off the body.
    // Box format: {minX, maxX, minY, maxY, minZ, maxZ} in MODEL_PIXEL units, as before.
    // Greatwood: centre unit only (real centre cubes x +/-1.55px, y 3.65..7.85px,
    // z 4.25..5.8px) + right side phial. The crown socket cube above the centre mount
    // is deliberately not boxed (deviation: the centre arm may pass its edge); boxing
    // it pushed the centre arm sideways in the numeric clearFold check.
    // GREATWOOD_BOXES[0] hook index must stay < 4 (see onClientSetup loop).
    private static final double[][] GREATWOOD_BOXES = {
            {-1.55 * MODEL_PIXEL, 1.55 * MODEL_PIXEL, 3.65 * MODEL_PIXEL, 7.85 * MODEL_PIXEL, 4.25 * MODEL_PIXEL, 5.80 * MODEL_PIXEL},
            { 3.45 * MODEL_PIXEL, 4.65 * MODEL_PIXEL, 4.55 * MODEL_PIXEL, 7.00 * MODEL_PIXEL, 2.55 * MODEL_PIXEL, 3.75 * MODEL_PIXEL},
    };

    // Thaumaturge: centre unit x +/-1.85px (real centre cubes y 3.35..8.15px, z 4.1..6.1px)
    // + twin spires x +/-3.55..4.85px (z 2.5..3.8).
    private static final double[][] THAUMATURGE_BOXES = {
            {-1.85 * MODEL_PIXEL, 1.85 * MODEL_PIXEL, 3.35 * MODEL_PIXEL, 8.15 * MODEL_PIXEL, 4.10 * MODEL_PIXEL, 6.10 * MODEL_PIXEL},
            {-4.85 * MODEL_PIXEL, -3.55 * MODEL_PIXEL, 4.45 * MODEL_PIXEL, 7.05 * MODEL_PIXEL, 2.50 * MODEL_PIXEL, 3.80 * MODEL_PIXEL},
            { 3.55 * MODEL_PIXEL,  4.85 * MODEL_PIXEL, 4.45 * MODEL_PIXEL, 7.05 * MODEL_PIXEL, 2.50 * MODEL_PIXEL, 3.80 * MODEL_PIXEL},
    };

    // Void warrior: centre unit x +/-2.05px (real centre cubes y 3.15..8.35px, z 4.1..6.35px)
    // + twin pylon POSTS only (x +/-3.9..4.9px, y 4.8..6.75px, z 2.65..3.65px; the pylon
    // caps are not boxed: the upper-arm fold passes within the 0.09 margin of a cap and
    // clearFold amplified that hairline contact into a ~0.48 sideways push)
    // + the low mantle slab x +/-4.4px at y -1.65..0.55px (z 1.85..2.6), kept as authored.
    private static final double[][] WARRIOR_BOXES = {
            {-2.05 * MODEL_PIXEL, 2.05 * MODEL_PIXEL, 3.15 * MODEL_PIXEL, 8.35 * MODEL_PIXEL, 4.10 * MODEL_PIXEL, 6.35 * MODEL_PIXEL},
            {-4.90 * MODEL_PIXEL, -3.90 * MODEL_PIXEL, 4.80 * MODEL_PIXEL, 6.75 * MODEL_PIXEL, 2.65 * MODEL_PIXEL, 3.65 * MODEL_PIXEL},
            { 3.90 * MODEL_PIXEL,  4.90 * MODEL_PIXEL, 4.80 * MODEL_PIXEL, 6.75 * MODEL_PIXEL, 2.65 * MODEL_PIXEL, 3.65 * MODEL_PIXEL},
            {-4.40 * MODEL_PIXEL, 4.40 * MODEL_PIXEL, -1.65 * MODEL_PIXEL, 0.55 * MODEL_PIXEL, 1.85 * MODEL_PIXEL, 2.60 * MODEL_PIXEL},
    };

    private static GreatwoodHarnessModel greatwoodModel;
    private static ThaumaturgeHarnessModel thaumaturgeModel;
    private static ThaumaturgeWarriorModel warriorModel;

    private ThaumaturgeHarnessClient() {
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GreatwoodHarnessModel.LAYER, GreatwoodHarnessModel::createBodyLayer);
        event.registerLayerDefinition(ThaumaturgeHarnessModel.LAYER, ThaumaturgeHarnessModel::createBodyLayer);
        event.registerLayerDefinition(ThaumaturgeWarriorModel.LAYER, ThaumaturgeWarriorModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        var set = event.getContext().getModelSet();
        greatwoodModel = new GreatwoodHarnessModel(set.bakeLayer(GreatwoodHarnessModel.LAYER));
        thaumaturgeModel = new ThaumaturgeHarnessModel(set.bakeLayer(ThaumaturgeHarnessModel.LAYER));
        warriorModel = new ThaumaturgeWarriorModel(set.bakeLayer(ThaumaturgeWarriorModel.LAYER));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            HarnessRenderHooks.bodyExtra(ThaumaturgeHarnessClient::renderExtras);
            // One hook per cluster box; each returns its box only for its own tier.
            for (int part = 0; part < 4; part++) {
                final int p = part;
                HarnessRenderHooks.bodyBlock((entity, harness) -> clearanceBox(harness, p));
            }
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
        Item item = harness.getItem();
        if (item instanceof GreatwoodHarnessItem && greatwoodModel != null) {
            greatwoodModel.render(poseStack, buffer, packedLight);
        } else if (item instanceof ThaumaturgeHarnessItem && thaumaturgeModel != null) {
            thaumaturgeModel.render(poseStack, buffer, packedLight, entity, partialTick);
        } else if (item instanceof ThaumaturgeWarriorHarnessItem && warriorModel != null) {
            warriorModel.render(poseStack, buffer, packedLight, entity, partialTick);
        }
    }

    private static double[] clearanceBox(ItemStack harness, int part) {
        Item item = harness.getItem();
        double[][] boxes = null;
        if (item instanceof GreatwoodHarnessItem) {
            boxes = GREATWOOD_BOXES;
        } else if (item instanceof ThaumaturgeHarnessItem) {
            boxes = THAUMATURGE_BOXES;
        } else if (item instanceof ThaumaturgeWarriorHarnessItem) {
            boxes = WARRIOR_BOXES;
        }
        // Body clearance boxes are evaluated in ArmRenderer's canonical 1.0x
        // body-local space; ArmFrameScaleMixin handles wearer scale mapping.
        return boxes != null && part < boxes.length ? boxes[part] : null;
    }
}
