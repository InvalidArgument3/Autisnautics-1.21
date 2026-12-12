package dev.wyseman.walkerswimfix.mixin;

import dev.autisnautics.octolegs.config.OctoLegsConfig;
import dev.autisnautics.octolegs.leg.Attitude;
import dev.autisnautics.octolegs.leg.GridTilt;
import dev.autisnautics.octolegs.leg.OctoLeg;
import dev.autisnautics.octolegs.leg.ShipOctoLegs;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.wyseman.walkerswimfix.WalkerSwimFix;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(value = ShipOctoLegs.class, remap = false)
public abstract class ShipOctoLegsMixin {

    @Shadow
    private static Map<UUID, ShipOctoLegs.Walker> WALKERS;

    @Shadow
    static Set<OctoLeg> legs(UUID shipId) {
        throw new AssertionError();
    }

    @Shadow
    static double supportScale(double margin) {
        throw new AssertionError();
    }

    @Unique
    private static final Map<UUID, Double> walkerswimfix$seabedTrimY = new ConcurrentHashMap<>();

    @Inject(method = "clear", at = @At("TAIL"))
    private static void walkerswimfix$clearTrim(CallbackInfo ci) {
        walkerswimfix$seabedTrimY.clear();
    }

    @Inject(method = "pilot", at = @At("HEAD"), cancellable = true)
    private static void walkerswimfix$enhancedPilot(ServerSubLevel sub, double dt, CallbackInfo ci) {
        if (!WalkerSwimFix.OCTOLEGS_PHYSICS_ENHANCEMENTS.get()) {
            return;
        }
        ci.cancel();

        UUID shipId = sub.getUniqueId();
        ShipOctoLegs.Walker walker = WALKERS.get(shipId);
        if (walker == null || walker.disabled || walker.planted <= 0) {
            walkerswimfix$seabedTrimY.remove(shipId);
            return;
        }

        int footholds = 0;
        int flatFeet = 0;
        boolean footInFluid = false;
        ServerLevel level = sub.getLevel();
        if (level == null) {
            return;
        }

        BlockPos.MutableBlockPos probePos = new BlockPos.MutableBlockPos();
        for (OctoLeg leg : legs(shipId)) {
            if (leg.host().isRemoved() || leg.spec() == null || !leg.hasFoothold()) {
                continue;
            }
            footholds++;
            if (leg.gripNy() >= 0.7) {
                flatFeet++;
            }
            if (!footInFluid) {
                probePos.set(
                    Math.floor(leg.footWorldX()),
                    Math.floor(leg.footWorldY() + 0.5),
                    Math.floor(leg.footWorldZ())
                );
                if (!level.getFluidState(probePos).isEmpty()) {
                    footInFluid = true;
                }
            }
        }
        if (footholds == 0) {
            walkerswimfix$seabedTrimY.remove(shipId);
            return;
        }

        RigidBodyHandle body = RigidBodyHandle.of(sub);
        if (body == null || !body.isValid()) {
            return;
        }

        MassData massData = sub.getMassTracker();
        if (massData == null || massData.isInvalid()
            || !Double.isFinite(dt) || dt <= 0.0
            || !Double.isFinite(massData.getMass()) || massData.getMass() <= 0.0
            || massData.getInertiaTensor() == null) {
            return;
        }

        Pose3d pose = sub.logicalPose();
        Vector3d shipPos = pose.position();
        Vector3d gravity = DimensionPhysicsData.getGravity(level, shipPos);
        if (gravity == null || !gravity.isFinite()) {
            return;
        }

        boolean submerged = footInFluid || walkerswimfix$isCenterInFluid(level, shipPos, probePos);

        Vector3d linVel = body.getLinearVelocity(new Vector3d());
        Vector3d angVel = body.getAngularVelocity(new Vector3d());
        Vector3d up = pose.transformNormal(new Vector3d(0.0, 1.0, 0.0), new Vector3d());
        Vector3d fwd = pose.transformNormal(new Vector3d(0.0, 0.0, 1.0), new Vector3d());

        boolean useSlope = walker.conformTerrain && walker.slopeValid;
        double[] aim = new double[3];
        GridTilt.aim(
            useSlope ? walker.slopeX : 0.0,
            useSlope ? walker.slopeY : 1.0,
            useSlope ? walker.slopeZ : 0.0,
            fwd.x, fwd.y, fwd.z,
            walker.tiltPitch, walker.tiltRoll,
            aim
        );
        boolean tilted = Math.abs(walker.tiltPitch) > 1.0E-4 || Math.abs(walker.tiltRoll) > 1.0E-4;
        double[] targetOmega = new double[3];
        Attitude.angularVelocity(
            walker.conformTerrain || tilted,
            up.x, up.y, up.z,
            aim[0], aim[1], aim[2],
            useSlope || tilted,
            fwd.x, fwd.y, fwd.z,
            walker.yawRate,
            3.0,
            targetOmega
        );

        double supportFactor = Math.min(
            1.0,
            Math.min(footholds, walker.planted) / Math.max(1.0, Math.ceil(walker.legCount * 0.5))
        );
        if (flatFeet >= 3 && walker.planted >= 3 && walker.marginFeet >= 3 && Double.isFinite(walker.supportMargin)) {
            supportFactor *= supportScale(walker.supportMargin);
        }
        if (submerged) {
            supportFactor = Math.max(supportFactor, WalkerSwimFix.OCTOLEGS_UNDERWATER_MIN_SUPPORT.get());
        }
        if (supportFactor <= 0.0) {
            return;
        }

        double stepDt = Math.min(dt, 0.1);
        double baseResponse = Math.max(0.1, Math.min(20.0, OctoLegsConfig.d(OctoLegsConfig.RESPONSE, 6.0)));
        double baseAccel = Math.max(0.1, Math.min(40.0, OctoLegsConfig.d(OctoLegsConfig.ACCEL, 9.0)));

        double waterDriveMult = submerged ? WalkerSwimFix.OCTOLEGS_UNDERWATER_DRIVE_MULT.get() : 1.0;

        // 1. Decoupled horizontal (XZ) propulsion so vertical buoyancy resistance never starves walking
        double horizMult = WalkerSwimFix.OCTOLEGS_HORIZONTAL_STRENGTH.get() * waterDriveMult;
        double horizResponse = Math.min(baseResponse * horizMult, 36.0);
        double horizCap = Math.min(baseAccel * horizMult, 80.0);

        double ax = (walker.vx - linVel.x) * horizResponse;
        double az = (walker.vz - linVel.z) * horizResponse;
        double horizLen = Math.hypot(ax, az);
        if (horizLen > horizCap) {
            double scale = horizCap / horizLen;
            ax *= scale;
            az *= scale;
        }

        // 2. Decoupled vertical (Y) control with seabed suction & adaptive buoyancy trim
        double vertMult = WalkerSwimFix.OCTOLEGS_VERTICAL_STRENGTH.get() * (submerged ? 1.6 : 1.0);
        double vertResponse = Math.min(baseResponse * vertMult, 32.0);
        double maxUpAccel = Math.min(baseAccel * vertMult + Math.abs(gravity.y), 80.0);
        double maxDownAccel = submerged
            ? WalkerSwimFix.OCTOLEGS_UNDERWATER_SUCTION_MAX_ACCEL.get()
            : Math.min(baseAccel * vertMult, 30.0);

        double vyErr = walker.vy - linVel.y;
        double trimY = walkerswimfix$seabedTrimY.getOrDefault(shipId, 0.0);
        if (submerged) {
            trimY += vyErr * 18.0 * stepDt;
            trimY = Math.max(-maxDownAccel, Math.min(maxUpAccel * 0.5, trimY));
        } else {
            trimY *= Math.max(0.0, 1.0 - 8.0 * stepDt);
            if (Math.abs(trimY) < 0.01) {
                trimY = 0.0;
            }
        }
        walkerswimfix$seabedTrimY.put(shipId, trimY);

        // Subtract gravity BEFORE clamping so downward suction can actually overcome buoyancy + gravity
        double ayNet = vyErr * vertResponse + trimY - gravity.y;
        ayNet = Math.max(-maxDownAccel, Math.min(maxUpAccel, ayNet));

        // 3. Linear impulse in ship-local frame
        Vector3d linImpulse = new Vector3d(ax - gravity.x, ayNet, az - gravity.z)
            .mul(massData.getMass() * stepDt * supportFactor);

        // 4. Angular impulse with stronger authority against water drag
        double angMult = WalkerSwimFix.OCTOLEGS_ANGULAR_STRENGTH.get() * waterDriveMult;
        double angResponse = Math.min(6.0 * angMult, 24.0);
        double angCap = Math.min(12.0 * angMult, 48.0);

        Vector3d angImpulse = new Vector3d(targetOmega[0], targetOmega[1], targetOmega[2])
            .sub(angVel)
            .mul(angResponse);
        double angLen = angImpulse.length();
        if (angLen > angCap) {
            angImpulse.mul(angCap / angLen);
        }

        pose.orientation().transformInverse(angImpulse);
        massData.getInertiaTensor().transform(angImpulse).mul(stepDt * supportFactor);
        pose.orientation().transformInverse(linImpulse);

        if (linImpulse.isFinite() && angImpulse.isFinite()) {
            body.applyLinearAndAngularImpulse(linImpulse, angImpulse, true);
        }
    }

    @Unique
    private static boolean walkerswimfix$isCenterInFluid(
        ServerLevel level,
        Vector3d pos,
        BlockPos.MutableBlockPos probe
    ) {
        int x = (int) Math.floor(pos.x);
        int y = (int) Math.floor(pos.y);
        int z = (int) Math.floor(pos.z);
        if (!level.getFluidState(probe.set(x, y, z)).isEmpty()) {
            return true;
        }
        if (!level.getFluidState(probe.set(x, y - 1, z)).isEmpty()) {
            return true;
        }
        return !level.getFluidState(probe.set(x, y + 1, z)).isEmpty();
    }
}
