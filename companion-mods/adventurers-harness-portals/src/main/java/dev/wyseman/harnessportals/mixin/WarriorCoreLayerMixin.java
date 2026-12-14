package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.client.WarriorCoreLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.wyseman.harnessportals.DiamondWarriorHarnessItem;
import dev.wyseman.harnessportals.PsiWarriorHarnessItem;
import dev.wyseman.harnessportals.ThaumaturgeWarriorHarnessItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WarriorCoreLayer.class)
public abstract class WarriorCoreLayerMixin<T extends LivingEntity> {

    @Shadow
    @Final
    private static ResourceLocation SOCKET;

    @Shadow
    @Final
    private static ResourceLocation GLOW;

    @Unique
    private static final ResourceLocation DIAMOND_SOCKET =
            ResourceLocation.fromNamespaceAndPath("adventurers_harness_portals", "textures/models/armor/diamond_warrior_core.png");

    @Unique
    private static final ResourceLocation THAUMATURGE_SOCKET =
            ResourceLocation.fromNamespaceAndPath("adventurers_harness_portals", "textures/models/armor/thaumaturge_warrior_core.png");

    @Unique
    private static final ResourceLocation THAUMATURGE_GLOW =
            ResourceLocation.fromNamespaceAndPath("adventurers_harness_portals", "textures/models/armor/thaumaturge_warrior_core_glow.png");

    @Unique
    private static final ResourceLocation PSI_SOCKET =
            ResourceLocation.fromNamespaceAndPath("adventurers_harness_portals", "textures/models/armor/psi_warrior_core.png");

    @Unique
    private static final ResourceLocation PSI_GLOW =
            ResourceLocation.fromNamespaceAndPath("adventurers_harness_portals", "textures/models/armor/psi_warrior_core_glow.png");

    @Redirect(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/RenderType;armorCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"
            )
    )
    private RenderType harnessPortals$customWarriorCoreTexture(
            ResourceLocation texture,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        Item chest = entity.getItemBySlot(EquipmentSlot.CHEST).getItem();
        if (chest instanceof DiamondWarriorHarnessItem && texture.equals(SOCKET)) {
            return RenderType.armorCutoutNoCull(DIAMOND_SOCKET);
        }
        if (chest instanceof ThaumaturgeWarriorHarnessItem) {
            if (texture.equals(SOCKET)) {
                return RenderType.armorCutoutNoCull(THAUMATURGE_SOCKET);
            }
            if (texture.equals(GLOW)) {
                return RenderType.armorCutoutNoCull(THAUMATURGE_GLOW);
            }
        }
        if (chest instanceof PsiWarriorHarnessItem) {
            if (texture.equals(SOCKET)) {
                return RenderType.armorCutoutNoCull(PSI_SOCKET);
            }
            if (texture.equals(GLOW)) {
                return RenderType.armorCutoutNoCull(PSI_GLOW);
            }
        }
        return RenderType.armorCutoutNoCull(texture);
    }
}
