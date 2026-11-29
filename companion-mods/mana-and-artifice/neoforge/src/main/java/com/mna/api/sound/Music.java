package com.mna.api.sound;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper;
import net.minecraft.core.registries.BuiltInRegistries;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public final class Music {
    @SubscribeEvent
    public static void onRegisterSounds(RegisterEvent event) {
        event.register(net.minecraft.core.registries.Registries.SOUND_EVENT, helper -> registerSound(helper, "music_big_car_theft"));
    }

    private static void registerSound(RegisterHelper<SoundEvent> registry, String name) {
        registry.register(ResourceLocation.fromNamespaceAndPath("mna", name), SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("mna", name)));
    }

    public static final class Construct {
        public static final SoundEvent DANCE_MIX = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("mna", "music_big_car_theft"));
    }
}
