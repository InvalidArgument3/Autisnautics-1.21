package com.murllo.beacon.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class VoxyCompat {
    private static volatile boolean initialized;
    private static MethodHandle getNullableRenderer;
    private static MethodHandle voxyConfigGetter;
    private static MethodHandle voxyEnabledGetter;
    private static MethodHandle voxySectionRenderDistanceGetter;
    private static MethodHandle voxyIsRenderingEnabled;
    private static MethodHandle ipIsRendering;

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
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            try {
                Class<?> getter = Class.forName("me.cortex.voxy.client.core.IGetVoxyRenderSystem");
                getNullableRenderer = lookup.unreflect(getter.getMethod("getNullable"))
                    .asType(MethodType.methodType(Object.class));
                Class<?> cfg = Class.forName("me.cortex.voxy.common.config.VoxyConfig");
                voxyConfigGetter = lookup.unreflectGetter(cfg.getField("CONFIG"))
                    .asType(MethodType.methodType(Object.class));
                voxyEnabledGetter = lookup.unreflectGetter(cfg.getField("enabled"))
                    .asType(MethodType.methodType(boolean.class, Object.class));
                voxySectionRenderDistanceGetter = lookup.unreflectGetter(cfg.getField("sectionRenderDistance"))
                    .asType(MethodType.methodType(float.class, Object.class));
                voxyIsRenderingEnabled = lookup.unreflect(cfg.getMethod("isRenderingEnabled"))
                    .asType(MethodType.methodType(boolean.class, Object.class));
            } catch (Throwable ignored) {
                getNullableRenderer = null;
                voxySectionRenderDistanceGetter = null;
            }
            try {
                Class<?> pr = Class.forName("qouteall.imm_ptl.core.render.context_management.PortalRendering");
                ipIsRendering = lookup.unreflect(pr.getMethod("isRendering"))
                    .asType(MethodType.methodType(boolean.class));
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
        MethodHandle rendererHandle = getNullableRenderer;
        if (rendererHandle == null) {
            return false;
        }
        try {
            MethodHandle cfgGetter = voxyConfigGetter;
            MethodHandle enabledGetter = voxyEnabledGetter;
            MethodHandle renderingGetter = voxyIsRenderingEnabled;
            if (cfgGetter != null && enabledGetter != null && renderingGetter != null) {
                Object cfg = cfgGetter.invokeExact();
                if (cfg == null || !(boolean) enabledGetter.invokeExact(cfg)) {
                    return false;
                }
                if (!(boolean) renderingGetter.invokeExact(cfg)) {
                    return false;
                }
            }
            return rendererHandle.invokeExact() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static double getVoxyRenderDistanceBlocks() {
        if (!isVoxyRenderingActive() || voxyConfigGetter == null || voxySectionRenderDistanceGetter == null) {
            return 0.0;
        }
        try {
            Object cfg = voxyConfigGetter.invokeExact();
            if (cfg == null) {
                return 0.0;
            }
            float sectionDist = (float) voxySectionRenderDistanceGetter.invokeExact(cfg);
            return Math.max(0.0, (double) sectionDist * 32.0 * 16.0);
        } catch (Throwable ignored) {
            return 0.0;
        }
    }

    public static boolean isRenderingPortal() {
        if (!initialized) {
            init();
        }
        MethodHandle h = ipIsRendering;
        if (h == null) {
            return false;
        }
        try {
            return (boolean) h.invokeExact();
        } catch (Throwable ignored) {
            return false;
        }
    }
}
