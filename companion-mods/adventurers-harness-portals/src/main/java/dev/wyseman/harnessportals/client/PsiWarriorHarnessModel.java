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
 * 3D armored Ebony-Ivory Exosuit battle extras for PsiWarriorHarnessItem:
 * - Heavy Ebony & Ivory CAD reactor housing cradling a dual-tone azure/pearl Psigem core
 * - Counter-rotating outer Ebony-Ivory geometric Spell Matrix & inner Ivory vector ring
 * - Twin armored Ultradense CAD battery canisters
 * - Twin tall swept-back Ebony & Ivory dorsal vector stabilizer wings
 * - High-tech Ebony-Ivory Exosuit mantle collar
 */
public final class PsiWarriorHarnessModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psi_warrior_extras"),
            "main"
    );

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/psi_warrior_extras.png"
    );

    public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/psi_warrior_extras_glow.png"
    );

    private static final float QUARTER_TURN_HALF = 0.7853982F;
    private static final float EIGHTH_TURN = 0.3926991F;

    private final ModelPart root;
    private final ModelPart outerMatrix;
    private final ModelPart innerMatrix;

    public PsiWarriorHarnessModel(ModelPart root) {
        this.root = root;
        this.outerMatrix = root.getChild("outer_matrix");
        this.innerMatrix = root.getChild("inner_matrix");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Heavy Ebony & Ivory hyperclocked CAD reactor cage
        root.addOrReplaceChild(
                "hyper_reactor",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.90F, 3.10F, 4.10F, 3.8F, 0.85F, 2.25F)
                        .texOffs(0, 4).addBox(-1.90F, 7.55F, 4.10F, 3.8F, 0.85F, 2.25F)
                        .texOffs(13, 0).addBox(-2.10F, 3.85F, 4.85F, 0.60F, 3.85F, 0.90F)
                        .texOffs(17, 0).addBox(1.50F, 3.85F, 4.85F, 0.60F, 3.85F, 0.90F)
                        .texOffs(21, 0).addBox(-1.25F, 4.35F, 4.55F, 2.5F, 2.85F, 1.55F)
                        .texOffs(30, 0).addBox(-0.65F, 3.85F, 4.95F, 1.3F, 3.85F, 1.25F),
                PartPose.ZERO
        );

        // Outer Ebony & Ivory geometric CAD Spell-Matrix frame
        PartDefinition outer = root.addOrReplaceChild(
                "outer_matrix",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-5.15F, -5.45F, -0.30F, 10.3F, 0.60F, 0.60F)
                        .texOffs(0, 12).addBox(-5.15F, 4.85F, -0.30F, 10.3F, 0.60F, 0.60F)
                        .texOffs(23, 10).addBox(-5.45F, -4.85F, -0.30F, 0.60F, 9.7F, 0.60F)
                        .texOffs(26, 10).addBox(4.85F, -4.85F, -0.30F, 0.60F, 9.7F, 0.60F)
                        // Cardinal Ivory emitter housings
                        .texOffs(30, 10).addBox(-0.70F, -6.15F, -0.45F, 1.40F, 1.65F, 0.90F)
                        .texOffs(30, 10).addBox(-0.70F, 4.50F, -0.45F, 1.40F, 1.65F, 0.90F)
                        .texOffs(30, 10).addBox(-6.15F, -0.70F, -0.45F, 1.65F, 1.40F, 0.90F)
                        .texOffs(30, 10).addBox(4.50F, -0.70F, -0.45F, 1.65F, 1.40F, 0.90F)
                        // Cardinal glowing azure/violet vector pips
                        .texOffs(36, 10).addBox(-0.34F, -5.68F, -0.52F, 0.68F, 0.68F, 1.04F)
                        .texOffs(36, 10).addBox(-0.34F, 5.00F, -0.52F, 0.68F, 0.68F, 1.04F)
                        .texOffs(40, 10).addBox(-5.68F, -0.34F, -0.52F, 0.68F, 0.68F, 1.04F)
                        .texOffs(40, 10).addBox(5.00F, -0.34F, -0.52F, 0.68F, 0.68F, 1.04F),
                PartPose.offset(0.0F, 5.75F, 5.25F)
        );

        outer.addOrReplaceChild(
                "outer_diamond",
                CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-4.35F, -4.60F, -0.26F, 8.7F, 0.50F, 0.52F)
                        .texOffs(0, 16).addBox(-4.35F, 4.10F, -0.26F, 8.7F, 0.50F, 0.52F)
                        .texOffs(45, 10).addBox(-4.60F, -4.10F, -0.26F, 0.50F, 8.2F, 0.52F)
                        .texOffs(48, 10).addBox(4.10F, -4.10F, -0.26F, 0.50F, 8.2F, 0.52F),
                PartPose.rotation(0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        // Counter-rotating inner Ivory & Cyan holographic vector matrix
        PartDefinition inner = root.addOrReplaceChild(
                "inner_matrix",
                CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-3.35F, -3.55F, -0.20F, 6.7F, 0.38F, 0.40F)
                        .texOffs(0, 24).addBox(-3.35F, 3.17F, -0.20F, 6.7F, 0.38F, 0.40F)
                        .texOffs(16, 22).addBox(-3.55F, -3.17F, -0.20F, 0.38F, 6.34F, 0.40F)
                        .texOffs(18, 22).addBox(3.17F, -3.17F, -0.20F, 0.38F, 6.34F, 0.40F),
                PartPose.offsetAndRotation(0.0F, 5.75F, 5.60F, 0.0F, 0.0F, EIGHTH_TURN)
        );

        inner.addOrReplaceChild(
                "inner_diamond",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-2.75F, -2.95F, -0.18F, 5.5F, 0.34F, 0.36F)
                        .texOffs(0, 28).addBox(-2.75F, 2.61F, -0.18F, 5.5F, 0.34F, 0.36F)
                        .texOffs(21, 22).addBox(-2.95F, -2.61F, -0.18F, 0.34F, 5.22F, 0.36F)
                        .texOffs(23, 22).addBox(2.61F, -2.61F, -0.18F, 0.34F, 5.22F, 0.36F),
                PartPose.rotation(0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        // Twin armored Ultradense CAD battery canisters
        root.addOrReplaceChild(
                "ultradense_pods",
                CubeListBuilder.create()
                        .texOffs(26, 22).addBox(-5.15F, 4.20F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(26, 25).addBox(-5.15F, 6.80F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(34, 22).addBox(-4.90F, 4.75F, 2.65F, 1.0F, 2.05F, 1.0F)
                        .texOffs(26, 22).addBox(3.65F, 4.20F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(26, 25).addBox(3.65F, 6.80F, 2.40F, 1.5F, 0.55F, 1.5F)
                        .texOffs(40, 22).addBox(3.90F, 4.75F, 2.65F, 1.0F, 2.05F, 1.0F),
                PartPose.ZERO
        );

        // Twin tall swept-back Ebony-Ivory dorsal vector wing pylons
        root.addOrReplaceChild(
                "wing_pylon_left",
                CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-0.80F, -0.65F, -0.95F, 1.6F, 0.90F, 1.90F)
                        .texOffs(9, 31).addBox(-0.50F, -3.95F, -0.80F, 1.0F, 3.35F, 1.65F)
                        .texOffs(16, 31).addBox(-0.68F, -4.55F, -0.70F, 1.36F, 0.65F, 1.45F)
                        .texOffs(24, 31).addBox(-0.40F, -5.85F, -0.45F, 0.80F, 1.40F, 0.95F),
                PartPose.offsetAndRotation(-4.05F, 0.95F, 3.45F, -0.24F, 0.0F, -0.46F)
        );

        root.addOrReplaceChild(
                "wing_pylon_right",
                CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-0.80F, -0.65F, -0.95F, 1.6F, 0.90F, 1.90F)
                        .texOffs(9, 31).addBox(-0.50F, -3.95F, -0.80F, 1.0F, 3.35F, 1.65F)
                        .texOffs(16, 31).addBox(-0.68F, -4.55F, -0.70F, 1.36F, 0.65F, 1.45F)
                        .texOffs(30, 31).addBox(-0.40F, -5.85F, -0.45F, 0.80F, 1.40F, 0.95F),
                PartPose.offsetAndRotation(4.05F, 0.95F, 3.45F, -0.24F, 0.0F, 0.46F)
        );

        // High-tech Ebony-Ivory Exosuit shoulder mantle collar
        root.addOrReplaceChild(
                "exosuit_collar",
                CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-4.45F, -1.65F, 1.85F, 8.9F, 2.20F, 0.75F)
                        .texOffs(22, 40).addBox(-4.65F, -1.35F, -0.60F, 0.75F, 1.90F, 2.85F)
                        .texOffs(22, 40).addBox(3.90F, -1.35F, -0.60F, 0.75F, 1.90F, 2.85F),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float partialTick) {
        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;
        float tau = (float) (Math.PI * 2.0);
        this.outerMatrix.zRot = (time * 0.028F) % tau;
        this.innerMatrix.zRot = (EIGHTH_TURN - time * 0.056F) % tau;

        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
