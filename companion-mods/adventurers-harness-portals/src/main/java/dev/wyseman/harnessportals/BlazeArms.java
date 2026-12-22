package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.WornHarness;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Arm layout of the Blaze Burner Harness (5 arms): two mirrored pairs plus one arm on the centre line.
 * <ul>
 *   <li>arms 0 and 1: lower pair, left and right shoulders</li>
 *   <li>arms 2 and 3: upper pair, left and right</li>
 *   <li>arm 4: centre line</li>
 * </ul>
 * Mounts are already mirrored in the base mod. {@link #READY} (the extended, powered idle pose) is mirrored here
 * and kept clear of the head, and the client mirrors the drawn arms (see ArmRendererBlazeMixin) because the base
 * renderer's obstacle/dodge solver processes the arms in sequence and so lets the left arm shape the right one.
 * <p>
 * Three arms carry Create potato cannons: the centre arm and the lower pair (see {@link #CANNON_ARMS}).
 */
public final class BlazeArms {
    /** Per slot, the arm that carries that slot's cannon: centre arm first, then the mirrored lower pair. */
    public static final int[] CANNON_ARMS = {4, 0, 1};

    /**
     * Extended pose tips, body-local: {right, down (negative = above the neck), back}.
     * Deliberately identical to the base mod's ArmLayout.READY[0..4] (owner: reference the
     * originals; the previous wider/higher values made the arms stick out at an odd angle).
     * Deviation: none for the pose itself; the centre arm still sits on the centre plane.
     */
    public static double[][] READY = {
            {-1.10, -0.20, 0.30},
            {1.10, -0.20, 0.30},
            {-0.80, -1.00, 0.20},
            {0.80, -1.00, 0.20},
            {0.00, -1.32, 0.68},
    };

    private BlazeArms() {
    }

    public static boolean wearing(Player player) {
        return player != null && WornHarness.find(player).getItem() instanceof BlazeHarnessItem;
    }

    /** Slot to arm mapping: slot 0 = centre arm, slots 1 and 2 = the mirrored lower pair. */
    public static int[] slotArms(int slots, int arms, int max) {
        int[] out = new int[max];
        java.util.Arrays.fill(out, -1);
        for (int s = 0; s < Math.min(Math.min(slots, max), CANNON_ARMS.length); s++) {
            if (CANNON_ARMS[s] < arms) {
                out[s] = CANNON_ARMS[s];
            }
        }
        return out;
    }

    /** Server and client twin of ArmLayout.readyTip, using this harness's extended pose. */
    public static Vec3 readyTip(Player p, int arm) {
        double[] r = READY[Math.min(arm, READY.length - 1)];
        float yaw = p.yBodyRot * ((float) Math.PI / 180F);
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 back = forward.scale(-1.0);
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 pos = p.position();
        double lean;
        Vec3 neck;
        if (p.getPose() == Pose.SWIMMING || p.isFallFlying() || p.isVisuallyCrawling()) {
            lean = Math.PI / 2.0;
            neck = pos.add(0.0, 0.3, 0.0).add(forward.scale(0.6));
        } else if (p.isCrouching()) {
            lean = 0.5;
            neck = pos.add(0.0, 1.175, 0.0);
        } else {
            lean = 0.0;
            neck = pos.add(0.0, 1.5, 0.0);
        }
        Vec3 down = up.scale(-Math.cos(lean)).add(back.scale(Math.sin(lean)));
        Vec3 torsoBack = back.scale(Math.cos(lean)).add(up.scale(Math.sin(lean)));
        return neck.add(right.scale(r[0])).add(down.scale(r[1])).add(torsoBack.scale(r[2]));
    }
}
