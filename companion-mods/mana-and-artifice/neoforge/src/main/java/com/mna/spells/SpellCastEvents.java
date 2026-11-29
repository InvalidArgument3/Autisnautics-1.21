package com.mna.spells;

import com.mna.api.events.SpellCastEvent;
import com.mna.entities.summon.Simulacrum;
import com.mna.tools.SummonUtils;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class SpellCastEvents {
    @SubscribeEvent
    public static void onSpellCast(SpellCastEvent event) {
        if (event.getSource().getCaster() instanceof Player player) {
            SummonUtils.iterateTrackedEntities(player, "mna:simulacrum_ids", e -> {
                if (player.level().getEntity(e) instanceof Simulacrum simulacrum) {
                    simulacrum.castSpell(event.getStack(), event.getSpell(), event.getSource().getHand());
                }
            });
        }
    }
}
