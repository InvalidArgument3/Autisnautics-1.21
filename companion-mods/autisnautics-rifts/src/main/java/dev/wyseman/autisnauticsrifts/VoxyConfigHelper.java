package dev.wyseman.autisnauticsrifts;

import java.lang.reflect.Field;

/**
 * Lightweight reflection helper to read VoxyConfig.CONFIG flags without requiring
 * Voxy on the compile classpath.
 */
public final class VoxyConfigHelper {
    private static boolean init = false;
    private static Field configField;
    private static Field enabledField;
    private static Field enableRenderingField;
    private static Field terrainSyncReceiveField;

    private VoxyConfigHelper() {}

    private static void ensureInit() {
        if (init) return;
        init = true;
        try {
            Class<?> cfgClass = Class.forName("me.cortex.voxy.common.config.VoxyConfig");
            configField = cfgClass.getField("CONFIG");
            enabledField = cfgClass.getField("enabled");
            enableRenderingField = cfgClass.getField("enableRendering");
            terrainSyncReceiveField = cfgClass.getField("serverTerrainSyncReceive");
        } catch (Throwable ignored) {
        }
    }

    public static boolean isEnabled() {
        ensureInit();
        try {
            Object cfg = configField != null ? configField.get(null) : null;
            return cfg != null && enabledField.getBoolean(cfg);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static boolean isRenderingEnabled() {
        ensureInit();
        try {
            Object cfg = configField != null ? configField.get(null) : null;
            return cfg != null && enabledField.getBoolean(cfg) && enableRenderingField.getBoolean(cfg);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static boolean isTerrainSyncReceiveEnabled(Object configInstance) {
        ensureInit();
        try {
            if (configInstance == null) return false;
            return enabledField.getBoolean(configInstance) && terrainSyncReceiveField.getBoolean(configInstance);
        } catch (Throwable ignored) {
            return true;
        }
    }
}
