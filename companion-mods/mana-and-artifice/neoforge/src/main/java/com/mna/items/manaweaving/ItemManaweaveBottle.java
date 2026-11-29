package com.mna.items.manaweaving;


import net.minecraft.world.item.Item;
import com.mna.api.items.TieredItem;
import com.mna.api.recipes.IManaweavePattern;
import com.mna.entities.manaweaving.ThrownManaweaveBottle;
import com.mna.items.renderers.ManaweaveBottleRenderer;
import com.mna.recipes.manaweaving.ManaweavingPattern;
import com.mna.recipes.manaweaving.ManaweavingPatternSerializer;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import com.mna.port.NonNullLazy;
import com.mna.port.Nbt;

public class ItemManaweaveBottle extends TieredItem {
    private static final String KEY_PATTERN_ID = "pattern";

    public ItemManaweaveBottle() {
        super(new Properties());
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new ManaweaveBottleRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }

    public static boolean hasPattern(ItemStack stack) {
        return Nbt.hasTag(stack) && Nbt.getTag(stack).contains("pattern");
    }

    @Nullable
    public static ManaweavingPattern getPattern(ItemStack stack) {
        if (!hasPattern(stack)) {
            return null;
        }

        String patternID = Nbt.getTag(stack).getString("pattern");
        Optional<ManaweavingPattern> pattern = ManaweavingPatternSerializer.ALL_RECIPES
            .values()
            .stream()
            .filter(p -> p.getId().toString().equals(patternID))
            .findFirst();
        return pattern.orElse(null);
    }

    public static void setPattern(IManaweavePattern pattern, ItemStack stack) {
        Nbt.getOrCreateTag(stack).putString("pattern", pattern.getRegistryId().toString());
    }

    public Component getName(ItemStack stack) {
        MutableComponent baseline = Component.translatable(this.getDescriptionId(stack));
        if (hasPattern(stack)) {
            String patternName = Component.translatable(Nbt.getTag(stack).getString("pattern")).getString();
            baseline.append(Component.translatable("item.mna.manaweave_bottle.suffix", new Object[]{patternName}));
        }

        return baseline;
    }

    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack itemstack = playerIn.getItemInHand(handIn);
        if (!worldIn.isClientSide) {
            ThrownManaweaveBottle potionentity = new ThrownManaweaveBottle(worldIn, playerIn);
            potionentity.setItem(itemstack);
            potionentity.shootFromRotation(playerIn, playerIn.getXRot(), playerIn.getYRot(), -20.0F, 0.5F, 1.0F);
            worldIn.addFreshEntity(potionentity);
        }

        if (!playerIn.getAbilities().instabuild) {
            itemstack.shrink(1);
        }

        return InteractionResultHolder.sidedSuccess(itemstack, worldIn.isClientSide());
    }

    public static void setRandomPattern(ItemStack is) {
        List<ManaweavingPattern> patterns = ManaweavingPatternSerializer.ALL_RECIPES.values().stream().collect(Collectors.toList());
        if (patterns.size() != 0) {
            setPattern(patterns.get((int)(patterns.size() * Math.random())), is);
        }
    }
}
