package dev.wyseman.autisnauticsclientperf;

import cpw.mods.modlauncher.Launcher;
import cpw.mods.modlauncher.api.IEnvironment;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

import java.lang.module.ModuleReference;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.Path;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ModFileScanDataCleanup {
    private ModFileScanDataCleanup() {}

    // Load-complete work runs once on the main thread after parallel mod loading.
    static void runOnce() {
        trimScanData();
        if (Boolean.parseBoolean(System.getProperty("autis.cleanAudit", "true"))) {
            clearMixinLocalsCache();
            clearTransformerAuditTrail();
        }
        if (Boolean.parseBoolean(System.getProperty("autis.cleanUnionFs", "false"))) {
            closeOrphanedUnionFileSystems();
        }
    }

    private static void trimScanData() {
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

    private static void clearMixinLocalsCache() {
        try {
            Class<?> localsClass = Class.forName("org.spongepowered.asm.util.Locals");
            Field f = localsClass.getDeclaredField("calculatedLocalVariables");
            f.setAccessible(true);
            if (f.get(null) instanceof Map<?, ?> map) {
                int size = map.size();
                map.clear();
                AutisnauticsClientPerfMod.LOGGER.info("Cleared Mixin Locals cache ({} entries)", size);
            }
        } catch (Throwable t) {
            AutisnauticsClientPerfMod.LOGGER.warn("Could not clear Mixin Locals cache: {}", t.toString());
        }
    }

    private static void clearTransformerAuditTrail() {
        try {
            var opt = Launcher.INSTANCE.environment().getProperty(IEnvironment.Keys.AUDITTRAIL.get());
            if (opt.isPresent()) {
                Object trail = opt.get();
                Field f = trail.getClass().getDeclaredField("audit");
                f.setAccessible(true);
                if (f.get(trail) instanceof Map<?, ?> map) {
                    int size = map.size();
                    map.clear();
                    AutisnauticsClientPerfMod.LOGGER.info("Cleared ModLauncher TransformerAuditTrail ({} entries)", size);
                }
            }
        } catch (Throwable t) {
            AutisnauticsClientPerfMod.LOGGER.warn("Could not clear TransformerAuditTrail: {}", t.toString());
        }
    }

    /**
     * Closes orphaned UnionFileSystem instances left in UnionFileSystemProvider.fileSystems
     * after FML mod discovery / JarInJar scanning. Keeps every FileSystem referenced by
     * active ModFiles, ModuleLayers, or resource packs.
     */
    private static void closeOrphanedUnionFileSystems() {
        try {
            FileSystemProvider unionProvider = null;
            for (var p : FileSystemProvider.installedProviders()) {
                if ("union".equals(p.getScheme())) {
                    unionProvider = p;
                    break;
                }
            }
            if (unionProvider == null) return;
            final FileSystemProvider provider = unionProvider;

            Field fsMapField = provider.getClass().getDeclaredField("fileSystems");
            fsMapField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, FileSystem> fsMap = (Map<String, FileSystem>) fsMapField.get(provider);
            if (fsMap == null || fsMap.isEmpty()) return;

            Set<FileSystem> active = Collections.newSetFromMap(new IdentityHashMap<>());

            // 1. Protect all active ModFiles and their basepaths
            for (var modFileInfo : ModList.get().getModFiles()) {
                try {
                    var secureJar = modFileInfo.getFile().getSecureJar();
                    if (secureJar != null) {
                        Path root = secureJar.getRootPath();
                        if (root != null) {
                            markActiveRecursive(root.getFileSystem(), active);
                        }
                    }
                } catch (Throwable ignored) {}
            }

            // 2. Protect all ModuleLayer union URIs (boot + game + plugin layers)
            List<ModuleLayer> layers = new ArrayList<>();
            collectLayers(AutisnauticsClientPerfMod.class.getModule().getLayer(), layers);
            collectLayers(ModuleLayer.boot(), layers);
            for (ModuleLayer layer : layers) {
                for (var rm : layer.configuration().modules()) {
                    ModuleReference ref = rm.reference();
                    ref.location().ifPresent(uri -> protectUri(uri, provider, active));
                }
            }

            // 3. Protect any resource pack union filesystems
            try {
                var mc = Minecraft.getInstance();
                if (mc != null && mc.getResourcePackRepository() != null) {
                    for (var pack : mc.getResourcePackRepository().getAvailablePacks()) {
                        try (var res = pack.open()) {
                            // PathPackResources holds a Path whose FileSystem may be a UnionFileSystem
                            for (Field f : res.getClass().getDeclaredFields()) {
                                if (Path.class.isAssignableFrom(f.getType())) {
                                    f.setAccessible(true);
                                    if (f.get(res) instanceof Path p) {
                                        markActiveRecursive(p.getFileSystem(), active);
                                    }
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                }
            } catch (Throwable ignored) {}

            // Snapshot values before closing (close() mutates fsMap via removeFileSystem)
            List<Map.Entry<String, FileSystem>> snapshot = new ArrayList<>(fsMap.entrySet());
            int closed = 0;
            int kept = 0;
            for (var entry : snapshot) {
                FileSystem fs = entry.getValue();
                if (fs == null || active.contains(fs)) {
                    kept++;
                    continue;
                }
                try {
                    fs.close();
                    closed++;
                } catch (Throwable ignored) {}
            }
            AutisnauticsClientPerfMod.LOGGER.info(
                "Closed {} orphaned UnionFileSystems (kept {} active of {} total)",
                closed, kept, snapshot.size()
            );
        } catch (Throwable t) {
            AutisnauticsClientPerfMod.LOGGER.warn("Could not clean orphaned UnionFileSystems: {}", t.toString());
        }
    }

    private static void collectLayers(ModuleLayer layer, List<ModuleLayer> out) {
        if (layer == null || out.contains(layer)) return;
        out.add(layer);
        for (ModuleLayer parent : layer.parents()) {
            collectLayers(parent, out);
        }
    }

    private static void protectUri(URI uri, FileSystemProvider unionProvider, Set<FileSystem> active) {
        if (uri == null || !"union".equals(uri.getScheme())) return;
        try {
            FileSystem fs = unionProvider.getFileSystem(uri);
            if (fs != null) markActiveRecursive(fs, active);
        } catch (Throwable ignored) {}
    }

    private static void markActiveRecursive(FileSystem fs, Set<FileSystem> active) {
        if (fs == null || !active.add(fs)) return;
        try {
            Field bpField = fs.getClass().getDeclaredField("basepaths");
            bpField.setAccessible(true);
            if (bpField.get(fs) instanceof List<?> paths) {
                for (Object o : paths) {
                    if (o instanceof Path p) {
                        markActiveRecursive(p.getFileSystem(), active);
                    }
                }
            }
        } catch (Throwable ignored) {}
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
