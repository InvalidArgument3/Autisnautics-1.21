package dev.wyseman.cobblemonsablecompat.mixin;

import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.EntityStickExtension;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes client-controlled mounts (such as mounted Cobblemon PokemonEntity) getting pinned in place
 * on Sable sublevels.
 *
 * When a mob stands on a Sable sublevel before being mounted, server movement packets populate
 * sable$plotPosition on the client. Sable's EntityMixin.sable$updateSubLevelPosition() then
 * unconditionally snaps the entity back to sable$plotPosition every tick without checking
 * isControlledByLocalInstance(). Clearing sable$plotPosition before Sable's tick hook runs lets
 * the local rider drive the mount freely while Sable's normal sublevel collision keeps it on deck.
 */
@Mixin(value = Entity.class, priority = 900)
public abstract class EntityControlledMountStickMixin {

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void cobblemonSable$clearPlotPosOnControlledMountBaseTick(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide && self.isControlledByLocalInstance() && self instanceof EntityStickExtension stick) {
            if (stick.sable$getPlotPosition() != null) {
                stick.sable$setPlotPosition(null);
            }
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void cobblemonSable$clearPlotPosOnControlledMountTick(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide && self.isControlledByLocalInstance() && self instanceof EntityStickExtension stick) {
            if (stick.sable$getPlotPosition() != null) {
                stick.sable$setPlotPosition(null);
            }
        }
    }
}
