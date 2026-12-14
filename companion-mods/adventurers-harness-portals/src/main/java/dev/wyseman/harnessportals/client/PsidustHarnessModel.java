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
 * Psi CAD-faithful 3D extras for the Tier 1 Starter Psidust Adventurer's Harness:
 * - Flush brushed-steel & matte-charcoal CAD utility backplate (matches Iron CAD assembly)
 * - Recessed Basic CAD Core bay with subtle diagonal Psidust lavender split line
 * - Flush-mounted Basic CAD Battery cartridge with vertical LED charge pips
 * - Low-profile top overhead-arm mount rail
 * - Slim steel front sternum strap clasp with tiny Psidust status indicator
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

        // Flush machined steel & charcoal CAD utility backplate
        // UV: (0,0) w=6.4 h=6.8 d=1.4 -> span (15.6 x 8.2), fits in [0..18, 0..10]
        // UV: (0,11) w=4.8 h=1.4 d=1.7 -> span (13.0 x 3.1), fits in [0..15, 11..16]
        root.addOrReplaceChild(
                "back_housing",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.20F, 1.50F, 3.15F, 6.40F, 6.80F, 1.40F)
                        .texOffs(0, 11).addBox(-2.40F, 0.20F, 2.55F, 4.80F, 1.40F, 1.70F),
                PartPose.ZERO
        );

        // Recessed Basic CAD Core bay (left-center back, modeled after psi:cad_core_basic)
        // UV: (20,0) w=3.0 h=3.0 d=0.7 -> span (7.4 x 3.7), fits in [20..29, 0..5]
        // UV: (20,6) w=2.2 h=2.2 d=0.35 -> span (5.1 x 2.55), fits in [20..27, 6..10]
        root.addOrReplaceChild(
                "cad_core_bay",
                CubeListBuilder.create()
                        .texOffs(20, 0).addBox(-2.60F, 2.50F, 4.40F, 3.00F, 3.00F, 0.70F)
                        .texOffs(20, 6).addBox(-2.20F, 2.90F, 4.90F, 2.20F, 2.20F, 0.35F),
                PartPose.ZERO
        );

        // Flush-mounted Basic CAD Battery cartridge (right back, modeled after psi:cad_battery_basic)
        // UV: (32,0) w=1.9 h=5.0 d=0.9 -> span (5.6 x 5.9), fits in [32..39, 0..7]
        // UV: (40,0) w=2.2 h=0.55 d=1.05 -> span (6.5 x 1.6), fits in [40..48, 0..3]
        // UV: (40,4) w=2.2 h=0.55 d=1.05 -> span (6.5 x 1.6), fits in [40..48, 4..7]
        root.addOrReplaceChild(
                "cad_battery_unit",
                CubeListBuilder.create()
                        .texOffs(32, 0).addBox(0.85F, 2.30F, 4.30F, 1.90F, 5.00F, 0.90F)
                        .texOffs(40, 0).addBox(0.70F, 2.10F, 4.20F, 2.20F, 0.55F, 1.05F)
                        .texOffs(40, 4).addBox(0.70F, 7.00F, 4.20F, 2.20F, 0.55F, 1.05F),
                PartPose.ZERO
        );

        // Slim machined steel front sternum clasp
        // UV: (0,18) w=4.4 h=1.1 d=0.45 -> span (9.7 x 1.55), fits in [0..11, 18..21]
        // UV: (12,18) w=1.8 h=1.6 d=0.35 -> span (4.3 x 1.95), fits in [12..18, 18..21]
        root.addOrReplaceChild(
                "front_chest_clasp",
                CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-2.20F, 2.80F, -2.62F, 4.40F, 1.10F, 0.45F)
                        .texOffs(12, 18).addBox(-0.90F, 2.55F, -2.78F, 1.80F, 1.60F, 0.35F),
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
