package com.mna.api.items;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.core.registries.BuiltInRegistries;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class MACreativeTabs {
    public static CreativeModeTab GENERAL = CreativeModeTab.builder()
        .icon(() -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("mna", "guide_book"))))
        .title(Component.translatable("itemGroup.mna.items"))
        .build();

    @SubscribeEvent
    public static void onRegistrCreativeTabs(RegisterEvent event) {
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(ResourceLocation.fromNamespaceAndPath("mna", "tab_general"), GENERAL));
    }
}
