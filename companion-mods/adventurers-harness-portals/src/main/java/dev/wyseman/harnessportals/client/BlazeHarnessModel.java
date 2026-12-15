package dev.wyseman.harnessportals.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.wyseman.harnessportals.AdventurersHarnessPortals;
import dev.wyseman.harnessportals.BlazeHeat;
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
import net.minecraft.world.item.ItemStack;

/**
 * Create blaze-burner style back unit for the Blaze Burner Adventurer's Harness:
 * - Iron/brass burner cage (tank base, top ring, four posts, cross bars) with twin exhaust stacks
 * - A live blaze head inside the cage with four blaze rods orbiting it
 * - Chest heat gauge with a glowing bulb
 * Heat level drives the glow: cold = dark and still, kindled = orange and spinning,
 * superheated = blue-white flame and fast spin (like a superheated Blaze Burner).
 */
public final class BlazeHarnessModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "blaze_harness_extras"),
            "main"
    );

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/blaze_extras.png"
    );

    public static final ResourceLocation GLOW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AdventurersHarnessPortals.MOD_ID, "textures/models/harness/blaze_extras_glow.png"
    );

    private final ModelPart root;
    private final ModelPart rods;
    private final ModelPart head;

    public BlazeHarnessModel(ModelPart root) {
        this.root = root;
        this.rods = root.getChild("blaze_rods");
        this.head = root.getChild("blaze_head");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Burner cage, sits behind the back plate (z 3..8). UVs match textures/models/harness/blaze_extras.png.
        root.addOrReplaceChild(
                "burner_cage",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, 7.0F, 3.0F, 8.0F, 3.0F, 5.0F)
                        .texOffs(0, 9).addBox(-4.0F, 0.0F, 3.0F, 8.0F, 1.0F, 5.0F)
                        .texOffs(0, 16).addBox(-4.0F, 1.0F, 3.0F, 1.0F, 6.0F, 1.0F)
                        .texOffs(0, 16).addBox(3.0F, 1.0F, 3.0F, 1.0F, 6.0F, 1.0F)
                        .texOffs(0, 16).addBox(-4.0F, 1.0F, 7.0F, 1.0F, 6.0F, 1.0F)
                        .texOffs(0, 16).addBox(3.0F, 1.0F, 7.0F, 1.0F, 6.0F, 1.0F)
                        .texOffs(6, 16).addBox(-3.0F, 3.0F, 3.0F, 6.0F, 1.0F, 1.0F)
                        .texOffs(6, 16).addBox(-3.0F, 3.0F, 7.0F, 6.0F, 1.0F, 1.0F)
                        .texOffs(6, 19).addBox(-4.0F, 3.0F, 4.0F, 1.0F, 1.0F, 3.0F)
                        .texOffs(6, 19).addBox(3.0F, 3.0F, 4.0F, 1.0F, 1.0F, 3.0F)
                        .texOffs(44, 16).addBox(-3.0F, -3.0F, 4.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(44, 16).addBox(1.0F, -3.0F, 4.0F, 2.0F, 3.0F, 2.0F),
                PartPose.ZERO
        );

        // The blaze: head faces rearwards (+z), bobs slightly.
        root.addOrReplaceChild(
                "blaze_head",
                CubeListBuilder.create()
                        .texOffs(22, 16).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 3.0F, 5.5F)
        );

        // Four blaze rods orbiting the head.
        root.addOrReplaceChild(
                "blaze_rods",
                CubeListBuilder.create()
                        .texOffs(38, 16).addBox(1.6F, -2.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                        .texOffs(38, 16).addBox(-2.6F, -2.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                        .texOffs(38, 16).addBox(-0.5F, -2.0F, 1.6F, 1.0F, 4.0F, 1.0F)
                        .texOffs(38, 16).addBox(-0.5F, -2.0F, -2.6F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, 3.0F, 5.5F)
        );

        // Chest heat gauge.
        root.addOrReplaceChild(
                "heat_gauge",
                CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.0F, 1.0F, -3.0F, 6.0F, 2.0F, 1.0F)
                        .texOffs(16, 24).addBox(-1.0F, 1.5F, -4.0F, 2.0F, 1.0F, 1.0F),
                PartPose.ZERO
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            LivingEntity entity,
            ItemStack harness,
            float partialTick
    ) {
        BlazeHeat.Level level = BlazeHeat.levelOf(harness);
        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;

        float spin = switch (level) {
            case SUPERHEATED -> 0.34F;
            case KINDLED -> 0.14F;
            case COLD -> 0.0F;
        };
        this.rods.yRot = time * spin;
        this.head.yRot = level == BlazeHeat.Level.COLD ? 0.0F : Mth.sin(time * 0.08F) * 0.25F;
        this.head.y = 3.0F + (level == BlazeHeat.Level.COLD ? 0.0F : Mth.sin(time * 0.12F) * 0.35F);

        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        if (level == BlazeHeat.Level.COLD) {
            return;
        }
        float flicker = 0.85F + 0.15F * Mth.sin(time * 0.31F) * Mth.sin(time * 0.17F + 1.0F);
        int color = level == BlazeHeat.Level.SUPERHEATED
                ? FastColor.ARGB32.colorFromFloat(1.0F, 0.45F * flicker, 0.80F * flicker, 1.0F * flicker)
                : FastColor.ARGB32.colorFromFloat(1.0F, 1.0F * flicker, 0.55F * flicker, 0.12F * flicker);
        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
    }
}
