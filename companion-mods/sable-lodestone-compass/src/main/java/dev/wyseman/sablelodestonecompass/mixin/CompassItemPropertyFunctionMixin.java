package dev.wyseman.sablelodestonecompass.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.wyseman.sablelodestonecompass.SableLodestoneBinding;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = CompassItemPropertyFunction.class, priority = 500)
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
                return this.getRotationTowardsCompassTarget(entity, clientLevel.getGameTime(), synced.pos());
            }
        }

        return this.getRandomlySpinningRotation(seed, clientLevel.getGameTime());
    }
}
