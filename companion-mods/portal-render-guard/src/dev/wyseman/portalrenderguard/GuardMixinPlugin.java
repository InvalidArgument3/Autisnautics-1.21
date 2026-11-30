package dev.wyseman.portalrenderguard;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Skip the Voxy hook when that mod is not installed. The portal copy hook stays. */
public final class GuardMixinPlugin implements IMixinConfigPlugin {
    private boolean voxy;
    private boolean alexscaves;

    @Override
    public void onLoad(String mixinPackage) {
        this.voxy = true;
        this.alexscaves = true;
        try {
            Class<?> loading = Class.forName("net.neoforged.fml.loading.LoadingModList");
            Object modList = loading.getMethod("get").invoke(null);
            if (modList != null) {
                Object file = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "voxy");
                this.voxy = file != null;
                Object acFile = modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "alexscaves");
                this.alexscaves = acFile != null;
            }
        } catch (Throwable ignored) {
            this.voxy = true;
            this.alexscaves = true;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("VoxyRenderSystemMixin")) {
            return this.voxy;
        }
        if (mixinClassName.endsWith("AmbersolBlockRendererMixin")
            || mixinClassName.endsWith("AmbersolBlockEntityMixin")) {
            return this.alexscaves;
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
