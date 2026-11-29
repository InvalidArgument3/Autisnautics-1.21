package com.mna.items.sorcery;


import net.minecraft.world.item.Item;
import com.mna.Registries;
import com.mna.api.items.TieredItem;
import com.mna.api.spells.parts.Modifier;
import com.mna.items.base.IRadialMenuItem;
import com.mna.items.renderers.books.AlterationBookRenderer;
import com.mna.recipes.RecipeInit;
import com.mna.recipes.spells.ModifierRecipe;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import com.mna.port.NonNullLazy;
import com.mna.port.Nbt;

public class ItemModifierBook extends TieredItem implements IRadialMenuItem {
    public static final String NBT_MODIFIER_ID = "key_modifier";

    public ItemModifierBook() {
        super(new Properties());
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new AlterationBookRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        getModifier(stack).ifPresent(m -> tooltip.add(Component.translatable(m.getRegistryName().toString()).withStyle(ChatFormatting.AQUA)));
        IRadialMenuItem.super.appendHoverText(stack, worldIn, tooltip, flagIn);
    }

    @Nullable
    public static final Optional<Modifier> getModifier(ItemStack stack) {
        if (Nbt.hasTag(stack) && Nbt.getTag(stack).contains("key_modifier")) {
            ResourceLocation rLoc = ResourceLocation.parse(Nbt.getTag(stack).getString("key_modifier"));
            return Optional.ofNullable(Registries.Modifier.get().getValue(rLoc));
        } else {
            return Optional.empty();
        }
    }

    public static final Optional<ModifierRecipe> getRecipe(Modifier modifier, Level world) {
        return world.getRecipeManager().getAllRecipesFor(RecipeInit.MODIFIER_TYPE.get()).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).filter(m -> m.getComponent() == modifier).findFirst();
    }

    public static final void setModifier(ItemStack stack, ResourceLocation modifierRloc) {
        Nbt.getOrCreateTag(stack).putString("key_modifier", modifierRloc.toString());
    }
}
