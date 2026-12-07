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
 * 3D mage-artificer body extras rendered over the base harness chassis for ThaumaturgeHarnessItem:
 * - Faceted glowing Vis crystal core & Alchemical Brass cage
 * - Slowly rotating octagonal Alchemical Brass astrolabe ring with Thaumium rune nodes
 * - Twin flanking Essentia phials (Aer/Aqua cyan & Praecantatio amethyst)
 * - Twin outward-canted Greatwood & Brass shoulder ward spires tipped with Vis crystals
 * - Front Enchanted Fabric cross-strap & 45-degree Amulet of Vis chest medallion
 */
public final class ThaumaturgeHarnessModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "thaumaturge_harness_extras"),
            "main"
    );

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/thaumaturge_extras.png"
    );

    public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/thaumaturge_extras_glow.png"
    );

    private static final float QUARTER_TURN_HALF = 0.7853982F;

    private final ModelPart root;
    private final ModelPart astrolabeRing;

    public ThaumaturgeHarnessModel(ModelPart root) {
        this.root = root;
        this.astrolabeRing = root.getChild("astrolabe_ring");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Central Vis crystal core & brass containment cage
        root.addOrReplaceChild(
                "core_frame",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.6F, 3.35F, 4.15F, 3.2F, 0.75F, 1.9F)
                        .texOffs(0, 4).addBox(-1.6F, 7.40F, 4.15F, 3.2F, 0.75F, 1.9F)
                        .texOffs(12, 0).addBox(-1.75F, 4.0F, 4.75F, 0.55F, 3.5F, 0.75F)
                        .texOffs(16, 0).addBox(1.20F, 4.0F, 4.75F, 0.55F, 3.5F, 0.75F)
                        .texOffs(20, 0).addBox(-1.05F, 4.55F, 4.55F, 2.1F, 2.4F, 1.4F)
                        .texOffs(29, 0).addBox(-0.65F, 4.05F, 4.75F, 1.3F, 3.4F, 1.0F),
                PartPose.ZERO
        );

        // Slowly orbiting Alchemical Brass octagonal astrolabe halo ring
        PartDefinition ring = root.addOrReplaceChild(
                "astrolabe_ring",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-2.05F, -4.55F, -0.28F, 4.1F, 0.65F, 0.56F)
                        .texOffs(0, 13).addBox(-2.05F, 3.90F, -0.28F, 4.1F, 0.65F, 0.56F)
                        .texOffs(10, 10).addBox(-4.55F, -2.05F, -0.28F, 0.65F, 4.1F, 0.56F)
                        .texOffs(14, 10).addBox(3.90F, -2.05F, -0.28F, 0.65F, 4.1F, 0.56F)
                        // Cardinal Thaumium rune housings
                        .texOffs(20, 10).addBox(-0.55F, -4.85F, -0.40F, 1.1F, 1.1F, 0.8F)
                        .texOffs(20, 10).addBox(-0.55F, 3.75F, -0.40F, 1.1F, 1.1F, 0.8F)
                        .texOffs(20, 10).addBox(-4.85F, -0.55F, -0.40F, 1.1F, 1.1F, 0.8F)
                        .texOffs(20, 10).addBox(3.75F, -0.55F, -0.40F, 1.1F, 1.1F, 0.8F)
                        // Cardinal glowing Vis pips
                        .texOffs(26, 10).addBox(-0.28F, -4.58F, -0.46F, 0.56F, 0.56F, 0.92F)
                        .texOffs(26, 10).addBox(-0.28F, 4.02F, -0.46F, 0.56F, 0.56F, 0.92F)
                        .texOffs(30, 10).addBox(-4.58F, -0.28F, -0.46F, 0.56F, 0.56F, 0.92F)
                        .texOffs(30, 10).addBox(4.02F, -0.28F, -0.46F, 0.56F, 0.56F, 0.92F),
                PartPose.offset(0.0F, 5.75F, 5.15F)
        );

        ring.addOrReplaceChild(
                "ring_diag",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-1.95F, -4.50F, -0.24F, 3.9F, 0.60F, 0.48F)
                        .texOffs(0, 13).addBox(-1.95F, 3.90F, -0.24F, 3.9F, 0.60F, 0.48F)
                        .texOffs(10, 10).addBox(-4.50F, -1.95F, -0.24F, 0.60F, 3.9F, 0.48F)
                        .texOffs(14, 10).addBox(3.90F, -1.95F, -0.24F, 0.60F, 3.9F, 0.48F),
                PartPose.rotation(0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        // Twin flanking Essentia phials (left: cyan Aer/Aqua, right: amethyst Praecantatio)
        root.addOrReplaceChild(
                "phials",
                CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-4.85F, 4.45F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(0, 21).addBox(-4.85F, 6.60F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(8, 18).addBox(-4.65F, 4.90F, 2.70F, 0.9F, 1.70F, 0.9F)
                        .texOffs(0, 18).addBox(3.55F, 4.45F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(0, 21).addBox(3.55F, 6.60F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(14, 18).addBox(3.75F, 4.90F, 2.70F, 0.9F, 1.70F, 0.9F),
                PartPose.ZERO
        );

        // Twin outward-canted Greatwood & Brass shoulder ward spires
        root.addOrReplaceChild(
                "spire_left",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-0.75F, -0.60F, -0.75F, 1.5F, 0.80F, 1.5F)
                        .texOffs(8, 26).addBox(-0.55F, -2.90F, -0.55F, 1.1F, 2.35F, 1.1F)
                        .texOffs(14, 26).addBox(-0.70F, -3.45F, -0.70F, 1.4F, 0.60F, 1.4F)
                        .texOffs(22, 26).addBox(-0.45F, -4.45F, -0.45F, 0.9F, 1.05F, 0.9F),
                PartPose.offsetAndRotation(-3.65F, 1.1F, 3.35F, -0.18F, 0.0F, -0.36F)
        );

        root.addOrReplaceChild(
                "spire_right",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-0.75F, -0.60F, -0.75F, 1.5F, 0.80F, 1.5F)
                        .texOffs(8, 26).addBox(-0.55F, -2.90F, -0.55F, 1.1F, 2.35F, 1.1F)
                        .texOffs(14, 26).addBox(-0.70F, -3.45F, -0.70F, 1.4F, 0.60F, 1.4F)
                        .texOffs(28, 26).addBox(-0.45F, -4.45F, -0.45F, 0.9F, 1.05F, 0.9F),
                PartPose.offsetAndRotation(3.65F, 1.1F, 3.35F, -0.18F, 0.0F, 0.36F)
        );

        // Front chest Enchanted Fabric cross-strap, waist gem, and 45-degree Amulet of Vis clasp
        PartDefinition chest = root.addOrReplaceChild(
                "chest_clasp",
                CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-2.2F, 2.55F, -2.55F, 4.4F, 1.25F, 0.45F)
                        .texOffs(26, 34).addBox(-0.45F, 9.85F, -3.15F, 0.9F, 0.9F, 0.3F),
                PartPose.ZERO
        );

        chest.addOrReplaceChild(
                "chest_medallion",
                CubeListBuilder.create()
                        .texOffs(12, 34).addBox(-1.05F, -1.05F, -0.25F, 2.1F, 2.1F, 0.50F)
                        .texOffs(20, 34).addBox(-0.55F, -0.55F, -0.38F, 1.1F, 1.1F, 0.40F),
                PartPose.offsetAndRotation(0.0F, 3.18F, -2.72F, 0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float partialTick) {
        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;
        this.astrolabeRing.zRot = (time * 0.035F) % ((float) (Math.PI * 2.0));

        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
