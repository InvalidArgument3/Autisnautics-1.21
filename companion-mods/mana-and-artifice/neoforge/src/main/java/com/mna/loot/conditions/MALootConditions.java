package com.mna.loot.conditions;

import com.mna.api.tools.RLoc;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class MALootConditions {
    @SubscribeEvent
    public static void registerLootData(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.LOOT_CONDITION_TYPE)) {
            event.register(Registries.LOOT_CONDITION_TYPE, RLoc.create("player-faction"), () -> PlayerFactionCheck.PLAYER_FACTION);
        }
    }
}
