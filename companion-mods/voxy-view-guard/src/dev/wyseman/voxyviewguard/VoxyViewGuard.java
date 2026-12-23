package dev.wyseman.voxyviewguard;

import java.lang.reflect.Method;

/**
 * Checks whether Gadgets and Gizmos' ViewSceneRenderer is currently capturing.
 * Uses reflection so this guard has no hard dependency on gadgetsngizmos.
 */
public final class VoxyViewGuard {
    private static final Method IS_CAPTURING = resolveIsCapturing();

    private VoxyViewGuard() {
    }

    private static Method resolveIsCapturing() {
        try {
            Class<?> cls = Class.forName("com.rieno.gadgetsandgizmos.lib.client.view.ViewSceneRenderer");
            return cls.getMethod("isCapturing");
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isViewSceneCapturing() {
        Method method = IS_CAPTURING;
        if (method == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(method.invoke(null));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
