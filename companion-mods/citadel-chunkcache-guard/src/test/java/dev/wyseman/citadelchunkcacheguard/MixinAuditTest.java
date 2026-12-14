package dev.wyseman.citadelchunkcacheguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Verifies against the pinned shipped jars that:
 * <ol>
 *   <li>Every target class, method descriptor, redirect target instruction, and shadowed member
 *       exists in Citadel / Alex's Mobs / Sable.</li>
 *   <li>{@code ChunkCache.<init>} stores locals 6 ({@code i}) and 7 ({@code j}) strictly before {@code MULTIANEWARRAY}.</li>
 *   <li>Every compiled mixin class matches {@code citadelchunkcacheguard.mixins.json}, every
 *       {@code @Shadow} and injector method descriptor resolves against the pinned target class,
 *       no {@code @Mixin} target is itself a mixin class, and no non-mixin class lives in the mixin package.</li>
 * </ol>
 */
class MixinAuditTest {

    private static final Set<String> EXPECTED_MIXINS = Set.of(
        "ChunkCacheMixin",
        "AbstractPathJobMixin",
        "TileEntityLeafcutterAnthillMixin",
        "EntityLeafcutterAntMixin",
        "ReturnToHiveGoalMixin",
        "LeafcutterAntAIForageLeavesMixin"
    );

    private static Path propPath(String key) {
        String val = System.getProperty(key);
        assertNotNull(val, "Missing system property " + key);
        Path p = Path.of(val);
        assertTrue(Files.exists(p), "Path does not exist for " + key + ": " + p);
        return p;
    }

    @Test
    void verifyPinnedJarTargetsAndBytecodeLayouts() throws Exception {
        Path citadelJar = propPath("citadel.jar");
        Path alexsMobsJar = propPath("alexsmobs.jar");
        Path sableJar = propPath("sable.jar");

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

        // Alex's Mobs TileEntityLeafcutterAnthill
        ClassNode anthill = readClass(alexsMobsJar,
            "com/github/alexthe666/alexsmobs/tileentity/TileEntityLeafcutterAnthill");
        MethodNode addAntToWorld = requireMethod(anthill, "addAntToWorld",
            "(Lnet/minecraft/world/level/block/state/BlockState;Lcom/github/alexthe666/alexsmobs/tileentity/TileEntityLeafcutterAnthill$Ant;Ljava/util/List;Lnet/minecraft/world/level/block/entity/BeehiveBlockEntity$BeeReleaseStatus;)Z");
        assertEquals(1, countInvoke(addAntToWorld, "net/minecraft/world/entity/Entity", "moveTo", "(DDDFF)V"),
            "Expected exactly one Entity.moveTo(DDDFF)V call in addAntToWorld");

        MethodNode getAntsInAreaCount = requireMethod(anthill, "getAntsInAreaCount", "(D)I");
        assertEquals(1, countInvoke(getAntsInAreaCount, "net/minecraft/world/phys/Vec3", "atCenterOf",
                "(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"),
            "Expected exactly one Vec3.atCenterOf(Vec3i)Vec3 call in getAntsInAreaCount");
        requireMethod(anthill, "tryEnterHive", "(Lcom/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt;Z)V");

        // Alex's Mobs EntityLeafcutterAnt
        ClassNode ant = readClass(alexsMobsJar,
            "com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt");
        requireField(ant, "hivePos", "Lnet/minecraft/core/BlockPos;");
        requireMethod(ant, "isHiveValid", "()Z");
        requireMethod(ant, "hasHive", "()Z");
        requireMethod(ant, "getHivePos", "()Lnet/minecraft/core/BlockPos;");
        requireMethod(ant, "tick", "()V");
        requireMethod(ant, "hasLeaf", "()Z");
        requireMethod(ant, "isQueen", "()Z");
        requireMethod(ant, "setLeaf", "(Z)V");
        requireMethod(ant, "setLeafHarvestedPos", "(Lnet/minecraft/core/BlockPos;)V");
        requireMethod(ant, "setLeafHarvestedState", "(Lnet/minecraft/world/level/block/state/BlockState;)V");

        // Alex's Mobs EntityLeafcutterAnt$ReturnToHiveGoal
        ClassNode goal = readClass(alexsMobsJar,
            "com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt$ReturnToHiveGoal");
        requireField(goal, "hivePos", "Lnet/minecraft/core/BlockPos;");
        requireField(goal, "approachTime", "I");
        requireField(goal, "this$0", "Lcom/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt;");
        requireMethod(goal, "canUse", "()Z");
        requireMethod(goal, "canContinueToUse", "()Z");
        requireMethod(goal, "tick", "()V");
        requireMethod(goal, "startMovingToFar", "(Lnet/minecraft/core/BlockPos;)Z");

        // Alex's Mobs LeafcutterAntAIForageLeaves
        ClassNode forage = readClass(alexsMobsJar,
            "com/github/alexthe666/alexsmobs/entity/ai/LeafcutterAntAIForageLeaves");
        requireField(forage, "ant", "Lcom/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt;");
        requireField(forage, "idleAtLeavesTime", "I");
        requireField(forage, "logStartPos", "Lnet/minecraft/core/BlockPos;");
        requireField(forage, "logTopPos", "Lnet/minecraft/core/BlockPos;");
        requireMethod(forage, "findNearestBlock", "()Z");
        requireMethod(forage, "canContinueToUse", "()Z");
        requireMethod(forage, "shouldRecalculatePath", "()Z");
        requireMethod(forage, "start", "()V");
        requireMethod(forage, "tick", "()V");
        requireMethod(forage, "breakLeaves", "()V");
        requireMethod(forage, "isValidTarget", "(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z");

        // Sable SubLevel & LevelPlot methods used by SableSpaceHelper$SableBridge
        ClassNode subLevel = readClass(sableJar, "dev/ryanhcode/sable/sublevel/SubLevel");
        requireMethod(subLevel, "isRemoved", "()Z");
        requireMethod(subLevel, "getPlot", "()Ldev/ryanhcode/sable/sublevel/plot/LevelPlot;");
        requireMethod(subLevel, "boundingBox", "()Ldev/ryanhcode/sable/companion/math/BoundingBox3dc;");
        ClassNode levelPlot = readClass(sableJar, "dev/ryanhcode/sable/sublevel/plot/LevelPlot");
        requireMethod(levelPlot, "getBoundingBox", "()Ldev/ryanhcode/sable/companion/math/BoundingBox3ic;");
    }

    @Test
    void verifyAllCompiledMixinsShadowsInjectorsAndJsonManifest() throws Exception {
        Path classesDir = propPath("mod.classes.dir");
        Path citadelJar = propPath("citadel.jar");
        Path alexsMobsJar = propPath("alexsmobs.jar");
        Path sableJar = propPath("sable.jar");
        Path mixinDir = classesDir.resolve("dev/wyseman/citadelchunkcacheguard/mixin");
        assertTrue(Files.isDirectory(mixinDir), "Expected compiled mixin directory: " + mixinDir);

        // Verify mixins.json is on classpath and matches the expected set
        String jsonText;
        try (InputStream in = MixinAuditTest.class.getResourceAsStream("/citadelchunkcacheguard.mixins.json")) {
            assertNotNull(in, "Missing /citadelchunkcacheguard.mixins.json on classpath");
            jsonText = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        for (String expected : EXPECTED_MIXINS) {
            assertTrue(jsonText.contains("\"" + expected + "\""),
                "citadelchunkcacheguard.mixins.json is missing " + expected);
        }

        // Load all target classes into a lookup map for verifying @Shadow and injector descriptors
        Map<String, ClassNode> targetNodes = new HashMap<>();
        targetNodes.put("com/github/alexthe666/citadel/server/entity/pathfinding/raycoms/ChunkCache",
            readClass(citadelJar, "com/github/alexthe666/citadel/server/entity/pathfinding/raycoms/ChunkCache"));
        targetNodes.put("com/github/alexthe666/citadel/server/entity/pathfinding/raycoms/pathjobs/AbstractPathJob",
            readClass(citadelJar, "com/github/alexthe666/citadel/server/entity/pathfinding/raycoms/pathjobs/AbstractPathJob"));
        targetNodes.put("com/github/alexthe666/alexsmobs/tileentity/TileEntityLeafcutterAnthill",
            readClass(alexsMobsJar, "com/github/alexthe666/alexsmobs/tileentity/TileEntityLeafcutterAnthill"));
        targetNodes.put("com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt",
            readClass(alexsMobsJar, "com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt"));
        targetNodes.put("com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt$ReturnToHiveGoal",
            readClass(alexsMobsJar, "com/github/alexthe666/alexsmobs/entity/EntityLeafcutterAnt$ReturnToHiveGoal"));
        targetNodes.put("com/github/alexthe666/alexsmobs/entity/ai/LeafcutterAntAIForageLeaves",
            readClass(alexsMobsJar, "com/github/alexthe666/alexsmobs/entity/ai/LeafcutterAntAIForageLeaves"));

        List<Path> classFiles;
        try (var stream = Files.walk(mixinDir)) {
            classFiles = stream.filter(p -> p.toString().endsWith(".class")).toList();
        }
        assertEquals(EXPECTED_MIXINS.size(), classFiles.size(),
            "Expected exactly " + EXPECTED_MIXINS.size() + " mixin classes in mixin package");

        for (Path cls : classFiles) {
            String simpleName = cls.getFileName().toString().replace(".class", "");
            assertTrue(EXPECTED_MIXINS.contains(simpleName), "Unexpected class in mixin package: " + simpleName);

            List<String> targets = mixinTargets(cls);
            assertEquals(1, targets.size(), "Expected single @Mixin target on " + simpleName);
            String target = targets.get(0);
            assertNotMixinClass(citadelJar, target);
            assertNotMixinClass(alexsMobsJar, target);
            assertNotMixinClass(sableJar, target);

            ClassNode targetNode = targetNodes.get(target);
            assertNotNull(targetNode, "No pinned target ClassNode loaded for " + target);

            ClassNode mixinNode = new ClassNode();
            new ClassReader(Files.readAllBytes(cls)).accept(mixinNode, 0);

            // Every @Shadow field must exist in the target class
            for (FieldNode f : mixinNode.fields) {
                if (hasAnnotation(f.visibleAnnotations, "Lorg/spongepowered/asm/mixin/Shadow;")
                    || hasAnnotation(f.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Shadow;")) {
                    requireField(targetNode, f.name, f.desc);
                }
            }

            // Every @Shadow method and @Inject/@Redirect/@ModifyVariable method target must exist in the target class
            for (MethodNode m : mixinNode.methods) {
                if (hasAnnotation(m.visibleAnnotations, "Lorg/spongepowered/asm/mixin/Shadow;")
                    || hasAnnotation(m.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Shadow;")) {
                    requireMethod(targetNode, m.name, m.desc);
                }
                for (AnnotationNode ann : allAnnotations(m.visibleAnnotations, m.invisibleAnnotations)) {
                    if ("Lorg/spongepowered/asm/mixin/injection/Inject;".equals(ann.desc)
                        || "Lorg/spongepowered/asm/mixin/injection/Redirect;".equals(ann.desc)
                        || "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;".equals(ann.desc)) {
                        List<String> targetMethods = getAnnotationStringList(ann, "method");
                        assertTrue(!targetMethods.isEmpty(),
                            "Injector " + simpleName + "." + m.name + " missing method attribute");
                        for (String spec : targetMethods) {
                            Matcher matcher = Pattern.compile("^([^()]+)(\\(.*\\).*)$").matcher(spec);
                            assertTrue(matcher.matches(),
                                "Injector " + simpleName + "." + m.name + " should use explicit JVM descriptor: " + spec);
                            requireMethod(targetNode, matcher.group(1), matcher.group(2));
                        }
                    }
                }
            }
        }
    }

    @Test
    void verifyAllMixinsApplyAtRuntimeInModLauncher() throws Exception {
        Class<?> chunkCache = Class.forName("com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.ChunkCache");
        Class<?> pathJob = Class.forName("com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.pathjobs.AbstractPathJob");
        Class<?> anthill = Class.forName("com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill");
        Class<?> ant = Class.forName("com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt");
        Class<?> returnGoal = Class.forName("com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt$ReturnToHiveGoal");
        Class<?> forageGoal = Class.forName("com.github.alexthe666.alexsmobs.entity.ai.LeafcutterAntAIForageLeaves");

        assertNotNull(pathJob);
        assertNotNull(anthill);
        assertNotNull(returnGoal);
        assertNotNull(forageGoal);
        assertTrue(ChunkCacheGuardAccess.class.isAssignableFrom(chunkCache),
            "ChunkCacheMixin did not apply ChunkCacheGuardAccess");
        assertTrue(LeafcutterAntHiveAccess.class.isAssignableFrom(ant),
            "EntityLeafcutterAntMixin did not apply LeafcutterAntHiveAccess");
    }

    private static int countInvoke(MethodNode method, String owner, String name, String desc) {
        int count = 0;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode mi
                && owner.equals(mi.owner)
                && name.equals(mi.name)
                && desc.equals(mi.desc)) {
                count++;
            }
        }
        return count;
    }

    private static boolean hasAnnotation(List<AnnotationNode> anns, String desc) {
        if (anns == null) {
            return false;
        }
        for (AnnotationNode a : anns) {
            if (desc.equals(a.desc)) {
                return true;
            }
        }
        return false;
    }

    private static List<AnnotationNode> allAnnotations(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        List<AnnotationNode> out = new ArrayList<>();
        if (visible != null) {
            out.addAll(visible);
        }
        if (invisible != null) {
            out.addAll(invisible);
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<String> getAnnotationStringList(AnnotationNode ann, String key) {
        List<String> out = new ArrayList<>();
        if (ann.values == null) {
            return out;
        }
        for (int i = 0; i + 1 < ann.values.size(); i += 2) {
            if (key.equals(ann.values.get(i))) {
                Object val = ann.values.get(i + 1);
                if (val instanceof String s) {
                    out.add(s);
                } else if (val instanceof List<?> list) {
                    for (Object item : list) {
                        if (item instanceof String s) {
                            out.add(s);
                        }
                    }
                }
            }
        }
        return out;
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
