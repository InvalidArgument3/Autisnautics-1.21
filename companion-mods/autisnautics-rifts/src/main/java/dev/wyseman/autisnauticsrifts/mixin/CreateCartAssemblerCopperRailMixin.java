package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows Create's {@code create:cart_assembler} to be placed on "Everything is Copper"
 * copper rails ({@code everythingcopper:*_copper_rail}) by treating them as
 * {@code CartAssembleRailType.REGULAR}.
 */
@Mixin(targets = "com.simibubi.create.content.contraptions.mounted.CartAssembleRailType", remap = false)
public abstract class CreateCartAssemblerCopperRailMixin {

    @Inject(
        method = "matches(Lnet/minecraft/world/level/block/state/BlockState;)Z",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$matchEverythingCopperRails(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!"REGULAR".equals(((Enum<?>) (Object) this).name())) {
            return;
        }
        Block block = state.getBlock();
        if (block instanceof BaseRailBlock) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if ("everythingcopper".equals(id.getNamespace())) {
                cir.setReturnValue(true);
            }
        }
    }
}
