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
 * Create blaze-burner back unit for the Blaze Burner Adventurer's Harness.
 * <p>
 * GENERATED CUBE LAYER: edit tools/blaze-model/spec.py and run tools/blaze-model/gen_blaze.py, not this file's
 * createBodyLayer. Hand-written part: the animation and heat-state rendering in {@link #render}.
 * <ul>
 *   <li>Andesite casing tank with brass bands and rivets, iron cage with heat veins, exhaust stacks and fuel hopper</li>
 *   <li>Spinning brass gear trains on both flanks, copper pipes, leather rig with a brass chest plate and a
 *       pressure dial whose needle follows the heat level</li>
 *   <li>A blaze head with a readable face above two counter-rotating rod rings and a pulsing flame core;
 *       the rods sit below the head so they never cover the face</li>
 *   <li>Heat states: cold = ash-black blaze, smoke puffs, no glow; kindled = orange flame, embers;
 *       superheated = blue "seething" flame, fast spin, more embers</li>
 * </ul>
 */
public final class BlazeHarnessModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "blaze_harness_extras"),
            "main"
    );

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "textures/models/harness/" + name + ".png");
    }

    public static final ResourceLocation TEXTURE = tex("blaze_extras");
    public static final ResourceLocation TEXTURE_COLD = tex("blaze_extras_cold");
    public static final ResourceLocation TEXTURE_SEETHING = tex("blaze_extras_seething");
    public static final ResourceLocation GLOW_TEXTURE = tex("blaze_extras_glow");

    public static final ResourceLocation SMOKE_TEXTURE = tex("blaze_smoke");

    private final ModelPart root;
    private final ModelPart baseGroup;
    private final ModelPart hotGroup;
    private final ModelPart smokeGroup;
    private final ModelPart cogLBig, cogLSmall, cogRBig, cogRSmall, needle;
    private final ModelPart head, rodsA, rodsB, flame;
    private final ModelPart[] smoke = new ModelPart[6];
    private final ModelPart[] embers = new ModelPart[6];

    public BlazeHarnessModel(ModelPart root) {
        this.root = root;
        this.baseGroup = root.getChild("base_group");
        this.hotGroup = root.getChild("hot_group");
        this.smokeGroup = root.getChild("smoke_group");
        ModelPart unit = baseGroup.getChild("unit_scale").getChild("unit_inner");
        ModelPart hotInner = hotGroup.getChild("hot_scale").getChild("hot_inner");
        this.cogLBig = unit.getChild("cog_l_big");
        this.cogLSmall = unit.getChild("cog_l_small");
        this.cogRBig = unit.getChild("cog_r_big");
        this.cogRSmall = unit.getChild("cog_r_small");
        this.needle = baseGroup.getChild("needle");
        this.head = hotInner.getChild("head");
        this.rodsA = hotInner.getChild("rods_a");
        this.rodsB = hotInner.getChild("rods_b");
        this.flame = hotInner.getChild("flame");
        for (int i = 0; i < smoke.length; i++) smoke[i] = smokeGroup.getChild("smoke" + i);
        for (int i = 0; i < embers.length; i++) embers[i] = hotInner.getChild("ember" + i);
    }

    /** Pivot (model px) and factor of the uniform scale applied to the back unit and the blaze. */
    private static final float[] UNIT_PIVOT = {0.0F, 2.5F, 5.9F};
    public static final float UNIT_SCALE = 1.25F;
    /** Angle (model plane) from each drive wheel's centre to its driven wheel's centre. */
    private static final float PHI_L = (float) Math.atan2(5.65 - 9.5, -5.92 + 4.0);
    private static final float PHI_R = (float) Math.atan2(5.65 - 9.5, 5.92 - 4.0);

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition baseGroup = root.addOrReplaceChild("base_group", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition hotGroup = root.addOrReplaceChild("hot_group", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition smokeGroup = root.addOrReplaceChild("smoke_group", CubeListBuilder.create(), PartPose.ZERO);
        // back unit + blaze are scaled up about a pivot; the front rig stays unscaled against the torso
        PartDefinition unitScale = baseGroup.addOrReplaceChild("unit_scale", CubeListBuilder.create(),
                PartPose.offset(UNIT_PIVOT[0], UNIT_PIVOT[1], UNIT_PIVOT[2]));
        PartDefinition unitInner = unitScale.addOrReplaceChild("unit_inner", CubeListBuilder.create(),
                PartPose.offset(-UNIT_PIVOT[0], -UNIT_PIVOT[1], -UNIT_PIVOT[2]));
        PartDefinition hotScale = hotGroup.addOrReplaceChild("hot_scale", CubeListBuilder.create(),
                PartPose.offset(UNIT_PIVOT[0], UNIT_PIVOT[1], UNIT_PIVOT[2]));
        PartDefinition hotInner = hotScale.addOrReplaceChild("hot_inner", CubeListBuilder.create(),
                PartPose.offset(-UNIT_PIVOT[0], -UNIT_PIVOT[1], -UNIT_PIVOT[2]));

//@@LAYER@@
        return LayerDefinition.create(mesh, 128, 64);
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
        boolean lit = level != BlazeHeat.Level.COLD;
        boolean hot = level == BlazeHeat.Level.SUPERHEATED;
        float time = entity != null ? (entity.tickCount + partialTick) : 0.0F;
        // desynchronise multiple wearers
        if (entity != null) time += (entity.getId() * 37) % 200;

        this.root.getChild("base_group").getChild("unit_scale").xScale = UNIT_SCALE;
        this.root.getChild("base_group").getChild("unit_scale").yScale = UNIT_SCALE;
        this.root.getChild("base_group").getChild("unit_scale").zScale = UNIT_SCALE;
        this.hotGroup.getChild("hot_scale").xScale = UNIT_SCALE;
        this.hotGroup.getChild("hot_scale").yScale = UNIT_SCALE;
        this.hotGroup.getChild("hot_scale").zScale = UNIT_SCALE;

        // 16-tooth drive wheel meshes with the 8-tooth wheel (2:1, opposite sense); phases keep teeth in the gaps
        float gearSpeed = hot ? 0.20F : lit ? 0.08F : 0.012F;
        float th = time * gearSpeed;
        this.cogLBig.zRot = PHI_L + th;
        this.cogLSmall.zRot = PHI_L + Mth.PI + Mth.PI / 8.0F - 2.0F * th;
        this.cogRBig.zRot = PHI_R - th;
        this.cogRSmall.zRot = PHI_R + Mth.PI + Mth.PI / 8.0F + 2.0F * th;

        float rodSpeed = hot ? 0.38F : lit ? 0.16F : 0.02F;
        this.rodsA.yRot = time * rodSpeed;
        this.rodsB.yRot = -time * rodSpeed * 1.35F;
        this.rodsA.y = 6.5F + (lit ? Mth.sin(time * 0.11F) * 0.25F : 0.0F);
        this.rodsB.y = 6.0F + (lit ? Mth.sin(time * 0.13F + 1.7F) * 0.3F : 0.0F);

        this.head.yRot = lit ? Mth.sin(time * 0.07F) * 0.30F : 0.0F;
        this.head.xRot = lit ? Mth.sin(time * 0.05F + 0.8F) * 0.06F : 0.22F;
        this.head.y = 2.75F + (lit ? Mth.sin(time * 0.12F) * 0.35F : 0.5F);

        this.flame.visible = lit;
        if (lit) {
            float pulse = 0.9F + 0.3F * Mth.sin(time * (hot ? 0.55F : 0.33F)) * Mth.sin(time * 0.21F + 0.5F);
            this.flame.yScale = pulse * (hot ? 1.25F : 1.0F);
            this.flame.xScale = 0.9F + 0.15F * Mth.sin(time * 0.41F);
            this.flame.zScale = this.flame.xScale;
            this.flame.yRot = time * 0.2F;
        }

        this.needle.zRot = level == BlazeHeat.Level.COLD ? -1.05F
                : hot ? 1.0F + Mth.sin(time * 0.9F) * 0.04F : Mth.sin(time * 0.3F) * 0.05F;

        // smoke: translucent puffs that rise from the stacks, grow and fade (rendered per puff in pass 4)
        // stack centres in world model px (scaled unit): x = pivot + 1.25 * (+-2 - 0)
        for (int i = 0; i < smoke.length; i++) {
            float t = (time * (lit ? 0.018F : 0.011F) + i / (float) smoke.length) % 1.0F;
            float side = (i % 2 == 0) ? -2.5F : 2.5F;
            smoke[i].x = side + Mth.sin(time * 0.05F + i * 1.7F) * (0.3F + t * 1.4F);
            smoke[i].y = -5.2F - t * 9.0F;
            smoke[i].z = 5.4F + Mth.cos(time * 0.04F + i * 2.1F) * 0.8F * t;
            float s = (lit ? 0.7F : 1.0F) + t * 1.6F;
            smoke[i].xScale = s; smoke[i].yScale = s; smoke[i].zScale = s;
            smoke[i].xRot = t * 2.0F + i; smoke[i].yRot = t * 3.0F + i * 0.7F;
        }
        // embers spiral up around the cage
        int emberCount = hot ? embers.length : 3;
        for (int i = 0; i < embers.length; i++) {
            embers[i].visible = lit && i < emberCount;
            float t = (time * (hot ? 0.035F : 0.02F) + i / (float) embers.length) % 1.0F;
            float ang = time * 0.06F + i * 1.9F;
            embers[i].x = Mth.sin(ang) * (1.8F + t * 1.2F);
            embers[i].z = 5.5F + Mth.cos(ang) * (1.8F + t * 1.2F);
            embers[i].y = 8.0F - t * 11.0F;
            float s = 1.0F - t * 0.7F;
            embers[i].xScale = s; embers[i].yScale = s; embers[i].zScale = s;
        }

        // pass 1: casing, gears, rig (normal texture)
        this.smokeGroup.visible = false;
        this.baseGroup.visible = true;
        this.hotGroup.visible = false;
        VertexConsumer base = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        this.root.render(poseStack, base, packedLight, OverlayTexture.NO_OVERLAY);

        // pass 2: the blaze, with the palette of the current heat level
        this.baseGroup.visible = false;
        this.hotGroup.visible = true;
        ResourceLocation hotTexture = hot ? TEXTURE_SEETHING : lit ? TEXTURE : TEXTURE_COLD;
        VertexConsumer hotBuf = buffer.getBuffer(RenderType.entityCutoutNoCull(hotTexture));
        int hotLight = lit ? LightTexture.FULL_BRIGHT : packedLight;
        this.root.render(poseStack, hotBuf, hotLight, OverlayTexture.NO_OVERLAY);

        // pass 3: emissive glow, tinted by heat (readable face: glow keeps eyes bright, rest soft)
        if (lit) {
            this.baseGroup.visible = true;
            float flicker = 0.88F + 0.12F * Mth.sin(time * 0.31F) * Mth.sin(time * 0.17F + 1.0F);
            float k = hot ? 0.75F : 0.6F;
            int color = hot
                    ? FastColor.ARGB32.colorFromFloat(1.0F, 0.55F * flicker * k, 0.85F * flicker * k, 1.0F * flicker * k)
                    : FastColor.ARGB32.colorFromFloat(1.0F, 1.0F * flicker * k, 0.55F * flicker * k, 0.14F * flicker * k);
            VertexConsumer glow = buffer.getBuffer(RenderType.eyes(GLOW_TEXTURE));
            this.root.render(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        }
        // pass 4: smoke puffs, faint grey translucent (none while superheated), each fading with its age
        if (!hot) {
            this.baseGroup.visible = false;
            this.hotGroup.visible = false;
            this.smokeGroup.visible = true;
            VertexConsumer sm = buffer.getBuffer(RenderType.entityTranslucent(SMOKE_TEXTURE));
            for (int i = 0; i < smoke.length; i++) {
                if (!lit || i < 3) {
                    float t = (time * (lit ? 0.018F : 0.011F) + i / (float) smoke.length) % 1.0F;
                    float fade = Mth.clamp(Math.min(t * 6.0F, (1.0F - t) * 1.6F), 0.0F, 1.0F) * (lit ? 0.45F : 0.7F);
                    for (int j = 0; j < smoke.length; j++) smoke[j].visible = j == i;
                    this.root.render(poseStack, sm, packedLight, OverlayTexture.NO_OVERLAY,
                            FastColor.ARGB32.colorFromFloat(fade, 1.0F, 1.0F, 1.0F));
                }
            }
            for (ModelPart p : smoke) p.visible = true;
        }
        this.smokeGroup.visible = false;
        this.baseGroup.visible = true;
        this.hotGroup.visible = true;
    }
}
