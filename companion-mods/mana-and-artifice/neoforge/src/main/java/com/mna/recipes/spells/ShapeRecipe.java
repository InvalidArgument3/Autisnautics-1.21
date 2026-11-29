package com.mna.recipes.spells;

import com.mna.Registries;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.api.spells.parts.Shape;
import com.mna.items.ItemInit;
import com.mna.recipes.ItemAndPatternRecipe;
import com.mna.recipes.RecipeInit;
import java.security.InvalidParameterException;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import com.mna.port.Nbt;

public class ShapeRecipe extends ItemAndPatternRecipe implements ISpellComponentRecipe {
    public ShapeRecipe(ResourceLocation idIn) {
        super(idIn);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeInit.SHAPE_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeInit.SHAPE_TYPE.get();
    }

    @Override
    protected int maxItems() {
        return 9;
    }

    @Override
    protected int maxPatterns() {
        return 9;
    }

    @Override
    public ItemStack getGuiRepresentationStack() {
        ISpellComponent me = this.getComponent();
        return me != null ? Nbt.setHoverName(new ItemStack(ItemInit.VELLUM.get()), Component.translatable(me.getRegistryName().toString())) : ItemStack.EMPTY;
    }

    @Override
    public ISpellComponent getComponent() {
        ResourceLocation myLocation = this.output.getNamespace().equals("mna")
            ? ResourceLocation.fromNamespaceAndPath(this.output.getNamespace(), "shapes/" + this.output.getPath())
            : this.output;
        Shape me = Registries.Shape.get().getValue(myLocation);
        if (me == null) {
            throw new InvalidParameterException("Shape not found, the recipe is incorrect: " + myLocation.toString());
        } else {
            return me;
        }
    }

    @Override
    public ResourceLocation getRegistryId() {
        return this.getId();
    }
}
