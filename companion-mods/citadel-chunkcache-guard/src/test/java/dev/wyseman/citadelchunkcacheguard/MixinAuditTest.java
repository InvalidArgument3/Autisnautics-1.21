package dev.wyseman.citadelchunkcacheguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Verifies against the pinned shipped jars that:
 * <ol>
 *   <li>Every target class, method descriptor, and shadowed field exists in Citadel / Alex's Mobs.</li>
 *   <li>{@code ChunkCache.<init>} stores locals 6 ({@code i}) and 7 ({@code j}) strictly before {@code MULTIANEWARRAY}.</li>
 *   <li>No {@code @Mixin} target is itself a mixin class, and no non-mixin class lives in the mixin package.</li>
 * </ol>
 */
class MixinAuditTest {

    private static Path propPath(String key) {
        String val = System.getProperty(key);
        assertNotNull(val, "Missing system property " + key);
        Path p = Path.of(val);
        assertTrue(Files.exists(p), "Path does not exist for " + key + ": " + p);
        return p;
    }

    @Test
    void verifyPinnedJarTargetsAndChunkCacheLayout() throws Exception {
        Path citadelJar = propPath("citadel.jar");
        Path alexsMobsJar = propPath("alexsmobs.jar");

        // Citadel ChunkCache
        ClassNode chunkCache = readClass(citadelJar,
            "com/github/alexthe666/citadel/server/entity/pathfinding/raycoms/ChunkCache");
        MethodNode ccInit = requireMethod(chunkCache, "<init>",
            "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;ILnet/minecraft/world/level/dimension/DimensionType;)V");
        requireField(chunkCache, "chunkX", "I");
        requireField(chunkCache, "chunkZ", "I");
        requireField(chunkCache, "chunkArray", "[[Lnet/minecraft/world/level/chunk/LevelChunk;");
        requireField(chunkCache, "empty", "Z");

        // Verify local 6 (endChunkX) and local 7 (endChunkZ) are each stored once before MULTIANEWARRAY
        int store6Count = 0;
        int store7Count = 0;
        int store6Idx = -1;
        int store7Idx = -1;
        int multiNewIdx = -1;
        int idx = 0;
        for (AbstractInsnNode insn : ccInit.instructions) {
            if (insn instanceof VarInsnNode v && v.getOpcode() == Opcodes.ISTORE) {
                if (v.var == 6) {
                    store6Count++;
                    store6Idx = idx;
                } else if (v.var == 7) {
                    store7Count++;
                    store7Idx = idx;
                }
            } else if (insn instanceof MultiANewArrayInsnNode m
                && "[[Lnet/minecraft/world/level/chunk/LevelChunk;".equals(m.desc)) {
                multiNewIdx = idx;
            }
            idx++;
        }
        assertEquals(1, store6Count, "Expected exactly one ISTORE to slot 6 (endChunkX)");
        assertEquals(1, store7Count, "Expected exactly one ISTORE to slot 7 (endChunkZ)");
        assertTrue(multiNewIdx > 0, "Expected MULTIANEWARRAY for LevelChunk[][]");
        assertTrue(store6Idx < store7Idx && store7Idx < multiNewIdx,
            "Expected ISTORE 6 < ISTORE 7 < MULTIANEWARRAY");

        // Citadel AbstractPathJob
        ClassNode pathJob = readClass(citadelJar,
            "com/github/alexthe666/citadel/server/entity/pathfinding/raycoms/pathjobs/AbstractPathJob");
        requireField(pathJob, "world", "Lnet/minecraft/world/level/LevelReader;");
        requireMethod(pathJob, "call", "()Lnet/minecraft/world/level/pathfinder/Path;");
        requireMethod(pathJob, "search", "()Lnet/minecraft/world/level/pathfinder/Path;");

        // Alex's Mobs EntityLeafcutterAnt
        ClassNode ant = readClass(alexsMobsJar,
            "com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt");
        requireField(ant, "hivePos", "Lnet/minecraft/core/BlockPos;");
        requireMethod(ant, "isHiveValid", "()Z");
        requireMethod(ant, "hasHive", "()Z");
        requireMethod(ant, "getHivePos", "()Lnet/minecraft/core/BlockPos;");

        // Alex's Mobs EntityLeafcutterAnt$ReturnToHiveGoal
        ClassNode goal = readClass(alexsMobsJar,
            "com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt$ReturnToHiveGoal");
        requireField(goal, "hivePos", "Lnet/minecraft/core/BlockPos;");
        requireField(goal, "this$0", "Lcom/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt;");
        requireMethod(goal, "canUse", "()Z");
        requireMethod(goal, "canContinueToUse", "()Z");
        requireMethod(goal, "startMovingToFar", "(Lnet/minecraft/core/BlockPos;)Z");
    }

    @Test
    void verifyNoMixinIntoMixinAndCleanMixinPackage() throws Exception {
        Path classesDir = propPath("mod.classes.dir");
        Path citadelJar = propPath("citadel.jar");
        Path alexsMobsJar = propPath("alexsmobs.jar");
        Path sableJar = propPath("sable.jar");
        Path mixinDir = classesDir.resolve("dev/wyseman/citadelchunkcacheguard/mixin");
        assertTrue(Files.isDirectory(mixinDir), "Expected compiled mixin directory: " + mixinDir);

        try (var stream = Files.walk(mixinDir)) {
            List<Path> classFiles = stream.filter(p -> p.toString().endsWith(".class")).toList();
            assertEquals(4, classFiles.size(), "Expected exactly 4 mixin classes in mixin package");
            for (Path cls : classFiles) {
                List<String> targets = mixinTargets(cls);
                assertTrue(!targets.isEmpty(), "Non-mixin class inside mixin package: " + cls);
                for (String target : targets) {
                    assertNotMixinClass(citadelJar, target);
                    assertNotMixinClass(alexsMobsJar, target);
                    assertNotMixinClass(sableJar, target);
                }
            }
        }
    }

    private static ClassNode readClass(Path jar, String internalName) throws Exception {
        try (JarFile jf = new JarFile(jar.toFile())) {
            var entry = jf.getEntry(internalName + ".class");
            assertNotNull(entry, "Missing class " + internalName + " in " + jar);
            ClassNode node = new ClassNode();
            try (InputStream in = jf.getInputStream(entry)) {
                new ClassReader(in).accept(node, 0);
            }
            return node;
        }
    }

    private static MethodNode requireMethod(ClassNode node, String name, String desc) {
        for (MethodNode m : node.methods) {
            if (name.equals(m.name) && desc.equals(m.desc)) {
                return m;
            }
        }
        throw new AssertionError("Missing method " + node.name + "." + name + desc);
    }

    private static void requireField(ClassNode node, String name, String desc) {
        for (FieldNode f : node.fields) {
            if (name.equals(f.name) && desc.equals(f.desc)) {
                return;
            }
        }
        throw new AssertionError("Missing field " + node.name + "." + name + ":" + desc);
    }

    private static List<String> mixinTargets(Path classFile) throws Exception {
        List<String> targets = new ArrayList<>();
        ClassReader cr = new ClassReader(Files.readAllBytes(classFile));
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(descriptor)) {
                    return null;
                }
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(String name, Object value) {
                        if (value instanceof org.objectweb.asm.Type t) {
                            targets.add(t.getInternalName());
                        } else if (value instanceof String s) {
                            targets.add(s.replace('.', '/'));
                        }
                    }

                    @Override
                    public AnnotationVisitor visitArray(String name) {
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String n, Object value) {
                                if (value instanceof org.objectweb.asm.Type t) {
                                    targets.add(t.getInternalName());
                                } else if (value instanceof String s) {
                                    targets.add(s.replace('.', '/'));
                                }
                            }
                        };
                    }
                };
            }
        }, 0);
        return targets;
    }

    private static void assertNotMixinClass(Path jar, String internalName) throws Exception {
        try (JarFile jf = new JarFile(jar.toFile())) {
            var entry = jf.getEntry(internalName + ".class");
            if (entry == null) {
                return;
            }
            ClassNode node = new ClassNode();
            try (InputStream in = jf.getInputStream(entry)) {
                new ClassReader(in).accept(node, 0);
            }
            if (node.visibleAnnotations != null) {
                for (var a : node.visibleAnnotations) {
                    assertTrue(!"Lorg/spongepowered/asm/mixin/Mixin;".equals(a.desc),
                        "Target " + internalName + " is itself a @Mixin class in " + jar);
                }
            }
            if (node.invisibleAnnotations != null) {
                for (var a : node.invisibleAnnotations) {
                    assertTrue(!"Lorg/spongepowered/asm/mixin/Mixin;".equals(a.desc),
                        "Target " + internalName + " is itself a @Mixin class in " + jar);
                }
            }
        }
    }
}
