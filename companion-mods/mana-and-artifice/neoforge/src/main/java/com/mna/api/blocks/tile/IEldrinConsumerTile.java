package com.mna.api.blocks.tile;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.PlayerOwnershipRecord;
import com.mna.api.capabilities.IChunkMagic;
import com.mna.api.capabilities.IWellspringNodeRegistry;
import com.mna.capabilities.chunkdata.ChunkMagicProvider;
import java.util.ArrayList;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.mutable.MutableFloat;
import com.mna.port.capabilities.Opt;

public interface IEldrinConsumerTile {
    @Deprecated
    default float consume(Player player, BlockPos blockPos, Vec3 destPos, Affinity type, float amount, float minimumSupply) {
        return player != null && player.getGameProfile() != null && player.getGameProfile().getId() != null
            ? this.consume(PlayerOwnershipRecord.of(player), player.level(), blockPos, destPos, type, amount, minimumSupply)
            : 0.0F;
    }

    @Deprecated
    default float consume(Player player, BlockPos blockPos, Vec3 destPos, Affinity type, float amount) {
        return player != null && player.getGameProfile() != null && player.getGameProfile().getId() != null
            ? this.consume(PlayerOwnershipRecord.of(player), player.level(), blockPos, destPos, type, amount, -1.0F)
            : 0.0F;
    }

    default float consume(PlayerOwnershipRecord owner, Level world, BlockPos blockPos, Vec3 destPos, Affinity type, float amount) {
        return this.consume(owner, world, blockPos, destPos, type, amount, -1.0F);
    }

    default float consume(PlayerOwnershipRecord owner, Level world, BlockPos blockPos, Vec3 destPos, Affinity type, float amount, float minimumSupply) {
        if (owner == null) {
            return 0.0F;
        }

        float supplied = 0.0F;
        LevelChunk chunkAccess = world.getChunkAt(blockPos);
        ChunkPos chunkPos = chunkAccess.getPos();
        ArrayList<BlockPos> suppliers = new ArrayList<>();

        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                chunkAccess = world.getChunk(chunkPos.x + i, chunkPos.z + j);
                Opt.of(ChunkMagicProvider.get(chunkAccess))
                    .ifPresent(c -> suppliers.addAll(c.getKnownEldrinSuppliers().stream().map(l -> BlockPos.of(l)).collect(Collectors.toList())));
            }
        }

        boolean foundOneSupplier = false;

        for (BlockPos pos : suppliers) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity != null
                && blockEntity instanceof IEldrinCapacitorTile supplier
                && supplier.canSupply(type, owner)
                && pos.distSqr(blockPos) <= supplier.getDispersalRadius() * supplier.getDispersalRadius()) {
                foundOneSupplier = true;
                if (!(minimumSupply > 0.0F) || !(supplier.getChargeRate() < minimumSupply)) {
                    supplied += supplier.supply(owner, destPos, type, amount - supplied, false);
                    if (supplied >= amount) {
                        break;
                    }
                }
            }
        }

        if (!foundOneSupplier) {
            return -1.0F;
        }

        IChunkMagic chunkMagic = Opt.of(ChunkMagicProvider.get(world.getChunkAt(blockPos))).orElse(null);
        if (chunkMagic != null) {
            chunkMagic.addResidualMagic(supplied * 0.1F);
        }

        return supplied;
    }

    default float consumeDirect(UUID owner, Level world, Affinity type, float amount) {
        MutableFloat consumed = new MutableFloat(0.0F);
        com.mna.port.capabilities.Opt.of(world.getData(ManaAndArtificeMod.getWorldMagicCapability())).ifPresent(magic -> {
            IWellspringNodeRegistry wellsprings = magic.getWellspringRegistry();
            if (wellsprings != null) {
                consumed.setValue(wellsprings.consumePower(owner, world, type, amount));
            }
        });
        return consumed.getValue();
    }
}
