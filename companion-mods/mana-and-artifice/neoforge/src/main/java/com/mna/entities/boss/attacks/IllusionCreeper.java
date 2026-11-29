package com.mna.entities.boss.attacks;

import com.mna.entities.EntityInit;
import com.mna.network.ServerMessageDispatcher;
import com.mna.network.messages.to_client.SpawnParticleEffectMessage;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;

public class IllusionCreeper extends Creeper {
    public IllusionCreeper(EntityType<? extends IllusionCreeper> type, Level world) {
        super(type, world);
    }

    public IllusionCreeper(Level world) {
        this(EntityInit.ILLUSION_CREEPER.get(), world);
    }

    public void explodeCreeper() {
        if (!this.level().isClientSide()) {
            ServerMessageDispatcher.sendParticleEffect(
                this.level().dimension(),
                32.0F,
                this.getX(),
                this.getEyeY(),
                this.getZ(),
                SpawnParticleEffectMessage.ParticleTypes.MANAWEAVE_CRAFT_COMPLETE
            );
            this.discard();
        }
    }

    public boolean canBeAffected(MobEffectInstance pEffectInstance) {
        return pEffectInstance != null && pEffectInstance.getEffect().value().isBeneficial();
    }
}
