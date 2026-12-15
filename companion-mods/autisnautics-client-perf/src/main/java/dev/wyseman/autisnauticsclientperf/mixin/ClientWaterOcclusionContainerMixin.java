package dev.wyseman.autisnauticsclientperf.mixin;

import dev.ryanhcode.sable.sublevel.water_occlusion.ClientWaterOcclusionContainer;
import dev.ryanhcode.sable.util.BoundedBitVolume3i;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.stream.Stream;

/**
 * Replaces the O(bounding_box_volume) Stream evaluation in
 * ClientWaterOcclusionContainer.addRegion(BoundedBitVolume3i) with O(occupied_bits)
 * BitSet.nextSetBit() iteration. Because Java Streams are lazy, redirecting toList()
 * prevents the betweenClosedStream/map/filter pipeline from ever iterating empty voxels.
 */
@Mixin(value = ClientWaterOcclusionContainer.class, remap = false)
public abstract class ClientWaterOcclusionContainerMixin {

    @Redirect(
        method = "addRegion(Ldev/ryanhcode/sable/util/BoundedBitVolume3i;)Ldev/ryanhcode/sable/sublevel/water_occlusion/ClientWaterOcclusionContainer$ClientWaterOcclusionRegion;",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"
        )
    )
    private List<BlockPos> autisnautics$fastCollectOccupied(Stream<BlockPos> ignoredLazyStream, BoundedBitVolume3i volume) {
        BoundedBitVolume3iAccessor acc = (BoundedBitVolume3iAccessor) (Object) volume;
        BitSet bits = acc.autisnautics$getBitSet();
        int minX = acc.autisnautics$getMinX();
        int minY = acc.autisnautics$getMinY();
        int minZ = acc.autisnautics$getMinZ();
        int ySpan = volume.ySpan();
        int zSpan = volume.zSpan();

        int count = bits.cardinality();
        List<BlockPos> occupied = new ArrayList<>(count);
        if (count > 0 && ySpan > 0 && zSpan > 0) {
            for (int idx = bits.nextSetBit(0); idx >= 0; idx = bits.nextSetBit(idx + 1)) {
                int dy = idx % ySpan;
                int rem = idx / ySpan;
                int dz = rem % zSpan;
                int dx = rem / zSpan;
                occupied.add(new BlockPos(minX + dx, minY + dy, minZ + dz));
            }
        }
        return occupied;
    }
}
