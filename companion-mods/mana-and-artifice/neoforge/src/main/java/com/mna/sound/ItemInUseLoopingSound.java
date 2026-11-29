package com.mna.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public class ItemInUseLoopingSound extends AbstractTickableSoundInstance {
    private final Player player;

    public ItemInUseLoopingSound(SoundEvent soundIn, Player playerIn) {
        super(soundIn, SoundSource.PLAYERS, playerIn.level().getRandom());
        this.player = playerIn;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.15F;
    }

    public void tick() {
        if (this.player.getUseItemRemainingTicks() <= 0) {
            this.volume -= 0.1F;
            if (this.volume <= 0.0F) {
                this.stop();
            }
        }
    }
}
