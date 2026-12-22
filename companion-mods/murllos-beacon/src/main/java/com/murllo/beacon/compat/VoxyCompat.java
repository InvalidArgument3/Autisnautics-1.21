package com.murllo.beacon.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class VoxyCompat {
    private static boolean initialized;
    private static Method getNullableRenderer;
    private static Field voxyConfigField;
    private static Field voxyEnabledField;
    private static Field voxySectionRenderDistanceField;
    private static Method voxyIsRenderingEnabled;
    private static Method ipIsRendering;

    private VoxyCompat() {
    }

    private static void init() {
        if (initialized) {
            return;
        }
        synchronized (VoxyCompat.class) {
            if (initialized) {
                return;
            }
            try {
                Class<?> getter = Class.forName("me.cortex.voxy.client.core.IGetVoxyRenderSystem");
                getNullableRenderer = getter.getMethod("getNullable");
                Class<?> cfg = Class.forName("me.cortex.voxy.common.config.VoxyConfig");
                voxyConfigField = cfg.getField("CONFIG");
                voxyEnabledField = cfg.getField("enabled");
                voxySectionRenderDistanceField = cfg.getField("sectionRenderDistance");
                voxyIsRenderingEnabled = cfg.getMethod("isRenderingEnabled");
            } catch (Throwable ignored) {
                getNullableRenderer = null;
                voxySectionRenderDistanceField = null;
            }
            try {
                Class<?> pr = Class.forName("qouteall.imm_ptl.core.render.context_management.PortalRendering");
                ipIsRendering = pr.getMethod("isRendering");
            } catch (Throwable ignored) {
                ipIsRendering = null;
            }
            initialized = true;
        }
    }

    public static boolean isVoxyRenderingActive() {
        if (!initialized) {
            init();
        }
        if (getNullableRenderer == null) {
            return false;
        }
        try {
            if (voxyConfigField != null && voxyEnabledField != null && voxyIsRenderingEnabled != null) {
                Object cfg = voxyConfigField.get(null);
                if (cfg == null || !voxyEnabledField.getBoolean(cfg)) {
                    return false;
                }
                if (!Boolean.TRUE.equals(voxyIsRenderingEnabled.invoke(cfg))) {
                    return false;
                }
            }
            return getNullableRenderer.invoke(null) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static double getVoxyRenderDistanceBlocks() {
        if (!isVoxyRenderingActive() || voxyConfigField == null || voxySectionRenderDistanceField == null) {
            return 0.0;
        }
        try {
            Object cfg = voxyConfigField.get(null);
            if (cfg == null) {
                return 0.0;
            }
            float sectionDist = voxySectionRenderDistanceField.getFloat(cfg);
            return Math.max(0.0, (double) sectionDist * 32.0 * 16.0);
        } catch (Throwable ignored) {
            return 0.0;
        }
    }

    public static boolean isRenderingPortal() {
        if (!initialized) {
            init();
        }
        if (ipIsRendering == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(ipIsRendering.invoke(null));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
