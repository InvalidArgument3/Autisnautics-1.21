package com.murllo.beacon.mixin;

import com.murllo.beacon.BeaconRegionData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "onBlockStateChange", at = @At("HEAD"))
    private void murllo$removeDestroyedBeacon(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
        if (oldState.is(Blocks.BEACON) && !newState.is(Blocks.BEACON)) {
            ServerLevel self = (ServerLevel) (Object) this;
            BeaconRegionData.get(self).removeBeacon(self, pos);
        }
    }
}
