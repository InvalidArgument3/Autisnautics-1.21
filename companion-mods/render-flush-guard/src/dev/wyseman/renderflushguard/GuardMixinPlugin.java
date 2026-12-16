package dev.wyseman.renderflushguard;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Skip a hook when the mod it patches is not installed. */
public final class GuardMixinPlugin implements IMixinConfigPlugin {
    private boolean iris;
    private boolean kubejs;
    private boolean morered;
    private boolean gadgetsngizmos;

    @Override
    public void onLoad(String mixinPackage) {
        this.iris = true;
        this.kubejs = true;
        this.morered = true;
        this.gadgetsngizmos = true;
        try {
            Class<?> loading = Class.forName("net.neoforged.fml.loading.LoadingModList");
            Object modList = loading.getMethod("get").invoke(null);
            if (modList != null) {
                this.iris = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "iris") != null;
                this.kubejs = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "kubejs") != null;
                this.morered = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "morered") != null;
                this.gadgetsngizmos = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "gadgetsngizmos") != null;
            }
        } catch (Throwable ignored) {
            this.iris = true;
            this.kubejs = true;
            this.morered = true;
            this.gadgetsngizmos = true;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("SegmentedBufferBuilderMixin")
            || mixinClassName.endsWith("FullyBufferedMultiBufferSourceMixin")) {
            return this.iris;
        }
        if (mixinClassName.endsWith("HighlightRendererMixin")) {
            return this.kubejs;
        }
        if (mixinClassName.endsWith("RedAlloyWireTintMixin")) {
            return this.morered;
        }
        if (mixinClassName.endsWith("HologramBlockColorMixin")) {
            return this.gadgetsngizmos;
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
