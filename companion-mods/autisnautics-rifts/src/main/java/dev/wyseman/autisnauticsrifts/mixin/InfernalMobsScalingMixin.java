package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.RiftDimensionDepth;
import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Scales AtomicStryker's Infernal Mobs difficulty by dimension stack depth:
 * - Deeper dimensions roll Elite, Ultra, and Infernal tiers significantly more often.
 * - Prevents Cataclysm rift bosses and Cobblemon from rolling Infernal Mobs affixes.
 * Soft-loaded (required=false, defaultRequire=0) so autisnautics-rifts still runs without Infernal Mobs.
 */
@Mixin(targets = "atomicstryker.infernalmobs.common.InfernalMobsCore", remap = false)
public abstract class InfernalMobsScalingMixin {
    @Unique
    private static final ThreadLocal<Integer> CURRENT_DEPTH = ThreadLocal.withInitial(() -> 0);

    @Unique
    private static final Set<String> EXCLUDED_ENTITIES = Set.of(
        "cataclysm:the_leviathan",
        "cataclysm:the_harbinger",
        "cataclysm:ender_guardian",
        "cataclysm:maledictus",
        "cataclysm:ancient_remnant",
        "cataclysm:netherite_monstrosity",
        "cataclysm:ignis",
        "cataclysm:scylla",
        "cobblemon:pokemon"
    );

    @Inject(method = "processEntitySpawn", at = @At("HEAD"), cancellable = true, require = 0)
    private void autisnauticsRifts$enterProcessSpawn(LivingEntity entity, CallbackInfo ci) {
        if (entity == null) return;
        int depth = RiftDimensionDepth.of(entity.level());
        if (depth <= 0) {
            ci.cancel();
            return;
        }
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        if (EXCLUDED_ENTITIES.contains(id)) {
            ci.cancel();
            return;
        }
        CURRENT_DEPTH.set(depth);
    }

    @Inject(method = "processEntitySpawn", at = @At("RETURN"), require = 0)
    private void autisnauticsRifts$exitProcessSpawn(LivingEntity entity, CallbackInfo ci) {
        CURRENT_DEPTH.remove();
    }

    @Inject(method = "createMobModifiers", at = @At("HEAD"), require = 0)
    private void autisnauticsRifts$enterCreateMods(LivingEntity entity, CallbackInfoReturnable<?> cir) {
        if (entity != null) {
            CURRENT_DEPTH.set(RiftDimensionDepth.of(entity.level()));
        }
    }

    @Redirect(
        method = "processEntitySpawn",
        at = @At(
            value = "INVOKE",
            target = "Latomicstryker/infernalmobs/common/InfernalMobsConfig;getEliteRarity()I"
        ),
        require = 0
    )
    private int autisnauticsRifts$scaleEliteRarity(@Coerce Object config) {
        int base = invokeInt(config, "getEliteRarity", 15);
        return RiftDimensionDepth.scaleDenominator(base, CURRENT_DEPTH.get(), 0.80, 2);
    }

    @Redirect(
        method = "createMobModifiers",
        at = @At(
            value = "INVOKE",
            target = "Latomicstryker/infernalmobs/common/InfernalMobsConfig;getUltraRarity()I"
        ),
        require = 0
    )
    private int autisnauticsRifts$scaleUltraRarity(@Coerce Object config) {
        int base = invokeInt(config, "getUltraRarity", 7);
        return RiftDimensionDepth.scaleDenominator(base, CURRENT_DEPTH.get(), 0.82, 2);
    }

    @Redirect(
        method = "createMobModifiers",
        at = @At(
            value = "INVOKE",
            target = "Latomicstryker/infernalmobs/common/InfernalMobsConfig;getInfernoRarity()I"
        ),
        require = 0
    )
    private int autisnauticsRifts$scaleInfernoRarity(@Coerce Object config) {
        int base = invokeInt(config, "getInfernoRarity", 7);
        return RiftDimensionDepth.scaleDenominator(base, CURRENT_DEPTH.get(), 0.82, 2);
    }

    @Unique
    private static int invokeInt(Object target, String methodName, int fallback) {
        try {
            Method m = target.getClass().getMethod(methodName);
            Object v = m.invoke(target);
            return v instanceof Integer i ? i : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }
}
