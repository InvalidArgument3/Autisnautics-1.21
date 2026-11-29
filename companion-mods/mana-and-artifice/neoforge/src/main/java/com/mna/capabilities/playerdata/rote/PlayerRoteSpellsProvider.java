package com.mna.capabilities.playerdata.rote;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.MAttachments;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import com.mna.api.capabilities.IPlayerRoteSpells;
import com.mna.api.spells.base.ISpellComponent;
import java.util.Map.Entry;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

public class PlayerRoteSpellsProvider  {
    final String KEY_ROTE_SPELL_DATA = "rote_spell_data";
    final String KEY_MASTERY_SPELL_DATA = "mastery_spell_data";
    final String KEY_ID = "id";
    final String KEY_XP = "xp";
    final String KEY_MASTERY = "mastery";
    /** 1.20.1 exposed this as a Capability; 1.21.1 keeps the state in an AttachmentType. */
    public static IPlayerRoteSpells get(net.neoforged.neoforge.attachment.IAttachmentHolder holder) {
        return holder.getData(MAttachments.ROTE_SPELLS.get());
    }

        public Tag write(IPlayerRoteSpells value) {
        IPlayerRoteSpells instance = value;
        CompoundTag nbt = new CompoundTag();
        ListTag roteData = new ListTag();
        ListTag masteryData = new ListTag();

        for (Entry<ISpellComponent, Float> entry : instance.getRoteData().entrySet()) {
            CompoundTag entryData = new CompoundTag();
            entryData.putString("id", entry.getKey().getRegistryName().toString());
            entryData.putFloat("xp", entry.getValue());
            roteData.add(entryData);
        }

        for (Entry<ISpellComponent, Float> entry : instance.getMasteryData().entrySet()) {
            CompoundTag entryData = new CompoundTag();
            entryData.putString("id", entry.getKey().getRegistryName().toString());
            entryData.putFloat("mastery", entry.getValue());
            masteryData.add(entryData);
        }

        nbt.put("rote_spell_data", roteData);
        nbt.put("mastery_spell_data", masteryData);
        return nbt;
    }

        public void read(IPlayerRoteSpells value, Tag nbt) {
        IPlayerRoteSpells instance = value;
        if (nbt instanceof CompoundTag cnbt) {
            if (cnbt.contains("rote_spell_data")) {
                for (Tag entryINBT : cnbt.getList("rote_spell_data", 10)) {
                    if (entryINBT instanceof CompoundTag entryData && entryData.contains("id") && entryData.contains("xp")) {
                        instance.setRoteXP(ResourceLocation.parse(entryData.getString("id")), entryData.getFloat("xp"));
                    }
                }
            }

            if (cnbt.contains("mastery_spell_data")) {
                for (Tag entryINBT : cnbt.getList("mastery_spell_data", 10)) {
                    if (entryINBT instanceof CompoundTag entryData && entryData.contains("id") && entryData.contains("mastery")) {
                        instance.setMastery(ResourceLocation.parse(entryData.getString("id")), entryData.getFloat("mastery"));
                    }
                }
            }
        } else {
            ManaAndArtifice.LOGGER.error("Rote Spell NBT passed back not an instance of CompoundNBT - save data was NOT loaded!");
        }
    }

    /** Bridges the existing NBT logic to NeoForge's attachment serializer. */
    public static final class Serializer implements IAttachmentSerializer<Tag, IPlayerRoteSpells> {
        private final PlayerRoteSpellsProvider logic = new PlayerRoteSpellsProvider();

        @Override
        public IPlayerRoteSpells read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
            IPlayerRoteSpells value = new PlayerRoteSpells();
            this.logic.read(value, tag);
            return value;
        }

                public Tag write(IPlayerRoteSpells value, HolderLookup.Provider registries) {
            return this.logic.write(value);
        }
    }
}
