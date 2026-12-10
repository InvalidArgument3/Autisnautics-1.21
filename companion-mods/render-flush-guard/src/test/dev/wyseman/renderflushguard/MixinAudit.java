package dev.wyseman.renderflushguard;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Asserts every mixin target class+method exists in the shipped jars. */
public final class MixinAudit {
    public static void main(String[] args) throws Exception {
        // args: sableJar kubejsJar irisJar
        requireMethod(args[0], "dev/ryanhcode/sable/mixin/particle/ParticleMixin",
            "sable$moveWithSubLevels", "(DDDLcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)V");
        requireMethod(args[0], "dev/ryanhcode/sable/mixinterface/particle/ParticleExtension",
            "sable$getTrackingSubLevel", "()Ldev/ryanhcode/sable/sublevel/SubLevel;");
        requireMethod(args[1], "dev/latvian/mods/kubejs/client/highlight/HighlightRenderer",
            "updateDepth", "(Lnet/minecraft/client/Minecraft;)V");
        requireMethod(args[2], "net/irisshaders/batchedentityrendering/impl/SegmentedBufferBuilder",
            "clearBuffers", "(I)V");
        requireMethod(args[2], "net/irisshaders/batchedentityrendering/impl/SegmentedBufferBuilder",
            "getBuffer", "(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;");
        System.out.println("MixinAudit OK");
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
