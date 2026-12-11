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

    private static final double[] GREATWOOD_CLEARANCE_BOX = new double[] {
            -4.20 * MODEL_PIXEL,  4.80 * MODEL_PIXEL,
             1.00 * MODEL_PIXEL,  9.00 * MODEL_PIXEL,
             2.50 * MODEL_PIXEL,  5.90 * MODEL_PIXEL
    };

    private static final double[] THAUMATURGE_CLEARANCE_BOX = new double[] {
            -4.85 * MODEL_PIXEL,  4.85 * MODEL_PIXEL,
             1.00 * MODEL_PIXEL, 10.20 * MODEL_PIXEL,
             2.50 * MODEL_PIXEL,  6.20 * MODEL_PIXEL
    };

    private static final double[] WARRIOR_CLEARANCE_BOX = new double[] {
            -6.15 * MODEL_PIXEL,  6.15 * MODEL_PIXEL,
            -0.50 * MODEL_PIXEL, 11.80 * MODEL_PIXEL,
             2.40 * MODEL_PIXEL,  6.60 * MODEL_PIXEL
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
            HarnessRenderHooks.bodyBlock(ThaumaturgeHarnessClient::clearanceBox);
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

    private static double[] clearanceBox(LivingEntity entity, ItemStack harness) {
        Item item = harness.getItem();
        double[] base = null;
        if (item instanceof GreatwoodHarnessItem) {
            base = GREATWOOD_CLEARANCE_BOX;
        } else if (item instanceof ThaumaturgeHarnessItem) {
            base = THAUMATURGE_CLEARANCE_BOX;
        } else if (item instanceof ThaumaturgeWarriorHarnessItem) {
            base = WARRIOR_CLEARANCE_BOX;
        }
        if (base == null) {
            return null;
        }
        // ArmRenderer works in world metres from a fixed 1.5 m neck anchor, so
        // the clearance box must follow the wearer's render scale (NeoOrigins
        // small/large origins) instead of assuming a 1.8 m player (#158).
        float scale = entity.getScale();
        if (scale == 1.0F) {
            return base;
        }
        double[] scaled = new double[base.length];
        for (int i = 0; i < base.length; i++) {
            scaled[i] = base[i] * scale;
        }
        return scaled;
    }
}
