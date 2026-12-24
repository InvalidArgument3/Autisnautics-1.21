package dev.wyseman.autisnauticsclientperf;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Checks NeoForge's LoadingModList before applying each mixin so optional target mods
 * are guarded cleanly without relying on early MixinService bytecode lookup.
 */
public final class AutisnauticsClientPerfMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("AutisnauticsClientPerf");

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
            case "BoundedBitVolume3iAccessor",
                 "ClientWaterOcclusionContainerMixin",
                 "SuspendedParticleMixin",
                 "BaseAshSmokeParticleMixin",
                 "CampfireSmokeParticleMixin" -> hasMod("sable");
            case "CompartmentTrackerMixin",
                 "BoatManagerClientMixin" -> hasMod("create_submarine");
            case "PropellerAirParticleMixin" -> hasMod("aeronautics");
            case "WeatherParticleMixin",
                 "ParticleSpawnerMixin" -> hasMod("particlerain") && hasMod("sable");
            case "SublevelMapTextureMixin" -> hasMod("sablexaeromaps");
            case "AnimationRepositoryMixin", "CobblemonResourceExistsMixin",
                 "PartyOverlayCacheMixin" -> hasMod("cobblemon");
            case "XaeroWaypointGlDrainMixin" -> hasMod("xaeroworldmap");
            case "LittleTilesNullChunkMixin" -> hasMod("littletiles");
            case "WallSurfaceMixin" -> hasMod("touch_n_motion");
            case "VoxySoftwareBakeryMixin", "VoxyModelFactoryMixin" -> hasMod("voxy");
            default -> true;
        };
        LOGGER.info("[AutisnauticsClientPerf] {} mixin {} -> {}", apply ? "Enabling" : "Skipping", simple, targetClassName);
        return apply;
    }

    private static boolean hasMod(String modId) {
        try {
            return FMLLoader.getLoadingModList() != null
                    && FMLLoader.getLoadingModList().getModFileById(modId) != null;
        } catch (Throwable t) {
            LOGGER.warn("[AutisnauticsClientPerf] Failed checking modId '{}': {}", modId, t.toString());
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
        LOGGER.info("[AutisnauticsClientPerf] Applied mixin {} -> {}", simple, targetClassName);
    }
}
