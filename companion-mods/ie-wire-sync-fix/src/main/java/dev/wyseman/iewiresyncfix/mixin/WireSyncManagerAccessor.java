package dev.wyseman.iewiresyncfix.mixin;

import blusunrize.immersiveengineering.common.wires.WireSyncManager;
import com.google.common.collect.SetMultimap;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

/** Exposes IE's private per-player "chunks whose wires were already sent" set. */
@Mixin(value = WireSyncManager.class, remap = false)
public interface WireSyncManagerAccessor {
    @Accessor("wireWatchedChunksByPlayer")
    static SetMultimap<UUID, ChunkPos> iewiresyncfix$watched() {
        throw new AssertionError();
    }
}
