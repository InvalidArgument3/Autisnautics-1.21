package dev.wyseman.citadelchunkcacheguard;

import dev.ryanhcode.sable.companion.SableCompanion;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Optional Sable coordinate-space parity check. Returns {@code true} if Sable is not installed
 * or if both positions belong to the same space (either both in world space, or both inside the
 * same Sable sublevel).
 */
public final class SableSpaceHelper {
    private static final boolean SABLE_PRESENT = detectSable();

    private SableSpaceHelper() {}

    private static boolean detectSable() {
        try {
            Class.forName("dev.ryanhcode.sable.companion.SableCompanion", false, SableSpaceHelper.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        }
    }

    public static boolean isSameSpace(@Nullable Level level, @Nullable BlockPos posA, @Nullable BlockPos posB) {
        if (level == null || posA == null || posB == null) {
            return false;
        }
        if (!SABLE_PRESENT) {
            return true;
        }
        try {
            return SableBridge.isSameSpace(level, posA, posB);
        } catch (LinkageError | RuntimeException ignored) {
            // If Sable API is absent/unavailable (e.g. unit test environment without Sable ServiceLoader),
            // fall back gracefully; the 128-block distance bound still guards cross-space coordinates.
            return true;
        }
    }

    /**
     * Separate nested class so {@code SableCompanion} is only linked when Sable is present.
     */
    private static final class SableBridge {
        static boolean isSameSpace(Level level, BlockPos posA, BlockPos posB) {
            SableCompanion sable = SableCompanion.INSTANCE;
            boolean aPlot = sable.isInPlotGrid(level, posA);
            boolean bPlot = sable.isInPlotGrid(level, posB);
            if (aPlot != bPlot) {
                return false;
            }
            if (aPlot) {
                return sable.getContaining(level, posA) == sable.getContaining(level, posB);
            }
            return true;
        }
    }
}
