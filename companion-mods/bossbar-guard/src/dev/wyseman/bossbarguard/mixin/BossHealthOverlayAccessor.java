package dev.wyseman.bossbarguard.mixin;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes package-private {@code BossHealthOverlay.events} to {@link BossHealthOverlayHandlerMixin}. */
@Mixin(value = BossHealthOverlay.class, remap = false)
public interface BossHealthOverlayAccessor {
    @Accessor(value = "events", remap = false)
    Map<UUID, LerpingBossEvent> bossbarguard$getEvents();
}
