package dev.wyseman.packfixes;

import com.mojang.serialization.MapCodec;
import com.nred.nuclearcraft.capability.radiation.resistance.RadiationResistanceItem;
import com.nred.nuclearcraft.config.NCConfig;
import com.nred.nuclearcraft.radiation.RadArmor;
import com.nred.nuclearcraft.recipe.RecipeHelper;
import com.nred.nuclearcraft.registration.DataComponentRegistration;
import com.nred.nuclearcraft.util.ArmorHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Reload-safe, component-preserving radiation shielding recipe.
 * Replaces NuclearCraft's server-start-only ShapelessRecipe injection which dropped
 * enchantments/durability/trims, failed to stack shielding, and disappeared on /reload.
 */
public final class ArmorShieldingRecipe extends CustomRecipe {
    private static final ResourceLocation LIGHT = ResourceLocation.fromNamespaceAndPath("nuclearcraftneohaul", "light_radiation_shielding");
    private static final ResourceLocation MEDIUM = ResourceLocation.fromNamespaceAndPath("nuclearcraftneohaul", "medium_radiation_shielding");
    private static final ResourceLocation HEAVY = ResourceLocation.fromNamespaceAndPath("nuclearcraftneohaul", "heavy_radiation_shielding");

    public ArmorShieldingRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static int shieldingTier(ItemStack stack) {
        if (stack.isEmpty()) return -1;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (LIGHT.equals(id)) return 0;
        if (MEDIUM.equals(id)) return 1;
        if (HEAVY.equals(id)) return 2;
        return -1;
    }

    private static boolean isEligibleArmor(ItemStack stack) {
        if (stack.isEmpty() || stack.getCount() != 1) return false;
        int itemPacked = RecipeHelper.pack(stack.getItem());
        if (RadArmor.ARMOR_STACK_SHIELDING_BLACKLIST.contains(itemPacked)) return false;
        if (ArmorHelper.isArmor(stack.getItem(), NCConfig.radiation_horse_armor_public)) return true;
        return RadArmor.ARMOR_STACK_SHIELDING_LIST.contains(RecipeHelper.pack(stack));
    }

    private static double levelForTier(int tier) {
        double[] levels = NCConfig.radiation_shielding_level;
        if (levels == null || tier < 0 || tier >= levels.length) return 0.0;
        double value = levels[tier];
        return Double.isFinite(value) && value > 0.0 ? value : 0.0;
    }

    private record Match(ItemStack armor, int tier) {}

    private static Match findMatch(CraftingInput input) {
        ItemStack armor = ItemStack.EMPTY;
        int tier = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            int foundTier = shieldingTier(stack);
            if (foundTier >= 0) {
                if (tier >= 0) return null;
                tier = foundTier;
            } else if (isEligibleArmor(stack)) {
                if (!armor.isEmpty()) return null;
                armor = stack;
            } else {
                return null;
            }
        }
        if (armor.isEmpty() || tier < 0 || levelForTier(tier) <= 0.0) return null;
        return new Match(armor, tier);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findMatch(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Match match = findMatch(input);
        if (match == null) return ItemStack.EMPTY;
        ItemStack result = match.armor().copyWithCount(1);
        RadiationResistanceItem existing = result.get(DataComponentRegistration.RADIATION_RESISTANCE_ITEM.get());
        double base = existing != null ? existing.getBaseRadResistance() : 0.0;
        double shielding = existing != null ? existing.getShieldingRadResistance() : 0.0;
        double added = levelForTier(match.tier());
        result.set(DataComponentRegistration.RADIATION_RESISTANCE_ITEM.get(),
                new RadiationResistanceItem(base + added, shielding));
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return PackFixes.ARMOR_SHIELDING_SERIALIZER.get();
    }

    public static final class Serializer implements RecipeSerializer<ArmorShieldingRecipe> {
        private static final MapCodec<ArmorShieldingRecipe> CODEC =
                CraftingBookCategory.CODEC.fieldOf("category")
                        .orElse(CraftingBookCategory.MISC)
                        .xmap(ArmorShieldingRecipe::new, ArmorShieldingRecipe::category);

        private static final StreamCodec<RegistryFriendlyByteBuf, ArmorShieldingRecipe> STREAM_CODEC =
                CraftingBookCategory.STREAM_CODEC.map(ArmorShieldingRecipe::new, ArmorShieldingRecipe::category)
                        .cast();

        @Override
        public MapCodec<ArmorShieldingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ArmorShieldingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
