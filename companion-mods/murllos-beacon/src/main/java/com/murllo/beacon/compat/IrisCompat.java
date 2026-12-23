package com.murllo.beacon.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class IrisCompat {
    private static volatile boolean initialized;
    private static MethodHandle shadowActiveGetter;
    private static MethodHandle isPackInUseQuickHandle;

    private IrisCompat() {
    }

    private static void init() {
        if (initialized) {
            return;
        }
        synchronized (IrisCompat.class) {
            if (initialized) {
                return;
            }
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            try {
                Class<?> shadowRenderer = Class.forName("net.irisshaders.iris.shadows.ShadowRenderer");
                shadowActiveGetter = lookup.unreflectGetter(shadowRenderer.getField("ACTIVE"))
                    .asType(MethodType.methodType(boolean.class));
            } catch (Throwable ignored) {
                shadowActiveGetter = null;
            }
            try {
                Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
                isPackInUseQuickHandle = lookup.unreflect(irisClass.getMethod("isPackInUseQuick"))
                    .asType(MethodType.methodType(boolean.class));
            } catch (Throwable ignored) {
                isPackInUseQuickHandle = null;
            }
            initialized = true;
        }
    }

    public static boolean isShadowPassActive() {
        if (!initialized) {
            init();
        }
        MethodHandle h = shadowActiveGetter;
        if (h == null) {
            return false;
        }
        try {
            return (boolean) h.invokeExact();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isShaderPackActive() {
        if (!initialized) {
            init();
        }
        MethodHandle h = isPackInUseQuickHandle;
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
