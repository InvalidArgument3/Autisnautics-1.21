package com.murllo.beacon.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class IrisCompat {
    private static boolean initialized;
    private static Field shadowActiveField;
    private static Method isPackInUseQuickMethod;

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
            try {
                Class<?> shadowRenderer = Class.forName("net.irisshaders.iris.shadows.ShadowRenderer");
                shadowActiveField = shadowRenderer.getField("ACTIVE");
            } catch (Throwable ignored) {
                shadowActiveField = null;
            }
            try {
                Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
                isPackInUseQuickMethod = irisClass.getMethod("isPackInUseQuick");
            } catch (Throwable ignored) {
                isPackInUseQuickMethod = null;
            }
            initialized = true;
        }
    }

    public static boolean isShadowPassActive() {
        if (!initialized) {
            init();
        }
        if (shadowActiveField == null) {
            return false;
        }
        try {
            return shadowActiveField.getBoolean(null);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isShaderPackActive() {
        if (!initialized) {
            init();
        }
        if (isPackInUseQuickMethod == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(isPackInUseQuickMethod.invoke(null));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
