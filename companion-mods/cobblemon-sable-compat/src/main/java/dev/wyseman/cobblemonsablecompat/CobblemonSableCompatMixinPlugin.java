package dev.wyseman.cobblemonsablecompat;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class CobblemonSableCompatMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("CobblemonSableCompat");

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        boolean apply = switch (simple) {
            case "OmniPathNodeMakerMixin",
                 "OmniPathNavigationMixin",
                 "ProximityPCLinkMixin",
                 "BerryBlockRendererMixin" -> hasMod("sable") && hasMod("cobblemon");
            case "HarvesterMovementBehaviourMixin" -> hasMod("create") && hasMod("cobblemon");
            case "EntityControlledMountStickMixin",
                 "ServerGamePacketListenerVehicleMixin" -> hasMod("sable");
            default -> true;
        };
        LOGGER.info("[CobblemonSableCompat] {} mixin {} -> {}", apply ? "Enabling" : "Skipping", simple, targetClassName);
        return apply;
    }

    private static boolean hasMod(String modId) {
        try {
            return FMLLoader.getLoadingModList() != null
                    && FMLLoader.getLoadingModList().getModFileById(modId) != null;
        } catch (Throwable t) {
            LOGGER.warn("[CobblemonSableCompat] Failed checking modId '{}': {}", modId, t.toString());
            return false;
        }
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
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        LOGGER.info("[CobblemonSableCompat] Applied mixin {} -> {}", simple, targetClassName);
    }
}
