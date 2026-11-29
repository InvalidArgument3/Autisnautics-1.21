package com.mna.capabilities.entity;

import com.mna.capabilities.MAttachments;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

public class MAPFXProvider  {
    /** 1.20.1 exposed this as a Capability; 1.21.1 keeps the state in an AttachmentType. */
    public static MAPFX get(net.neoforged.neoforge.attachment.IAttachmentHolder holder) {
        return holder.getData(MAttachments.MAPFX.get());
    }

        public Tag write(MAPFX value) {
        CompoundTag nbt = new CompoundTag();
        nbt.putLong("flags", value.getFlags());
        return nbt;
    }

        public void read(MAPFX value, Tag nbt) {
        if (nbt instanceof CompoundTag cnbt && cnbt.contains("flags")) {
            value.setFlags(cnbt.getLong("flags"));
        }
    }

    /** Bridges the existing NBT logic to NeoForge's attachment serializer. */
    public static final class Serializer implements IAttachmentSerializer<Tag, MAPFX> {
        private final MAPFXProvider logic = new MAPFXProvider();

        @Override
        public MAPFX read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
            MAPFX value = new MAPFX();
            this.logic.read(value, tag);
            return value;
        }

                public Tag write(MAPFX value, HolderLookup.Provider registries) {
            return this.logic.write(value);
        }
    }
}
