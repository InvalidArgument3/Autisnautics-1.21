package dev.wyseman.autisnauticsclientperf;

import net.neoforged.fml.ModList;

final class ModFileScanDataCleanup {
    private ModFileScanDataCleanup() {}

    // Load-complete work runs once on the main thread after parallel mod loading.
    static void runOnce() {
        int removed = 0;
        for (var scan : ModList.get().getAllScanData()) {
            // Create Radar conflict reports still need getClasses() for ownership.
            // Keep all plugin and mod annotations, including EMI, JEI and Jade.
            var annotations = scan.getAnnotations();
            int before = annotations.size();
            annotations.removeIf(a -> isStartupOnlyAnnotation(a.annotationType().getClassName()));
            removed += before - annotations.size();
        }
        AutisnauticsClientPerfMod.LOGGER.info("Trimmed ModFileScanData: removed {} startup annotations", removed);
    }

    private static boolean isStartupOnlyAnnotation(String className) {
        return className.startsWith("org.spongepowered.asm.mixin.")
            || className.startsWith("com.llamalad7.mixinextras.")
            || className.startsWith("javax.annotation.")
            || className.startsWith("org.jetbrains.annotations.")
            || className.startsWith("org.jspecify.annotations.")
            || className.startsWith("java.lang.")
            || className.startsWith("kotlin.")
            || className.equals("net.neoforged.api.distmarker.OnlyIn")
            || className.equals("net.neoforged.api.distmarker.OnlyIns")
            || className.equals("net.neoforged.fml.common.Mod")
            || className.equals("net.neoforged.fml.common.EventBusSubscriber")
            || className.equals("net.neoforged.bus.api.SubscribeEvent");
    }
}
