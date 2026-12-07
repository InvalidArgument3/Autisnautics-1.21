package dev.wyseman.harnessportals.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.wyseman.harnessportals.AdventurersHarnessPortals;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * 3D armored Void-Robe battle extras for ThaumaturgeWarriorHarnessItem:
 * - Heavy Void-Metal & Brass reactor cage cradling a dual-tone Eldritch Amethyst/Cyan Vis core
 * - Counter-rotating outer Void-Metal battle astrolabe halo & inner Alchemical Brass halo
 * - Twin armored Essentia canisters
 * - Twin taller armored Void-Metal & Brass shoulder ward pylons
 * - Raised Void-Robe mantle collar around the neck/shoulders
 */
public final class ThaumaturgeWarriorModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "thaumaturge_warrior_extras"),
            "main"
    );

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/thaumaturge_warrior_extras.png"
    );

    public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/thaumaturge_warrior_extras_glow.png"
    );

    private static final float QUARTER_TURN_HALF = 0.7853982F;
    private static final float EIGHTH_TURN = 0.3926991F;

    private final ModelPart root;
    private final ModelPart outerHalo;
    private final ModelPart innerHalo;

    public ThaumaturgeWarriorModel(ModelPart root) {
        this.root = root;
        this.outerHalo = root.getChild("outer_halo");
        this.innerHalo = root.getChild("inner_halo");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild(
                "reactor_cage",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.85F, 3.15F, 4.10F, 3.7F, 0.85F, 2.25F)
                        .texOffs(0, 4).addBox(-1.85F, 7.50F, 4.10F, 3.7F, 0.85F, 2.25F)
                        .texOffs(13, 0).addBox(-2.05F, 3.85F, 4.85F, 0.60F, 3.8F, 0.90F)
                        .texOffs(17, 0).addBox(1.45F, 3.85F, 4.85F, 0.60F, 3.8F, 0.90F)
                        .texOffs(21, 0).addBox(-1.20F, 4.35F, 4.55F, 2.4F, 2.8F, 1.55F)
                        .texOffs(30, 0).addBox(-0.65F, 3.90F, 4.95F, 1.3F, 3.7F, 1.25F),
                PartPose.ZERO
        );

        PartDefinition outer = root.addOrReplaceChild(
                "outer_halo",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-2.35F, -5.45F, -0.32F, 4.7F, 0.72F, 0.64F)
                        .texOffs(0, 13).addBox(-2.35F, 4.73F, -0.32F, 4.7F, 0.72F, 0.64F)
                        .texOffs(12, 10).addBox(-5.45F, -2.35F, -0.32F, 0.72F, 4.7F, 0.64F)
                        .texOffs(16, 10).addBox(4.73F, -2.35F, -0.32F, 0.72F, 4.7F, 0.64F)
                        .texOffs(22, 10).addBox(-0.68F, -6.15F, -0.45F, 1.36F, 1.65F, 0.90F)
                        .texOffs(22, 10).addBox(-0.68F, 4.50F, -0.45F, 1.36F, 1.65F, 0.90F)
                        .texOffs(22, 10).addBox(-6.15F, -0.68F, -0.45F, 1.65F, 1.36F, 0.90F)
                        .texOffs(22, 10).addBox(4.50F, -0.68F, -0.45F, 1.65F, 1.36F, 0.90F)
                        .texOffs(29, 10).addBox(-0.34F, -5.68F, -0.52F, 0.68F, 0.68F, 1.04F)
                        .texOffs(29, 10).addBox(-0.34F, 5.00F, -0.52F, 0.68F, 0.68F, 1.04F)
                        .texOffs(34, 10).addBox(-5.68F, -0.34F, -0.52F, 0.68F, 0.68F, 1.04F)
                        .texOffs(34, 10).addBox(5.00F, -0.34F, -0.52F, 0.68F, 0.68F, 1.04F),
                PartPose.offset(0.0F, 5.75F, 5.25F)
        );

        outer.addOrReplaceChild(
                "outer_diag",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-2.25F, -5.40F, -0.28F, 4.5F, 0.66F, 0.56F)
                        .texOffs(0, 13).addBox(-2.25F, 4.74F, -0.28F, 4.5F, 0.66F, 0.56F)
                        .texOffs(12, 10).addBox(-5.40F, -2.25F, -0.28F, 0.66F, 4.5F, 0.56F)
                        .texOffs(16, 10).addBox(4.74F, -2.25F, -0.28F, 0.66F, 4.5F, 0.56F),
                PartPose.rotation(0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        PartDefinition inner = root.addOrReplaceChild(
                "inner_halo",
                CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-1.60F, -3.55F, -0.22F, 3.2F, 0.45F, 0.44F)
                        .texOffs(0, 20).addBox(-1.60F, 3.10F, -0.22F, 3.2F, 0.45F, 0.44F)
                        .texOffs(9, 18).addBox(-3.55F, -1.60F, -0.22F, 0.45F, 3.2F, 0.44F)
                        .texOffs(12, 18).addBox(3.10F, -1.60F, -0.22F, 0.45F, 3.2F, 0.44F),
                PartPose.offsetAndRotation(0.0F, 5.75F, 5.55F, 0.0F, 0.0F, EIGHTH_TURN)
        );

        inner.addOrReplaceChild(
                "inner_diag",
                CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-1.52F, -3.50F, -0.20F, 3.04F, 0.42F, 0.40F)
                        .texOffs(0, 20).addBox(-1.52F, 3.08F, -0.20F, 3.04F, 0.42F, 0.40F)
                        .texOffs(9, 18).addBox(-3.50F, -1.52F, -0.20F, 0.42F, 3.04F, 0.40F)
                        .texOffs(12, 18).addBox(3.08F, -1.52F, -0.20F, 0.42F, 3.04F, 0.40F),
                PartPose.rotation(0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        root.addOrReplaceChild(
                "armored_phials",
                CubeListBuilder.create()
                        .texOffs(16, 18).addBox(-5.15F, 4.25F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(16, 21).addBox(-5.15F, 6.75F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(24, 18).addBox(-4.90F, 4.80F, 2.65F, 1.0F, 1.95F, 1.0F)
                        .texOffs(16, 18).addBox(3.65F, 4.25F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(16, 21).addBox(3.65F, 6.75F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(30, 18).addBox(3.90F, 4.80F, 2.65F, 1.0F, 1.95F, 1.0F),
                PartPose.ZERO
        );

        root.addOrReplaceChild(
                "ward_pylon_left",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-0.90F, -0.70F, -0.90F, 1.8F, 0.95F, 1.8F)
                        .texOffs(9, 26).addBox(-0.65F, -3.55F, -0.65F, 1.3F, 2.90F, 1.3F)
                        .texOffs(16, 26).addBox(-0.85F, -4.15F, -0.85F, 1.7F, 0.65F, 1.7F)
                        .texOffs(24, 26).addBox(-0.52F, -5.45F, -0.52F, 1.04F, 1.35F, 1.04F),
                PartPose.offsetAndRotation(-4.0F, 1.0F, 3.45F, -0.20F, 0.0F, -0.40F)
        );

        root.addOrReplaceChild(
                "ward_pylon_right",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-0.90F, -0.70F, -0.90F, 1.8F, 0.95F, 1.8F)
                        .texOffs(9, 26).addBox(-0.65F, -3.55F, -0.65F, 1.3F, 2.90F, 1.3F)
                        .texOffs(16, 26).addBox(-0.85F, -4.15F, -0.85F, 1.7F, 0.65F, 1.7F)
                        .texOffs(30, 26).addBox(-0.52F, -5.45F, -0.52F, 1.04F, 1.35F, 1.04F),
                PartPose.offsetAndRotation(4.0F, 1.0F, 3.45F, -0.20F, 0.0F, 0.40F)
        );

        root.addOrReplaceChild(
                "shoulder_mantle",
                CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.4F, -1.65F, 1.85F, 8.8F, 2.2F, 0.75F)
                        .texOffs(20, 34).addBox(-4.6F, -1.35F, -0.6F, 0.75F, 1.9F, 2.85F)
                        .texOffs(20, 34).addBox(3.85F, -1.35F, -0.6F, 0.75F, 1.9F, 2.85F),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float partialTick) {
        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;
        float tau = (float) (Math.PI * 2.0);
        this.outerHalo.zRot = (time * 0.032F) % tau;
        this.innerHalo.zRot = (EIGHTH_TURN - time * 0.052F) % tau;

        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
