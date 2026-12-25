package dev.wyseman.pocketheightcompat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.InputStream;
import java.util.List;
import java.util.Set;

/**
 * Conditionally enables optional cross-mod compatibility mixins only when the target mod
 * is present on the classpath.
 */
public final class PocketHeightCompatMixinPlugin implements IMixinConfigPlugin {
    private boolean hasLetItWalk;

    @Override
    public void onLoad(String mixinPackage) {
        boolean found = false;
        try (InputStream in = MixinService.getService().getResourceAsStream("dev/letitwalk/walker/WalkerPhysics.class")) {
            found = in != null;
        } catch (Throwable ignored) {
        }
        if (!found) {
            ClassLoader cl = PocketHeightCompatMixinPlugin.class.getClassLoader();
            found = cl != null && cl.getResource("dev/letitwalk/walker/WalkerPhysics.class") != null;
        }
        this.hasLetItWalk = found;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".WalkerPhysicsScaleMixin")) {
            return this.hasLetItWalk;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
