package com.mna.api.items;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.faction.IFaction;
import net.minecraft.world.entity.player.Player;

public interface IFactionSpecific {
    default IFaction getFaction() {
        return null;
    }

    default float getMinIre() {
        return 0.0F;
    }

    default float getMaxIre() {
        return 0.005F;
    }

    default void usedByPlayer(Player player) {
        if (!player.level().isClientSide() && this.getFaction() != null) {
            com.mna.port.capabilities.Opt.of(player.getData(ManaAndArtificeMod.getProgressionCapability())).ifPresent(p -> {
                IFaction playerFaction = p.getAlliedFaction();
                if (playerFaction != null && playerFaction != this.getFaction() && !this.getFaction().isAlliedTo(playerFaction)) {
                    p.incrementFactionAggro(this.getFaction(), this.getMinIre(), this.getMaxIre());
                }
            });
        }
    }
}
