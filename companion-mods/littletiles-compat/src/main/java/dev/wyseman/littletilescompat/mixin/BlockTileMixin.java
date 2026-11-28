package dev.wyseman.littletilescompat.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.ContraptionWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import team.creative.littletiles.common.block.entity.BETiles;
import team.creative.littletiles.common.block.mc.BlockTile;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

@Mixin(BlockTile.class)
public abstract class BlockTileMixin {

    @Unique
    private static final Map<Contraption, Map<BlockPos, BETiles>> littletilescompat$CACHE =
        Collections.synchronizedMap(new WeakHashMap<>());

    @Inject(method = "loadBE", at = @At("HEAD"), cancellable = true)
    private static void littletilescompat$loadFromContraptionWorld(
        BlockGetter level, BlockPos pos, CallbackInfoReturnable<BETiles> cir
    ) {
        if (!(level instanceof ContraptionWorld cw)) {
            return;
        }
        Contraption contraption = ((ContraptionWorldAccessor) (Object) cw).littletilescompat$getContraption();
        if (contraption == null) {
            return;
        }
        StructureTemplate.StructureBlockInfo info = contraption.getBlocks().get(pos);
        if (info == null || !(info.state().getBlock() instanceof BlockTile) || info.nbt() == null) {
            cir.setReturnValue(null);
            return;
        }
        Map<BlockPos, BETiles> map = littletilescompat$CACHE.computeIfAbsent(
            contraption, k -> new java.util.concurrent.ConcurrentHashMap<>());
        BETiles cached = map.get(pos);
        if (cached == null && level instanceof Level realLevel) {
            CompoundTag tag = info.nbt().copy();
            tag.putInt("x", pos.getX());
            tag.putInt("y", pos.getY());
            tag.putInt("z", pos.getZ());
            BlockEntity loaded = BlockEntity.loadStatic(pos, info.state(), tag, realLevel.registryAccess());
            if (loaded instanceof BETiles beTiles) {
                beTiles.setLevel(realLevel);
                map.putIfAbsent(pos.immutable(), beTiles);
                cached = map.get(pos);
            }
        }
        cir.setReturnValue(cached);
    }
}
