package dev.wyseman.sablelodestonecompass.mixin;

import dev.wyseman.sablelodestonecompass.SableLodestoneBinding;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.navigation_targets.CompassNavigationTarget;

@Mixin(value = CompassNavigationTarget.class, remap = false)
public abstract class CompassNavigationTargetMixin {
    @Inject(method = "getTarget", at = @At("HEAD"), cancellable = true)
    private void sablelodestonecompass$resolveNavTableShipTarget(
        NavTableBlockEntity navTable,
        ItemStack stack,
        CallbackInfoReturnable<Vec3> cir
    ) {
        SableLodestoneBinding binding = SableLodestoneBinding.read(stack);
        if (binding == null) {
            return;
        }
        Level level = navTable.getLevel();
        if (level == null) {
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            SableLodestoneBinding.tickServer(stack, serverLevel);
        }
        GlobalPos live = SableLodestoneBinding.resolveClientTarget(level, stack);
        if (live != null && level.dimension().equals(live.dimension())) {
            cir.setReturnValue(Vec3.atCenterOf(live.pos()));
            return;
        }
        LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (tracker != null && tracker.target().isPresent()) {
            GlobalPos synced = tracker.target().get();
            if (level.dimension().equals(synced.dimension())) {
                cir.setReturnValue(Vec3.atCenterOf(synced.pos()));
            }
        }
    }
}
