package com.mna.api.particles.parameters;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

public class ParticleItemStack {
    private final ItemStack value;

    public ParticleItemStack(ItemStack stack) {
        this.value = stack;
    }

    public ParticleItemStack() {
        this.value = ItemStack.EMPTY;
    }

    public ItemStack value() {
        return this.value;
    }

    public String serialize() {
        return this.value.saveOptional(net.minecraft.core.RegistryAccess.EMPTY).toString();
    }

    @Nullable
    public static ParticleItemStack deserialize(String string) {
        if (string == null) {
            return null;
        }

        try {
            return new ParticleItemStack(ItemStack.EMPTY);
        } catch (Exception ex) {
            return null;
        }
    }

    @Nullable
    public static ParticleItemStack deserialize(FriendlyByteBuf packetBuffer) {
        try {
            return packetBuffer.readBoolean() ? new ParticleItemStack(ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, packetBuffer.readNbt())) : null;
        } catch (Exception ex) {
            return null;
        }
    }

    public static void serialize(@Nullable ParticleItemStack inst, FriendlyByteBuf packetBuffer) {
        if (inst != null && !inst.value.isEmpty()) {
            packetBuffer.writeBoolean(true);
            packetBuffer.writeNbt(inst.value().saveOptional(net.minecraft.core.RegistryAccess.EMPTY));
        } else {
            packetBuffer.writeBoolean(false);
        }
    }
}
