package com.mna.capabilities.playerdata.progression;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.MAttachments;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import com.mna.Registries;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.faction.IFaction;
import com.mna.factions.Factions;
import java.util.Iterator;
import java.util.Map.Entry;
import net.minecraft.ResourceLocationException;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

public class PlayerProgressionProvider  {
    final String KEY_TIER = "tier";
    final String KEY_FACTION = "faction";
    final String KEY_FACTION_STANDING = "faction_standing";
    final String KEY_ALLY_COOLDOWN = "ally_cooldown";
    final String KEY_PROGRESSION = "progression_completion";
    final String KEY_RAID_CHANCE = "raid_chance_";
    final String KEY_RAID_STATS = "raid_stats_";
    final String KEY_CODEX_UNLOCKS = "codex_unlocks";
    /** 1.20.1 exposed this as a Capability; 1.21.1 keeps the state in an AttachmentType. */
    public static IPlayerProgression get(net.neoforged.neoforge.attachment.IAttachmentHolder holder) {
        return holder.getData(MAttachments.PROGRESSION.get());
    }

        public Tag write(IPlayerProgression value) {
        IPlayerProgression instance = value;
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("tier", instance.getTier());
        nbt.putInt("ally_cooldown", instance.getAllyCooldown());
        if (instance.hasAlliedFaction()) {
            nbt.putString("faction", Registries.Factions.get().getKey(instance.getAlliedFaction()).toString());
            nbt.putInt("faction_standing", instance.getFactionStanding());
        }

        ListTag progressionSteps = new ListTag();

        for (ResourceLocation rLoc : instance.getCompletedProgressionSteps()) {
            progressionSteps.add(StringTag.valueOf(rLoc.toString()));
        }

        nbt.put("progression_completion", progressionSteps);

        for (Entry<ResourceKey<IFaction>, IFaction> f : Registries.Factions.get().entrySet()) {
            String key = "raid_chance_" + f.getKey().location().toString();
            nbt.putDouble(key, instance.getRaidChance(f.getValue()));
            key = "raid_stats_" + f.getKey().location().toString();
            nbt.put(key, instance.getFactionDifficultyStats(f.getValue()).writeToNBT());
        }

        nbt.put("codex_unlocks", instance.saveCodexUnlocks());
        return nbt;
    }

        public void read(IPlayerProgression value, Tag nbt) {
        IPlayerProgression instance = value;
        if (nbt instanceof CompoundTag cnbt) {
            if (cnbt.contains("tier")) {
                instance.setTier(cnbt.getInt("tier"), null);
            }

            if (cnbt.contains("ally_cooldown")) {
                instance.setAllyCooldown(cnbt.getInt("ally_cooldown"));
            }

            if (cnbt.contains("faction")) {
                try {
                    ResourceLocation factionID = ResourceLocation.parse(cnbt.getString("faction"));
                    instance.setAlliedFaction(Registries.Factions.get().getValue(factionID), null);
                } catch (ResourceLocationException rex) {
                    ManaAndArtifice.LOGGER.info("Detected old version data, upgrading player NBT.");
                    String oldFaction = cnbt.getString("faction");
                    switch (oldFaction) {
                        case "ANCIENT_WIZARDS":
                            instance.setAlliedFaction(Factions.COUNCIL, null);
                            break;
                        case "FEY_COURT":
                            instance.setAlliedFaction(Factions.FEY, null);
                            break;
                        case "DEMONS":
                            instance.setAlliedFaction(Factions.DEMONS, null);
                            break;
                        case "UNDEAD":
                            instance.setAlliedFaction(Factions.UNDEAD, null);
                            break;
                        default:
                            ManaAndArtifice.LOGGER.warn("NBT upgrade failed, clearing faction to prevent a crash.  Restore with commands.");
                            instance.setAlliedFaction(null, null);
                    }
                }
            }

            if (cnbt.contains("faction_standing")) {
                instance.setFactionStanding(cnbt.getInt("faction_standing"));
            }

            if (cnbt.contains("codex_unlocks", 10)) {
                instance.loadCodexUnlocks(cnbt.getCompound("codex_unlocks"));
            }

            if (cnbt.contains("progression_completion")) {
                ListTag progressionSteps = cnbt.getList("progression_completion", 8);
                Iterator<Tag> it = progressionSteps.iterator();

                while (it.hasNext()) {
                    instance.addTierProgressionComplete(ResourceLocation.parse(it.next().getAsString()));
                }
            }

            for (Entry<ResourceKey<IFaction>, IFaction> f : Registries.Factions.get().entrySet()) {
                String key = "raid_chance_" + f.getKey().location().toString();
                if (cnbt.contains(key)) {
                    instance.setRaidChance(f.getValue(), cnbt.getDouble(key));
                }

                key = "raid_stats_" + f.getKey().location().toString();
                if (cnbt.contains(key)) {
                    instance.getFactionDifficultyStats(f.getValue()).readFromNBT(cnbt.getCompound(key));
                }
            }
        } else {
            ManaAndArtifice.LOGGER.error("Progression NBT passed back not an instance of CompoundNBT - save data was NOT loaded!");
        }
    }

    /** Bridges the existing NBT logic to NeoForge's attachment serializer. */
    public static final class Serializer implements IAttachmentSerializer<Tag, IPlayerProgression> {
        private final PlayerProgressionProvider logic = new PlayerProgressionProvider();

        @Override
        public IPlayerProgression read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
            IPlayerProgression value = new PlayerProgression();
            this.logic.read(value, tag);
            return value;
        }

                public Tag write(IPlayerProgression value, HolderLookup.Provider registries) {
            return this.logic.write(value);
        }
    }
}
