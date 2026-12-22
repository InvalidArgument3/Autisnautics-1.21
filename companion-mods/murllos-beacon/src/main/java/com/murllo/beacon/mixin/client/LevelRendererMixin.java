package com.murllo.beacon.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.client.BeaconBeamRenderHelper;
import com.murllo.beacon.client.BeaconClientConfig;
import com.murllo.beacon.client.BeaconCloudRenderer;
import com.murllo.beacon.client.BeaconLinkRenderer;
import com.murllo.beacon.client.ClientBeaconBeams;
import com.murllo.beacon.compat.IrisCompat;
import com.murllo.beacon.compat.VoxyCompat;
import com.murllo.beacon.network.SyncBeaconBeamsPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Nullable
    private ClientLevel level;

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void murllo$beginFrame(
        DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
        GameRenderer gameRenderer, LightTexture lightTexture,
        Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci
    ) {
        if (this.level != null && !IrisCompat.isShadowPassActive()) {
            ClientBeaconBeams.beginFrame(this.level);
        }
    }

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;checkPoseStack(Lcom/mojang/blaze3d/vertex/PoseStack;)V",
            ordinal = 1
        )
    )
    private void murllo$renderDistantBeaconBeams(
        DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
        GameRenderer gameRenderer, LightTexture lightTexture,
        Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci
    ) {
        if (IrisCompat.isShadowPassActive()) {
            return;
        }
        ClientLevel activeLevel = this.level;
        if (activeLevel == null) {
            return;
        }
        List<SyncBeaconBeamsPayload.BeamEntry> beams = ClientBeaconBeams.getBeamsFor(activeLevel);
        List<ClientBeaconBeams.DyingBeam> dyingBeams = ClientBeaconBeams.getDyingBeamsFor(activeLevel);
        if (beams.isEmpty() && dyingBeams.isEmpty()) {
            return;
        }

        BeaconClientConfig config = BeaconClientConfig.get();
        boolean longRangeEnabled = config.isLongRangeEnabled();
        boolean cloudsEnabled = config.orbitingCloudsEnabled;
        boolean linksEnabled = config.interBeaconLinksEnabled && beams.size() >= 2;
        if (!longRangeEnabled && !cloudsEnabled && !linksEnabled && dyingBeams.isEmpty()) {
            return;
        }

        float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(false);
        Vec3 cameraPos = camera.getPosition();
        double camX = cameraPos.x;
        double camY = cameraPos.y;
        double camZ = cameraPos.z;
        float depthFar = gameRenderer.getDepthFar();
        int loadedRadius = this.minecraft.options.getEffectiveRenderDistance() * 16;

        // Complementary Shaders' DoBorderFog dissolves beacon beams outside `renderDistance`:
        // - When Voxy is ON, Complementary uses vxRenderDistance * 16 - 256 (~3840+ blocks).
        // - When shaders are ON and Voxy is OFF, Complementary uses vanilla `far` (loadedRadius).
        // Cap the sky-shell distance inside DoBorderFog so distant beams, clouds, and links stay crisp!
        boolean shadersOn = IrisCompat.isShaderPackActive();
        boolean voxyOn = VoxyCompat.isVoxyRenderingActive();
        float effectiveFar = (shadersOn && !voxyOn)
            ? Math.min(depthFar, Math.max(64.0f, (float) loadedRadius * 0.88f))
            : depthFar;

        double minBehindTerrain = (double) loadedRadius * 1.45 + 16.0;
        double maxRenderDist;
        if (shadersOn && !voxyOn) {
            maxRenderDist = Math.min((double) effectiveFar * 0.84, Math.max(48.0, (double) loadedRadius * 0.74));
        } else if (voxyOn) {
            double voxyDist = VoxyCompat.getVoxyRenderDistanceBlocks();
            double desired = Math.max(minBehindTerrain, Math.min(voxyDist * 0.5, (double) effectiveFar * 0.68));
            maxRenderDist = Math.min((double) effectiveFar * 0.68, Math.max(128.0, desired));
        } else {
            maxRenderDist = Math.min((double) effectiveFar * 0.6, Math.max(128.0, minBehindTerrain));
            maxRenderDist = Math.min(maxRenderDist, Math.max(64.0, (double) effectiveFar - 32.0));
        }

        int verticalSpan = Math.max(2048, (int) Math.ceil((double) effectiveFar * 1.25));
        long gameTime = activeLevel.getGameTime();
        float animationTime = (float) Math.floorMod(gameTime, 40) + partialTicks;
        double worldTimeSec = ((double) gameTime + (double) partialTicks) / 20.0;
        LocalPlayer player = this.minecraft.player;
        boolean scoping = player != null && player.isScoping();
        double thicknessDivisor = config.getDistanceDivisor(scoping);
        double localUpperCut = Math.min(384.0, Math.max(192.0, (double) depthFar * 0.5));
        boolean pulseEnabled = config.pausedPulseEnabled;
        double pulsePeriod = config.pausedPulseIntervalSeconds;

        PoseStack poseStack = new PoseStack();
        MultiBufferSource.BufferSource bufferSource = this.renderBuffers.bufferSource();

        for (SyncBeaconBeamsPayload.BeamEntry beam : beams) {
            double rawElapsed = ClientBeaconBeams.getElapsedTicks(activeLevel, beam.pos(), partialTicks);
            double elapsedTicks = Double.isInfinite(rawElapsed) ? rawElapsed : Math.max(0.0, rawElapsed);
            boolean localRendered = ClientBeaconBeams.wasRenderedThisFrame(activeLevel, beam.pos());
            BeaconHooks.ClientBeaconTransform tx = ClientBeaconBeams.resolveTransform(activeLevel, beam.pos(), beam, partialTicks);
            murllo$renderEntry(
                poseStack, bufferSource, beam, tx, elapsedTicks, -1.0, localRendered,
                longRangeEnabled, cloudsEnabled, pulseEnabled && beam.paused(), pulsePeriod,
                camX, camY, camZ, effectiveFar, loadedRadius, maxRenderDist, verticalSpan,
                partialTicks, gameTime, animationTime, worldTimeSec, scoping, thicknessDivisor, localUpperCut
            );
        }

        for (ClientBeaconBeams.DyingBeam dying : dyingBeams) {
            double deathElapsedTicks = Math.max(0.0, (double) (gameTime - dying.deathStartTick()) + (double) partialTicks);
            BeaconHooks.ClientBeaconTransform tx = ClientBeaconBeams.resolveTransform(activeLevel, dying.entry().pos(), dying.entry(), partialTicks);
            murllo$renderEntry(
                poseStack, bufferSource, dying.entry(), tx, dying.ageAtDeathTicks(), deathElapsedTicks, false,
                longRangeEnabled, cloudsEnabled, false, pulsePeriod,
                camX, camY, camZ, effectiveFar, loadedRadius, maxRenderDist, verticalSpan,
                partialTicks, gameTime, animationTime, worldTimeSec, scoping, thicknessDivisor, localUpperCut
            );
        }

        if (linksEnabled) {
            BeaconLinkRenderer.renderLinks(
                poseStack, bufferSource, activeLevel, beams,
                camX, camY, camZ, loadedRadius, effectiveFar, partialTicks, worldTimeSec
            );
        }

        // Flush opaque beacon-beam geometry first, then translucent glow/link layers while still
        // inside Iris's BLOCK_ENTITIES rendering phase (after Voxy opaque LODs).
        bufferSource.endBatch(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, false));
        bufferSource.endBatch(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
    }

    @Unique
    private static void murllo$renderEntry(
        PoseStack poseStack, MultiBufferSource bufferSource,
        SyncBeaconBeamsPayload.BeamEntry beam, BeaconHooks.ClientBeaconTransform tx,
        double elapsedTicks, double deathElapsedTicks, boolean localRendered,
        boolean longRangeEnabled, boolean cloudsEnabled, boolean pulseActive, double pulsePeriod,
        double camX, double camY, double camZ, float effectiveFar, int loadedRadius,
        double maxRenderDist, int verticalSpan, float partialTicks, long gameTime,
        float animationTime, double worldTimeSec, boolean scoping, double thicknessDivisor, double localUpperCut
    ) {
        boolean dying = deathElapsedTicks >= 0.0;
        double minBeamHeight = dying ? BeaconBeamKinematics.dissipateBottomHeightAtTicks(deathElapsedTicks) : 0.0;
        double maxBeamHeight = Double.isInfinite(elapsedTicks)
            ? Double.POSITIVE_INFINITY
            : BeaconBeamKinematics.heightAtTicks(dying ? elapsedTicks + deathElapsedTicks : elapsedTicks);

        Vec3 worldBase = tx.worldBase();
        Vec3 up = tx.upVector().lengthSqr() > 1.0E-6 ? tx.upVector().normalize() : new Vec3(0.0, 1.0, 0.0);
        boolean isTilted = up.y < 0.9999;

        double dx = worldBase.x - camX;
        double dy = worldBase.y - camY;
        double dz = worldBase.z - camZ;
        double horizDist = Math.hypot(dx, dz);

        if ((longRangeEnabled || dying) && !Double.isInfinite(minBeamHeight) && maxBeamHeight > minBeamHeight) {
            float visibilityAlpha = ClientBeaconBeams.getVisibilityAlpha(horizDist, loadedRadius, beam.radius());
            if (visibilityAlpha > 0.005f) {
                double camAlongBeam = (-dx) * up.x + (-dy) * up.y + (-dz) * up.z;
                if (!dying && localRendered) {
                    int cutAboveBeacon = Math.max(16, (int) Math.ceil(camAlongBeam + localUpperCut));
                    double baseRealRadiusScale = scoping ? 1.0 : Math.max(1.0, horizDist / 96.0);
                    murllo$renderTelescopicContinuation(
                        poseStack, bufferSource, dx, dy, dz, up, isTilted,
                        (double) cutAboveBeacon, (double) cutAboveBeacon, maxBeamHeight,
                        beam.color(), animationTime, effectiveFar, baseRealRadiusScale,
                        visibilityAlpha, pulseActive, worldTimeSec, pulsePeriod
                    );
                } else if (!localRendered) {
                    double baseScale;
                    double renderDist;
                    double mainStartS;
                    double mainEndS;
                    double continuationStartS;
                    double refStartS;
                    double bottomAlongCam = minBeamHeight - camAlongBeam;
                    double topAlongCam = Double.isInfinite(maxBeamHeight) ? Double.POSITIVE_INFINITY : maxBeamHeight - camAlongBeam;

                    if (horizDist > maxRenderDist) {
                        baseScale = maxRenderDist / horizDist;
                        renderDist = maxRenderDist;
                        double projBottom = bottomAlongCam * baseScale;
                        double projCap = Math.min((double) verticalSpan, (double) effectiveFar * 0.5);
                        refStartS = camAlongBeam + projCap / baseScale;
                        if (Double.isInfinite(topAlongCam)) {
                            if (projBottom >= projCap) {
                                mainStartS = 0.0;
                                mainEndS = 0.0;
                                continuationStartS = minBeamHeight;
                            } else {
                                mainStartS = camAlongBeam + Math.max(projBottom, (double) (-verticalSpan)) / baseScale;
                                mainEndS = refStartS;
                                continuationStartS = refStartS;
                            }
                        } else {
                            double projTop = topAlongCam * baseScale;
                            double clippedBottom = Math.max(projBottom, (double) (-verticalSpan));
                            double clippedTop = Math.min(projTop, projCap);
                            if (clippedTop <= clippedBottom) {
                                mainStartS = 0.0;
                                mainEndS = 0.0;
                                continuationStartS = Math.max(minBeamHeight, refStartS);
                            } else {
                                mainStartS = camAlongBeam + clippedBottom / baseScale;
                                mainEndS = camAlongBeam + clippedTop / baseScale;
                                continuationStartS = mainEndS;
                            }
                        }
                    } else {
                        baseScale = 1.0;
                        renderDist = horizDist;
                        double capAlongCam = localUpperCut;
                        refStartS = camAlongBeam + capAlongCam;
                        if (Double.isInfinite(topAlongCam)) {
                            if (bottomAlongCam >= capAlongCam) {
                                mainStartS = 0.0;
                                mainEndS = 0.0;
                                continuationStartS = minBeamHeight;
                            } else {
                                double shift = 0.0;
                                if (-bottomAlongCam - (double) verticalSpan > 0.0) {
                                    shift = Math.floor((-bottomAlongCam - (double) verticalSpan) / 128.0) * 128.0;
                                }
                                mainStartS = minBeamHeight + shift;
                                mainEndS = refStartS;
                                continuationStartS = refStartS;
                            }
                        } else {
                            double clippedBottom = Math.max(bottomAlongCam, (double) (-verticalSpan));
                            double clippedTop = Math.min(topAlongCam, capAlongCam);
                            if (clippedTop <= clippedBottom) {
                                mainStartS = 0.0;
                                mainEndS = 0.0;
                                continuationStartS = Math.max(minBeamHeight, refStartS);
                            } else {
                                mainStartS = camAlongBeam + clippedBottom;
                                mainEndS = camAlongBeam + clippedTop;
                                continuationStartS = mainEndS;
                            }
                        }
                    }

                    double deathProgress = dying ? Math.max(0.0, Math.min(1.0, deathElapsedTicks / 20.0 / 12.0)) : 0.0;
                    double dyingRadiusFactor = 1.0;
                    if (dying && deathProgress > 0.9) {
                        double tail = (deathProgress - 0.9) / 0.1;
                        dyingRadiusFactor = 1.0 - tail * tail * (3.0 - 2.0 * tail);
                    }
                    if (dyingRadiusFactor > 0.015) {
                        float baseScaleDist = dying && horizDist <= (double) loadedRadius
                            ? (scoping ? 1.0f : Math.max(1.0f, (float) (horizDist / 96.0)))
                            : Math.max(1.0f, (float) (renderDist / thicknessDivisor));
                        float radiusScale = (float) ((double) baseScaleDist * dyingRadiusFactor);
                        Quaternionf rot = isTilted
                            ? new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f, (float) up.x, (float) up.y, (float) up.z)
                            : null;

                        if (mainEndS > mainStartS) {
                            List<double[]> spans = pulseActive
                                ? BeaconBeamKinematics.getVisibleIntervals(mainStartS, mainEndS, worldTimeSec, pulsePeriod)
                                : List.of(new double[]{mainStartS, mainEndS});
                            for (double[] span : spans) {
                                double projLen = (span[1] - span[0]) * baseScale;
                                if (projLen <= 0.01) continue;
                                double px = (dx + up.x * span[0]) * baseScale;
                                double py = (dy + up.y * span[0]) * baseScale;
                                double pz = (dz + up.z * span[0]) * baseScale;
                                int segHeight = Math.max(1, (int) Math.ceil(projLen));
                                float scaleY = (float) (projLen / (double) segHeight);
                                poseStack.pushPose();
                                poseStack.translate(px, py, pz);
                                if (rot != null) {
                                    poseStack.mulPose(rot);
                                }
                                poseStack.translate(-0.5, 0.0, -0.5);
                                if (Math.abs(scaleY - 1.0f) > 1.0E-4f) {
                                    poseStack.scale(1.0f, scaleY, 1.0f);
                                }
                                BeaconBeamRenderHelper.renderBeaconBeam(
                                    poseStack, bufferSource, BeaconRenderer.BEAM_LOCATION, partialTicks, 1.0f,
                                    gameTime, 0, segHeight, beam.color(), 0.2f * radiusScale, 0.25f * radiusScale, visibilityAlpha
                                );
                                poseStack.popPose();
                            }
                        }

                        double baseRealRadiusScale = (double) radiusScale / baseScale;
                        murllo$renderTelescopicContinuation(
                            poseStack, bufferSource, dx, dy, dz, up, isTilted,
                            continuationStartS, refStartS, maxBeamHeight,
                            beam.color(), animationTime, effectiveFar, baseRealRadiusScale,
                            visibilityAlpha, pulseActive, worldTimeSec, pulsePeriod
                        );
                    }
                }
            }
        }

        if (cloudsEnabled) {
            BeaconCloudRenderer.renderClouds(
                poseStack, bufferSource, beam, worldBase,
                camX, camY, camZ, elapsedTicks, deathElapsedTicks,
                worldTimeSec, maxRenderDist, effectiveFar
            );
        }
    }

    @Unique
    private static void murllo$renderTelescopicContinuation(
        PoseStack poseStack, MultiBufferSource bufferSource,
        double dx, double dy, double dz, Vec3 up, boolean isTilted,
        double startS, double refStartS, double maxBeamHeight,
        int color, float animationTime, float effectiveFar, double baseRealRadiusScale,
        float alpha, boolean pulseActive, double worldTimeSec, double pulsePeriod
    ) {
        if (alpha <= 0.005f) {
            return;
        }
        double baseDist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double maxCeiling = Math.max(1.0E7, baseDist * 2000.0);
        double limitS = Double.isInfinite(maxBeamHeight) ? maxCeiling : Math.min(maxBeamHeight, maxCeiling);
        double sA = Math.max(1.0, startS);
        if (limitS <= sA) {
            return;
        }
        double refX = dx + up.x * Math.max(1.0, refStartS);
        double refY = dy + up.y * Math.max(1.0, refStartS);
        double refZ = dz + up.z * Math.max(1.0, refStartS);
        double distAtRef = Math.max(1.0, Math.sqrt(refX * refX + refY * refY + refZ * refZ));
        double nearCap = (double) effectiveFar * 0.72;

        Quaternionf rot = isTilted
            ? new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f, (float) up.x, (float) up.y, (float) up.z)
            : null;

        float scroll = -animationTime;
        float texVOff = Mth.frac(scroll * 0.2f - (float) Mth.floor(scroll * 0.1f));
        float vSolidAccum = -1.0f + texVOff;
        float vGlowAccum = -1.0f + texVOff;

        double stepLen = Math.max(64.0, sA);
        for (int seg = 0; seg < 18 && sA < limitS; seg++) {
            double sB = Math.min(limitS, sA + stepLen * 1.4);
            if (sB <= sA) break;
            stepLen *= 2.4;

            List<double[]> subSpans = pulseActive
                ? BeaconBeamKinematics.getVisibleIntervals(sA, sB, worldTimeSec, pulsePeriod)
                : List.of(new double[]{sA, sB});

            for (double[] span : subSpans) {
                double spanA = span[0];
                double spanB = span[1];
                if (spanB <= spanA) continue;
                double ax = dx + up.x * spanA;
                double ay = dy + up.y * spanA;
                double az = dz + up.z * spanA;
                double bx = dx + up.x * spanB;
                double by = dy + up.y * spanB;
                double bz = dz + up.z * spanB;

                double distA = Math.sqrt(ax * ax + ay * ay + az * az);
                double distB = Math.sqrt(bx * bx + by * by + bz * bz);
                double segScale = Math.min(1.0, Math.min(nearCap / Math.max(1.0, distA), (double) effectiveFar * 0.78 / Math.max(1.0, distB)));

                double projX = ax * segScale;
                double projY = ay * segScale;
                double projZ = az * segScale;
                float projHeight = (float) ((spanB - spanA) * segScale);
                if (projHeight <= 0.01f) continue;

                double realScaleA = baseRealRadiusScale * (distA / distAtRef);
                double realScaleB = baseRealRadiusScale * (distB / distAtRef);
                float solidBot = (float) (0.2 * realScaleA * segScale);
                float solidTop = (float) (0.2 * realScaleB * segScale);
                float glowBot = (float) (0.25 * realScaleA * segScale);
                float glowTop = (float) (0.25 * realScaleB * segScale);
                float solidAvg = 0.5f * (solidBot + solidTop);
                float glowAvg = 0.5f * (glowBot + glowTop);

                float vSolidBot = vSolidAccum;
                float vSolidTop = vSolidBot + projHeight * (0.5f / Math.max(0.001f, solidAvg));
                float vGlowBot = vGlowAccum;
                float vGlowTop = vGlowBot + projHeight * (0.25f / Math.max(0.001f, glowAvg));

                murllo$renderTaperedBeamSegment(
                    poseStack, bufferSource, projX, projY, projZ, rot, projHeight, animationTime,
                    color, solidBot, solidTop, glowBot, glowTop, vSolidBot, vSolidTop, vGlowBot, vGlowTop, alpha
                );
                vSolidAccum = vSolidTop;
                vGlowAccum = vGlowTop;
            }
            sA = sB;
        }
    }

    @Unique
    private static void murllo$renderTaperedBeamSegment(
        PoseStack poseStack, MultiBufferSource bufferSource,
        double x, double y, double z, @Nullable Quaternionf rot,
        float height, float animationTime, int color,
        float solidBot, float solidTop, float glowBot, float glowTop,
        float vSolidBot, float vSolidTop, float vGlowBot, float vGlowTop, float alpha
    ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        if (rot != null) {
            poseStack.mulPose(rot);
        }
        int opaqueColor = FastColor.ARGB32.opaque(color);
        boolean coreTranslucent = alpha < 0.995f;
        int coreColor = coreTranslucent ? FastColor.ARGB32.color(Math.max(1, Math.round(255.0f * alpha)), opaqueColor) : opaqueColor;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(animationTime * 2.25f - 45.0f));
        VertexConsumer coreBuf = bufferSource.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, coreTranslucent));
        murllo$renderTaperedPart(
            poseStack.last(), coreBuf, coreColor, height,
            0.0f, solidBot, solidBot, 0.0f, -solidBot, 0.0f, 0.0f, -solidBot,
            0.0f, solidTop, solidTop, 0.0f, -solidTop, 0.0f, 0.0f, -solidTop,
            vSolidTop, vSolidBot
        );
        poseStack.popPose();

        int glowColor = FastColor.ARGB32.color(Math.max(1, Math.round(32.0f * alpha)), opaqueColor);
        VertexConsumer glowBuf = bufferSource.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        murllo$renderTaperedPart(
            poseStack.last(), glowBuf, glowColor, height,
            -glowBot, -glowBot, glowBot, -glowBot, -glowBot, glowBot, glowBot, glowBot,
            -glowTop, -glowTop, glowTop, -glowTop, -glowTop, glowTop, glowTop, glowTop,
            vGlowTop, vGlowBot
        );
        poseStack.popPose();
    }

    @Unique
    private static void murllo$renderTaperedPart(
        PoseStack.Pose pose, VertexConsumer buffer, int color, float height,
        float bWnx, float bWnz, float bEnx, float bEnz, float bWsx, float bWsz, float bEsx, float bEsz,
        float tWnx, float tWnz, float tEnx, float tEnz, float tWsx, float tWsz, float tEsx, float tEsz,
        float vTop, float vBot
    ) {
        murllo$renderTaperedQuad(pose, buffer, color, height, bWnx, bWnz, bEnx, bEnz, tWnx, tWnz, tEnx, tEnz, vTop, vBot);
        murllo$renderTaperedQuad(pose, buffer, color, height, bEsx, bEsz, bWsx, bWsz, tEsx, tEsz, tWsx, tWsz, vTop, vBot);
        murllo$renderTaperedQuad(pose, buffer, color, height, bEnx, bEnz, bEsx, bEsz, tEnx, tEnz, tEsx, tEsz, vTop, vBot);
        murllo$renderTaperedQuad(pose, buffer, color, height, bWsx, bWsz, bWnx, bWnz, tWsx, tWsz, tWnx, tWnz, vTop, vBot);
    }

    @Unique
    private static void murllo$renderTaperedQuad(
        PoseStack.Pose pose, VertexConsumer buffer, int color, float height,
        float bX1, float bZ1, float bX2, float bZ2, float tX1, float tZ1, float tX2, float tZ2,
        float vTop, float vBot
    ) {
        murllo$addBeamVertex(pose, buffer, color, tX1, height, tZ1, 1.0f, vTop);
        murllo$addBeamVertex(pose, buffer, color, bX1, 0.0f, bZ1, 1.0f, vBot);
        murllo$addBeamVertex(pose, buffer, color, bX2, 0.0f, bZ2, 0.0f, vBot);
        murllo$addBeamVertex(pose, buffer, color, tX2, height, tZ2, 0.0f, vTop);
    }

    @Unique
    private static void murllo$addBeamVertex(
        PoseStack.Pose pose, VertexConsumer buffer, int color,
        float x, float y, float z, float u, float v
    ) {
        buffer.addVertex(pose, x, y, z)
            .setColor(color)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(0xF000F0)
            .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }
}
