package com.mna.blocks;


import net.minecraft.world.item.Item;
import com.mna.ManaAndArtifice;
import com.mna.api.blocks.interfaces.IDontCreateBlockItem;
import com.mna.api.blocks.interfaces.IOffsetPlace;
import com.mna.api.items.OffsetPlacerItem;
import com.mna.api.items.TieredBlockItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import com.mna.port.RegistryObject;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.ItemHelper;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class BlockItemRegistration {
    @SubscribeEvent
    public static void onRegisterItems(RegisterEvent event) {
        event.register(
            BuiltInRegistries.ITEM.key(),
            helper -> {
                BlockInit.BLOCKS
                    .getEntries()
                    .stream()
                    .filter(b -> !(b.get() instanceof IDontCreateBlockItem) && !(b.get() instanceof FlowerPotBlock))
                    .map(RegistryObject::get)
                    .forEach(block -> {
                        Properties properties = new Properties();
                        if (block instanceof IOffsetPlace) {
                            OffsetPlacerItem blockItem = new OffsetPlacerItem(block, properties, ((IOffsetPlace)block)::adjustPlacement);
                            helper.register(BuiltInRegistries.BLOCK.getKey(block), blockItem);
                        } else {
                            TieredBlockItem blockItem = new TieredBlockItem(block, properties);
                            helper.register(BuiltInRegistries.BLOCK.getKey(block), blockItem);
                        }
                    });
                helper.register(ResourceLocation.fromNamespaceAndPath("mna", "aum"), new BlockItem(BlockInit.AUM.get(), new Properties()));
                helper.register(ResourceLocation.fromNamespaceAndPath("mna", "cerublossom"), new BlockItem(BlockInit.CERUBLOSSOM.get(), new Properties()));
                helper.register(ResourceLocation.fromNamespaceAndPath("mna", "tarma_root"), new BlockItem(BlockInit.TARMA_ROOT.get(), new Properties()));
                helper.register(ResourceLocation.fromNamespaceAndPath("mna", "desert_nova"), new BlockItem(BlockInit.DESERT_NOVA.get(), new Properties()));
            }
        );
        ManaAndArtifice.LOGGER.info("M&A -> Block Items Registered");
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        ((FlowerPotBlock)Blocks.FLOWER_POT).addPlant(BlockInit.AUM.getId(), BlockInit.POTTED_AUM);
        ((FlowerPotBlock)Blocks.FLOWER_POT).addPlant(BlockInit.CERUBLOSSOM.getId(), BlockInit.POTTED_CERUBLOSSOM);
        ((FlowerPotBlock)Blocks.FLOWER_POT).addPlant(BlockInit.WAKEBLOOM.getId(), BlockInit.POTTED_WAKEBLOOM);
        ((FlowerPotBlock)Blocks.FLOWER_POT).addPlant(BlockInit.TARMA_ROOT.getId(), BlockInit.POTTED_TARMA_ROOT);
        ((FlowerPotBlock)Blocks.FLOWER_POT).addPlant(BlockInit.DESERT_NOVA.getId(), BlockInit.POTTED_DESERT_NOVA);
        ManaAndArtifice.LOGGER.info("M&A -> Flower Pots Registered");
    }
}
