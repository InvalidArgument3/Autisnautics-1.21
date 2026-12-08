package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Short-circuits Reliquary's {@code TwilightCloakItem.doTwilightCloakCheck}
 * when the ticking entity is not a {@link Mob} actively targeting a {@link Player}.
 */
@Mixin(targets = "reliquary.item.TwilightCloakItem", remap = false)
public abstract class ReliquaryTwilightCloakFastPathMixin {

    @Inject(
        method = "doTwilightCloakCheck(Lnet/neoforged/neoforge/event/tick/EntityTickEvent$Pre;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$skipNonPlayerTarget(
        EntityTickEvent.Pre event,
        CallbackInfo ci
    ) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Mob mob) || !(mob.getTarget() instanceof Player)) {
            ci.cancel();
        }
    }
}
