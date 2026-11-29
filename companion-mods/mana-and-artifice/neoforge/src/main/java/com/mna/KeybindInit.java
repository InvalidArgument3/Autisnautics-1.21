package com.mna;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD, value = Dist.CLIENT)
public class KeybindInit {
    public static final Lazy<KeyMapping> RadialMenuOpen = Lazy.of(() -> new KeyMapping("key.spellbookopen", Type.KEYSYM, 90, "key.categories.mna"));
    public static final Lazy<KeyMapping> SpellBookChord = Lazy.of(() -> new KeyMapping("key.spellbookchord", Type.KEYSYM, 86, "key.categories.mna"));
    public static final Lazy<KeyMapping> InventoryItemOpen = Lazy.of(() -> new KeyMapping("key.gui-key-modifier", Type.KEYSYM, 341, "key.categories.mna"));
    public static final Lazy<KeyMapping> OpenBeltPouch = Lazy.of(() -> new KeyMapping("key.open-belt-pouch", Type.KEYSYM, 66, "key.categories.mna"));
    public static final Lazy<KeyMapping> CastHandSlot = Lazy.of(
        () -> new KeyMapping("key.cast-hand-slot", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.mna")
    );
    public static final Lazy<KeyMapping> CastBeltSlot = Lazy.of(
        () -> new KeyMapping("key.cast-belt-slot", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.mna")
    );
    public static final Lazy<KeyMapping> CastBackSlot = Lazy.of(
        () -> new KeyMapping("key.cast-back-slot", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.mna")
    );
    public static final Lazy<KeyMapping> CastAnySlot = Lazy.of(() -> new KeyMapping("key.cast-any-slot", Type.KEYSYM, 67, "key.categories.mna"));

    @SubscribeEvent
    public static void initKeybinds(RegisterKeyMappingsEvent event) {
        event.register(RadialMenuOpen.get());
        event.register(InventoryItemOpen.get());
        event.register(SpellBookChord.get());
        event.register(OpenBeltPouch.get());
        event.register(CastHandSlot.get());
        event.register(CastBeltSlot.get());
        event.register(CastBackSlot.get());
        event.register(CastAnySlot.get());
        ManaAndArtifice.LOGGER.info("M&A -> Keybindings Registered");
    }
}
