package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;

/**
 * Protects entities from external NuclearCraft environmental radiation (such as
 * Infernal Cross ambient radiation) while inside a sealed Create Submarine /
 * Deep Sea compartment with an actively running Oxygenator / Oxygen Diffuser.
 *
 * <p>Internal radiation (e.g. radioactive food or held/inventory items where
 * {@code ignoreEnvMult} or {@code ignoreResistance} is true) is unaffected.
 */
@Mixin(targets = "com.nred.nuclearcraft.radiation.RadiationHelper", remap = false)
public abstract class SealedOxygenatorRadiationMixin {

    @Unique
    private static volatile boolean autisnautics$checked;
    @Unique
    private static MethodHandle autisnautics$findSealedSublevelExact;
    @Unique
    private static MethodHandle autisnautics$isSubmarineManaged;

    @Inject(
        method = "addRadsToEntity(Lcom/nred/nuclearcraft/capability/radiation/entity/IEntityRads;Lnet/minecraft/world/entity/LivingEntity;DZZD)D",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static void autisnautics$shieldSealedOxygenatedCabin(
        @Coerce Object entityRads,
        LivingEntity entity,
        double rawRads,
        boolean ignoreResistance,
        boolean ignoreEnvMult,
        double updateRate,
        CallbackInfoReturnable<Double> cir
    ) {
        if (entity == null || rawRads <= 0.0) {
            return;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            cir.setReturnValue(0.0);
            return;
        }
        if (ignoreResistance || ignoreEnvMult) {
            return;
        }
        Level level = entity.level();
        if (level == null || level.isClientSide()) {
            return;
        }
        if (autisnautics$isInsideOxygenatedSealedCabin(level, entity)) {
            cir.setReturnValue(0.0);
        }
    }

    @Unique
    private static boolean autisnautics$isInsideOxygenatedSealedCabin(Level level, LivingEntity entity) {
        if (!autisnautics$checked) {
            autisnautics$resolveCompartmentTracker();
        }
        MethodHandle findHandle = autisnautics$findSealedSublevelExact;
        MethodHandle managedHandle = autisnautics$isSubmarineManaged;
        if (findHandle == null || managedHandle == null) {
            return false;
        }
        try {
            UUID subId = (UUID) findHandle.invokeExact(level, entity.getEyePosition());
            if (subId == null) {
                Vec3 center = entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
                subId = (UUID) findHandle.invokeExact(level, center);
            }
            if (subId == null) {
                return false;
            }
            return (boolean) managedHandle.invokeExact(subId, level.getGameTime());
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Unique
    private static synchronized void autisnautics$resolveCompartmentTracker() {
        if (autisnautics$checked) {
            return;
        }
        try {
            Class<?> tracker = Class.forName(
                "com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker"
            );
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            autisnautics$findSealedSublevelExact = lookup.findStatic(
                tracker,
                "findSealedSublevelExact",
                MethodType.methodType(UUID.class, Level.class, Vec3.class)
            );
            autisnautics$isSubmarineManaged = lookup.findStatic(
                tracker,
                "isSubmarineManaged",
                MethodType.methodType(boolean.class, UUID.class, long.class)
            );
        } catch (Throwable ignored) {
            autisnautics$findSealedSublevelExact = null;
            autisnautics$isSubmarineManaged = null;
        } finally {
            autisnautics$checked = true;
        }
    }
}
