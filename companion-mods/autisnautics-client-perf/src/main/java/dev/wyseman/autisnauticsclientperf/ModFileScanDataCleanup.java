package dev.wyseman.autisnauticsclientperf;

import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Iterator;
import java.util.Set;

/**
 * Releases startup-only NeoForge ModFileScanData structures after mod loading completes.
 * <p>
 * Clears all ClassData entries (only needed during early FML discovery) and prunes
 * startup/compile-only AnnotationData (Mixin, JetBrains/JSR-305 nullability, Kotlin
 * metadata, @Mod, @EventBusSubscriber, @OnlyIn, etc.) while preserving runtime plugin
 * annotations (@JeiPlugin, @EmiEntrypoint, @WailaPlugin, etc.) that may be re-scanned
 * on world join or resource reload.
 */
public final class ModFileScanDataCleanup {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsClientPerf");
    private static volatile boolean cleaned = false;

    private ModFileScanDataCleanup() {}

    public static void runOnce() {
        if (cleaned) {
            return;
        }
        cleaned = true;
        try {
            ModList modList = ModList.get();
            if (modList == null) {
                return;
            }
            int clearedClasses = 0;
            int prunedAnnotations = 0;
            int keptAnnotations = 0;

            for (ModFileScanData scan : modList.getAllScanData()) {
                if (scan == null) {
                    continue;
                }
                Set<ModFileScanData.ClassData> classes = scan.getClasses();
                if (classes != null && !classes.isEmpty()) {
                    clearedClasses += classes.size();
                    try {
                        classes.clear();
                    } catch (UnsupportedOperationException ignored) {
                    }
                }

                Set<ModFileScanData.AnnotationData> annotations = scan.getAnnotations();
                if (annotations != null && !annotations.isEmpty()) {
                    try {
                        Iterator<ModFileScanData.AnnotationData> it = annotations.iterator();
                        while (it.hasNext()) {
                            ModFileScanData.AnnotationData ad = it.next();
                            if (ad != null && isStartupOnlyAnnotation(ad.annotationType().getClassName())) {
                                it.remove();
                                prunedAnnotations++;
                            } else {
                                keptAnnotations++;
                            }
                        }
                    } catch (UnsupportedOperationException ignored) {
                    }
                }
            }

            LOGGER.info(
                "[AutisnauticsClientPerf] Trimmed ModFileScanData after load: cleared {} ClassData, pruned {} startup annotations, kept {} runtime annotations",
                clearedClasses, prunedAnnotations, keptAnnotations
            );
        } catch (Throwable t) {
            LOGGER.warn("[AutisnauticsClientPerf] Failed trimming ModFileScanData: {}", t.toString());
        }
    }

    private static boolean isStartupOnlyAnnotation(String className) {
        if (className == null) {
            return false;
        }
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
