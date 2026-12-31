package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pym.api.client.Mirrors;
import com.misterblusky9.pym.internal.mixin.sable.SubLevelContainerAccessor;
import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.wyseman.pocketheightcompat.PlotHeightCompat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Mirrors.class, remap = false)
public abstract class MirrorsMixin {
    @Unique
    private static final Logger AUTIS$LOG = LogUtils.getLogger();
    @Unique
    private static final ThreadLocal<Boolean> AUTIS$REENTERING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Shadow
    @Final
    private static Set<ClientSubLevel> OPEN;

    @Shadow
    private static LevelChunk chunk(
        ClientLevel level,
        ChunkPos pos,
        CompoundTag tag,
        LevelLightEngine light,
        Map<BlockEntity, CompoundTag> loads
    ) {
        throw new AssertionError();
    }

    @Inject(method = "open", at = @At("HEAD"), cancellable = true)
    private static void autis$sanitizeMirrorPlot(
        ClientLevel level,
        UUID id,
        CompoundTag plot,
        CallbackInfoReturnable<ClientSubLevel> cir
    ) {
        if (Boolean.TRUE.equals(AUTIS$REENTERING.get()) || level == null || plot == null) return;
        CompoundTag sanitized = PlotHeightCompat.sanitizeClientMirrorPlot(plot, level.getSectionsCount());
        if (sanitized != plot) {
            AUTIS$REENTERING.set(Boolean.TRUE);
            try {
                cir.setReturnValue(Mirrors.open(level, id, sanitized));
            } finally {
                AUTIS$REENTERING.set(Boolean.FALSE);
            }
        }
    }

    @Redirect(
        method = "open",
        at = @At(
            value = "INVOKE",
            target = "Lcom/misterblusky9/pym/api/client/Mirrors;chunk(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/world/level/lighting/LevelLightEngine;Ljava/util/Map;)Lnet/minecraft/world/level/chunk/LevelChunk;"
        )
    )
    private static LevelChunk autis$safeMirrorChunk(
        ClientLevel level,
        ChunkPos pos,
        CompoundTag tag,
        LevelLightEngine light,
        Map<BlockEntity, CompoundTag> loads
    ) {
        try {
            return chunk(level, pos, tag, light, loads);
        } catch (Throwable t) {
            AUTIS$LOG.error("[PocketHeightCompat] Mirror chunk build failed at {}; cleaning unfinalized mirrors", pos, t);
            autis$purgeUnfinalizedMirrors(level);
            throw t;
        }
    }

    @Unique
    private static void autis$purgeUnfinalizedMirrors(ClientLevel level) {
        ClientSubLevelContainer container = SubLevelContainer.getContainer(level);
        SubLevel[] slots = container instanceof SubLevelContainerAccessor acc ? acc.pym$getSubLevels() : null;
        OPEN.removeIf(mirror -> {
            if (mirror.getLevel() != level || mirror.isFinalized()) return false;
            if (slots != null && container != null) {
                ChunkPos plotPos = mirror.getPlot().plotPos;
                int x = plotPos.x - container.getOrigin().x;
                int z = plotPos.z - container.getOrigin().y;
                int idx = container.getIndex(x, z);
                if (idx >= 0 && idx < slots.length && slots[idx] == mirror) {
                    slots[idx] = null;
                }
            }
            return true;
        });
    }
}
