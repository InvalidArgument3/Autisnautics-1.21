package dev.wyseman.autisnauticsrifts.mixin;

import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the private final {@code emptyChunk} field declared on
 * {@link ClientChunkCache} (mojmap name in the dev/merged jar; SRG name in
 * production). Default remapping applies, so FML resolves the SRG field name
 * at runtime - same pattern as {@link EntityDataAccessorAccessor}, which
 * already works against SRG production. Used by
 * {@link ImmPtlClientChunkMapFastPathMixin} because ip_aeronautics'
 * {@code ImmPtlClientChunkMap} inherits (does not declare) this field, so a
 * {@code @Shadow} with {@code remap=false} on the subclass cannot locate it
 * in production ("@Shadow field emptyChunk was not located", PR #148 test).
 */
@Mixin(ClientChunkCache.class)
public interface ClientChunkCacheEmptyChunkAccessor {
    @Accessor("emptyChunk")
    LevelChunk autisnautics$getEmptyChunk();
}
