package dev.wyseman.sablelodestonecompass.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.Sable;
import dev.wyseman.sablelodestonecompass.SableLodestoneBinding;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// Higher priority (1500) ensures our @WrapMethod wraps OUTSIDE simulated's default priority (1000)
// wrapper and runs first before simulated can short-circuit on its own LODESTONE_COMPASS_SUBLEVEL_TRACKER.
@Mixin(value = CompassItemPropertyFunction.class, priority = 1500)
public abstract class CompassItemPropertyFunctionMixin {
    @Shadow
    protected abstract float getRotationTowardsCompassTarget(Entity entity, long gameTime, BlockPos pos);

    @Shadow
    protected abstract float getRandomlySpinningRotation(int seed, long gameTime);

    @WrapMethod(method = "getCompassRotation")
    private float sablelodestonecompass$prioritizeSableShipBinding(
        ItemStack stack,
        ClientLevel clientLevel,
        int seed,
        Entity entity,
        Operation<Float> original
    ) {
        SableLodestoneBinding binding = SableLodestoneBinding.read(stack);
        if (binding == null) {
            LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
            if (tracker != null && tracker.target().isPresent()) {
                GlobalPos target = tracker.target().get();
                if (clientLevel.dimension().equals(target.dimension())) {
                    if (Sable.HELPER.getContaining(clientLevel, target.pos()) != null) {
                        // Legacy compass pointing into a loaded Sable plot: project out live.
                        Vec3 worldPos = Sable.HELPER.projectOutOfSubLevel(clientLevel, Vec3.atCenterOf(target.pos()));
                        return this.getRotationTowardsCompassTarget(
                            entity,
                            clientLevel.getGameTime(),
                            BlockPos.containing(worldPos)
                        );
                    }
                    // Normal world-space lodestone target: point directly to it so a stale
                    // simulated:lodestone_compass_tracker component cannot hijack it to (0, 0, 0).
                    if (Math.abs(target.pos().getX()) < 10_000_000 && Math.abs(target.pos().getZ()) < 10_000_000) {
                        return this.getRotationTowardsCompassTarget(
                            entity,
                            clientLevel.getGameTime(),
                            target.pos()
                        );
                    }
                } else {
                    return this.getRandomlySpinningRotation(seed, clientLevel.getGameTime());
                }
            }
            return original.call(stack, clientLevel, seed, entity);
        }

        // First try live client-side SubLevel projection (60 FPS smooth when ship is in render range)
        GlobalPos live = SableLodestoneBinding.resolveClientTarget(clientLevel, stack);
        if (live != null && clientLevel.dimension().equals(live.dimension())) {
            return this.getRotationTowardsCompassTarget(entity, clientLevel.getGameTime(), live.pos());
        }

        // Fall back to server-synced world-space position in LODESTONE_TRACKER (works from any distance)
        LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (tracker != null && tracker.target().isPresent()) {
            GlobalPos synced = tracker.target().get();
            if (clientLevel.dimension().equals(synced.dimension())) {
                BlockPos targetPos = synced.pos();
                if (Sable.HELPER.getContaining(clientLevel, targetPos) != null) {
                    targetPos = BlockPos.containing(
                        Sable.HELPER.projectOutOfSubLevel(clientLevel, Vec3.atCenterOf(targetPos))
                    );
                }
                return this.getRotationTowardsCompassTarget(entity, clientLevel.getGameTime(), targetPos);
            }
        }

        return this.getRandomlySpinningRotation(seed, clientLevel.getGameTime());
    }
}
