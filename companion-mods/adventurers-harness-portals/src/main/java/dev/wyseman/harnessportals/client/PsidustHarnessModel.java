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
 * 3D extras for the Tier 1 Starter Psidust Adventurer's Harness:
 * - Brushed iron & charcoal back Psidust capacitor cell with glowing violet core
 * - Top-center CAD vector socket mount for the 3rd overhead arm
 * - Right-flank Basic CAD Battery pod
 * - Front chest CAD telemetry clasp with glowing Psi status bar
 */
public final class PsidustHarnessModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psidust_harness_extras"),
            "main"
    );

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/psidust_extras.png"
    );

    public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/psidust_extras_glow.png"
    );

    private final ModelPart root;

    public PsidustHarnessModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Back Psidust capacitor housing & glowing violet-indigo core
        root.addOrReplaceChild(
                "psidust_cell",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.50F, 3.60F, 4.20F, 3.0F, 0.65F, 1.60F)
                        .texOffs(0, 4).addBox(-1.50F, 7.20F, 4.20F, 3.0F, 0.65F, 1.60F)
                        .texOffs(10, 0).addBox(-1.60F, 4.20F, 4.55F, 0.55F, 3.05F, 0.90F)
                        .texOffs(14, 0).addBox(1.05F, 4.20F, 4.55F, 0.55F, 3.05F, 0.90F)
                        .texOffs(18, 0).addBox(-0.90F, 4.45F, 4.55F, 1.8F, 2.55F, 1.15F)
                        .texOffs(26, 0).addBox(-0.40F, 4.25F, 4.95F, 0.8F, 2.95F, 0.90F),
                PartPose.ZERO
        );

        // Top-center CAD vector mount for the 3rd overhead arm
        root.addOrReplaceChild(
                "top_vector_node",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-1.70F, -1.20F, 2.15F, 3.4F, 2.05F, 2.10F)
                        .texOffs(12, 10).addBox(-1.35F, -1.55F, 2.40F, 2.7F, 0.55F, 1.90F)
                        .texOffs(22, 10).addBox(-0.65F, -0.55F, 4.05F, 1.3F, 0.70F, 0.45F),
                PartPose.ZERO
        );

        // Right-flank Basic CAD Battery pod
        root.addOrReplaceChild(
                "cad_battery_pod",
                CubeListBuilder.create()
                        .texOffs(0, 18).addBox(3.40F, 4.45F, 2.55F, 1.3F, 0.45F, 1.25F)
                        .texOffs(0, 21).addBox(3.40F, 6.60F, 2.55F, 1.3F, 0.45F, 1.25F)
                        .texOffs(8, 18).addBox(3.60F, 4.90F, 2.75F, 0.9F, 1.70F, 0.85F),
                PartPose.ZERO
        );

        // Front chest CAD telemetry clasp
        root.addOrReplaceChild(
                "front_telemetry",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-2.15F, 2.75F, -2.52F, 4.3F, 1.00F, 0.42F)
                        .texOffs(10, 26).addBox(-1.10F, 2.55F, -2.72F, 2.2F, 1.40F, 0.42F)
                        .texOffs(18, 26).addBox(-0.80F, 2.95F, -2.84F, 1.6F, 0.60F, 0.30F),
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
