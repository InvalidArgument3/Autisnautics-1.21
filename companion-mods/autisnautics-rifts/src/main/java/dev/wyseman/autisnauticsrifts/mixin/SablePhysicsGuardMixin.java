package dev.wyseman.autisnauticsrifts.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards Sable's SubLevelPhysicsSystem.updatePose(ServerSubLevel) against finite
 * physics solver explosions (e.g. Create Aeronautics rudder/constraint instability
 * flinging a ship hundreds of thousands of blocks in a single tick).
 *
 * Sable 2.0.6 only checks Double.isNaN() on storagePose. If the solver outputs
 * Infinity or an extreme finite jump (e.g. > 256 blocks in one tick or outside
 * world bounds), Sable overwrites logicalPose(), launching the ship and any
 * riders into the void. This guard rejects the bad pose, zeroes velocity, and
 * invokes recoverSubLevel() to cleanly reset the body at its previous valid pose.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem", remap = false)
public abstract class SablePhysicsGuardMixin {
    @Unique
    private static final Logger AUTIS$LOGGER = LoggerFactory.getLogger("AutisnauticsRifts");
    @Unique
    private static final double AUTIS$MAX_STEP_SQ = 256.0 * 256.0;
    @Unique
    private static final double AUTIS$MAX_XZ = 29_000_000.0;
    @Unique
    private static final double AUTIS$MIN_Y = -2048.0;
    @Unique
    private static final double AUTIS$MAX_Y = 16384.0;
    @Unique
    private static final long AUTIS$RECOVER_COOLDOWN_MS = 5_000L;
    @Unique
    private static final Map<Object, Long> AUTIS$LAST_RECOVERY_MS =
        Collections.synchronizedMap(new WeakHashMap<>());
    @Unique
    private static final Map<Object, Long> AUTIS$LAST_CLAMP_LOG_MS =
        Collections.synchronizedMap(new WeakHashMap<>());

    @Unique
    private static boolean autis$reflectionInit = false;
    @Unique
    private static boolean autis$reflectionOk = false;
    @Unique
    private static Field autis$storagePoseField;
    @Unique
    private static Method autis$recoverSubLevelMethod;
    @Unique
    private static Method autis$logicalPoseMethod;
    @Unique
    private static Method autis$posePositionMethod;
    @Unique
    private static Method autis$poseOrientationMethod;
    @Unique
    private static Field autis$linearVelField;
    @Unique
    private static Field autis$angularVelField;

    @Unique
    private static void autis$initReflection(Object self, Object subLevel) {
        autis$reflectionInit = true;
        try {
            Class<?> sysClass = self.getClass();
            Class<?> subClass = subLevel.getClass();
            autis$storagePoseField = sysClass.getDeclaredField("storagePose");
            autis$storagePoseField.setAccessible(true);
            autis$recoverSubLevelMethod = sysClass.getMethod("recoverSubLevel", subClass);
            autis$logicalPoseMethod = subClass.getMethod("logicalPose");
            Object poseSample = autis$storagePoseField.get(self);
            if (poseSample == null) {
                return;
            }
            Class<?> poseClass = poseSample.getClass();
            autis$posePositionMethod = poseClass.getMethod("position");
            autis$poseOrientationMethod = poseClass.getMethod("orientation");
            autis$linearVelField = subClass.getField("latestLinearVelocity");
            autis$angularVelField = subClass.getField("latestAngularVelocity");
            autis$reflectionOk = true;
        } catch (Throwable t) {
            AUTIS$LOGGER.warn("[SablePhysicsGuard] Failed to bind Sable reflection handles; guard disabled: {}", t.toString());
        }
    }

    @Unique
    private static boolean autis$isFinitePos(Vector3d v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    @Unique
    private static boolean autis$isFiniteOri(Quaterniond q) {
        return Double.isFinite(q.x) && Double.isFinite(q.y) && Double.isFinite(q.z) && Double.isFinite(q.w);
    }

    @Unique
    private static boolean autis$inBounds(Vector3d v) {
        return Math.abs(v.x) <= AUTIS$MAX_XZ
            && Math.abs(v.z) <= AUTIS$MAX_XZ
            && v.y >= AUTIS$MIN_Y
            && v.y <= AUTIS$MAX_Y;
    }

    @Inject(
        method = "updatePose",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/sublevel/ServerSubLevel;logicalPose()Ldev/ryanhcode/sable/companion/math/Pose3d;"
        ),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$guardExtremePose(@Coerce Object subLevel, CallbackInfo ci) {
        if (subLevel == null) {
            return;
        }
        if (!autis$reflectionInit) {
            autis$initReflection(this, subLevel);
        }
        if (!autis$reflectionOk) {
            return;
        }
        try {
            Object newPose = autis$storagePoseField.get(this);
            Object oldPose = autis$logicalPoseMethod.invoke(subLevel);
            if (newPose == null || oldPose == null) {
                return;
            }
            Vector3d newPos = (Vector3d) autis$posePositionMethod.invoke(newPose);
            Quaterniond newOri = (Quaterniond) autis$poseOrientationMethod.invoke(newPose);
            Vector3d oldPos = (Vector3d) autis$posePositionMethod.invoke(oldPose);

            boolean nonFinite = !autis$isFinitePos(newPos) || !autis$isFiniteOri(newOri);
            boolean oldValid = autis$isFinitePos(oldPos) && autis$inBounds(oldPos);
            boolean outOfBounds = oldValid && !autis$inBounds(newPos);
            double distSq = oldValid && !nonFinite ? newPos.distanceSquared(oldPos) : 0.0;
            boolean hugeJump = oldValid && distSq > AUTIS$MAX_STEP_SQ;

            if (nonFinite || outOfBounds || hugeJump) {
                Object linVel = autis$linearVelField.get(subLevel);
                if (linVel instanceof Vector3d v) {
                    v.zero();
                }
                Object angVel = autis$angularVelField.get(subLevel);
                if (angVel instanceof Vector3d v) {
                    v.zero();
                }
                long now = System.currentTimeMillis();
                if (nonFinite || hugeJump) {
                    Long lastRecover = AUTIS$LAST_RECOVERY_MS.get(subLevel);
                    if (lastRecover == null || now - lastRecover >= AUTIS$RECOVER_COOLDOWN_MS) {
                        AUTIS$LAST_RECOVERY_MS.put(subLevel, now);
                        AUTIS$LOGGER.warn(
                            "[SablePhysicsGuard] Rejected explosive physics step for {} (old=({}, {}, {}), new=({}, {}, {}), jump={} blocks); recovering at last valid pose.",
                            subLevel,
                            String.format("%.1f", oldPos.x), String.format("%.1f", oldPos.y), String.format("%.1f", oldPos.z),
                            String.format("%.1f", newPos.x), String.format("%.1f", newPos.y), String.format("%.1f", newPos.z),
                            String.format("%.1f", Math.sqrt(distSq))
                        );
                        autis$recoverSubLevelMethod.invoke(this, subLevel);
                    }
                } else {
                    Long lastLog = AUTIS$LAST_CLAMP_LOG_MS.get(subLevel);
                    if (lastLog == null || now - lastLog >= AUTIS$RECOVER_COOLDOWN_MS) {
                        AUTIS$LAST_CLAMP_LOG_MS.put(subLevel, now);
                        AUTIS$LOGGER.warn(
                            "[SablePhysicsGuard] Held out-of-bounds physics step for {} without pipeline recovery (old=({}, {}, {}), new=({}, {}, {}), jump={} blocks).",
                            subLevel,
                            String.format("%.1f", oldPos.x), String.format("%.1f", oldPos.y), String.format("%.1f", oldPos.z),
                            String.format("%.1f", newPos.x), String.format("%.1f", newPos.y), String.format("%.1f", newPos.z),
                            String.format("%.1f", Math.sqrt(distSq))
                        );
                    }
                }
                ci.cancel();
            }
        } catch (Throwable t) {
            AUTIS$LOGGER.warn("[SablePhysicsGuard] Guard check failed: {}", t.toString());
        }
    }
}
