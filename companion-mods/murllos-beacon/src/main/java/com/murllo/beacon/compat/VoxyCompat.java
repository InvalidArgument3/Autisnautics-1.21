package com.murllo.beacon.compat;

import org.joml.Matrix4f;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

public final class VoxyCompat {
    private static volatile boolean initialized;
    private static MethodHandle getNullableRenderer;
    private static MethodHandle voxyConfigGetter;
    private static MethodHandle voxyEnabledGetter;
    private static MethodHandle voxySectionRenderDistanceGetter;
    private static MethodHandle voxyIsRenderingEnabled;
    private static MethodHandle voxyGetViewport;
    private static MethodHandle voxyPipelineGetter;
    private static MethodHandle pipelineFbGetter;
    private static MethodHandle fbGetDepthTex;
    private static MethodHandle glTexIdGetter;
    private static MethodHandle viewportWidthGetter;
    private static MethodHandle viewportHeightGetter;
    private static MethodHandle viewportProjectionGetter;
    private static MethodHandle viewportVanillaProjectionGetter;
    private static MethodHandle ipIsRendering;

    /** Reusable zero-allocation snapshot of Voxy's current-frame opaque depth buffer and matrices. */
    public static final class VoxyDepthState {
        public int depthTextureId;
        public int viewportWidth;
        public int viewportHeight;
        public final Matrix4f voxyProjection = new Matrix4f();
        public final Matrix4f vanillaProjection = new Matrix4f();
        public boolean hasVanillaProjection;
    }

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

                // Optional depth-buffer inspection handles for occluding beacons behind Voxy LOD terrain.
                try {
                    Class<?> vrsClass = Class.forName("me.cortex.voxy.client.core.VoxyRenderSystem");
                    Class<?> pipeClass = Class.forName("me.cortex.voxy.client.core.AbstractRenderPipeline");
                    Class<?> dfbClass = Class.forName("me.cortex.voxy.client.core.rendering.util.DepthFramebuffer");
                    Class<?> glTexClass = Class.forName("me.cortex.voxy.client.core.gl.GlTexture");
                    Class<?> vpClass = Class.forName("me.cortex.voxy.client.core.rendering.Viewport");

                    voxyGetViewport = lookup.unreflect(vrsClass.getMethod("getViewport"))
                        .asType(MethodType.methodType(Object.class, Object.class));

                    Field pipeField = vrsClass.getDeclaredField("pipeline");
                    pipeField.setAccessible(true);
                    voxyPipelineGetter = MethodHandles.lookup().unreflectGetter(pipeField)
                        .asType(MethodType.methodType(Object.class, Object.class));

                    pipelineFbGetter = lookup.unreflectGetter(pipeClass.getField("fb"))
                        .asType(MethodType.methodType(Object.class, Object.class));
                    fbGetDepthTex = lookup.unreflect(dfbClass.getMethod("getDepthTex"))
                        .asType(MethodType.methodType(Object.class, Object.class));
                    glTexIdGetter = lookup.unreflectGetter(glTexClass.getField("id"))
                        .asType(MethodType.methodType(int.class, Object.class));

                    viewportWidthGetter = lookup.unreflectGetter(vpClass.getField("width"))
                        .asType(MethodType.methodType(int.class, Object.class));
                    viewportHeightGetter = lookup.unreflectGetter(vpClass.getField("height"))
                        .asType(MethodType.methodType(int.class, Object.class));
                    viewportProjectionGetter = lookup.unreflectGetter(vpClass.getField("projection"))
                        .asType(MethodType.methodType(Object.class, Object.class));
                    viewportVanillaProjectionGetter = lookup.unreflectGetter(vpClass.getField("vanillaProjection"))
                        .asType(MethodType.methodType(Object.class, Object.class));
                } catch (Throwable ignored) {
                    voxyGetViewport = null;
                    voxyPipelineGetter = null;
                }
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

    /**
     * Populates {@code out} with Voxy's current-frame opaque depth texture ID and projection matrices.
     * Returns {@code true} only when Voxy is actively rendering and a valid depth texture + projection exist.
     */
    public static boolean captureDepthState(VoxyDepthState out) {
        if (out == null || !isVoxyRenderingActive() || isRenderingPortal()) {
            return false;
        }
        MethodHandle rendererHandle = getNullableRenderer;
        MethodHandle getVp = voxyGetViewport;
        MethodHandle getPipe = voxyPipelineGetter;
        if (rendererHandle == null || getVp == null || getPipe == null) {
            return false;
        }
        try {
            Object renderer = rendererHandle.invokeExact();
            if (renderer == null) return false;
            Object viewport = getVp.invokeExact(renderer);
            if (viewport == null) return false;
            int w = (int) viewportWidthGetter.invokeExact(viewport);
            int h = (int) viewportHeightGetter.invokeExact(viewport);
            if (w <= 0 || h <= 0) return false;
            Object projObj = viewportProjectionGetter.invokeExact(viewport);
            if (!(projObj instanceof Matrix4f voxyProj)) return false;

            Object pipe = getPipe.invokeExact(renderer);
            if (pipe == null) return false;
            Object fb = pipelineFbGetter.invokeExact(pipe);
            if (fb == null) return false;
            Object depthTex = fbGetDepthTex.invokeExact(fb);
            if (depthTex == null) return false;
            int texId = (int) glTexIdGetter.invokeExact(depthTex);
            if (texId <= 0) return false;

            out.depthTextureId = texId;
            out.viewportWidth = w;
            out.viewportHeight = h;
            out.voxyProjection.set(voxyProj);
            Object vanProjObj = viewportVanillaProjectionGetter.invokeExact(viewport);
            if (vanProjObj instanceof Matrix4f vanProj) {
                out.vanillaProjection.set(vanProj);
                out.hasVanillaProjection = true;
            } else {
                out.hasVanillaProjection = false;
            }
            return true;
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
