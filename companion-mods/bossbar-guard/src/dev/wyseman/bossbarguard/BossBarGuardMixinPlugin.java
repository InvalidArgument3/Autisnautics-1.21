package dev.wyseman.bossbarguard;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Skip the Infernal Mobs mixin when infernalmobs is not installed. */
public final class BossBarGuardMixinPlugin implements IMixinConfigPlugin {
    private boolean infernalMobs;

    @Override
    public void onLoad(String mixinPackage) {
        this.infernalMobs = true;
        try {
            Class<?> loading = Class.forName("net.neoforged.fml.loading.LoadingModList");
            Object modList = loading.getMethod("get").invoke(null);
            if (modList != null) {
                this.infernalMobs =
                    modList.getClass().getMethod("getModFileById", String.class).invoke(modList, "infernalmobs") != null;
            }
        } catch (Throwable ignored) {
            this.infernalMobs = true;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("InfernalOverlayBossBarMixin")) {
            return this.infernalMobs;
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
