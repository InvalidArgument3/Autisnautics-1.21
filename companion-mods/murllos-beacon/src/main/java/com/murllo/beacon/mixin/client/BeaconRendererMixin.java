package com.murllo.beacon.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.client.BeaconBeamRenderHelper;
import com.murllo.beacon.client.BeaconClientConfig;
import com.murllo.beacon.client.BeaconRenderTypes;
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

import java.util.Arrays;
import java.util.List;

@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererMixin {
    @Unique
    private float[] murllo$spanStart = new float[16];
    @Unique
    private float[] murllo$spanEnd = new float[16];
    @Unique
    private int[] murllo$spanColor = new int[16];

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
        if (entry != null) maxBeamHeight = entry.optics().clipBeam(maxBeamHeight);
        BeaconHooks.ClientBeaconTransform tx = level != null
            ? ClientBeaconBeams.resolveTransform(level, pos, entry, partialTick)
            : new BeaconHooks.ClientBeaconTransform(new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), new Vec3(0.0, 1.0, 0.0), false);

        Vec3 camPos = minecraft.gameRenderer.getMainCamera().getPosition();
        double toCamX = camPos.x - tx.worldBase().x;
        double toCamY = camPos.y - tx.worldBase().y;
        double toCamZ = camPos.z - tx.worldBase().z;
        double horizDist = Math.hypot(toCamX, toCamZ);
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
        float visibilityAlpha = entry != null
            ? ClientBeaconBeams.getVisibilityAlpha(horizDist, vanillaViewDist, entry.radius())
            : (level != null ? ClientBeaconBeams.getVisibilityAlpha(level, pos, horizDist, vanillaViewDist) : 1.0f);
        if (visibilityAlpha <= 0.005f) {
            return;
        }

        if (level != null) {
            ClientBeaconBeams.markRenderedThisFrame(level, pos);
        }

        boolean pulseActive = config.pausedPulseEnabled
            && (entry != null ? entry.paused() : (level != null && ClientBeaconBeams.isPaused(level, pos)));
        double worldTimeSec = level != null ? ((double) gameTime + (double) partialTick) / 20.0 : 0.0;
        double pulsePeriod = config.pausedPulseIntervalSeconds;

        float depthFar = minecraft.gameRenderer.getDepthFar();
        int verticalSpan = Math.max(2048, (int) Math.ceil((double) depthFar * 1.25));
        Vec3 upVec = tx.upVector();
        double upLenSq = upVec.lengthSqr();
        double upX = 0.0, upY = 1.0, upZ = 0.0;
        if (upLenSq > 1.0e-6) {
            double inv = 1.0 / Math.sqrt(upLenSq);
            upX = upVec.x * inv;
            upY = upVec.y * inv;
            upZ = upVec.z * inv;
        }
        double camAlongBeam = toCamX * upX + toCamY * upY + toCamZ * upZ;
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

        // Collect all visible spans first so all opaque cores batch before all translucent glows.
        int spanCount = 0;
        int beamStart = 0;
        int sectionCount = sections.size();
        for (int i = 0; i < sectionCount && (double) beamStart < maxBeamHeight; i++) {
            BeaconBlockEntity.BeaconBeamSection section = sections.get(i);
            boolean isLast = i == sectionCount - 1;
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
            if (segEnd - segStart <= 0.01) {
                continue;
            }
            int col = section.getColor();
            if (pulseActive) {
                List<double[]> visible = BeaconBeamKinematics.getVisibleIntervals(segStart, segEnd, worldTimeSec, pulsePeriod);
                for (int v = 0; v < visible.size(); v++) {
                    double[] span = visible.get(v);
                    if (span[1] - span[0] <= 0.01) continue;
                    spanCount = murllo$pushSpan(spanCount, (float) span[0], (float) span[1], col);
                }
            } else {
                spanCount = murllo$pushSpan(spanCount, (float) segStart, (float) segEnd, col);
            }
        }
        if (spanCount == 0) {
            return;
        }

        float animTime = (float) Math.floorMod(gameTime, 40) + partialTick;
        PoseStack.Pose pose = poseStack.last();
        boolean coreTranslucent = visibilityAlpha < 0.995f;

        VertexConsumer coreBuf = bufferSource.getBuffer(coreTranslucent ? BeaconRenderTypes.TRANSLUCENT : BeaconRenderTypes.OPAQUE);
        for (int i = 0; i < spanCount; i++) {
            float y0 = this.murllo$spanStart[i];
            float y1 = this.murllo$spanEnd[i];
            BeaconBeamRenderHelper.renderBeamCore(
                pose, coreBuf, animTime, 1.0f, y0, y1, y1 - y0,
                this.murllo$spanColor[i], solidRadius, visibilityAlpha
            );
        }

        VertexConsumer glowBuf = coreTranslucent ? coreBuf : bufferSource.getBuffer(BeaconRenderTypes.TRANSLUCENT);
        for (int i = 0; i < spanCount; i++) {
            float y0 = this.murllo$spanStart[i];
            float y1 = this.murllo$spanEnd[i];
            BeaconBeamRenderHelper.renderBeamGlow(
                pose, glowBuf, animTime, 1.0f, y0, y1, y1 - y0,
                this.murllo$spanColor[i], glowRadius, visibilityAlpha
            );
        }
    }

    @Unique
    private int murllo$pushSpan(int count, float start, float end, int color) {
        if (count >= this.murllo$spanStart.length) {
            int nextLen = this.murllo$spanStart.length * 2;
            this.murllo$spanStart = Arrays.copyOf(this.murllo$spanStart, nextLen);
            this.murllo$spanEnd = Arrays.copyOf(this.murllo$spanEnd, nextLen);
            this.murllo$spanColor = Arrays.copyOf(this.murllo$spanColor, nextLen);
        }
        this.murllo$spanStart[count] = start;
        this.murllo$spanEnd[count] = end;
        this.murllo$spanColor[count] = color;
        return count + 1;
    }
}
