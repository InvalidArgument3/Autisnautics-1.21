package com.mna.items.manaweaving;


import net.minecraft.world.item.Item;
import com.mna.api.items.TieredItem;
import com.mna.recipes.manaweaving.ManaweavingPattern;
import com.mna.recipes.manaweaving.ManaweavingPatternSerializer;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import com.mna.port.Nbt;

public class ManaweavingPatternPaper extends TieredItem {
    private static final String NBT_RECIPEID = "manaweave_pattern_id";

    public ManaweavingPatternPaper() {
        super(new Properties());
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        ResourceLocation recipe = this.getRecipe(stack, worldIn.level());
        if (recipe != null) {
            tooltip.add(Component.translatable(recipe.toString()));
        }
    }

    public ItemStack getDefaultInstance() {
        ItemStack stack = new ItemStack(this);
        if (ManaweavingPatternSerializer.ALL_RECIPES.size() > 0) {
            setRecipe(stack, ManaweavingPatternSerializer.ALL_RECIPES.values().iterator().next());
        }

        return stack;
    }

    @Nullable
    public ResourceLocation getRecipe(ItemStack stack, Level world) {
        if (Nbt.hasTag(stack) && stack.getItem() == this) {
            CompoundTag nbt = Nbt.getTag(stack);
            return !nbt.contains("manaweave_pattern_id") ? null : ResourceLocation.parse(nbt.get("manaweave_pattern_id").getAsString());
        } else {
            return null;
        }
    }

    public static void setRecipe(ItemStack stack, ManaweavingPattern recipe) {
        CompoundTag nbt = Nbt.getOrCreateTag(stack);
        nbt.putString("manaweave_pattern_id", recipe.getId().toString());
    }
}
