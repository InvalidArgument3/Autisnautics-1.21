package com.mna.api.particles.parameters;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;

public class ParticleInt {
    private final int value;

    public ParticleInt(int life) {
        this.value = life;
    }

    public int value() {
        return this.value;
    }

    public String serialize() {
        return this.value + "";
    }

    @Nullable
    public static ParticleInt deserialize(String string) {
        if (string != null && string != "") {
            try {
                return new ParticleInt(Integer.parseInt(string));
            } catch (Exception ex) {
                return null;
            }
        } else {
            return null;
        }
    }

    @Nullable
    public static ParticleInt deserialize(FriendlyByteBuf packetBuffer) {
        try {
            return packetBuffer.readBoolean() ? new ParticleInt(packetBuffer.readInt()) : null;
        } catch (Exception ex) {
            return null;
        }
    }

    public static void serialize(@Nullable ParticleInt inst, FriendlyByteBuf packetBuffer) {
        if (inst != null) {
            packetBuffer.writeBoolean(true);
            packetBuffer.writeInt(inst.value());
        } else {
            packetBuffer.writeBoolean(false);
        }
    }
}
