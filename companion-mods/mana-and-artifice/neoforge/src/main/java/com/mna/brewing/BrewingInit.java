package com.mna.brewing;

import com.mna.blocks.BlockInit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.brewing.BrewingRecipe;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import com.mna.port.DeferredRegister;
import com.mna.port.RegistryObject;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.ItemHelper;

@EventBusSubscriber(modid = "mna", bus = Bus.GAME)
public class BrewingInit {
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(BuiltInRegistries.POTION, "mna");
    public static final RegistryObject<Potion> MINOR_MANA_POTION = POTIONS.register("minor_mana_potion", () -> new ManaPotion(0));
    public static final RegistryObject<Potion> LIGHT_MANA_POTION = POTIONS.register("light_mana_potion", () -> new ManaPotion(1));
    public static final RegistryObject<Potion> MANA_POTION = POTIONS.register("mana_potion", () -> new ManaPotion(2));
    public static final RegistryObject<Potion> GREATER_MANA_POTION = POTIONS.register("greater_mana_potion", () -> new ManaPotion(3));
    public static final RegistryObject<Potion> SUPERIOR_MANA_POTION = POTIONS.register("superior_mana_potion", () -> new ManaPotion(4));

    @SubscribeEvent
    public static void initBrewingRecipes(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addRecipe(
            new BrewingRecipe(
                Ingredient.of(new ItemStack[]{PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)}),
                Ingredient.of(new ItemStack[]{new ItemStack(BlockInit.CERUBLOSSOM.get())}),
                PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.wrapAsHolder(MINOR_MANA_POTION.get()))
            )
        );
        event.getBuilder().addRecipe(
            new BrewingRecipe(
                Ingredient.of(new ItemStack[]{PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)}),
                Ingredient.of(new ItemStack[]{new ItemStack(BlockInit.AUM.get())}),
                PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.wrapAsHolder(LIGHT_MANA_POTION.get()))
            )
        );
        event.getBuilder().addRecipe(
            new BrewingRecipe(
                Ingredient.of(new ItemStack[]{PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)}),
                Ingredient.of(new ItemStack[]{new ItemStack(BlockInit.DESERT_NOVA.get())}),
                PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.wrapAsHolder(MANA_POTION.get()))
            )
        );
        event.getBuilder().addRecipe(
            new BrewingRecipe(
                Ingredient.of(new ItemStack[]{PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)}),
                Ingredient.of(new ItemStack[]{new ItemStack(BlockInit.WAKEBLOOM.get())}),
                PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.wrapAsHolder(GREATER_MANA_POTION.get()))
            )
        );
        event.getBuilder().addRecipe(
            new BrewingRecipe(
                Ingredient.of(new ItemStack[]{PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)}),
                Ingredient.of(new ItemStack[]{new ItemStack(BlockInit.TARMA_ROOT.get())}),
                PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.wrapAsHolder(SUPERIOR_MANA_POTION.get()))
            )
        );
    }
}
