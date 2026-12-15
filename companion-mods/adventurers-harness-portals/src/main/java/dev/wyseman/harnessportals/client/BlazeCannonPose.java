package dev.wyseman.harnessportals.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * How a Create potato cannon sits in a Blaze harness claw. The base renderer builds the hand-item transform and
 * only asks for an extra rotation and offset per item, so the cannon is turned here to point along the arm.
 */
public final class BlazeCannonPose {
    private static final ResourceLocation CANNON = ResourceLocation.fromNamespaceAndPath("create", "potato_cannon");

    /** Extra rotation about X, Y, Z in degrees and offset, tuned against the in-game render. */
    private static float rx = 0f, ry = 0f, rz = 0f;
    private static double hx = 0, hy = 0, hz = 0;
    private static Quaternionf grip = new Quaternionf();
    private static Vec3 hold = Vec3.ZERO;

    private BlazeCannonPose() {
    }

    public static boolean isCannon(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(CANNON);
    }

    public static Quaternionf grip() {
        return new Quaternionf(grip);
    }

    public static Vec3 hold() {
        return hold;
    }

    private static void set(float x, float y, float z, double ox, double oy, double oz) {
        rx = x;
        ry = y;
        rz = z;
        hx = ox;
        hy = oy;
        hz = oz;
        grip = new Quaternionf().rotationXYZ((float) Math.toRadians(rx), (float) Math.toRadians(ry), (float) Math.toRadians(rz));
        hold = new Vec3(hx, hy, hz);
    }

    static {
        set(0f, 0f, 0f, 0, 0, 0);
    }
}
