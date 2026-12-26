package com.murllo.beacon.mixin.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.murllo.beacon.BeaconBeamKinematics;
import com.murllo.beacon.api.BeaconHooks;
import com.murllo.beacon.client.BeaconClientConfig;
import com.murllo.beacon.client.BeaconCloudRenderer;
import com.murllo.beacon.client.BeaconDepthProjection;
import com.murllo.beacon.client.BeaconEffects;
import com.murllo.beacon.client.BeaconFrustum;
import com.murllo.beacon.client.BeaconLinkRenderer;
import com.murllo.beacon.client.BeaconPowerRenderer;
import com.murllo.beacon.client.BeaconRenderTypes;
import com.murllo.beacon.client.BeaconRiftRenderer;
import com.murllo.beacon.client.BeaconWarpBoltRenderer;
import com.murllo.beacon.client.ClientBeaconBeams;
import com.murllo.beacon.client.VoxyDepthOcclusion;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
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
    @Unique
    private static final float MURLLO_DEG_TO_RAD = (float) (Math.PI / 180.0);

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Nullable
    private ClientLevel level;

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Unique
    private final BeaconFrustum murllo$frustum = new BeaconFrustum();
    @Unique
    private final Quaternionf murllo$tiltQuat = new Quaternionf();
    @Unique
    private final Matrix3f murllo$tiltMat = new Matrix3f();

    // Reusable per-frame primitive columns for active + dying beams (zero per-frame heap churn).
    @Unique
    private SyncBeaconBeamsPayload.BeamEntry[] murllo$entries = new SyncBeaconBeamsPayload.BeamEntry[32];
    @Unique
    private BeaconEffects[] murllo$beamFx = new BeaconEffects[32];
    @Unique
    private double[] murllo$dx = new double[32];
    @Unique
    private double[] murllo$dy = new double[32];
    @Unique
    private double[] murllo$dz = new double[32];
    @Unique
    private double[] murllo$upX = new double[32];
    @Unique
    private double[] murllo$upY = new double[32];
    @Unique
    private double[] murllo$upZ = new double[32];
    @Unique
    private boolean[] murllo$tilted = new boolean[32];
    @Unique
    private double[] murllo$horizDist = new double[32];
    @Unique
    private double[] murllo$distSq = new double[32];
    @Unique
    private double[] murllo$elapsedTicks = new double[32];
    @Unique
    private double[] murllo$deathTicks = new double[32];
    @Unique
    private float[] murllo$visAlpha = new float[32];
    @Unique
    private boolean[] murllo$localRendered = new boolean[32];
    @Unique
    private boolean[] murllo$pulseActive = new boolean[32];
    @Unique
    private double[] murllo$minBeamH = new double[32];
    @Unique
    private double[] murllo$maxBeamH = new double[32];
    @Unique
    private double[] murllo$mainStartS = new double[32];
    @Unique
    private double[] murllo$mainEndS = new double[32];
    @Unique
    private double[] murllo$contStartS = new double[32];
    @Unique
    private double[] murllo$refStartS = new double[32];
    @Unique
    private double[] murllo$baseScale = new double[32];
    @Unique
    private float[] murllo$radiusScale = new float[32];
    @Unique
    private double[] murllo$baseRealRadiusScale = new double[32];
    @Unique
    private boolean[] murllo$hasBeamGeometry = new boolean[32];
    @Unique
    private int[] murllo$effectOrder = new int[32];

    @Unique
    private void murllo$ensureCapacity(int needed) {
        if (this.murllo$entries.length >= needed) return;
        int cap = Math.max(needed, this.murllo$entries.length * 2);
        this.murllo$entries = new SyncBeaconBeamsPayload.BeamEntry[cap];
        this.murllo$beamFx = new BeaconEffects[cap];
        this.murllo$dx = new double[cap];
        this.murllo$dy = new double[cap];
        this.murllo$dz = new double[cap];
        this.murllo$upX = new double[cap];
        this.murllo$upY = new double[cap];
        this.murllo$upZ = new double[cap];
        this.murllo$tilted = new boolean[cap];
        this.murllo$horizDist = new double[cap];
        this.murllo$distSq = new double[cap];
        this.murllo$elapsedTicks = new double[cap];
        this.murllo$deathTicks = new double[cap];
        this.murllo$visAlpha = new float[cap];
        this.murllo$localRendered = new boolean[cap];
        this.murllo$pulseActive = new boolean[cap];
        this.murllo$minBeamH = new double[cap];
        this.murllo$maxBeamH = new double[cap];
        this.murllo$mainStartS = new double[cap];
        this.murllo$mainEndS = new double[cap];
        this.murllo$contStartS = new double[cap];
        this.murllo$refStartS = new double[cap];
        this.murllo$baseScale = new double[cap];
        this.murllo$radiusScale = new float[cap];
        this.murllo$baseRealRadiusScale = new double[cap];
        this.murllo$hasBeamGeometry = new boolean[cap];
        this.murllo$effectOrder = new int[cap];
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void murllo$beginFrame(
        DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
        GameRenderer gameRenderer, LightTexture lightTexture,
        Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci
    ) {
        if (this.level != null && !IrisCompat.isShadowPassActive()) {
            ClientBeaconBeams.advanceFrameClock(this.minecraft.isPaused());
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
        int activeCount = beams.size();
        int dyingCount = dyingBeams.size();
        int totalCount = activeCount + dyingCount;
        boolean hasWarpSurges = BeaconWarpBoltRenderer.hasActiveFor(activeLevel);
        if (totalCount == 0 && !hasWarpSurges) {
            return;
        }

        if (totalCount > 0) {
            this.murllo$ensureCapacity(totalCount);
        }
        this.murllo$frustum.update(frustumMatrix, projectionMatrix);

        BeaconClientConfig config = BeaconClientConfig.get();
        BeaconEffects fx = config.effects;
        boolean longRangeEnabled = config.isLongRangeEnabled();
        boolean cloudsEnabled = config.orbitingCloudsEnabled;
        boolean cloudGlowEnabled = cloudsEnabled && config.coloredCloudGlowBoost;
        boolean linksEnabled = config.interBeaconLinksEnabled && activeCount >= 2;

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

        // Unified monotonic shell mapping shared with VoxyDepthOcclusion so distant beacon beams,
        // clouds, sky bridges, spell circles, rifts, and warp lightning occlude cleanly behind Voxy terrain.
        double shellStart = BeaconDepthProjection.shellStart(effectiveFar, loadedRadius);
        double shellMax = BeaconDepthProjection.shellMax(effectiveFar, shellStart);

        int verticalSpan = Math.max(2048, (int) Math.ceil((double) effectiveFar * 1.25));
        double worldTimeSec = ClientBeaconBeams.currentAnimTimeSec();
        float animationTime = (float) ((worldTimeSec * 20.0) % 40.0);
        LocalPlayer player = this.minecraft.player;
        boolean scoping = player != null && player.isScoping();
        double thicknessDivisor = config.getDistanceDivisor(scoping);
        double localUpperCut = Math.min(384.0, Math.max(192.0, (double) depthFar * 0.5));
        boolean pulseEnabled = config.pausedPulseEnabled;
        double pulsePeriod = config.pausedPulseIntervalSeconds;
        double nightFactor = BeaconPowerRenderer.nightFactor(activeLevel.getDayTime());

        float spinRad = (animationTime * 2.25f - 45.0f) * MURLLO_DEG_TO_RAD;
        float spinCos = Mth.cos(spinRad);
        float spinSin = Mth.sin(spinRad);
        float scroll = -animationTime;
        float texVOff = Mth.frac(scroll * 0.2f - (float) Mth.floor(scroll * 0.1f));

        // Resolve transforms and per-beam visibility/spans ONCE per frame (shared by beams, clouds, links, effects).
        int effectCount = 0;
        for (int idx = 0; idx < totalCount; idx++) {
            boolean dying = idx >= activeCount;
            SyncBeaconBeamsPayload.BeamEntry beam;
            double elapsedTicks;
            double deathTicks;
            boolean localRendered;
            if (!dying) {
                beam = beams.get(idx);
                double rawElapsed = ClientBeaconBeams.getElapsedTicks(activeLevel, beam.pos(), partialTicks);
                elapsedTicks = Double.isInfinite(rawElapsed) ? rawElapsed : Math.max(0.0, rawElapsed);
                deathTicks = -1.0;
                localRendered = ClientBeaconBeams.wasRenderedThisFrame(activeLevel, beam.pos());
            } else {
                ClientBeaconBeams.DyingBeam db = dyingBeams.get(idx - activeCount);
                beam = db.entry();
                elapsedTicks = db.ageAtDeathTicks();
                deathTicks = Math.max(0.0, (worldTimeSec - db.deathStartAnimSec()) * 20.0);
                localRendered = false;
            }

            BeaconHooks.ClientBeaconTransform tx = ClientBeaconBeams.resolveTransform(activeLevel, beam.pos(), beam, partialTicks);
            Vec3 worldBase = tx.worldBase();
            Vec3 upVec = tx.upVector();
            double ux = 0.0, uy = 1.0, uz = 0.0;
            double upLenSq = upVec.lengthSqr();
            if (upLenSq > 1.0e-6) {
                double inv = 1.0 / Math.sqrt(upLenSq);
                ux = upVec.x * inv;
                uy = upVec.y * inv;
                uz = upVec.z * inv;
            }
            double dx = worldBase.x - camX;
            double dy = worldBase.y - camY;
            double dz = worldBase.z - camZ;
            double horizDist = Math.hypot(dx, dz);
            float visAlpha = ClientBeaconBeams.getVisibilityAlpha(horizDist, loadedRadius, beam.radius());

            this.murllo$entries[idx] = beam;
            this.murllo$beamFx[idx] = ClientBeaconBeams.resolveEffects(activeLevel, beam, fx);
            this.murllo$dx[idx] = dx;
            this.murllo$dy[idx] = dy;
            this.murllo$dz[idx] = dz;
            this.murllo$upX[idx] = ux;
            this.murllo$upY[idx] = uy;
            this.murllo$upZ[idx] = uz;
            this.murllo$tilted[idx] = uy < 0.9999;
            this.murllo$horizDist[idx] = horizDist;
            this.murllo$distSq[idx] = dx * dx + dy * dy + dz * dz;
            this.murllo$elapsedTicks[idx] = elapsedTicks;
            this.murllo$deathTicks[idx] = deathTicks;
            this.murllo$visAlpha[idx] = visAlpha;
            this.murllo$localRendered[idx] = localRendered;
            this.murllo$pulseActive[idx] = !dying && pulseEnabled && beam.paused();

            if (!dying && !beam.paused() && (longRangeEnabled || horizDist <= loadedRadius)
                && visAlpha >= 0.005f && this.murllo$distSq[idx] < 4096.0 * 4096.0) {
                this.murllo$effectOrder[effectCount++] = idx;
            }

            murllo$prepareBeamGeometry(
                idx, beam, dying, elapsedTicks, deathTicks, localRendered,
                longRangeEnabled, effectiveFar, loadedRadius, shellStart, shellMax, verticalSpan,
                scoping, thicknessDivisor, localUpperCut
            );
        }

        int preparedLinks = linksEnabled
            ? BeaconLinkRenderer.prepareLinks(
                this.murllo$frustum, this.murllo$beamFx, beams,
                this.murllo$dx, this.murllo$dy, this.murllo$dz,
                this.murllo$upX, this.murllo$upY, this.murllo$upZ,
                this.murllo$horizDist, this.murllo$visAlpha, this.murllo$elapsedTicks,
                shellStart, shellMax, worldTimeSec
            )
            : 0;

        int preparedRifts = activeCount > 0
            ? BeaconRiftRenderer.prepareRifts(
                this.murllo$frustum, this.murllo$entries, activeCount,
                this.murllo$dx, this.murllo$dy, this.murllo$dz,
                this.murllo$upX, this.murllo$upY, this.murllo$upZ,
                this.murllo$elapsedTicks, this.murllo$visAlpha,
                shellStart, shellMax, worldTimeSec
            )
            : 0;

        MultiBufferSource.BufferSource bufferSource = this.renderBuffers.bufferSource();
        boolean voxyOccluding = VoxyDepthOcclusion.begin(projectionMatrix, shellStart, shellMax);
        try {
            // ===== PASS 1: ALL OPAQUE BEACON GEOMETRY (1 batch, 0 quad sorts) =====
            if (totalCount > 0) {
                VertexConsumer opaqueBuf = bufferSource.getBuffer(BeaconRenderTypes.OPAQUE);
                for (int idx = 0; idx < totalCount; idx++) {
                    if (this.murllo$hasBeamGeometry[idx] && this.murllo$visAlpha[idx] >= 0.995f) {
                        murllo$emitBeamPass(idx, opaqueBuf, false, shellStart, shellMax, texVOff, spinCos, spinSin, worldTimeSec, pulsePeriod);
                    }
                    if (cloudsEnabled && this.murllo$beamFx[idx].clouds && this.murllo$entries[idx].optics().visibleAt(160.0)) {
                        BeaconCloudRenderer.renderCloudsOpaque(
                            opaqueBuf, this.murllo$frustum, this.murllo$entries[idx],
                            this.murllo$dx[idx], this.murllo$dy[idx], this.murllo$dz[idx],
                            this.murllo$elapsedTicks[idx], this.murllo$deathTicks[idx],
                            worldTimeSec, shellStart, shellMax, effectiveFar
                        );
                    }
                }
                if (preparedLinks > 0) {
                    BeaconLinkRenderer.renderPreparedOpaque(opaqueBuf);
                }
                bufferSource.endBatch(BeaconRenderTypes.OPAQUE);
            }

            // ===== PASS 1.5: DIMENSIONAL RIFT END-PORTAL APERTURES (1 batch when rifts exist) =====
            if (preparedRifts > 0) {
                VertexConsumer portalBuf = bufferSource.getBuffer(RenderType.endPortal());
                BeaconRiftRenderer.renderEndPortals(portalBuf);
                bufferSource.endBatch(RenderType.endPortal());
            }

            // ===== PASS 2: ALL TRANSLUCENT BEACON GEOMETRY (1 batch, 0 quad sorts) =====
            VertexConsumer translucentBuf = bufferSource.getBuffer(BeaconRenderTypes.TRANSLUCENT);
            for (int idx = 0; idx < totalCount; idx++) {
                if (this.murllo$hasBeamGeometry[idx]) {
                    if (this.murllo$visAlpha[idx] < 0.995f) {
                        murllo$emitBeamPass(idx, translucentBuf, false, shellStart, shellMax, texVOff, spinCos, spinSin, worldTimeSec, pulsePeriod);
                    }
                    murllo$emitBeamPass(idx, translucentBuf, true, shellStart, shellMax, texVOff, spinCos, spinSin, worldTimeSec, pulsePeriod);
                }
                if (cloudGlowEnabled && this.murllo$beamFx[idx].clouds && this.murllo$entries[idx].optics().visibleAt(160.0)) {
                    BeaconCloudRenderer.renderCloudsGlow(
                        translucentBuf, this.murllo$frustum, this.murllo$entries[idx],
                        this.murllo$dx[idx], this.murllo$dy[idx], this.murllo$dz[idx],
                        this.murllo$elapsedTicks[idx], this.murllo$deathTicks[idx],
                        worldTimeSec, shellStart, shellMax, effectiveFar
                    );
                }
            }
            if (preparedLinks > 0) {
                BeaconLinkRenderer.renderPreparedTranslucent(translucentBuf);
            }

            // Order effect beacons far-to-near so multi-beacon translucent layers overlap cleanly without quad sorting.
            for (int k = 1; k < effectCount; k++) {
                int key = this.murllo$effectOrder[k];
                double keyDist = this.murllo$distSq[key];
                int m = k - 1;
                while (m >= 0 && this.murllo$distSq[this.murllo$effectOrder[m]] < keyDist) {
                    this.murllo$effectOrder[m + 1] = this.murllo$effectOrder[m];
                    m--;
                }
                this.murllo$effectOrder[m + 1] = key;
            }
            for (int k = 0; k < effectCount; k++) {
                int idx = this.murllo$effectOrder[k];
                BeaconPowerRenderer.renderBatched(
                    translucentBuf, this.murllo$frustum, this.murllo$beamFx[idx], fx.shape.sides, this.murllo$entries[idx],
                    this.murllo$dx[idx], this.murllo$dy[idx], this.murllo$dz[idx],
                    this.murllo$upX[idx], this.murllo$upY[idx], this.murllo$upZ[idx],
                    this.murllo$elapsedTicks[idx], worldTimeSec, shellStart, shellMax, effectiveFar,
                    this.murllo$visAlpha[idx], nightFactor
                );
            }
            if (preparedRifts > 0) {
                BeaconRiftRenderer.renderRiftGlows(translucentBuf);
            }
            if (hasWarpSurges) {
                BeaconWarpBoltRenderer.renderBatched(
                    translucentBuf, this.murllo$frustum, activeLevel,
                    camX, camY, camZ, shellStart, shellMax, partialTicks, worldTimeSec
                );
            }

            // Flush translucent beacon batch while still inside Iris's BLOCK_ENTITIES phase.
            bufferSource.endBatch(BeaconRenderTypes.TRANSLUCENT);
        } finally {
            if (voxyOccluding) {
                VoxyDepthOcclusion.end();
            }
        }
    }

    @Unique
    private void murllo$prepareBeamGeometry(
        int idx, SyncBeaconBeamsPayload.BeamEntry beam, boolean dying,
        double elapsedTicks, double deathElapsedTicks, boolean localRendered,
        boolean longRangeEnabled, float effectiveFar, int loadedRadius,
        double shellStart, double shellMax, int verticalSpan, boolean scoping,
        double thicknessDivisor, double localUpperCut
    ) {
        this.murllo$hasBeamGeometry[idx] = false;
        this.murllo$mainStartS[idx] = 0.0;
        this.murllo$mainEndS[idx] = 0.0;

        if (!(longRangeEnabled || dying)) return;
        float visibilityAlpha = this.murllo$visAlpha[idx];
        if (visibilityAlpha <= 0.005f) return;

        double minBeamHeight = dying ? BeaconBeamKinematics.dissipateBottomHeightAtTicks(deathElapsedTicks) : 0.0;
        if (Double.isInfinite(minBeamHeight)) return;
        double maxBeamHeight = Double.isInfinite(elapsedTicks)
            ? Double.POSITIVE_INFINITY
            : BeaconBeamKinematics.heightAtTicks(dying ? elapsedTicks + deathElapsedTicks : elapsedTicks);
        maxBeamHeight = beam.optics().clipBeam(maxBeamHeight);
        if (maxBeamHeight <= minBeamHeight) return;

        this.murllo$minBeamH[idx] = minBeamHeight;
        this.murllo$maxBeamH[idx] = maxBeamHeight;

        double dx = this.murllo$dx[idx], dy = this.murllo$dy[idx], dz = this.murllo$dz[idx];
        double ux = this.murllo$upX[idx], uy = this.murllo$upY[idx], uz = this.murllo$upZ[idx];
        double horizDist = this.murllo$horizDist[idx];
        double dist3d = Math.sqrt(this.murllo$distSq[idx]);
        double camAlongBeam = (-dx) * ux + (-dy) * uy + (-dz) * uz;

        if (!dying && localRendered) {
            int cutAboveBeacon = Math.max(16, (int) Math.ceil(camAlongBeam + localUpperCut));
            this.murllo$contStartS[idx] = cutAboveBeacon;
            this.murllo$refStartS[idx] = cutAboveBeacon;
            this.murllo$baseRealRadiusScale[idx] = scoping ? 1.0 : Math.max(1.0, horizDist / 96.0);
            this.murllo$hasBeamGeometry[idx] = true;
            return;
        }
        if (localRendered) return;

        double baseScale = BeaconDepthProjection.shellScale(dist3d, shellStart, shellMax);
        double mainStartS;
        double mainEndS;
        double continuationStartS;
        double refStartS;
        double bottomAlongCam = minBeamHeight - camAlongBeam;
        double topAlongCam = Double.isInfinite(maxBeamHeight) ? Double.POSITIVE_INFINITY : maxBeamHeight - camAlongBeam;

        if (dist3d > shellStart) {
            double projBottom = bottomAlongCam * baseScale;
            double projCap = Math.min((double) verticalSpan, (double) effectiveFar * 0.5);
            refStartS = camAlongBeam + projCap / Math.max(0.05, baseScale);
            if (Double.isInfinite(topAlongCam)) {
                if (projBottom >= projCap) {
                    mainStartS = 0.0;
                    mainEndS = 0.0;
                    continuationStartS = minBeamHeight;
                } else {
                    mainStartS = camAlongBeam + Math.max(projBottom, (double) (-verticalSpan)) / Math.max(0.05, baseScale);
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
                    mainStartS = camAlongBeam + clippedBottom / Math.max(0.05, baseScale);
                    mainEndS = camAlongBeam + clippedTop / Math.max(0.05, baseScale);
                    continuationStartS = mainEndS;
                }
            }
        } else {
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
        if (dyingRadiusFactor <= 0.015) return;

        // World-space radius multiplier before monotonic shell compression preserves exact angular beam width.
        double worldRadiusScale = dying && horizDist <= (double) loadedRadius
            ? (scoping ? 1.0 : Math.max(1.0, horizDist / 96.0))
            : Math.max(1.0, Math.max(horizDist, dist3d) / thicknessDivisor);
        double scaledRealRadius = worldRadiusScale * dyingRadiusFactor;

        this.murllo$mainStartS[idx] = mainStartS;
        this.murllo$mainEndS[idx] = mainEndS;
        this.murllo$contStartS[idx] = continuationStartS;
        this.murllo$refStartS[idx] = refStartS;
        this.murllo$baseScale[idx] = baseScale;
        this.murllo$radiusScale[idx] = (float) (scaledRealRadius * baseScale);
        this.murllo$baseRealRadiusScale[idx] = scaledRealRadius;
        this.murllo$hasBeamGeometry[idx] = true;
    }

    @Unique
    private void murllo$emitBeamPass(
        int idx, VertexConsumer buf, boolean glowPass, double shellStart, double shellMax,
        float texVOff, float spinCos, float spinSin, double worldTimeSec, double pulsePeriod
    ) {
        SyncBeaconBeamsPayload.BeamEntry beam = this.murllo$entries[idx];
        double dx = this.murllo$dx[idx], dy = this.murllo$dy[idx], dz = this.murllo$dz[idx];
        double ux = this.murllo$upX[idx], uy = this.murllo$upY[idx], uz = this.murllo$upZ[idx];
        boolean isTilted = this.murllo$tilted[idx];
        float alpha = this.murllo$visAlpha[idx];
        boolean pulseActive = this.murllo$pulseActive[idx];
        int opaqueColor = FastColor.ARGB32.opaque(beam.color());
        int color = glowPass
            ? FastColor.ARGB32.color(Math.max(1, Math.round(32.0f * alpha)), opaqueColor)
            : (alpha < 0.995f ? FastColor.ARGB32.color(Math.max(1, Math.round(255.0f * alpha)), opaqueColor) : opaqueColor);

        Matrix3f tiltMat = null;
        if (isTilted) {
            this.murllo$tiltQuat.rotationTo(0.0f, 1.0f, 0.0f, (float) ux, (float) uy, (float) uz);
            tiltMat = this.murllo$tiltMat.set(this.murllo$tiltQuat);
        }

        double baseRealRadiusScale = this.murllo$baseRealRadiusScale[idx];
        float radiusCoeff = glowPass ? 0.25f : 0.2f;
        float uvScaleCoeff = glowPass ? 0.25f : 0.5f;
        float vAccum = -1.0f + texVOff;

        // 1. Main distant/dying beam span (subdivided along height so depth matches Voxy's shell curve).
        double mainStart = this.murllo$mainStartS[idx];
        double mainEnd = this.murllo$mainEndS[idx];
        if (mainEnd > mainStart) {
            if (pulseActive) {
                List<double[]> spans = BeaconBeamKinematics.getVisibleIntervals(mainStart, mainEnd, worldTimeSec, pulsePeriod);
                for (int i = 0; i < spans.size(); i++) {
                    double[] span = spans.get(i);
                    vAccum = murllo$emitMainBeamSpan(buf, glowPass, color, dx, dy, dz, ux, uy, uz, tiltMat,
                        span[0], span[1], shellStart, shellMax, baseRealRadiusScale, radiusCoeff, uvScaleCoeff,
                        vAccum, spinCos, spinSin);
                }
            } else {
                vAccum = murllo$emitMainBeamSpan(buf, glowPass, color, dx, dy, dz, ux, uy, uz, tiltMat,
                    mainStart, mainEnd, shellStart, shellMax, baseRealRadiusScale, radiusCoeff, uvScaleCoeff,
                    vAccum, spinCos, spinSin);
            }
        }

        // 2. Telescopic upper continuation segments using the exact same shell projection.
        double baseDist = Math.sqrt(this.murllo$distSq[idx]);
        double maxCeiling = Math.max(1.0E7, baseDist * 2000.0);
        double maxBeamHeight = this.murllo$maxBeamH[idx];
        double limitS = Double.isInfinite(maxBeamHeight) ? maxCeiling : Math.min(maxBeamHeight, maxCeiling);
        double sA = Math.max(1.0, this.murllo$contStartS[idx]);
        if (limitS <= sA) return;

        double refS = Math.max(1.0, this.murllo$refStartS[idx]);
        double refX = dx + ux * refS;
        double refY = dy + uy * refS;
        double refZ = dz + uz * refS;
        double distAtRef = Math.max(1.0, Math.sqrt(refX * refX + refY * refY + refZ * refZ));

        double stepLen = Math.max(64.0, sA);
        for (int seg = 0; seg < 18 && sA < limitS; seg++) {
            double sB = Math.min(limitS, sA + stepLen * 1.4);
            if (sB <= sA) break;
            stepLen *= 2.4;

            if (pulseActive) {
                List<double[]> subSpans = BeaconBeamKinematics.getVisibleIntervals(sA, sB, worldTimeSec, pulsePeriod);
                for (int i = 0; i < subSpans.size(); i++) {
                    double[] span = subSpans.get(i);
                    vAccum = murllo$emitTelescopicSpan(
                        buf, glowPass, color, dx, dy, dz, ux, uy, uz, tiltMat,
                        span[0], span[1], shellStart, shellMax, distAtRef, baseRealRadiusScale,
                        radiusCoeff, uvScaleCoeff, vAccum, spinCos, spinSin
                    );
                }
            } else {
                vAccum = murllo$emitTelescopicSpan(
                    buf, glowPass, color, dx, dy, dz, ux, uy, uz, tiltMat,
                    sA, sB, shellStart, shellMax, distAtRef, baseRealRadiusScale,
                    radiusCoeff, uvScaleCoeff, vAccum, spinCos, spinSin
                );
            }
            sA = sB;
        }
    }

    @Unique
    private float murllo$emitMainBeamSpan(
        VertexConsumer buf, boolean glowPass, int color,
        double dx, double dy, double dz, double ux, double uy, double uz, @Nullable Matrix3f tiltMat,
        double s0, double s1, double shellStart, double shellMax,
        double baseRealRadiusScale, float radiusCoeff, float uvScaleCoeff,
        float vAccum, float spinCos, float spinSin
    ) {
        double spanLen = s1 - s0;
        if (spanLen <= 0.01) return vAccum;
        int steps = Math.clamp((int) Math.ceil(spanLen / 80.0), 1, 10);
        double step = spanLen / steps;
        double curA = s0;
        for (int k = 0; k < steps; k++) {
            double curB = (k == steps - 1) ? s1 : (curA + step);
            double ax = dx + ux * curA, ay = dy + uy * curA, az = dz + uz * curA;
            double bx = dx + ux * curB, by = dy + uy * curB, bz = dz + uz * curB;
            double distA = Math.max(1.0, Math.sqrt(ax * ax + ay * ay + az * az));
            double distB = Math.max(1.0, Math.sqrt(bx * bx + by * by + bz * bz));
            double scA = BeaconDepthProjection.shellScale(distA, shellStart, shellMax);
            double scB = BeaconDepthProjection.shellScale(distB, shellStart, shellMax);

            double botX = ax * scA, botY = ay * scA, botZ = az * scA;
            double topX = bx * scB, topY = by * scB, topZ = bz * scB;
            float radBot = (float) (radiusCoeff * baseRealRadiusScale * scA);
            float radTop = (float) (radiusCoeff * baseRealRadiusScale * scB);
            float radAvg = Math.max(0.001f, 0.5f * (radBot + radTop));
            double projLen = Math.sqrt(
                (topX - botX) * (topX - botX) + (topY - botY) * (topY - botY) + (topZ - botZ) * (topZ - botZ)
            );
            float vBot = vAccum;
            float vTop = vBot + (float) projLen * (uvScaleCoeff / radAvg);

            if (projLen > 0.01
                && this.murllo$frustum.testSegment(botX, botY, botZ, topX, topY, topZ, Math.max(radBot, radTop) * 1.6 + 1.0)) {
                murllo$emitShellPrism(buf, glowPass, color,
                    (float) botX, (float) botY, (float) botZ,
                    (float) topX, (float) topY, (float) topZ,
                    tiltMat, radBot, radTop, vTop, vBot, spinCos, spinSin);
            }
            vAccum = vTop;
            curA = curB;
        }
        return vAccum;
    }

    @Unique
    private float murllo$emitTelescopicSpan(
        VertexConsumer buf, boolean glowPass, int color,
        double dx, double dy, double dz, double ux, double uy, double uz, @Nullable Matrix3f tiltMat,
        double spanA, double spanB, double shellStart, double shellMax, double distAtRef,
        double baseRealRadiusScale, float radiusCoeff, float uvScaleCoeff,
        float vAccum, float spinCos, float spinSin
    ) {
        if (spanB <= spanA) return vAccum;
        double ax = dx + ux * spanA, ay = dy + uy * spanA, az = dz + uz * spanA;
        double bx = dx + ux * spanB, by = dy + uy * spanB, bz = dz + uz * spanB;

        double distA = Math.max(1.0, Math.sqrt(ax * ax + ay * ay + az * az));
        double distB = Math.max(1.0, Math.sqrt(bx * bx + by * by + bz * bz));
        double scA = BeaconDepthProjection.shellScale(distA, shellStart, shellMax);
        double scB = BeaconDepthProjection.shellScale(distB, shellStart, shellMax);

        double botX = ax * scA, botY = ay * scA, botZ = az * scA;
        double topX = bx * scB, topY = by * scB, topZ = bz * scB;
        double projLen = Math.sqrt(
            (topX - botX) * (topX - botX) + (topY - botY) * (topY - botY) + (topZ - botZ) * (topZ - botZ)
        );
        if (projLen <= 0.01) return vAccum;

        double realScaleA = baseRealRadiusScale * (distA / distAtRef);
        double realScaleB = baseRealRadiusScale * (distB / distAtRef);
        float radBot = (float) (radiusCoeff * realScaleA * scA);
        float radTop = (float) (radiusCoeff * realScaleB * scB);
        float radAvg = 0.5f * (radBot + radTop);
        float vBot = vAccum;
        float vTop = vBot + (float) projLen * (uvScaleCoeff / Math.max(0.001f, radAvg));

        if (this.murllo$frustum.testSegment(botX, botY, botZ, topX, topY, topZ, Math.max(radBot, radTop) * 1.6 + 1.0)) {
            murllo$emitShellPrism(buf, glowPass, color,
                (float) botX, (float) botY, (float) botZ,
                (float) topX, (float) topY, (float) topZ,
                tiltMat, radBot, radTop, vTop, vBot, spinCos, spinSin);
        }
        return vTop;
    }

    @Unique
    private static void murllo$emitShellPrism(
        VertexConsumer buf, boolean glowPass, int color,
        float bx, float by, float bz, float tx, float ty, float tz,
        @Nullable Matrix3f tiltMat,
        float botR, float topR, float vTop, float vBot,
        float spinCos, float spinSin
    ) {
        float bWnx, bWnz, bEnx, bEnz, bWsx, bWsz, bEsx, bEsz;
        float tWnx, tWnz, tEnx, tEnz, tWsx, tWsz, tEsx, tEsz;
        if (glowPass) {
            bWnx = -botR; bWnz = -botR; bEnx = botR; bEnz = -botR; bWsx = -botR; bWsz = botR; bEsx = botR; bEsz = botR;
            tWnx = -topR; tWnz = -topR; tEnx = topR; tEnz = -topR; tWsx = -topR; tWsz = topR; tEsx = topR; tEsz = topR;
        } else {
            float bsc = botR * spinCos, bss = botR * spinSin;
            float tsc = topR * spinCos, tss = topR * spinSin;
            bWnx = bss; bWnz = bsc; bEnx = bsc; bEnz = -bss; bWsx = -bsc; bWsz = bss; bEsx = -bss; bEsz = -bsc;
            tWnx = tss; tWnz = tsc; tEnx = tsc; tEnz = -tss; tWsx = -tsc; tWsz = tss; tEsx = -tss; tEsz = -tsc;
        }

        if (tiltMat == null) {
            murllo$emitVerticalShellQuad(buf, color, bx, by, bz, tx, ty, tz, bWnx, bWnz, bEnx, bEnz, tWnx, tWnz, tEnx, tEnz, vTop, vBot);
            murllo$emitVerticalShellQuad(buf, color, bx, by, bz, tx, ty, tz, bEsx, bEsz, bWsx, bWsz, tEsx, tEsz, tWsx, tWsz, vTop, vBot);
            murllo$emitVerticalShellQuad(buf, color, bx, by, bz, tx, ty, tz, bEnx, bEnz, bEsx, bEsz, tEnx, tEnz, tEsx, tEsz, vTop, vBot);
            murllo$emitVerticalShellQuad(buf, color, bx, by, bz, tx, ty, tz, bWsx, bWsz, bWnx, bWnz, tWsx, tWsz, tWnx, tWnz, vTop, vBot);
        } else {
            murllo$emitTiltedShellQuad(buf, color, bx, by, bz, tx, ty, tz, tiltMat, bWnx, bWnz, bEnx, bEnz, tWnx, tWnz, tEnx, tEnz, vTop, vBot);
            murllo$emitTiltedShellQuad(buf, color, bx, by, bz, tx, ty, tz, tiltMat, bEsx, bEsz, bWsx, bWsz, tEsx, tEsz, tWsx, tWsz, vTop, vBot);
            murllo$emitTiltedShellQuad(buf, color, bx, by, bz, tx, ty, tz, tiltMat, bEnx, bEnz, bEsx, bEsz, tEnx, tEnz, tEsx, tEsz, vTop, vBot);
            murllo$emitTiltedShellQuad(buf, color, bx, by, bz, tx, ty, tz, tiltMat, bWsx, bWsz, bWnx, bWnz, tWsx, tWsz, tWnx, tWnz, vTop, vBot);
        }
    }

    @Unique
    private static void murllo$emitVerticalShellQuad(
        VertexConsumer buf, int color,
        float bx, float by, float bz, float tx, float ty, float tz,
        float bX1, float bZ1, float bX2, float bZ2, float tX1, float tZ1, float tX2, float tZ2,
        float vTop, float vBot
    ) {
        buf.addVertex(tx + tX1, ty, tz + tZ1, color, 1.0f, vTop, OverlayTexture.NO_OVERLAY, 0xF000F0, 0.0f, 1.0f, 0.0f);
        buf.addVertex(bx + bX1, by, bz + bZ1, color, 1.0f, vBot, OverlayTexture.NO_OVERLAY, 0xF000F0, 0.0f, 1.0f, 0.0f);
        buf.addVertex(bx + bX2, by, bz + bZ2, color, 0.0f, vBot, OverlayTexture.NO_OVERLAY, 0xF000F0, 0.0f, 1.0f, 0.0f);
        buf.addVertex(tx + tX2, ty, tz + tZ2, color, 0.0f, vTop, OverlayTexture.NO_OVERLAY, 0xF000F0, 0.0f, 1.0f, 0.0f);
    }

    @Unique
    private static void murllo$emitTiltedShellQuad(
        VertexConsumer buf, int color,
        float bx, float by, float bz, float tx, float ty, float tz, Matrix3f m,
        float bX1, float bZ1, float bX2, float bZ2, float tX1, float tZ1, float tX2, float tZ2,
        float vTop, float vBot
    ) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();
        buf.addVertex(tx + m00 * tX1 + m20 * tZ1, ty + m01 * tX1 + m21 * tZ1, tz + m02 * tX1 + m22 * tZ1,
            color, 1.0f, vTop, OverlayTexture.NO_OVERLAY, 0xF000F0, m10, m11, m12);
        buf.addVertex(bx + m00 * bX1 + m20 * bZ1, by + m01 * bX1 + m21 * bZ1, bz + m02 * bX1 + m22 * bZ1,
            color, 1.0f, vBot, OverlayTexture.NO_OVERLAY, 0xF000F0, m10, m11, m12);
        buf.addVertex(bx + m00 * bX2 + m20 * bZ2, by + m01 * bX2 + m21 * bZ2, bz + m02 * bX2 + m22 * bZ2,
            color, 0.0f, vBot, OverlayTexture.NO_OVERLAY, 0xF000F0, m10, m11, m12);
        buf.addVertex(tx + m00 * tX2 + m20 * tZ2, ty + m01 * tX2 + m21 * tZ2, tz + m02 * tX2 + m22 * tZ2,
            color, 0.0f, vTop, OverlayTexture.NO_OVERLAY, 0xF000F0, m10, m11, m12);
    }
}
