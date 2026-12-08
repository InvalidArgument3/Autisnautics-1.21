package com.invalidargument3.chattabs;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

@Mod(value = "autischattabs", dist = Dist.CLIENT)
public final class ChatTabs {
    private final KeyMapping open = new KeyMapping("key.autischattabs.open",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, "key.categories.multiplayer");

    public ChatTabs(IEventBus bus, ModContainer container) {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ModConfigSpec.ConfigValue<List<? extends String>> keywords = builder
                .comment("Case-insensitive substrings for Matches. An empty list matches nothing.")
                .defineListAllowEmpty("matchKeywords", List.of("[Steam]", "<Bot>"), () -> "",
                        value -> value instanceof String);
        container.registerConfig(ModConfig.Type.CLIENT, builder.build());
        bus.addListener((RegisterKeyMappingsEvent event) -> event.register(open));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft client = Minecraft.getInstance();
            while (open.consumeClick()) {
                if (client.screen == null && client.player != null && client.level != null) {
                    client.setScreen(new ChatTabsScreen(keywords.get()));
                }
            }
        });
    }
}
