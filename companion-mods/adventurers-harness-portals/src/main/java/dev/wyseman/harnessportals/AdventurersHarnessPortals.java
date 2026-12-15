package dev.wyseman.harnessportals;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AdventurersHarnessPortals.MOD_ID)
public class AdventurersHarnessPortals {
    public static final String MOD_ID = "adventurers_harness_portals";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);

    public static final DeferredHolder<Item, CopperHarnessItem> COPPER_HARNESS = ITEMS.register(
            "copper_harness",
            () -> new CopperHarnessItem(new Item.Properties()
                    .stacksTo(1))
    );

    public static final DeferredHolder<Item, DiamondWarriorHarnessItem> DIAMOND_WARRIOR_HARNESS = ITEMS.register(
            "diamond_warrior_harness",
            () -> new DiamondWarriorHarnessItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(528)
                    .rarity(Rarity.RARE))
    );

    public static final DeferredHolder<Item, GreatwoodHarnessItem> GREATWOOD_HARNESS = ITEMS.register(
            "greatwood_harness",
            () -> new GreatwoodHarnessItem(new Item.Properties()
                    .stacksTo(1))
    );

    public static final DeferredHolder<Item, ThaumaturgeHarnessItem> THAUMATURGE_HARNESS = ITEMS.register(
            "thaumaturge_harness",
            () -> new ThaumaturgeHarnessItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.RARE))
    );

    public static final DeferredHolder<Item, ThaumaturgeWarriorHarnessItem> THAUMATURGE_WARRIOR_HARNESS = ITEMS.register(
            "thaumaturge_warrior_harness",
            () -> new ThaumaturgeWarriorHarnessItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(610)
                    .fireResistant()
                    .rarity(Rarity.EPIC))
    );

    public static final DeferredHolder<Item, PsidustHarnessItem> PSIDUST_HARNESS = ITEMS.register(
            "psidust_harness",
            () -> new PsidustHarnessItem(new Item.Properties()
                    .stacksTo(1))
    );

    public static final DeferredHolder<Item, PsimetalHarnessItem> PSIMETAL_HARNESS = ITEMS.register(
            "psimetal_harness",
            () -> new PsimetalHarnessItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.RARE))
    );

    public static final DeferredHolder<Item, PsiWarriorHarnessItem> PSI_WARRIOR_HARNESS = ITEMS.register(
            "psi_warrior_harness",
            () -> new PsiWarriorHarnessItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(610)
                    .fireResistant()
                    .rarity(Rarity.EPIC))
    );

    public static final DeferredHolder<Item, BlazeHarnessItem> BLAZE_HARNESS = ITEMS.register(
            "blaze_harness",
            () -> new BlazeHarnessItem(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.EPIC))
    );

    private static final ResourceKey<CreativeModeTab> HARNESS_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("adventurers_harness", "main")
    );

    public AdventurersHarnessPortals(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(this::registerPayloads);
        modBus.addListener(this::addCreative);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::registerCapabilities);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PsiRuntimeBridge::registerPsiEvents);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        PsiCapabilitiesCompat.registerWarriorCapabilities(event, PSI_WARRIOR_HARNESS.get());
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(
                        PortalTargetPayload.TYPE,
                        PortalTargetPayload.STREAM_CODEC,
                        PortalTargetPayload::handle
                );
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(HARNESS_TAB)) {
            event.accept(COPPER_HARNESS.get());
            event.accept(DIAMOND_WARRIOR_HARNESS.get());
            event.accept(GREATWOOD_HARNESS.get());
            event.accept(THAUMATURGE_HARNESS.get());
            event.accept(THAUMATURGE_WARRIOR_HARNESS.get());
            event.accept(PSIDUST_HARNESS.get());
            event.accept(PSIMETAL_HARNESS.get());
            event.accept(PSI_WARRIOR_HARNESS.get());
            event.accept(BLAZE_HARNESS.get());
        } else if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) {
            event.accept(COPPER_HARNESS.get());
            event.accept(GREATWOOD_HARNESS.get());
            event.accept(THAUMATURGE_HARNESS.get());
            event.accept(PSIDUST_HARNESS.get());
            event.accept(PSIMETAL_HARNESS.get());
            event.accept(BLAZE_HARNESS.get());
        } else if (event.getTabKey().equals(CreativeModeTabs.COMBAT)) {
            event.accept(DIAMOND_WARRIOR_HARNESS.get());
            event.accept(THAUMATURGE_WARRIOR_HARNESS.get());
            event.accept(PSI_WARRIOR_HARNESS.get());
        }
    }
}
