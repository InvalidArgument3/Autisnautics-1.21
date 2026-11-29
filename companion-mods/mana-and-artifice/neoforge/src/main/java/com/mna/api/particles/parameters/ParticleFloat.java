package com.mna.api.particles.parameters;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;

public class ParticleFloat {
    private final float value;

    public ParticleFloat(float scale) {
        this.value = scale;
    }

    public float value() {
        return this.value;
    }

    public String serialize() {
        return this.value + "";
    }

    @Nullable
    public static ParticleFloat deserialize(String string) {
        if (string != null && string != "") {
            try {
                return new ParticleFloat(Float.parseFloat(string));
            } catch (Exception ex) {
                return null;
            }
        } else {
            return null;
        }
    }

    @Nullable
    public static ParticleFloat deserialize(FriendlyByteBuf packetBuffer) {
        try {
            return packetBuffer.readBoolean() ? new ParticleFloat(packetBuffer.readFloat()) : null;
        } catch (Exception ex) {
            return null;
        }
    }

    public static void serialize(@Nullable ParticleFloat inst, FriendlyByteBuf packetBuffer) {
        if (inst != null) {
            packetBuffer.writeBoolean(true);
            packetBuffer.writeFloat(inst.value());
        } else {
            packetBuffer.writeBoolean(false);
        }
    }
}
