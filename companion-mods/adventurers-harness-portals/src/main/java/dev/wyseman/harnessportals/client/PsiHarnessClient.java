package dev.wyseman.harnessportals.client;

import com.kompot.adventurersharness.client.HarnessRenderHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.wyseman.harnessportals.AdventurersHarnessPortals;
import dev.wyseman.harnessportals.PsiWarriorHarnessItem;
import dev.wyseman.harnessportals.PsidustHarnessItem;
import dev.wyseman.harnessportals.PsimetalHarnessItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Registers the Psi Exosuit-faithful 3D models, custom Exosuit armor extension for Tier 3,
 * and height-scaled clearance boxes for all three Psi Adventurer's Harness tiers.
 */
@EventBusSubscriber(modid = AdventurersHarnessPortals.MOD_ID, value = Dist.CLIENT)
public final class PsiHarnessClient {
    private static final double MODEL_PIXEL = 0.9375 / 16.0;

    private static final double[] PSIDUST_CLEARANCE_BOX = new double[] {
            -3.60 * MODEL_PIXEL,  3.60 * MODEL_PIXEL,
             0.20 * MODEL_PIXEL,  8.50 * MODEL_PIXEL,
             2.50 * MODEL_PIXEL,  5.45 * MODEL_PIXEL
    };

    private static final double[] PSIMETAL_CLEARANCE_BOX = new double[] {
            -4.45 * MODEL_PIXEL,  4.45 * MODEL_PIXEL,
            -0.75 * MODEL_PIXEL,  9.30 * MODEL_PIXEL,
             2.40 * MODEL_PIXEL,  5.55 * MODEL_PIXEL
    };

    private static final double[] PSI_WARRIOR_CLEARANCE_BOX = new double[] {
            -4.95 * MODEL_PIXEL,  4.95 * MODEL_PIXEL,
            -1.10 * MODEL_PIXEL,  9.70 * MODEL_PIXEL,
             2.40 * MODEL_PIXEL,  5.85 * MODEL_PIXEL
    };

    private static PsidustHarnessModel psidustModel;
    private static PsimetalHarnessModel psimetalModel;
    private static PsiWarriorHarnessModel warriorModel;
    private static PsiWarriorExosuitArmorModel warriorArmorModel;

    private PsiHarnessClient() {
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PsidustHarnessModel.LAYER, PsidustHarnessModel::createBodyLayer);
        event.registerLayerDefinition(PsimetalHarnessModel.LAYER, PsimetalHarnessModel::createBodyLayer);
        event.registerLayerDefinition(PsiWarriorHarnessModel.LAYER, PsiWarriorHarnessModel::createBodyLayer);
        event.registerLayerDefinition(PsiWarriorExosuitArmorModel.LAYER, PsiWarriorExosuitArmorModel::createArmorLayer);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        var set = event.getContext().getModelSet();
        psidustModel = new PsidustHarnessModel(set.bakeLayer(PsidustHarnessModel.LAYER));
        psimetalModel = new PsimetalHarnessModel(set.bakeLayer(PsimetalHarnessModel.LAYER));
        warriorModel = new PsiWarriorHarnessModel(set.bakeLayer(PsiWarriorHarnessModel.LAYER));
        warriorArmorModel = new PsiWarriorExosuitArmorModel(set.bakeLayer(PsiWarriorExosuitArmorModel.LAYER));
    }

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(
                    LivingEntity livingEntity,
                    ItemStack itemStack,
                    EquipmentSlot equipmentSlot,
                    HumanoidModel<?> original
            ) {
                if (equipmentSlot == EquipmentSlot.CHEST && warriorArmorModel != null) {
                    return warriorArmorModel;
                }
                return original;
            }
        }, AdventurersHarnessPortals.PSI_WARRIOR_HARNESS.get());
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            HarnessRenderHooks.bodyExtra(PsiHarnessClient::renderExtras);
            HarnessRenderHooks.bodyBlock(PsiHarnessClient::clearanceBox);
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
        if (item instanceof PsidustHarnessItem && psidustModel != null) {
            psidustModel.render(poseStack, buffer, packedLight);
        } else if (item instanceof PsimetalHarnessItem && psimetalModel != null) {
            psimetalModel.render(poseStack, buffer, packedLight, entity, partialTick);
        } else if (item instanceof PsiWarriorHarnessItem && warriorModel != null) {
            warriorModel.render(poseStack, buffer, packedLight, entity, partialTick);
        }
    }

    private static double[] clearanceBox(LivingEntity entity, ItemStack harness) {
        Item item = harness.getItem();
        double[] base = null;
        if (item instanceof PsidustHarnessItem) {
            base = PSIDUST_CLEARANCE_BOX;
        } else if (item instanceof PsimetalHarnessItem) {
            base = PSIMETAL_CLEARANCE_BOX;
        } else if (item instanceof PsiWarriorHarnessItem) {
            base = PSI_WARRIOR_CLEARANCE_BOX;
        }
        if (base == null) {
            return null;
        }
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
