package com.mna.capabilities.particles;

import com.mna.ManaAndArtifice;
import com.mna.capabilities.MAttachments;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

public class ParticleAuraProvider  {
    /** 1.20.1 exposed this as a Capability; 1.21.1 keeps the state in an AttachmentType. */
    public static ParticleAura get(net.neoforged.neoforge.attachment.IAttachmentHolder holder) {
        return holder.getData(MAttachments.PARTICLE_AURA.get());
    }

        public Tag write(ParticleAura value) {
        ParticleAura instance = value;
        return instance.save();
    }

        public void read(ParticleAura value, Tag nbt) {
        ParticleAura instance = value;
        if (nbt instanceof CompoundTag cnbt) {
            instance.load(cnbt);
        } else {
            ManaAndArtifice.LOGGER.error("Aura NBT passed back not an instance of CompoundNBT - save data was NOT loaded!");
        }
    }

    /** Bridges the existing NBT logic to NeoForge's attachment serializer. */
    public static final class Serializer implements IAttachmentSerializer<Tag, ParticleAura> {
        private final ParticleAuraProvider logic = new ParticleAuraProvider();

        @Override
        public ParticleAura read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
            ParticleAura value = new ParticleAura();
            this.logic.read(value, tag);
            return value;
        }

                public Tag write(ParticleAura value, HolderLookup.Provider registries) {
            return this.logic.write(value);
        }
    }
}
