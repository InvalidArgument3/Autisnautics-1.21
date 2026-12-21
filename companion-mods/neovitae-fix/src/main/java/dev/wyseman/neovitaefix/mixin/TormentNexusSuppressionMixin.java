package dev.wyseman.neovitaefix.mixin;

import com.breakinblocks.neovitae.ritual.IMasterRitualStone;
import com.breakinblocks.neovitae.ritual.SpawnerSuppression;
import com.breakinblocks.neovitae.ritual.types.RitualTormentNexus;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * #389/#388: RitualTormentNexus.scanArea centers the scan on master.getOriginPos(), which is the
 * linked Ritual Anchor when one is used. It also passed that origin into SpawnerSuppression.add and
 * HARVESTED_SPAWNERS, where the value must be the real Master Ritual Stone position: isSuppressed
 * looks the MasterRitualStoneBlockEntity up there, fails to find one at the anchor and drops the
 * suppression entry, so bound spawners keep spawning and powered spawners never get harvested.
 */
@Mixin(value = RitualTormentNexus.class, remap = false)
public abstract class TormentNexusSuppressionMixin {
    @WrapOperation(
        method = "scanArea",
        at = @At(
            value = "INVOKE",
            target = "Lcom/breakinblocks/neovitae/ritual/SpawnerSuppression;add(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Z"
        ),
        remap = false,
        require = 0
    )
    private boolean neovitaefix$suppressAtStone(
        ServerLevel level,
        BlockPos spawner,
        BlockPos master,
        Operation<Boolean> original,
        @Local(argsOnly = true) IMasterRitualStone masterStone
    ) {
        return original.call(level, spawner, masterStone.getBlockPos());
    }

    @WrapOperation(
        method = "scanArea",
        at = @At(
            value = "INVOKE",
            target = "Lcom/breakinblocks/neovitae/ritual/types/RitualTormentNexus;claimTrialSpawner(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)V"
        ),
        remap = false,
        require = 0
    )
    private void neovitaefix$claimTrialAtStone(
        ServerLevel level,
        BlockPos spawner,
        BlockPos master,
        Operation<Void> original,
        @Local(argsOnly = true) IMasterRitualStone masterStone
    ) {
        original.call(level, spawner, masterStone.getBlockPos());
    }

    @WrapOperation(
        method = "scanArea",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/core/GlobalPos;of(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/GlobalPos;"
        ),
        remap = false,
        require = 0
    )
    private GlobalPos neovitaefix$harvestMasterStone(
        ResourceKey<Level> dimension,
        BlockPos pos,
        Operation<GlobalPos> original,
        @Local(argsOnly = true) IMasterRitualStone masterStone
    ) {
        GlobalPos result = original.call(dimension, pos);
        if (pos.equals(masterStone.getOriginPos()) && !masterStone.getBlockPos().equals(pos)) {
            return GlobalPos.of(dimension, masterStone.getBlockPos());
        }
        return result;
    }
}
