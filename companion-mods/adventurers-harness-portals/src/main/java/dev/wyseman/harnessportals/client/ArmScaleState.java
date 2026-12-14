package dev.wyseman.harnessportals.client;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Shared render-thread scale state while Adventurer's Harness draws a wearer's
 * mechanical arms and held weapons. Keeps body-local coordinates canonical (1.0x)
 * while uniformly scaling world-space attachments, limbs, joints, and heads to
 * match entity render scale (e.g. NeoOrigins miniature/bite-sized/giant origins).
 */
public final class ArmScaleState {
    private static final float MIN_SCALE = 0.05F;

    public static float activeScale = 1.0F;
    public static Vec3 headOrigin = null;

    private ArmScaleState() {
    }

    public static void beginWearer(Player player) {
        if (player == null) {
            activeScale = 1.0F;
        } else {
            float s = player.getScale();
            activeScale = (s > MIN_SCALE) ? s : MIN_SCALE;
        }
        headOrigin = null;
    }

    public static void endWearer() {
        activeScale = 1.0F;
        headOrigin = null;
    }

    public static boolean isScaled() {
        return activeScale != 1.0F;
    }

    public static double scale(double value) {
        return activeScale == 1.0F ? value : value * activeScale;
    }
}
