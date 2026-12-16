package dev.wyseman.renderflushguard;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Asserts (a) every mixin target signature exists in the shipped jars and
 * (b) no {@code @Mixin} target of ours is itself a mixin class in a shipped
 * jar. (b) is the check whose absence let the first build ship a
 * mixin-into-mixin target ({@code dev.ryanhcode.sable.mixin.particle.ParticleMixin}),
 * which production Mixin rejects as an invalid class during mod construction.
 *
 * args: kubejsJar irisJar classesDir minecraftJar [extraJar...] — extra jars (e.g. the
 * shipped Sable jar) are also scanned for mixin-class targets.
 */
public final class MixinAudit {
    static final List<String> mixinClassAnnotations = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        String kubejsJar = args[0];
        String irisJar = args[1];
        Path classesDir = Path.of(args[2]);

        requireMethod(kubejsJar, "dev/latvian/mods/kubejs/client/highlight/HighlightRenderer",
            "updateDepth", "(Lnet/minecraft/client/Minecraft;)V");
        requireMethod(irisJar, "net/irisshaders/batchedentityrendering/impl/SegmentedBufferBuilder",
            "clearBuffers", "(I)V");
        requireMethod(irisJar, "net/irisshaders/batchedentityrendering/impl/SegmentedBufferBuilder",
            "getBuffer", "(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;");
        requireMethod(irisJar, "net/irisshaders/batchedentityrendering/impl/ByteBufferBuilderHolder",
            "deleteOrClear", "(I)Z");
        requireMethod(irisJar, "net/irisshaders/batchedentityrendering/impl/FullyBufferedMultiBufferSource",
            "getTargetClearTime", "()I");
        requireMethod(args[3], "net/minecraft/util/CubicSampler", "gaussianSampleVec3",
            "(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;");

        String moreRedJar = args[4];
        String gngJar = args[5];
        requireStaticMethod(moreRedJar, "commoble/morered/client/ColorHandlers", "getRedAlloyWireBlockTint",
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;"
                + "Lnet/minecraft/core/BlockPos;I)I");
        requireStaticMethod(gngJar, "com/rieno/gadgetsandgizmos/lib/client/render/HologramProjectionRenderer", "blockColor",
            "(Lnet/minecraft/client/renderer/block/model/BakedQuad;"
                + "Lcom/rieno/gadgetsandgizmos/lib/hologram/HologramChunk$SurfaceBlock;"
                + "Lcom/rieno/gadgetsandgizmos/lib/hologram/HologramChunk;)I");
        requireCallCount(gngJar, "com/rieno/gadgetsandgizmos/lib/client/render/HologramProjectionRenderer", "blockColor",
            "net/minecraft/client/color/block/BlockColors", "getColor",
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;"
                + "Lnet/minecraft/core/BlockPos;I)I", 1);

        // (b) scan our own compiled mixin classes for @Mixin targets, then
        // verify each target class carries no @Mixin annotation in its jar.
        try (var stream = Files.walk(classesDir)) {
            for (Path p : stream.filter(p -> p.toString().endsWith("Mixin.class")).toList()) {
                for (String target : mixinTargets(p)) {
                    assertNotMixinClass(kubejsJar, target);
                    assertNotMixinClass(irisJar, target);
                    for (int i = 3; i < args.length; i++) {
                        assertNotMixinClass(args[i], target);
                    }
                }
            }
        }
        System.out.println("MixinAudit OK");
    }

    static List<String> mixinTargets(Path classFile) throws Exception {
        List<String> targets = new ArrayList<>();
        ClassReader cr = new ClassReader(Files.readAllBytes(classFile));
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if (!descriptor.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return null;
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(String name, Object value) {
                        if (value instanceof org.objectweb.asm.Type t) {
                            targets.add(t.getInternalName());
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

                    @Override
                    public void visitEnum(String name, String descriptor2, String value) {
                        // targets="..." string form used by some mixins
                        if (name.equals("targets") && value != null) targets.add(value.replace('.', '/'));
                    }
                };
            }
        }, 0);
        return targets;
    }

    static void assertNotMixinClass(String jar, String internalName) throws Exception {
        try (JarFile jf = new JarFile(Path.of(jar).toFile())) {
            var e = jf.getEntry(internalName + ".class");
            if (e == null) return; // target lives in another jar; other audits cover it
            ClassNode node = new ClassNode();
            try (InputStream in = jf.getInputStream(e)) {
                new ClassReader(in).accept(node, 0);
            }
            if (node.visibleAnnotations != null) {
                for (var a : node.visibleAnnotations) {
                    if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) {
                        throw new AssertionError(
                            "mixin-into-mixin target: " + internalName + " in " + jar + " is itself a @Mixin class");
                    }
                }
            }
            if (node.invisibleAnnotations != null) {
                for (var a : node.invisibleAnnotations) {
                    if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) {
                        throw new AssertionError(
                            "mixin-into-mixin target: " + internalName + " in " + jar + " is itself a @Mixin class");
                    }
                }
            }
        }
    }

    static void requireStaticMethod(String jar, String cls, String name, String desc) throws Exception {
        MethodNode m = findMethod(jar, cls, name, desc);
        if ((m.access & Opcodes.ACC_STATIC) == 0) throw new AssertionError(cls + "." + name + desc + " is not static");
    }

    /** The WrapOperation in HologramBlockColorMixin needs exactly one such call site to wrap. */
    static void requireCallCount(String jar, String cls, String method, String owner, String callName,
                                 String callDesc, int expected) throws Exception {
        MethodNode target = null;
        try (JarFile jf = new JarFile(Path.of(jar).toFile())) {
            ClassNode node = new ClassNode();
            try (InputStream in = jf.getInputStream(jf.getEntry(cls + ".class"))) {
                new ClassReader(in).accept(node, 0);
            }
            for (MethodNode m : node.methods) {
                if (m.name.equals(method)) target = m;
            }
        }
        if (target == null) throw new AssertionError("missing " + cls + "." + method);
        int count = 0;
        for (var insn : target.instructions) {
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call
                && call.owner.equals(owner) && call.name.equals(callName) && call.desc.equals(callDesc)) {
                count++;
            }
        }
        if (count != expected) {
            throw new AssertionError(cls + "." + method + " calls " + owner + "." + callName + " " + count
                + " times, expected " + expected);
        }
    }

    static MethodNode findMethod(String jar, String cls, String name, String desc) throws Exception {
        try (JarFile jf = new JarFile(Path.of(jar).toFile())) {
            var e = jf.getEntry(cls + ".class");
            if (e == null) throw new AssertionError("missing class " + cls + " in " + jar);
            ClassNode node = new ClassNode();
            try (InputStream in = jf.getInputStream(e)) {
                new ClassReader(in).accept(node, 0);
            }
            for (MethodNode m : node.methods) {
                if (m.name.equals(name) && m.desc.equals(desc)) return m;
            }
            throw new AssertionError("missing " + cls + "." + name + desc);
        }
    }

    static void requireMethod(String jar, String cls, String name, String desc) throws Exception {
        try (JarFile jf = new JarFile(Path.of(jar).toFile())) {
            var e = jf.getEntry(cls + ".class");
            if (e == null) throw new AssertionError("missing class " + cls + " in " + jar);
            ClassNode node = new ClassNode();
            try (InputStream in = jf.getInputStream(e)) {
                new ClassReader(in).accept(node, 0);
            }
            for (MethodNode m : node.methods) {
                if (m.name.equals(name) && m.desc.equals(desc)) return;
            }
            throw new AssertionError("missing " + cls + "." + name + desc);
        }
    }
}
