package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Caches Create's GogglesItem.isWearingGoggles(player) for the local client player
 * within a single client tick. Prevents ip_aeronautics remote ship worlds ticking
 * PowerGridClient / TerminalHandler from repeatedly rebuilding Curios/Accessories
 * capabilities dozens of times per tick.
 */
@Mixin(targets = "com.simibubi.create.content.equipment.goggles.GogglesItem", remap = false)
public abstract class GogglesCacheMixin {
    @Unique
    private static int autis$lastTick = Integer.MIN_VALUE;
    @Unique
    private static int autis$lastEntityId = Integer.MIN_VALUE;
    @Unique
    private static int autis$lastLevelHash = 0;
    @Unique
    private static boolean autis$lastResult = false;

    @Inject(
        method = "isWearingGoggles",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private static void autisnautics$cacheGogglesHead(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player == null || !player.level().isClientSide()) {
            return;
        }
        if (player != Minecraft.getInstance().player) {
            return;
        }
        int tick = player.tickCount;
        int entityId = player.getId();
        int levelHash = System.identityHashCode(player.level());
        if (tick == autis$lastTick && entityId == autis$lastEntityId && levelHash == autis$lastLevelHash) {
            cir.setReturnValue(autis$lastResult);
        }
    }

    @Inject(
        method = "isWearingGoggles",
        at = @At("RETURN"),
        remap = false,
        require = 0
    )
    private static void autisnautics$cacheGogglesReturn(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player == null || !player.level().isClientSide()) {
            return;
        }
        if (player != Minecraft.getInstance().player) {
            return;
        }
        autis$lastTick = player.tickCount;
        autis$lastEntityId = player.getId();
        autis$lastLevelHash = System.identityHashCode(player.level());
        autis$lastResult = cir.getReturnValueZ();
    }
}
