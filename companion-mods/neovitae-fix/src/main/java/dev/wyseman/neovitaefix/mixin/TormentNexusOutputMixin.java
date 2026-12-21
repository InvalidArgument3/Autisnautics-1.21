package dev.wyseman.neovitaefix.mixin;

import com.breakinblocks.neovitae.ritual.IMasterRitualStone;
import com.breakinblocks.neovitae.ritual.Ritual;
import com.breakinblocks.neovitae.ritual.RitualHelper;
import com.breakinblocks.neovitae.ritual.types.RitualTormentNexus;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * #389/#388: With a linked Ritual Anchor the loot chest and Ara Vitae search follow the anchor.
 * The guide tells players to put the chest above the Master Ritual Stone and keep an Ara Vitae near
 * it. Try the anchor-centered output first and fall back to the Master Ritual Stone's own chest or
 * altar when the anchor-centered spot is missing, so both layouts work.
 */
@Mixin(value = RitualTormentNexus.class, remap = false)
public abstract class TormentNexusOutputMixin {
    @WrapOperation(
        method = {"performRitual", "harvestLiving"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/breakinblocks/neovitae/ritual/RitualHelper;firstPositionInRange(Lcom/breakinblocks/neovitae/ritual/IMasterRitualStone;Lcom/breakinblocks/neovitae/ritual/Ritual;Ljava/lang/String;Lnet/minecraft/core/BlockPos;)Ljava/util/Optional;"
        ),
        remap = false,
        require = 0
    )
    private Optional<BlockPos> neovitaefix$chestFallback(
        IMasterRitualStone master,
        Ritual ritual,
        String rangeKey,
        BlockPos masterPos,
        Operation<Optional<BlockPos>> original,
        @Local(argsOnly = true) IMasterRitualStone masterStone
    ) {
        Optional<BlockPos> result = original.call(master, ritual, rangeKey, masterPos);
        if (masterStone == null) return result;
        Level level = masterStone.getLevel();
        BlockPos stonePos = masterStone.getBlockPos();
        if (level == null || stonePos == null) return result;
        BlockPos preferred = result.orElse(null);
        if (preferred != null && hasItemHandler(level, preferred)) return result;
        BlockPos fallback = stonePos.above();
        if (!fallback.equals(preferred) && hasItemHandler(level, fallback)) {
            return Optional.of(fallback);
        }
        return result;
    }

    @WrapOperation(
        method = "findAltar",
        at = @At(
            value = "INVOKE",
            target = "Lcom/breakinblocks/neovitae/ritual/RitualHelper;findAltar(Lcom/breakinblocks/neovitae/ritual/RitualHelper$RitualContext;Lcom/breakinblocks/neovitae/ritual/Ritual;Ljava/lang/String;Lnet/minecraft/core/BlockPos;)Lcom/breakinblocks/neovitae/ritual/RitualHelper$AltarSearchResult;"
        ),
        remap = false,
        require = 0
    )
    private RitualHelper.AltarSearchResult neovitaefix$altarFallback(
        RitualHelper.RitualContext context,
        Ritual ritual,
        String rangeKey,
        BlockPos cachedOffset,
        Operation<RitualHelper.AltarSearchResult> original
    ) {
        RitualHelper.AltarSearchResult result = original.call(context, ritual, rangeKey, cachedOffset);
        if (result.altar() != null || context == null || context.master() == null) return result;
        BlockPos originPos = context.masterPos();
        BlockPos stonePos = context.master().getBlockPos();
        if (stonePos == null || stonePos.equals(originPos)) return result;
        RitualHelper.RitualContext stoneContext = new RitualHelper.RitualContext(
            context.level(), context.network(), context.currentEV(), stonePos, context.master()
        );
        RitualHelper.AltarSearchResult fallback = original.call(stoneContext, ritual, rangeKey, null);
        if (fallback.altar() == null) return result;
        BlockPos offset = fallback.offset() == null
            ? null
            : fallback.offset().offset(stonePos.subtract(originPos));
        return new RitualHelper.AltarSearchResult(fallback.altar(), offset);
    }

    private static boolean hasItemHandler(Level level, BlockPos pos) {
        try {
            return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
