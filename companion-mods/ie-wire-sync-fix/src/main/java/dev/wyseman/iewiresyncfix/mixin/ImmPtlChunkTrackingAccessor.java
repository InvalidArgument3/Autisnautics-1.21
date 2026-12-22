package dev.wyseman.iewiresyncfix.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import qouteall.imm_ptl.core.chunk_loading.ImmPtlChunkTracking;

import java.util.Map;

@Mixin(value = ImmPtlChunkTracking.class, remap = false)
public interface ImmPtlChunkTrackingAccessor {
    @Accessor("chunkWatchRecords")
    static Map<ResourceKey<Level>, Long2ObjectOpenHashMap<Object2ObjectOpenHashMap<ServerPlayer, ImmPtlChunkTracking.PlayerWatchRecord>>> iewiresyncfix$records() {
        throw new AssertionError();
    }
}
