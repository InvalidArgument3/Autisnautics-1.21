package dev.wyseman.mithrilretrogen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.LinkedHashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.function.Supplier;

@Mod("mithrilretrogen")
public final class MithrilRetrogen {
    private static final DeferredRegister<AttachmentType<?>> TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "mithrilretrogen");
    private static final Supplier<AttachmentType<Boolean>> DONE = TYPES.register("done_v1", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build());
    private record Pending(ServerLevel level, long position) {}
    private final Set<Pending> pending = new LinkedHashSet<>();
    public MithrilRetrogen(IEventBus bus) {
        TYPES.register(bus);
        NeoForge.EVENT_BUS.addListener(this::load);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::unload);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> pending.clear());
    }
    private void load(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)
            || !level.dimension().location().toString().equals("undergarden:undergarden")) return;
        // Defer until the chunk load callback finishes; never modify chunks on a loading worker.
        boolean fresh = event.isNewChunk();
        level.getServer().execute(() -> {
            if (fresh) { chunk.setData(DONE, true); chunk.setUnsaved(true); }
            else if (!chunk.getData(DONE)) pending.add(new Pending(level, chunk.getPos().toLong()));
        });
    }
    private void unload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            long pos = event.getChunk().getPos().toLong();
            level.getServer().execute(() -> pending.remove(new Pending(level, pos)));
        }
    }
    private void tick(ServerTickEvent.Post event) {
        if (pending.isEmpty()) return;
        Iterator<Pending> iterator = pending.iterator();
        Pending next = iterator.next(); iterator.remove();
        int x = (int) next.position(), z = (int) (next.position() >> 32);
        LevelChunk chunk = next.level().getChunkSource().getChunkNow(x, z);
        if (chunk == null || chunk.getData(DONE)) return;
        Block ore = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("irons_spellbooks:mithril_ore"));
        if (ore.defaultBlockState().isAir()) return;
        var biomeTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME, ResourceLocation.parse("autisnautics:undergarden_mithril_biomes"));
        if (next.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getTag(biomeTag).isEmpty()) return;
        for (var candidate : MithrilCandidates.positions(next.level().getSeed(), x, z)) {
            BlockPos pos = new BlockPos(candidate.x(), candidate.y(), candidate.z());
            if (!next.level().getBiome(pos).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME, ResourceLocation.parse("autisnautics:undergarden_mithril_biomes")))) continue;
            String id = BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(pos).getBlock()).toString();
            if (!(id.equals("undergarden:depthrock") || id.equals("undergarden:shiverstone") || id.equals("undergarden:dreadrock"))) continue;
            boolean buried = true;
            for (Direction dir : Direction.values()) if (chunk.getBlockState(pos.relative(dir)).isAir()) buried = false;
            if (buried) next.level().setBlock(pos, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        chunk.setData(DONE, true);
        chunk.setUnsaved(true);
    }
}
