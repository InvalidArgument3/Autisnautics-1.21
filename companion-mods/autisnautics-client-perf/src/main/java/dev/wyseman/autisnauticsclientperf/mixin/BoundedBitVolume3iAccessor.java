package dev.wyseman.autisnauticsclientperf.mixin;

import dev.ryanhcode.sable.util.BoundedBitVolume3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.BitSet;

@Mixin(value = BoundedBitVolume3i.class, remap = false)
public interface BoundedBitVolume3iAccessor {
    @Accessor("bitSet")
    BitSet autisnautics$getBitSet();

    @Accessor("minX")
    int autisnautics$getMinX();

    @Accessor("minY")
    int autisnautics$getMinY();

    @Accessor("minZ")
    int autisnautics$getMinZ();
}
