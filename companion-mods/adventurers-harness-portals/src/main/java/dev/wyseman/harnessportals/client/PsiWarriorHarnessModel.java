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
 * Psi Exosuit-faithful 3D combat backpack extras for the Tier 3 Psi Warrior Harness:
 * - Stepped Ebony & Ivory Psimetal armored Exosuit power-pack flush with the chestplate back
 * - Recessed Hyperclocked CAD Core reactor bay with subtle pulsing lavender-white aperture lines
 * - Twin flush-integrated Ultradense CAD Battery modules with dual-column LED charge bars
 * - Low-profile angled scapula heat-vent stabilizers (clean robotic Exosuit silhouette, no fantasy wings/halos)
 * - Clean low-profile Ebony-Ivory Exosuit rear neck guard matching Psimetal Exosuit Helmet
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

    private final ModelPart root;

    public PsiWarriorHarnessModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Stepped Ebony & Ivory Psimetal Exosuit power-pack
        // UV: (0,0) w=8.7 h=5.4 d=1.75 -> span (20.9 x 7.15), fits in [0..22, 0..8]
        // UV: (0,9) w=6.8 h=1.15 d=1.75 -> span (17.1 x 2.90), fits in [0..19, 9..13]
        // UV: (0,14) w=6.7 h=4.4 d=1.55 -> span (16.5 x 5.95), fits in [0..18, 14..21]
        root.addOrReplaceChild(
                "ebony_ivory_pack",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.35F, -0.25F, 3.05F, 8.70F, 5.40F, 1.75F)
                        .texOffs(0, 9).addBox(-3.40F, -0.80F, 2.80F, 6.80F, 1.15F, 1.75F)
                        .texOffs(0, 14).addBox(-3.35F, 5.10F, 3.05F, 6.70F, 4.40F, 1.55F),
                PartPose.ZERO
        );

        // Central recessed Hyperclocked CAD Core reactor bay (modeled after psi:cad_core_hyperclocked)
        // UV: (24,0) w=3.8 h=3.8 d=0.85 -> span (9.3 x 4.65), fits in [24..34, 0..5]
        // UV: (24,6) w=2.7 h=2.7 d=0.32 -> span (6.04 x 3.02), fits in [24..32, 6..10]
        root.addOrReplaceChild(
                "hyperclocked_core",
                CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-1.90F, 1.00F, 4.60F, 3.80F, 3.80F, 0.85F)
                        .texOffs(24, 6).addBox(-1.35F, 1.55F, 5.25F, 2.70F, 2.70F, 0.32F),
                PartPose.ZERO
        );

        // Twin flush-integrated Ultradense CAD Battery modules (modeled after psi:cad_battery_ultradense)
        // UV: (36,0) w=1.95 h=5.10 d=0.95 -> span (5.8 x 6.05), fits in [36..43, 0..7]
        // UV: (44,0) w=1.95 h=5.10 d=0.95 -> span (5.8 x 6.05), fits in [44..51, 0..7]
        // UV: (36,9) w=2.25 h=0.55 d=1.10 -> span (6.7 x 1.65), fits in [36..44, 9..12]
        root.addOrReplaceChild(
                "ultradense_batteries",
                CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-4.20F, 0.70F, 4.45F, 1.95F, 5.10F, 0.95F)
                        .texOffs(44, 0).addBox(2.25F, 0.70F, 4.45F, 1.95F, 5.10F, 0.95F)
                        .texOffs(36, 9).addBox(-4.35F, 0.50F, 4.35F, 2.25F, 0.55F, 1.10F)
                        .texOffs(36, 9).addBox(-4.35F, 5.55F, 4.35F, 2.25F, 0.55F, 1.10F)
                        .texOffs(36, 9).addBox(2.10F, 0.50F, 4.35F, 2.25F, 0.55F, 1.10F)
                        .texOffs(36, 9).addBox(2.10F, 5.55F, 4.35F, 2.25F, 0.55F, 1.10F),
                PartPose.ZERO
        );

        // Low-profile angled scapula heat-vent stabilizers (sleek Exosuit back shoulder vents)
        // UV: (20,14) w=1.6 h=3.4 d=1.35 -> span (5.9 x 4.75), fits in [20..27, 14..20]
        root.addOrReplaceChild(
                "scapula_vent_left",
                CubeListBuilder.create()
                        .texOffs(20, 14).addBox(-0.80F, -1.10F, -0.68F, 1.60F, 3.40F, 1.35F),
                PartPose.offsetAndRotation(-3.95F, 0.50F, 3.55F, 0.14F, 0.12F, -0.16F)
        );
        root.addOrReplaceChild(
                "scapula_vent_right",
                CubeListBuilder.create()
                        .texOffs(20, 14).mirror().addBox(-0.80F, -1.10F, -0.68F, 1.60F, 3.40F, 1.35F),
                PartPose.offsetAndRotation(3.95F, 0.50F, 3.55F, 0.14F, -0.12F, 0.16F)
        );

        // Low-profile Ebony-Ivory Exosuit rear neck collar
        // UV: (0,22) w=8.6 h=1.30 d=1.35 -> span (19.9 x 2.65), fits in [0..21, 22..26]
        // UV: (22,22) w=0.70 h=1.10 d=3.20 -> span (7.8 x 4.30), fits in [22..31, 22..27]
        root.addOrReplaceChild(
                "exosuit_neck_guard",
                CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-4.30F, -1.10F, 1.75F, 8.60F, 1.30F, 1.35F)
                        .texOffs(22, 22).addBox(-4.45F, -0.95F, -1.35F, 0.70F, 1.10F, 3.20F)
                        .texOffs(22, 22).mirror().addBox(3.75F, -0.95F, -1.35F, 0.70F, 1.10F, 3.20F),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float partialTick) {
        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;
        float pulse = 0.80F + 0.20F * Mth.sin(time * 0.11F);
        int glowColor = FastColor.ARGB32.colorFromFloat(1.0F, pulse, pulse, pulse);
        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowColor);
    }
}
