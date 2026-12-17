package dev.wyseman.bossbarguard;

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
 * Verifies compiled BossBarGuard mixins against Mojmap Minecraft 1.21.1
 * ({@code BossHealthOverlay}, {@code BossHealthOverlay$1}) and Infernal Mobs
 * 1.21.1.3NF ({@code OverlayBossBar$InfernalMobsHealthBarGuiOverlay}).
 */
public final class MixinAudit {
    private static final String RENDER_DESC =
        "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V";
    private static final String UPDATE_PROGRESS = "(Ljava/util/UUID;F)V";
    private static final String UPDATE_NAME = "(Ljava/util/UUID;Lnet/minecraft/network/chat/Component;)V";
    private static final String UPDATE_STYLE =
        "(Ljava/util/UUID;Lnet/minecraft/world/BossEvent$BossBarColor;Lnet/minecraft/world/BossEvent$BossBarOverlay;)V";
    private static final String UPDATE_PROPERTIES = "(Ljava/util/UUID;ZZZ)V";

    private static final List<String> FAILURES = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            throw new IllegalArgumentException("classes mixins.json client-mojmap.jar infernalmobs.jar");
        }
        Path classes = Path.of(args[0]);
        String mixinConfig = Files.readString(Path.of(args[1]));
        Path mcJar = Path.of(args[2]);
        Path infernalJar = Path.of(args[3]);

        if (!mixinConfig.contains("\"BossHealthOverlayAccessor\"")
            || !mixinConfig.contains("\"BossHealthOverlayHandlerMixin\"")
            || !mixinConfig.contains("\"InfernalOverlayBossBarMixin\"")) {
            fail("mixins.json missing expected client mixins");
        }
        if (mixinConfig.contains("\"server\"") || mixinConfig.contains("\n  \"mixins\"")) {
            fail("mixins.json must be client-only");
        }

        ClassNode overlay = classInJar(mcJar, "net/minecraft/client/gui/components/BossHealthOverlay.class");
        ClassNode handler = classInJar(mcJar, "net/minecraft/client/gui/components/BossHealthOverlay$1.class");
        ClassNode infernalOverlay = classInJar(
            infernalJar,
            "atomicstryker/infernalmobs/client/OverlayBossBar$InfernalMobsHealthBarGuiOverlay.class"
        );

        requireField(overlay, "events", "Ljava/util/Map;");
        requireField(handler, "this$0", "Lnet/minecraft/client/gui/components/BossHealthOverlay;");
        requireMethod(handler, "updateProgress", UPDATE_PROGRESS);
        requireMethod(handler, "updateName", UPDATE_NAME);
        requireMethod(handler, "updateStyle", UPDATE_STYLE);
        requireMethod(handler, "updateProperties", UPDATE_PROPERTIES);

        MethodNode render = requireMethod(infernalOverlay, "render", RENDER_DESC);
        if (render != null) {
            int getUuidCalls = 0;
            for (AbstractInsnNode insn : render.instructions) {
                if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                    && "net/minecraft/world/entity/LivingEntity".equals(call.owner)
                    && "getUUID".equals(call.name)
                    && "()Ljava/util/UUID;".equals(call.desc)) {
                    getUuidCalls++;
                }
            }
            if (getUuidCalls != 2) {
                fail("Expected 2 LivingEntity.getUUID() calls in InfernalMobs render, found " + getUuidCalls);
            } else {
                System.out.println("TARGET InfernalMobs render has 2 LivingEntity.getUUID() calls");
            }
        }

        ClassNode handlerMixin = read(Files.readAllBytes(classes.resolve(
            "dev/wyseman/bossbarguard/mixin/BossHealthOverlayHandlerMixin.class")));
        requireInject(handlerMixin, "bossbarguard$guardUpdateProgress", "updateProgress" + UPDATE_PROGRESS);
        requireInject(handlerMixin, "bossbarguard$guardUpdateName", "updateName" + UPDATE_NAME);
        requireInject(handlerMixin, "bossbarguard$guardUpdateStyle", "updateStyle" + UPDATE_STYLE);
        requireInject(handlerMixin, "bossbarguard$guardUpdateProperties", "updateProperties" + UPDATE_PROPERTIES);

        ClassNode infernalMixin = read(Files.readAllBytes(classes.resolve(
            "dev/wyseman/bossbarguard/mixin/InfernalOverlayBossBarMixin.class")));
        MethodNode redirect = find(infernalMixin, "bossbarguard$syntheticInfernalBarKey",
            "(Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/UUID;");
        if (redirect == null) {
            fail("InfernalOverlayBossBarMixin missing bossbarguard$syntheticInfernalBarKey");
        } else {
            AnnotationNode redirAnn = annotation(redirect, "Lorg/spongepowered/asm/mixin/injection/Redirect;");
            if (redirAnn == null) {
                fail("bossbarguard$syntheticInfernalBarKey missing @Redirect");
            } else {
                System.out.println("  REDIRECT InfernalMobs render LivingEntity.getUUID() ok");
            }
        }

        if (!FAILURES.isEmpty()) {
            for (String f : FAILURES) {
                System.out.println("FAIL " + f);
            }
            throw new AssertionError(FAILURES.size() + " mixin audit failure(s)");
        }
        System.out.println("mixin audit ok");
    }

    private static void requireField(ClassNode owner, String name, String desc) {
        for (FieldNode f : owner.fields) {
            if (name.equals(f.name) && desc.equals(f.desc)) {
                System.out.println("TARGET field " + owner.name + "." + name + ":" + desc);
                return;
            }
        }
        fail("Missing field " + owner.name + "." + name + ":" + desc);
    }

    private static MethodNode requireMethod(ClassNode owner, String name, String desc) {
        MethodNode m = find(owner, name, desc);
        if (m == null) {
            fail("Missing method " + owner.name + "." + name + desc);
        } else {
            System.out.println("TARGET method " + owner.name + "." + name + desc);
        }
        return m;
    }

    private static void requireInject(ClassNode mixin, String handlerName, String expectedTarget) {
        MethodNode m = find(mixin, handlerName, null);
        if (m == null) {
            fail("Missing handler " + handlerName);
            return;
        }
        AnnotationNode ann = annotation(m, "Lorg/spongepowered/asm/mixin/injection/Inject;");
        if (ann == null) {
            fail(handlerName + " missing @Inject");
            return;
        }
        String target = stringValue(ann, "method");
        if (!expectedTarget.equals(target)) {
            fail(handlerName + " target " + target + " != " + expectedTarget);
        } else {
            System.out.println("  INJECT " + handlerName + " -> " + target);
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

    private static AnnotationNode annotation(MethodNode method, String desc) {
        List<AnnotationNode> all = new ArrayList<>();
        if (method.visibleAnnotations != null) {
            all.addAll(method.visibleAnnotations);
        }
        if (method.invisibleAnnotations != null) {
            all.addAll(method.invisibleAnnotations);
        }
        for (AnnotationNode ann : all) {
            if (desc.equals(ann.desc)) {
                return ann;
            }
        }
        return null;
    }

    private static String stringValue(AnnotationNode ann, String key) {
        if (ann == null || ann.values == null) {
            return null;
        }
        for (int i = 0; i + 1 < ann.values.size(); i += 2) {
            if (key.equals(ann.values.get(i))) {
                Object val = ann.values.get(i + 1);
                if (val instanceof String s) {
                    return s;
                }
                if (val instanceof List<?> list && list.size() == 1 && list.get(0) instanceof String s) {
                    return s;
                }
            }
        }
        return null;
    }

    private static void fail(String message) {
        FAILURES.add(message);
    }
}
