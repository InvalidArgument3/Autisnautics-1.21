package dev.wyseman.strutsfix;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Verifies the compiled StrutBlockEntityMixin against Mojmap Minecraft 1.21.1
 * and struts-1.3.1.jar bytecode signatures.
 */
public final class MixinAudit {
    private static final String TARGET_BE = "com/cake/struts/content/block/StrutBlockEntity.class";
    private static final String TARGET_NODE = "com/cake/struts/content/connection/GirderConnectionNode.class";
    private static final String MC_BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity.class";
    private static final String MC_LEVEL = "net/minecraft/world/level/Level.class";

    private static final List<String> FAILURES = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException("classes mixins.json client-mojmap.jar struts.jar");
        }
        Path classes = Path.of(args[0]);
        String mixinConfig = Files.readString(Path.of(args[1]));
        Path mcJar = Path.of(args[2]);
        Path strutsJar = Path.of(args[3]);

        if (!mixinConfig.contains("\"StrutBlockEntityMixin\"") || !mixinConfig.contains("\"mixins\"")) {
            fail("mixins.json missing expected StrutBlockEntityMixin entry under \"mixins\"");
        }
        if (mixinConfig.contains("\"client\"") || mixinConfig.contains("\"server\"")) {
            fail("mixins.json should target \"mixins\" (both dedicated and integrated server)");
        }

        ClassNode be = classInJar(strutsJar, TARGET_BE);
        ClassNode node = classInJar(strutsJar, TARGET_NODE);
        ClassNode mcBe = classInJar(mcJar, MC_BLOCK_ENTITY);
        ClassNode mcLevel = classInJar(mcJar, MC_LEVEL);

        requireField(be, "connections", "Ljava/util/Set;", Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL);
        requireField(be, "checkNextTick", "Z", Opcodes.ACC_PROTECTED);
        requireMethod(be, "tick", "()V");
        requireMethod(be, "removeConnection", "(Lnet/minecraft/core/BlockPos;)V");
        requireMethod(be, "removeIfEmpty", "()V");
        requireMethod(be, "getConnectionsCopy", "()Ljava/util/Set;");
        requireMethod(node, "absoluteFrom", "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;");

        requireField(mcBe, "level", "Lnet/minecraft/world/level/Level;", Opcodes.ACC_PROTECTED);
        requireMethod(mcBe, "getBlockPos", "()Lnet/minecraft/core/BlockPos;");
        requireField(mcLevel, "isClientSide", "Z", Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL);
        requireMethod(mcLevel, "isLoaded", "(Lnet/minecraft/core/BlockPos;)Z");
        requireMethod(mcLevel, "getBlockEntity", "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;");

        ClassNode mixin = read(Files.readAllBytes(
            classes.resolve("dev/wyseman/strutsfix/mixin/StrutBlockEntityMixin.class")));

        AnnotationNode mixinAnn = annotation(mixin, "Lorg/spongepowered/asm/mixin/Mixin;");
        if (mixinAnn == null) {
            fail("StrutBlockEntityMixin missing @Mixin");
        } else if (!Boolean.FALSE.equals(value(mixinAnn, "remap"))) {
            fail("StrutBlockEntityMixin must set remap = false");
        }

        MethodNode handler = find(mixin, "strutsfix$tick",
            "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V");
        if (handler == null) {
            fail("Missing strutsfix$tick handler");
        } else {
            AnnotationNode injectAnn = annotation(handler, "Lorg/spongepowered/asm/mixin/injection/Inject;");
            if (injectAnn == null) {
                fail("strutsfix$tick missing @Inject");
            } else {
                String method = singleString(injectAnn, "method");
                if (!"tick()V".equals(method)) {
                    fail("strutsfix$tick target " + method + " != tick()V");
                }
                if (!Boolean.TRUE.equals(value(injectAnn, "cancellable"))) {
                    fail("strutsfix$tick must be cancellable = true");
                }
            }

            boolean callsListCopyOf = false;
            boolean callsCancel = false;
            boolean callsRemoveConnection = false;
            boolean callsRemoveIfEmpty = false;
            boolean callsDirectConnectionsIterator = false;
            for (AbstractInsnNode insn : handler.instructions) {
                if (insn instanceof MethodInsnNode call) {
                    if ("java/util/List".equals(call.owner) && "copyOf".equals(call.name)
                        && "(Ljava/util/Collection;)Ljava/util/List;".equals(call.desc)) {
                        callsListCopyOf = true;
                    } else if ("org/spongepowered/asm/mixin/injection/callback/CallbackInfo".equals(call.owner)
                        && "cancel".equals(call.name) && "()V".equals(call.desc)) {
                        callsCancel = true;
                    } else if ("dev/wyseman/strutsfix/mixin/StrutBlockEntityMixin".equals(call.owner)
                        && "removeConnection".equals(call.name)
                        && "(Lnet/minecraft/core/BlockPos;)V".equals(call.desc)) {
                        callsRemoveConnection = true;
                    } else if ("dev/wyseman/strutsfix/mixin/StrutBlockEntityMixin".equals(call.owner)
                        && "removeIfEmpty".equals(call.name) && "()V".equals(call.desc)) {
                        callsRemoveIfEmpty = true;
                    } else if ("java/util/Set".equals(call.owner) && "iterator".equals(call.name)) {
                        callsDirectConnectionsIterator = true;
                    }
                }
            }
            if (!callsCancel) fail("strutsfix$tick does not call ci.cancel()");
            if (!callsListCopyOf) fail("strutsfix$tick does not snapshot connections with List.copyOf");
            if (!callsRemoveConnection) fail("strutsfix$tick does not call removeConnection(BlockPos)");
            if (!callsRemoveIfEmpty) fail("strutsfix$tick does not call removeIfEmpty()");
            if (callsDirectConnectionsIterator) fail("strutsfix$tick still calls Set.iterator() directly");
            System.out.println("  INJECT strutsfix$tick -> tick()V (cancellable, List.copyOf snapshot, no live Set.iterator)");
        }

        if (!FAILURES.isEmpty()) {
            for (String f : FAILURES) {
                System.out.println("FAIL " + f);
            }
            throw new AssertionError(FAILURES.size() + " mixin audit failure(s)");
        }
        System.out.println("mixin audit ok");
    }

    private static void requireField(ClassNode owner, String name, String desc, int requiredFlags) {
        for (FieldNode f : owner.fields) {
            if (name.equals(f.name) && desc.equals(f.desc)) {
                if ((f.access & requiredFlags) != requiredFlags) {
                    fail("Field " + owner.name + "." + name + " missing flags " + requiredFlags + " (has " + f.access + ")");
                } else {
                    System.out.println("TARGET field " + owner.name + "." + name + ":" + desc);
                }
                return;
            }
        }
        fail("Missing field " + owner.name + "." + name + ":" + desc);
    }

    private static void requireMethod(ClassNode owner, String name, String desc) {
        if (find(owner, name, desc) == null) {
            fail("Missing method " + owner.name + "." + name + desc);
        } else {
            System.out.println("TARGET method " + owner.name + "." + name + desc);
        }
    }

    private static MethodNode find(ClassNode owner, String name, String desc) {
        for (MethodNode m : owner.methods) {
            if (name.equals(m.name) && (desc == null || desc.equals(m.desc))) {
                return m;
            }
        }
        return null;
    }

    private static ClassNode classInJar(Path jar, String entryName) throws Exception {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(entryName);
            if (entry == null) {
                fail("Missing " + entryName + " in " + jar);
                ClassNode empty = new ClassNode();
                empty.name = entryName;
                empty.fields = List.of();
                empty.methods = List.of();
                return empty;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                return read(in.readAllBytes());
            }
        }
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }

    private static AnnotationNode annotation(ClassNode cls, String desc) {
        return findAnn(cls.visibleAnnotations, cls.invisibleAnnotations, desc);
    }

    private static AnnotationNode annotation(MethodNode method, String desc) {
        return findAnn(method.visibleAnnotations, method.invisibleAnnotations, desc);
    }

    private static AnnotationNode findAnn(List<AnnotationNode> vis, List<AnnotationNode> invis, String desc) {
        if (vis != null) {
            for (AnnotationNode a : vis) {
                if (desc.equals(a.desc)) return a;
            }
        }
        if (invis != null) {
            for (AnnotationNode a : invis) {
                if (desc.equals(a.desc)) return a;
            }
        }
        return null;
    }

    private static Object value(AnnotationNode ann, String key) {
        if (ann == null || ann.values == null) return null;
        for (int i = 0; i + 1 < ann.values.size(); i += 2) {
            if (key.equals(ann.values.get(i))) {
                return ann.values.get(i + 1);
            }
        }
        return null;
    }

    private static String singleString(AnnotationNode ann, String key) {
        Object val = value(ann, key);
        if (val instanceof String s) return s;
        if (val instanceof List<?> list && list.size() == 1 && list.get(0) instanceof String s) return s;
        return null;
    }

    private static void fail(String message) {
        FAILURES.add(message);
    }
}
