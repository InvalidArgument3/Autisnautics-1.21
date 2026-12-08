package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Throttles Reliquary's {@code MobCharmItem.onLivingUpdate} to run every 4 ticks
 * (5 Hz instead of 20 Hz) per mob. Initial targeting is still blocked immediately
 * by {@code MobCharmItem.onEntityTargetedEvent}.
 */
@Mixin(targets = "reliquary.item.MobCharmItem", remap = false)
public abstract class ReliquaryMobCharmThrottleMixin {

    @Inject(
        method = "onLivingUpdate(Lnet/neoforged/neoforge/event/tick/EntityTickEvent$Pre;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$throttleMobCharmTick(
        EntityTickEvent.Pre event,
        CallbackInfo ci
    ) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Mob) || (entity.tickCount & 3) != 0) {
            ci.cancel();
        }
    }
}
