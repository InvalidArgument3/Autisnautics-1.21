package dev.wyseman.sablelodestonecompass.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.wyseman.sablelodestonecompass.SableLodestoneBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Quark's CompassesWorkEverywhereModule replaces vanilla's CompassItemPropertyFunction
// on Items.COMPASS with its own CompassAnglePropertyFunction, bypassing all mixins on
// CompassItemPropertyFunction. Intercept Quark's getLodestonePosition so Sable ship
// lodestone compasses resolve to live world-space coordinates there as well.
@Pseudo
@Mixin(targets = "org.violetmoon.quark.content.tweaks.client.item.CompassAnglePropertyFunction", remap = false)
public abstract class QuarkCompassAnglePropertyFunctionMixin {
    @WrapOperation(
        method = "call(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/entity/LivingEntity;I)F",
        at = @At(
            value = "INVOKE",
            target = "Lorg/violetmoon/quark/content/tweaks/client/item/CompassAnglePropertyFunction;getLodestonePosition(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/component/LodestoneTracker;)Lnet/minecraft/core/BlockPos;"
        ),
        require = 0
    )
    private BlockPos sablelodestonecompass$resolveQuarkLodestonePosition(
        Object instance,
        Level level,
        LodestoneTracker tracker,
        Operation<BlockPos> original,
        @Local(argsOnly = true) ItemStack stack
    ) {
        if (level != null && stack != null) {
            GlobalPos live = SableLodestoneBinding.resolveClientTarget(level, stack);
            if (live != null && level.dimension().equals(live.dimension())) {
                return live.pos();
            }
        }
        BlockPos pos = original.call(instance, level, tracker);
        if (pos != null && level != null && Sable.HELPER.getContaining(level, pos) != null) {
            return BlockPos.containing(Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(pos)));
        }
        return pos;
    }
}
