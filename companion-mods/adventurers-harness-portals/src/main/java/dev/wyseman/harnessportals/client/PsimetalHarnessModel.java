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
 * 3D cyber-arcane CAD extras for the Tier 2 Psimetal Adventurer's Harness:
 * - Faceted glowing ice-cyan/periwinkle Psigem core in a Psimetal & carbon cage
 * - Slowly rotating geometric CAD Spell-Circle frame (square + inscribed 45-degree diamond)
 * - Twin flanking Extended CAD Capacitor cells (cyan left, violet-blue right)
 * - Twin sleek swept-back Psimetal stabilizer fins with glowing cyan leading rails
 * - Front Psimetal cross-strap and diamond Psigem chest telemetry emitter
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

    private static final float QUARTER_TURN_HALF = 0.7853982F;

    private final ModelPart root;
    private final ModelPart spellGridHalo;

    public PsimetalHarnessModel(ModelPart root) {
        this.root = root;
        this.spellGridHalo = root.getChild("spell_grid_halo");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Central Psigem CAD core & Psimetal containment brackets
        root.addOrReplaceChild(
                "psigem_core",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.65F, 3.30F, 4.15F, 3.3F, 0.75F, 1.95F)
                        .texOffs(0, 4).addBox(-1.65F, 7.45F, 4.15F, 3.3F, 0.75F, 1.95F)
                        .texOffs(12, 0).addBox(-1.80F, 3.95F, 4.70F, 0.55F, 3.60F, 0.80F)
                        .texOffs(16, 0).addBox(1.25F, 3.95F, 4.70F, 0.55F, 3.60F, 0.80F)
                        .texOffs(20, 0).addBox(-1.10F, 4.55F, 4.55F, 2.2F, 2.40F, 1.40F)
                        .texOffs(29, 0).addBox(-0.65F, 4.00F, 4.75F, 1.3F, 3.50F, 1.05F),
                PartPose.ZERO
        );

        // Slowly rotating Psi Spell-Circle geometric halo (square + 45-degree diamond)
        PartDefinition halo = root.addOrReplaceChild(
                "spell_grid_halo",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-4.35F, -4.55F, -0.24F, 8.7F, 0.45F, 0.48F)
                        .texOffs(0, 12).addBox(-4.35F, 4.10F, -0.24F, 8.7F, 0.45F, 0.48F)
                        .texOffs(20, 10).addBox(-4.55F, -4.10F, -0.24F, 0.45F, 8.2F, 0.48F)
                        .texOffs(23, 10).addBox(4.10F, -4.10F, -0.24F, 0.45F, 8.2F, 0.48F)
                        // Cardinal emitter brackets
                        .texOffs(26, 10).addBox(-0.55F, -4.85F, -0.38F, 1.1F, 1.05F, 0.76F)
                        .texOffs(26, 10).addBox(-0.55F, 3.80F, -0.38F, 1.1F, 1.05F, 0.76F)
                        .texOffs(26, 10).addBox(-4.85F, -0.55F, -0.38F, 1.05F, 1.1F, 0.76F)
                        .texOffs(26, 10).addBox(3.80F, -0.55F, -0.38F, 1.05F, 1.1F, 0.76F)
                        // Cardinal glowing Psigem nodes
                        .texOffs(31, 10).addBox(-0.28F, -4.60F, -0.45F, 0.56F, 0.56F, 0.90F)
                        .texOffs(31, 10).addBox(-0.28F, 4.04F, -0.45F, 0.56F, 0.56F, 0.90F)
                        .texOffs(35, 10).addBox(-4.60F, -0.28F, -0.45F, 0.56F, 0.56F, 0.90F)
                        .texOffs(35, 10).addBox(4.04F, -0.28F, -0.45F, 0.56F, 0.56F, 0.90F),
                PartPose.offset(0.0F, 5.75F, 5.20F)
        );

        halo.addOrReplaceChild(
                "halo_diamond",
                CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-3.55F, -3.75F, -0.20F, 7.1F, 0.38F, 0.40F)
                        .texOffs(0, 16).addBox(-3.55F, 3.37F, -0.20F, 7.1F, 0.38F, 0.40F)
                        .texOffs(40, 10).addBox(-3.75F, -3.37F, -0.20F, 0.38F, 6.74F, 0.40F)
                        .texOffs(43, 10).addBox(3.37F, -3.37F, -0.20F, 0.38F, 6.74F, 0.40F),
                PartPose.rotation(0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        // Twin flanking Extended CAD Capacitor cells
        root.addOrReplaceChild(
                "capacitor_pods",
                CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.85F, 4.40F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(0, 23).addBox(-4.85F, 6.65F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(8, 20).addBox(-4.65F, 4.85F, 2.70F, 0.9F, 1.80F, 0.9F)
                        .texOffs(0, 20).addBox(3.55F, 4.40F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(0, 23).addBox(3.55F, 6.65F, 2.50F, 1.3F, 0.45F, 1.3F)
                        .texOffs(14, 20).addBox(3.75F, 4.85F, 2.70F, 0.9F, 1.80F, 0.9F),
                PartPose.ZERO
        );

        // Twin sleek swept-back Psimetal vector stabilizer fins
        root.addOrReplaceChild(
                "vector_fin_left",
                CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-0.65F, -0.55F, -0.80F, 1.3F, 0.75F, 1.60F)
                        .texOffs(8, 28).addBox(-0.42F, -3.20F, -0.65F, 0.84F, 2.70F, 1.35F)
                        .texOffs(14, 28).addBox(-0.55F, -3.70F, -0.55F, 1.10F, 0.55F, 1.15F)
                        .texOffs(20, 28).addBox(-0.32F, -4.65F, -0.35F, 0.64F, 1.05F, 0.75F),
                PartPose.offsetAndRotation(-3.65F, 1.10F, 3.35F, -0.22F, 0.0F, -0.42F)
        );

        root.addOrReplaceChild(
                "vector_fin_right",
                CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-0.65F, -0.55F, -0.80F, 1.3F, 0.75F, 1.60F)
                        .texOffs(8, 28).addBox(-0.42F, -3.20F, -0.65F, 0.84F, 2.70F, 1.35F)
                        .texOffs(14, 28).addBox(-0.55F, -3.70F, -0.55F, 1.10F, 0.55F, 1.15F)
                        .texOffs(25, 28).addBox(-0.32F, -4.65F, -0.35F, 0.64F, 1.05F, 0.75F),
                PartPose.offsetAndRotation(3.65F, 1.10F, 3.35F, -0.22F, 0.0F, 0.42F)
        );

        // Front Psimetal cross-strap & rotated diamond Psigem telemetry emitter
        PartDefinition chest = root.addOrReplaceChild(
                "chest_emitter",
                CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-2.25F, 2.55F, -2.55F, 4.5F, 1.20F, 0.45F)
                        .texOffs(26, 36).addBox(-0.45F, 9.85F, -3.15F, 0.9F, 0.90F, 0.30F),
                PartPose.ZERO
        );

        chest.addOrReplaceChild(
                "chest_diamond",
                CubeListBuilder.create()
                        .texOffs(12, 36).addBox(-1.05F, -1.05F, -0.25F, 2.1F, 2.1F, 0.50F)
                        .texOffs(20, 36).addBox(-0.55F, -0.55F, -0.38F, 1.1F, 1.1F, 0.40F),
                PartPose.offsetAndRotation(0.0F, 3.15F, -2.72F, 0.0F, 0.0F, QUARTER_TURN_HALF)
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float partialTick) {
        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;
        this.spellGridHalo.zRot = (time * 0.032F) % ((float) (Math.PI * 2.0));

        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
