package com.mna.items.runes;


import net.minecraft.world.item.Item;
import com.mna.api.items.TieredItem;
import com.mna.recipes.runeforging.RunescribingRecipe;
import com.mna.recipes.runeforging.RunescribingRecipeSerializer;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import com.mna.port.Nbt;

public class RunescribingRecipePaper extends TieredItem {
    private static final String NBT_RECIPEID = "runescribe_recipe_id";

    public RunescribingRecipePaper() {
        super(new Properties());
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        RunescribingRecipe recipe = this.getRecipe(stack, worldIn.level());
        if (recipe != null && recipe.getResultItem() != null && !recipe.getResultItem().isEmpty()) {
            tooltip.add(recipe.getResultItem().getHoverName());
        }
    }

    public ItemStack getDefaultInstance() {
        ItemStack stack = new ItemStack(this);
        if (RunescribingRecipeSerializer.ALL_RECIPES.size() > 0) {
            setRecipe(stack, RunescribingRecipeSerializer.ALL_RECIPES.values().iterator().next());
        }

        return stack;
    }

    @Nullable
    public RunescribingRecipe getRecipe(ItemStack stack, Level world) {
        if (world != null && world.getRecipeManager() != null && Nbt.hasTag(stack) && stack.getItem() == this) {
            CompoundTag nbt = Nbt.getTag(stack);
            if (!nbt.contains("runescribe_recipe_id")) {
                return null;
            }

            ResourceLocation rLoc = ResourceLocation.parse(nbt.get("runescribe_recipe_id").getAsString());
            Optional<? extends Recipe<?>> optRecipe = world.getRecipeManager().byKey(rLoc).map(net.minecraft.world.item.crafting.RecipeHolder::value);
            return optRecipe.isPresent() && optRecipe.get() instanceof RunescribingRecipe ? (RunescribingRecipe)optRecipe.get() : null;
        } else {
            return null;
        }
    }

    public static void setRecipe(ItemStack stack, RunescribingRecipe recipe) {
        CompoundTag nbt = Nbt.getOrCreateTag(stack);
        nbt.putString("runescribe_recipe_id", recipe.getId().toString());
    }
}
