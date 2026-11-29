package com.mna.network.messages.to_client;

import com.mna.ManaAndArtifice;
import com.mna.api.particles.MAParticleType;
import com.mna.network.messages.BaseClientMessage;
import com.mna.tools.math.MathUtils;
import com.mna.tools.math.Vector3;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;

public class SpawnParticleMessage extends BaseClientMessage {
    Vector3 position;
    Vector3 speed;
    int color;
    ResourceLocation type;

    public SpawnParticleMessage(double x, double y, double z, double vX, double vY, double vZ, int color, ResourceLocation type) {
        this.position = new Vector3(x, y, z);
        this.speed = new Vector3(vX, vY, vZ);
        this.type = type;
        this.color = color;
        this.messageIsValid = true;
    }

    public SpawnParticleMessage() {
        this.messageIsValid = false;
    }

    public static SpawnParticleMessage decode(FriendlyByteBuf buf) {
        SpawnParticleMessage msg = new SpawnParticleMessage();

        try {
            msg.type = buf.readResourceLocation();
            msg.position = new Vector3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            msg.speed = new Vector3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            msg.color = buf.readInt();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading SpawnParticleMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(SpawnParticleMessage message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.type);
        buf.writeDouble(message.position.x);
        buf.writeDouble(message.position.y);
        buf.writeDouble(message.position.z);
        buf.writeDouble(message.speed.x);
        buf.writeDouble(message.speed.y);
        buf.writeDouble(message.speed.z);
        buf.writeInt(message.color);
    }

    @Override
    public void Handle(Level world, Player player) {
        ParticleType<?> resolvedType = BuiltInRegistries.PARTICLE_TYPE.get(this.type);
        if (resolvedType != null && resolvedType instanceof MAParticleType) {
            MAParticleType particle = new MAParticleType((MAParticleType)resolvedType);
            if (this.color != 0) {
                int clr = this.color;
                float pct = MathUtils.clamp(ARGB32.alpha(clr) / 255.0F, 0.1F, 1.0F);
                particle.setColor(ARGB32.red(clr) * pct, ARGB32.green(clr) * pct, ARGB32.blue(clr) * pct);
            }

            world.addParticle(particle, this.position.x, this.position.y, this.position.z, this.speed.x, this.speed.y, this.speed.z);
        }
    }
}
