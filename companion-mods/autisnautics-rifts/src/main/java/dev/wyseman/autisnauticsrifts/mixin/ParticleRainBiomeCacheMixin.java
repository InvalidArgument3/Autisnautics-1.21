package dev.wyseman.autisnauticsrifts.mixin;

import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Caches ClientLevel.getBiome(BlockPos) lookups inside ParticleRain's
 * ParticleSpawner.tickBlockFX() using a tiny L1-resident 64-entry direct-mapped
 * cache keyed by 4x4x4 biome quart coordinates per client tick.
 *
 * ParticleRain 4.0.3 calls level.getBiome(pos) inside its per-particle loop
 * BEFORE checking whether the particle is a block-FX type (skipping SKY/SURFACE
 * entries only after the biome lookup), causing 8-10x redundant PalettedContainer
 * lookups per random block animateTick.
 */
@Mixin(targets = "pigcart.particlerain.ParticleSpawner", remap = false)
public abstract class ParticleRainBiomeCacheMixin {
    @Unique
    private static final int AUTIS$CACHE_SIZE = 64;
    @Unique
    private static final long[] AUTIS$KEYS = new long[AUTIS$CACHE_SIZE];
    @Unique
    @SuppressWarnings("unchecked")
    private static final Holder<Biome>[] AUTIS$VALUES = new Holder[AUTIS$CACHE_SIZE];
    @Unique
    private static long autis$lastGameTime = Long.MIN_VALUE;
    @Unique
    private static int autis$lastLevelHash = 0;

    @Redirect(
        method = "tickBlockFX",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"
        ),
        remap = false,
        require = 0
    )
    private static Holder<Biome> autisnautics$cachedGetBiome(ClientLevel level, BlockPos pos) {
        long gameTime = level.getGameTime();
        int levelHash = System.identityHashCode(level);
        if (gameTime != autis$lastGameTime || levelHash != autis$lastLevelHash) {
            Arrays.fill(AUTIS$VALUES, null);
            autis$lastGameTime = gameTime;
            autis$lastLevelHash = levelHash;
        }
        long key = BlockPos.asLong(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
        int slot = (int) ((key * 0x9E3779B97F4A7C15L) >>> 58);
        Holder<Biome> cached = AUTIS$VALUES[slot];
        if (cached != null && AUTIS$KEYS[slot] == key) {
            return cached;
        }
        Holder<Biome> biome = level.getBiome(pos);
        AUTIS$KEYS[slot] = key;
        AUTIS$VALUES[slot] = biome;
        return biome;
    }
}
