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
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Psi Exosuit-faithful 3D extras for the Tier 2 Psimetal Adventurer's Harness:
 * - Cropped, segmented Psimetal Exosuit upper backplate + lumbar stabilizer
 * - Flush angular Psimetal shoulder-yoke collar (matches psimetal_exosuit_chestplate)
 * - Central recessed Conductive CAD Core module with subtle breathing lavender-white circuit glow
 * - Twin flush-mounted Extended CAD Battery packs with thin segmented LED charge bars
 * - Sleek cropped front Psimetal chest rig & belt clasp (pairs cleanly with Psimetal Exosuit armor)
 */
public final class PsimetalHarnessModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psimetal_harness_extras"),
            "main"
    );

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/psimetal_extras.png"
    );

    public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/psimetal_extras_glow.png"
    );

    private final ModelPart root;

    public PsimetalHarnessModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Cropped Psimetal Exosuit upper back carapace & lumbar plate (sits cleanly at z >= 3.05)
        // UV: (0,0) w=8.4 h=6.2 d=1.45 -> span (19.7 x 7.65), fits in [0..21, 0..9]
        // UV: (0,10) w=5.2 h=2.8 d=1.25 -> span (12.9 x 4.05), fits in [0..14, 10..15]
        // UV: (0,17) w=8.2 h=1.15 d=2.25 -> span (20.9 x 3.4), fits in [0..22, 17..22]
        // UV: (24,17) w=1.85 h=0.85 d=4.3 -> span (12.3 x 5.15), fits in [24..38, 17..23]
        root.addOrReplaceChild(
                "exosuit_backplate",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.20F, 0.10F, 3.05F, 8.40F, 6.20F, 1.45F)
                        .texOffs(0, 10).addBox(-2.60F, 6.30F, 3.10F, 5.20F, 2.80F, 1.25F)
                        .texOffs(0, 17).addBox(-4.10F, -0.75F, 1.55F, 8.20F, 1.15F, 2.25F)
                        .texOffs(24, 17).addBox(-4.20F, -0.78F, -2.55F, 1.85F, 0.85F, 4.30F)
                        .texOffs(24, 17).mirror().addBox(2.35F, -0.78F, -2.55F, 1.85F, 0.85F, 4.30F),
                PartPose.ZERO
        );

        // Central recessed Conductive CAD Core module (modeled after psi:cad_core_conductive)
        // UV: (22,0) w=3.4 h=3.4 d=0.8 -> span (8.4 x 4.2), fits in [22..32, 0..5]
        // UV: (22,6) w=2.4 h=2.4 d=0.35 -> span (5.5 x 2.75), fits in [22..29, 6..10]
        root.addOrReplaceChild(
                "conductive_core",
                CubeListBuilder.create()
                        .texOffs(22, 0).addBox(-1.70F, 1.50F, 4.35F, 3.40F, 3.40F, 0.80F)
                        .texOffs(22, 6).addBox(-1.20F, 2.00F, 4.95F, 2.40F, 2.40F, 0.35F),
                PartPose.ZERO
        );

        // Twin flush-mounted Extended CAD Battery packs (modeled after psi:cad_battery_extended)
        // UV: (34,0) w=1.75 h=4.8 d=0.85 -> span (5.2 x 5.65), fits in [34..40, 0..7]
        // UV: (42,0) w=1.75 h=4.8 d=0.85 -> span (5.2 x 5.65), fits in [42..48, 0..7]
        // UV: (34,8) w=2.05 h=0.50 d=1.00 -> span (6.1 x 1.50), fits in [34..41, 8..11]
        root.addOrReplaceChild(
                "extended_batteries",
                CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-3.95F, 1.30F, 4.20F, 1.75F, 4.80F, 0.85F)
                        .texOffs(42, 0).addBox(2.20F, 1.30F, 4.20F, 1.75F, 4.80F, 0.85F)
                        .texOffs(34, 8).addBox(-4.10F, 1.10F, 4.10F, 2.05F, 0.50F, 1.00F)
                        .texOffs(34, 8).addBox(-4.10F, 5.85F, 4.10F, 2.05F, 0.50F, 1.00F)
                        .texOffs(34, 8).addBox(2.05F, 1.10F, 4.10F, 2.05F, 0.50F, 1.00F)
                        .texOffs(34, 8).addBox(2.05F, 5.85F, 4.10F, 2.05F, 0.50F, 1.00F),
                PartPose.ZERO
        );

        // Cropped front Psimetal Exosuit chest rig (sits cleanly behind Exosuit chestplate when worn in Curios)
        // UV: (0,24) w=7.2 h=3.6 d=0.52 -> span (15.44 x 4.12), fits in [0..17, 24..30]
        // UV: (18,24) w=2.6 h=1.6 d=0.30 -> span (5.8 x 1.9), fits in [18..25, 24..27]
        // UV: (28,24) w=2.2 h=2.1 d=0.35 -> span (5.1 x 2.45), fits in [28..35, 24..28]
        root.addOrReplaceChild(
                "front_exosuit_rig",
                CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.60F, 1.10F, -2.72F, 7.20F, 3.60F, 0.52F)
                        .texOffs(18, 24).addBox(-1.30F, 2.00F, -2.92F, 2.60F, 1.60F, 0.30F)
                        .texOffs(28, 24).addBox(-1.10F, 9.20F, -3.12F, 2.20F, 2.10F, 0.35F),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float partialTick) {
        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;
        float pulse = 0.82F + 0.18F * Mth.sin(time * 0.09F);
        int glowColor = FastColor.ARGB32.colorFromFloat(1.0F, pulse, pulse, pulse);
        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowColor);
    }
}
