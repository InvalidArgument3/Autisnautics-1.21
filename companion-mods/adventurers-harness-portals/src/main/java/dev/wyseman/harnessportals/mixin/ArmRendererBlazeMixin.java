package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.client.ArmRenderer;
import com.kompot.adventurersharness.client.ClientArms;
import com.kompot.adventurersharness.client.ArmMesh;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.wyseman.harnessportals.BlazeArms;
import dev.wyseman.harnessportals.client.BlazeCannonPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blaze Burner Harness only: draws its idle arms as a true mirror image (the base renderer solves the arms one
 * after another, so each arm dodges the ones drawn before it and the two sides come out different), and orients
 * a Create potato cannon in the claw so it points where the arm aims.
 */
@Mixin(value = ArmRenderer.class, remap = false)
public abstract class ArmRendererBlazeMixin {
    /** Last drawn joints per arm index this frame: shoulder, elbow, wrist joint, wrist, head direction. */
    @Unique
    private static final Vec3[][] harnessPortals$drawn = new Vec3[8][];
    @Unique
    private static Player harnessPortals$drawnFor;
    @Unique
    private static long harnessPortals$drawnAt = Long.MIN_VALUE;
    @Unique
    private static float harnessPortals$drawnPartial;
    /** Mirror-plane normal (body right) taken from the lower pair's shoulders, for the centre arm. */
    @Unique
    private static Vec3 harnessPortals$normal;

    @Unique private static Player harnessPortals$player;
    @Unique private static ClientArms.Wearer harnessPortals$wearer;
    @Unique private static long harnessPortals$now;
    @Unique private static float harnessPortals$partial;

    @Inject(method = "drawArmsTimed", at = @At("HEAD"))
    private static void harnessPortals$captureWearer(ArmMesh mesh, Level level, Player player,
            ClientArms.Wearer wearer, @Coerce Object frame, boolean firstPerson, long now,
            float partial, float dt, CallbackInfo ci) {
        harnessPortals$player = player;
        harnessPortals$wearer = wearer;
        harnessPortals$now = now;
        harnessPortals$partial = partial;
    }

    @Inject(method = "drawArmsTimed", at = @At("RETURN"))
    private static void harnessPortals$clearWearer(CallbackInfo ci) {
        harnessPortals$player = null;
        harnessPortals$wearer = null;
    }

    private static final String DRAW_LIMBS = "Lcom/kompot/adventurersharness/client/ArmRenderer;drawLimbs(Lcom/kompot/adventurersharness/client/ArmMesh;"
            + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;"
            + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;II)V";

    // Harness 1.4 finishes active arms in a helper, including the jointly solved arms.
    @WrapOperation(method = "finishArm", at = @At(value = "INVOKE", target = DRAW_LIMBS), remap = false)
    private static void harnessPortals$mirrorIdleArms(ArmMesh mesh, Vec3 mount, Vec3 back,
            Vec3 shoulder, Vec3 elbowIn, Vec3 wjIn, Vec3 wristIn, int armLight, int tipLight,
            Operation<Void> original, @Local(argsOnly = true) ClientArms.Arm arm,
            @Local(argsOnly = true, ordinal = 2) LocalRef<Vec3> elbow,
            @Local(argsOnly = true, ordinal = 3) LocalRef<Vec3> wj,
            @Local(argsOnly = true, ordinal = 4) LocalRef<Vec3> wrist,
            @Local(argsOnly = true, ordinal = 5) LocalRef<Vec3> head) {
        int index = -1;
        if (harnessPortals$wearer != null) {
            for (int i = 0; i < harnessPortals$wearer.arms.length; i++) {
                if (harnessPortals$wearer.arms[i] == arm) { index = i; break; }
            }
        }
        Vec3[] pose = index < 0 ? null : harnessPortals$symmetrize(harnessPortals$player,
                harnessPortals$wearer, harnessPortals$now, harnessPortals$partial, index,
                shoulder, elbowIn, wjIn, wristIn, head.get());
        if (pose == null) {
            original.call(mesh, mount, back, shoulder, elbowIn, wjIn, wristIn, armLight, tipLight);
            return;
        }
        elbow.set(pose[0]); wj.set(pose[1]); wrist.set(pose[2]); head.set(pose[3]);
        original.call(mesh, mount, back, shoulder, pose[0], pose[1], pose[2], armLight, tipLight);
    }

    @WrapOperation(method = "drawArmsTimed", at = @At(value = "INVOKE", target = DRAW_LIMBS), remap = false)
    private static void harnessPortals$mirrorStowedArms(ArmMesh mesh, Vec3 mount, Vec3 back,
            Vec3 shoulder, Vec3 elbowIn, Vec3 wjIn, Vec3 wristIn, int armLight, int tipLight,
            Operation<Void> original, @Local(name = "player") Player player,
            @Local(name = "w") ClientArms.Wearer wearer, @Local(name = "now") long now,
            @Local(name = "partial") float partial, @Local(name = "i") int i,
            @Local(name = "elbowW") LocalRef<Vec3> elbow, @Local(name = "wjW") LocalRef<Vec3> wj,
            @Local(name = "wristW") LocalRef<Vec3> wrist, @Local(name = "headW") LocalRef<Vec3> head) {
        Vec3[] pose = harnessPortals$symmetrize(player, wearer, now, partial, i,
                shoulder, elbowIn, wjIn, wristIn, head.get());
        if (pose == null) {
            original.call(mesh, mount, back, shoulder, elbowIn, wjIn, wristIn, armLight, tipLight);
            return;
        }
        elbow.set(pose[0]); wj.set(pose[1]); wrist.set(pose[2]); head.set(pose[3]);
        original.call(mesh, mount, back, shoulder, pose[0], pose[1], pose[2], armLight, tipLight);
    }

    /**
     * Returns the elbow, wrist joint, wrist and head direction to draw for this arm, or null when the arm is not a
     * Blaze Harness arm. Pairs (0,1) and (2,3) are exact mirror images; the centre arm (4) lies on the centre plane.
     */
    @Unique
    private static Vec3[] harnessPortals$symmetrize(Player player, ClientArms.Wearer wearer, long now, float partial, int i,
                                                    Vec3 shoulder, Vec3 e, Vec3 j, Vec3 r, Vec3 headIn) {
        if (!BlazeArms.wearing(player) || i >= harnessPortals$drawn.length) {
            return null;
        }
        if (harnessPortals$drawnFor != player || harnessPortals$drawnAt != now || harnessPortals$drawnPartial != partial || i == 0) {
            harnessPortals$drawnFor = player;
            harnessPortals$drawnAt = now;
            harnessPortals$drawnPartial = partial;
            java.util.Arrays.fill(harnessPortals$drawn, null);
            harnessPortals$normal = null;
        }
        ClientArms.Arm arm = wearer.arms[i];
        Vec3 head = headIn;
        boolean idle = arm.pose == 0 && arm.hookHead == null;
        if (idle && i < 4 && (i & 1) == 1) {
            // follower of a mirrored pair: copy the leader's pose across the body's centre plane
            Vec3[] lead = harnessPortals$drawn[i - 1];
            ClientArms.Arm leader = wearer.arms[i - 1];
            if (lead != null && leader.pose == 0 && leader.hookHead == null) {
                Vec3 side = shoulder.subtract(lead[0]);
                if (side.lengthSqr() > 1.0E-4) {
                    Vec3 n = side.normalize();
                    if (i == 1) {
                        harnessPortals$normal = n;
                    }
                    Vec3 c = shoulder.add(lead[0]).scale(0.5);
                    e = harnessPortals$mirror(lead[1], c, n);
                    j = harnessPortals$mirror(lead[2], c, n);
                    r = harnessPortals$mirror(lead[3], c, n);
                    head = harnessPortals$mirrorDir(lead[4], n).normalize();
                }
            }
        } else if (idle && i == 4 && harnessPortals$normal != null) {
            // centre arm: lie exactly on the centre plane
            Vec3 n = harnessPortals$normal;
            e = harnessPortals$onPlane(e, shoulder, n);
            j = harnessPortals$onPlane(j, shoulder, n);
            r = harnessPortals$onPlane(r, shoulder, n);
            Vec3 h = harnessPortals$onPlane(head, Vec3.ZERO, n);
            if (h.lengthSqr() > 1.0E-6) {
                head = h.normalize();
            }
        }
        harnessPortals$drawn[i] = new Vec3[] {shoulder, e, j, r, head};
        return new Vec3[] {e, j, r, head};
    }

    @Unique
    private static Vec3 harnessPortals$mirror(Vec3 p, Vec3 c, Vec3 n) {
        double d = p.subtract(c).dot(n);
        return p.subtract(n.scale(2.0 * d));
    }

    @Unique
    private static Vec3 harnessPortals$mirrorDir(Vec3 v, Vec3 n) {
        return v.subtract(n.scale(2.0 * v.dot(n)));
    }

    @Unique
    private static Vec3 harnessPortals$onPlane(Vec3 p, Vec3 c, Vec3 n) {
        double d = p.subtract(c).dot(n);
        return p.subtract(n.scale(d));
    }

    @Inject(method = "gripTurn", at = @At("HEAD"), cancellable = true, remap = false)
    private static void harnessPortals$cannonGrip(ItemStack weapon, CallbackInfoReturnable<Quaternionf> cir) {
        if (BlazeCannonPose.isCannon(weapon)) {
            cir.setReturnValue(BlazeCannonPose.grip());
        }
    }

    @Inject(method = "gunHold", at = @At("HEAD"), cancellable = true, remap = false)
    private static void harnessPortals$cannonHold(ItemStack weapon, CallbackInfoReturnable<Vec3> cir) {
        if (BlazeCannonPose.isCannon(weapon)) {
            cir.setReturnValue(BlazeCannonPose.hold());
        }
    }
}
