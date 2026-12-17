package dev.wyseman.bossbarguard.mixin;

import dev.wyseman.bossbarguard.BossBarGuardPolicy;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Isolates Infernal Mobs' client-side boss-bar map keys from real entity UUIDs.
 *
 * <p>{@code OverlayBossBar$InfernalMobsHealthBarGuiOverlay.render} reflects
 * {@code BossHealthOverlay.events} and inserts/removes entries using
 * {@code LivingEntity.getUUID()}. Bosses that key their server
 * {@code BossEvent} by {@code entity.getUUID()} (e.g. Iron's Spellbooks
 * {@code FireBossEntity} and {@code DeadKingBoss}) have their real boss bar
 * overwritten and then deleted when the player looks away, causing a client
 * disconnect NPE on the next server progress update.
 */
@Mixin(targets = "atomicstryker.infernalmobs.client.OverlayBossBar$InfernalMobsHealthBarGuiOverlay", remap = false)
public abstract class InfernalOverlayBossBarMixin {
    @Redirect(
        method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getUUID()Ljava/util/UUID;"
        ),
        require = 2,
        remap = false
    )
    private UUID bossbarguard$syntheticInfernalBarKey(LivingEntity entity) {
        return BossBarGuardPolicy.infernalBarKey(entity.getUUID());
    }
}
