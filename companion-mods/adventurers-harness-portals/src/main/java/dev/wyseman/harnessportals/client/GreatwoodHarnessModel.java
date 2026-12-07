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

/**
 * Rustic 3D extras for the starter Greatwood Thaumaturge's Harness:
 * - Carved Greatwood & Copper amber/vis crystal back lantern
 * - Top-center Greatwood socket crown for the 3rd overhead arm
 * - Single rustic right-flank Essentia phial
 * - Simple Copper & Amber front chest clasp
 */
public final class GreatwoodHarnessModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "greatwood_harness_extras"),
            "main"
    );

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/greatwood_extras.png"
    );

    public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/greatwood_extras_glow.png"
    );

    private final ModelPart root;

    public GreatwoodHarnessModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild(
                "amber_lantern",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.45F, 3.65F, 4.25F, 2.9F, 0.65F, 1.55F)
                        .texOffs(0, 4).addBox(-1.45F, 7.20F, 4.25F, 2.9F, 0.65F, 1.55F)
                        .texOffs(10, 0).addBox(-1.55F, 4.25F, 4.60F, 0.55F, 3.0F, 0.90F)
                        .texOffs(14, 0).addBox(1.00F, 4.25F, 4.60F, 0.55F, 3.0F, 0.90F)
                        .texOffs(18, 0).addBox(-0.90F, 4.55F, 4.55F, 1.8F, 2.35F, 1.15F)
                        .texOffs(26, 0).addBox(-0.45F, 4.25F, 4.90F, 0.9F, 1.15F, 0.95F),
                PartPose.ZERO
        );

        root.addOrReplaceChild(
                "top_crown_socket",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-1.65F, -1.25F, 2.15F, 3.3F, 2.1F, 2.1F)
                        .texOffs(12, 10).addBox(-1.35F, -1.55F, 2.40F, 2.7F, 0.55F, 1.95F)
                        .texOffs(22, 10).addBox(-0.45F, -0.55F, 4.05F, 0.9F, 0.9F, 0.45F),
                PartPose.ZERO
        );

        root.addOrReplaceChild(
                "side_phial",
                CubeListBuilder.create()
                        .texOffs(0, 18).addBox(3.45F, 4.55F, 2.55F, 1.2F, 0.45F, 1.2F)
                        .texOffs(0, 21).addBox(3.45F, 6.55F, 2.55F, 1.2F, 0.45F, 1.2F)
                        .texOffs(8, 18).addBox(3.65F, 5.00F, 2.75F, 0.8F, 1.55F, 0.8F),
                PartPose.ZERO
        );

        root.addOrReplaceChild(
                "front_clasp",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-2.0F, 2.75F, -2.52F, 4.0F, 1.05F, 0.42F)
                        .texOffs(10, 26).addBox(-0.85F, 2.50F, -2.72F, 1.7F, 1.55F, 0.45F)
                        .texOffs(18, 26).addBox(-0.45F, 2.88F, -2.84F, 0.9F, 0.80F, 0.30F),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
