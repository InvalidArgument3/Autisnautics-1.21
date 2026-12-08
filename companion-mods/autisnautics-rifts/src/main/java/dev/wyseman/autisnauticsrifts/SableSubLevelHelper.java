package dev.wyseman.autisnauticsrifts;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.world.level.Level;

/**
 * Lightweight reflection helper to check whether a Level currently has any active
 * Sable sub-levels, allowing SubLevelInclusiveLevelEntityGetter to fast-path
 * empty dimensions (e.g. Deep Sea, Cave, Nether) without allocating BoundingBox3d / Matrix4d.
 */
public final class SableSubLevelHelper {
    private static boolean init = false;
    private static Method getContainerMethod;
    private static Method getAllSubLevelsMethod;

    private SableSubLevelHelper() {}

    private static void ensureInit() {
        if (init) return;
        init = true;
        try {
            Class<?> containerClass = Class.forName("dev.ryanhcode.sable.api.sublevel.SubLevelContainer");
            getContainerMethod = containerClass.getMethod("getContainer", Level.class);
            getAllSubLevelsMethod = containerClass.getMethod("getAllSubLevels");
        } catch (Throwable ignored) {
        }
    }

    public static boolean hasNoSubLevels(Level level) {
        if (level == null) return false;
        ensureInit();
        if (getContainerMethod == null || getAllSubLevelsMethod == null) {
            return false;
        }
        try {
            Object container = getContainerMethod.invoke(null, level);
            if (container == null) {
                return true;
            }
            Object list = getAllSubLevelsMethod.invoke(container);
            return list instanceof List<?> l && l.isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }
}
