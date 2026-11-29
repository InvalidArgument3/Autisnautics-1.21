package com.mna.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public class EntityAliveLoopingSound extends AbstractTickableSoundInstance {
    private final Entity target;

    public EntityAliveLoopingSound(SoundEvent soundIn, Entity targetEntity) {
        super(soundIn, SoundSource.PLAYERS, targetEntity.level().getRandom());
        this.target = targetEntity;
        this.looping = true;
        this.delay = 0;
    }

    public void tick() {
        if (!this.target.isAlive()) {
            this.volume -= 0.1F;
            if (this.volume <= 0.0F) {
                this.stop();
            }
        }
    }
}
