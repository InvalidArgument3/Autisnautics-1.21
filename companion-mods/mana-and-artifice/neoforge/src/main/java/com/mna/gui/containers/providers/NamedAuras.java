package com.mna.gui.containers.providers;

import com.mna.capabilities.particles.ParticleAura;
import com.mna.capabilities.particles.ParticleAuraProvider;
import com.mna.gui.containers.particle.ParticleEmissionContainer;
import com.mna.particles.emitter.EmitterData;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import com.mna.port.capabilities.Opt;

public class NamedAuras implements MenuProvider {
    @Nullable
    public AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        Opt<ParticleAura> auraCap = Opt.of(ParticleAuraProvider.get(player));
        EmitterData _data = auraCap.isPresent() ? EmitterData.fromTag(auraCap.resolve().get().save()) : new EmitterData();
        return new ParticleEmissionContainer(i, inventory, _data, BlockPos.ZERO);
    }

    public Component getDisplayName() {
        return Component.literal("");
    }
}
