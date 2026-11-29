package com.mna.capabilities.chunkdata;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.MAttachments;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import com.mna.api.capabilities.IChunkMagic;
import com.mojang.datafixers.util.Pair;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

public class ChunkMagicProvider  {
    private static final String KEY_RESIDUAL_MAGIC = "residualMagic";
    private static final String KEY_ELDRIN_POSITIONS = "knownEldrinPositions";
    private static final String KEY_WARD_DATA = "wardData";
    /** 1.20.1 exposed this as a Capability; 1.21.1 keeps the state in an AttachmentType. */
    public static IChunkMagic get(net.neoforged.neoforge.attachment.IAttachmentHolder holder) {
        return holder.getData(MAttachments.CHUNK_MAGIC.get());
    }

        public Tag write(IChunkMagic value) {
        CompoundTag nbt = new CompoundTag();
        IChunkMagic resolved = value;
        nbt.putFloat("residualMagic", resolved.getResidualMagic());
        ListTag positions = new ListTag();
        resolved.getKnownEldrinSuppliers().forEach(pos -> positions.add(LongTag.valueOf(pos)));
        nbt.put("knownEldrinPositions", positions);
        ListTag wards = new ListTag();
        resolved.getWards().forEach((l, p) -> {
            CompoundTag wardTag = new CompoundTag();
            wardTag.putLong("l", l);
            wardTag.putUUID("u", (UUID)p.getFirst());
            if (p.getSecond() != null) {
                wardTag.putString("k", ((ResourceLocation)p.getSecond()).toString());
            }

            wards.add(wardTag);
        });
        nbt.put("wardData", wards);
        return nbt;
    }

        public void read(IChunkMagic value, Tag nbt) {
        if (nbt instanceof CompoundTag) {
            IChunkMagic resolved = value;
            CompoundTag cnbt = (CompoundTag)nbt;
            if (cnbt.contains("residualMagic")) {
                resolved.setResidualMagic(((CompoundTag)nbt).getFloat("residualMagic"));
            }

            if (cnbt.contains("knownEldrinPositions", 9)) {
                ListTag positions = cnbt.getList("knownEldrinPositions", 4);
                positions.forEach(pos -> resolved.pushKnownEldrinSupplier(BlockPos.of(((LongTag)pos).getAsLong())));
            }

            if (cnbt.contains("wardData", 9)) {
                ListTag wards = cnbt.getList("wardData", 10);
                HashMap<Long, Pair<UUID, ResourceLocation>> wardData = new HashMap<>();
                wards.forEach(tag -> {
                    CompoundTag cTag = (CompoundTag)tag;
                    if (cTag.contains("l", 4) && cTag.contains("u", 11)) {
                        if (cTag.contains("k", 8)) {
                            wardData.put(cTag.getLong("l"), new Pair(cTag.getUUID("u"), ResourceLocation.parse(cTag.getString("k"))));
                        } else {
                            wardData.put(cTag.getLong("l"), new Pair(cTag.getUUID("u"), null));
                        }
                    }
                });
                resolved.setWards(wardData);
            }
        } else {
            ManaAndArtifice.LOGGER.error("Chunk capability data NBT passed back not an instance of CompoundNBT - save data was NOT loaded!");
        }
    }

    /** Bridges the existing NBT logic to NeoForge's attachment serializer. */
    public static final class Serializer implements IAttachmentSerializer<Tag, IChunkMagic> {
        private final ChunkMagicProvider logic = new ChunkMagicProvider();

        @Override
        public IChunkMagic read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
            IChunkMagic value = new ChunkMagic();
            this.logic.read(value, tag);
            return value;
        }

                public Tag write(IChunkMagic value, HolderLookup.Provider registries) {
            return this.logic.write(value);
        }
    }
}
