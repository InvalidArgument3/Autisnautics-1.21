package dev.wyseman.renderflushguard;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Skip a hook when the mod it patches is not installed. */
public final class GuardMixinPlugin implements IMixinConfigPlugin {
    private boolean iris;
    private boolean sable;
    private boolean kubejs;

    @Override
    public void onLoad(String mixinPackage) {
        this.iris = true;
        this.sable = true;
        this.kubejs = true;
        try {
            Class<?> loading = Class.forName("net.neoforged.fml.loading.LoadingModList");
            Object modList = loading.getMethod("get").invoke(null);
            if (modList != null) {
                this.iris = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "iris") != null;
                this.sable = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "sable") != null;
                this.kubejs = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "kubejs") != null;
            }
        } catch (Throwable ignored) {
            this.iris = true;
            this.sable = true;
            this.kubejs = true;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("SegmentedBufferBuilderMixin")) {
            return this.iris;
        }
        if (mixinClassName.endsWith("SableParticleMoveMixin")) {
            return this.sable;
        }
        if (mixinClassName.endsWith("HighlightRendererMixin")) {
            return this.kubejs;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
