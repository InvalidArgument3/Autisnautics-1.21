package com.murllo.beacon.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.client.BeaconBeamRenderHelper;
import com.murllo.beacon.client.BeaconClientConfig;
import com.murllo.beacon.client.ClientBeaconBeams;
import com.murllo.beacon.compat.IrisCompat;
import com.murllo.beacon.compat.VoxyCompat;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererMixin {
    @Inject(
        method = "render(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void murllo$renderUnlimitedHeight(
        BeaconBlockEntity blockEntity,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        int packedLight,
        int packedOverlay,
        CallbackInfo ci
    ) {
        ci.cancel();
        if (IrisCompat.isShadowPassActive()) {
            return;
        }
        List<BeaconBlockEntity.BeaconBeamSection> sections = blockEntity.getBeamSections();
        if (sections.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = blockEntity.getLevel() instanceof ClientLevel cl ? cl : minecraft.level;
        BlockPos pos = blockEntity.getBlockPos();
        long gameTime = level != null ? level.getGameTime() : 0L;

        double maxBeamHeight = level != null
            ? ClientBeaconBeams.getCurrentBeamHeight(level, pos, partialTick)
            : Double.POSITIVE_INFINITY;
        if (maxBeamHeight <= 0.0) {
            return;
        }

        SyncBeaconBeamsPayload.BeamEntry entry = level != null ? ClientBeaconBeams.getEntry(level, pos) : null;
        BeaconHooks.ClientBeaconTransform tx = level != null
            ? ClientBeaconBeams.resolveTransform(level, pos, entry, partialTick)
            : new BeaconHooks.ClientBeaconTransform(new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), new Vec3(0.0, 1.0, 0.0), false);

        Vec3 camPos = minecraft.gameRenderer.getMainCamera().getPosition();
        Vec3 toCam = camPos.subtract(tx.worldBase());
        double horizDist = Math.hypot(toCam.x, toCam.z);
        double vanillaViewDist = (double) minecraft.options.getEffectiveRenderDistance() * 16.0;
        BeaconClientConfig config = BeaconClientConfig.get();
        // When a shaderpack (e.g. Complementary) is active WITHOUT Voxy, shader border fog dissolves
        // beacon geometry near/beyond `far` (= vanillaViewDist). Hand off far local beacons to
        // LevelRendererMixin's perspective-projected distant beam pass so they stay visible!
        if (config.isLongRangeEnabled()
            && IrisCompat.isShaderPackActive()
            && !VoxyCompat.isVoxyRenderingActive()
            && horizDist > vanillaViewDist * 0.74) {
            return;
        }
        float visibilityAlpha = level != null
            ? ClientBeaconBeams.getVisibilityAlpha(level, pos, horizDist, vanillaViewDist)
            : 1.0f;
        if (visibilityAlpha <= 0.005f) {
            return;
        }

        if (level != null) {
            ClientBeaconBeams.markRenderedThisFrame(level, pos);
        }

        boolean pulseActive = level != null && config.pausedPulseEnabled && ClientBeaconBeams.isPaused(level, pos);
        double worldTimeSec = level != null ? ((double) gameTime + (double) partialTick) / 20.0 : 0.0;
        double pulsePeriod = config.pausedPulseIntervalSeconds;

        float depthFar = minecraft.gameRenderer.getDepthFar();
        int verticalSpan = Math.max(2048, (int) Math.ceil((double) depthFar * 1.25));
        Vec3 up = tx.upVector().lengthSqr() > 1.0E-6 ? tx.upVector().normalize() : new Vec3(0.0, 1.0, 0.0);
        double camAlongBeam = toCam.dot(up);
        boolean longRange = config.isLongRangeEnabled();
        double localUpperCut = Math.min(384.0, Math.max(192.0, (double) depthFar * 0.5));
        int upperCap = longRange
            ? Math.max(16, (int) Math.ceil(camAlongBeam + localUpperCut))
            : Math.max(16, (int) Math.ceil(camAlongBeam) + verticalSpan);

        float beamRadiusScale = (minecraft.player != null && minecraft.player.isScoping())
            ? 1.0f
            : Math.max(1.0f, (float) (horizDist / 96.0));
        float solidRadius = 0.2f * beamRadiusScale;
        float glowRadius = 0.25f * beamRadiusScale;

        int beamStart = 0;
        for (int i = 0; i < sections.size() && (double) beamStart < maxBeamHeight; i++) {
            BeaconBlockEntity.BeaconBeamSection section = sections.get(i);
            boolean isLast = i == sections.size() - 1;
            double segStart;
            double segEnd;
            if (!isLast) {
                segStart = beamStart;
                segEnd = Math.min(maxBeamHeight, (double) (beamStart + section.getHeight()));
                beamStart += section.getHeight();
            } else {
                int startY = beamStart;
                double belowCam = camAlongBeam - (double) verticalSpan;
                if (belowCam > (double) beamStart) {
                    int shift = (int) Math.floor((belowCam - (double) beamStart) / 128.0) * 128;
                    startY = beamStart + shift;
                }
                int endY = Math.max(startY + 1, upperCap);
                segStart = startY;
                segEnd = Double.isInfinite(maxBeamHeight) ? (double) endY : Math.min(maxBeamHeight, (double) endY);
            }
            if (segEnd <= segStart) {
                continue;
            }
            if (pulseActive) {
                List<double[]> visible = BeaconBeamKinematics.getVisibleIntervals(segStart, segEnd, worldTimeSec, pulsePeriod);
                for (double[] span : visible) {
                    murllo$renderSpan(poseStack, bufferSource, partialTick, gameTime, span[0], span[1], section.getColor(), solidRadius, glowRadius, visibilityAlpha);
                }
            } else {
                murllo$renderSpan(poseStack, bufferSource, partialTick, gameTime, segStart, segEnd, section.getColor(), solidRadius, glowRadius, visibilityAlpha);
            }
        }
    }

    @Unique
    private static void murllo$renderSpan(
        PoseStack poseStack, MultiBufferSource bufferSource, float partialTick, long gameTime,
        double startY, double endY, int color, float solidRadius, float glowRadius, float visibilityAlpha
    ) {
        double exactHeight = endY - startY;
        if (exactHeight <= 0.01) {
            return;
        }
        int intHeight = Math.max(1, (int) Math.ceil(exactHeight));
        float scaleY = (float) (exactHeight / (double) intHeight);
        poseStack.pushPose();
        poseStack.translate(0.0, startY, 0.0);
        if (Math.abs(scaleY - 1.0f) > 1.0E-4f) {
            poseStack.scale(1.0f, scaleY, 1.0f);
        }
        BeaconBeamRenderHelper.renderBeaconBeam(
            poseStack, bufferSource, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0f,
            gameTime, 0, intHeight, color, solidRadius, glowRadius, visibilityAlpha
        );
        poseStack.popPose();
    }
}
