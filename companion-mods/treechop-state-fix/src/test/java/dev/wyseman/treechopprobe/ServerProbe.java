package dev.wyseman.treechopprobe;

import ht.treechop.common.block.ChoppedLogBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import static net.minecraft.core.Direction.Axis.X;

@Mod("treechopprobe")
public final class ServerProbe {
    public ServerProbe() {
        NeoForge.EVENT_BUS.addListener(this::run);
    }

    private void run(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        var birch = Blocks.BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, X);
        var pine = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("regions_unexplored:pine_log"))
                .orElseThrow().defaultBlockState();
        var oak = Blocks.OAK_LOG.defaultBlockState();
        int trapdoor = Block.getId(Blocks.OAK_TRAPDOOR.defaultBlockState());
        var saved = check(level, legacy(Block.getId(birch)), birch);
        saved.putInt("OriginalState", trapdoor);
        check(level, saved, birch);
        check(level, legacy(590490), pine);
        check(level, legacy(trapdoor), oak);
        saved.getCompound("treechopfix:original_state").putString("Name", "missing:log");
        saved.putInt("OriginalState", Block.getId(birch));
        check(level, saved, oak);
        System.out.println("TREECHOP PROBE PASS");
    }

    private static CompoundTag legacy(int id) {
        var tag = new CompoundTag();
        tag.putInt("OriginalState", id);
        tag.putInt("Chops", 1);
        return tag;
    }

    private static CompoundTag check(ServerLevel level, CompoundTag input, BlockState expected) {
        var chopped = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("treechop:chopped_log")).defaultBlockState();
        var pos = level.getSharedSpawnPos();
        var entity = (ChoppedLogBlock.MyEntity) ((ChoppedLogBlock) chopped.getBlock()).newBlockEntity(pos, chopped);
        entity.loadWithComponents(input, level.registryAccess());
        if (!input.contains("treechopfix:original_state")) {
            var chunk = level.getChunkAt(pos);
            boolean dirty = chunk.isUnsaved();
            try {
                chunk.setUnsaved(false);
                entity.setLevel(level);
                entity.onLoad();
                if (!chunk.isUnsaved()) throw new AssertionError("Migration did not mark the chunk");
            } finally {
                chunk.setUnsaved(dirty);
            }
        }
        var output = entity.saveWithoutMetadata(level.registryAccess());
        var drops = Block.getDrops(chopped, level, pos, entity);
        System.out.println("TREECHOP " + input + " -> " + output + " drops " + drops);
        if (entity.getOriginalState() != expected || output.getInt("OriginalState") != Block.getId(expected)
                || !output.contains("treechopfix:original_state")
                || !output.equals(entity.getUpdateTag(level.registryAccess()))
                || drops.isEmpty() || drops.stream().anyMatch(stack -> !stack.is(expected.getBlock().asItem()))) {
            throw new AssertionError("Expected " + expected);
        }
        return output;
    }
}
