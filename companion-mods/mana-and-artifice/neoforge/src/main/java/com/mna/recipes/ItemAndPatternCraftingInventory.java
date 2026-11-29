package com.mna.recipes;

import com.google.common.collect.ImmutableList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

public class ItemAndPatternCraftingInventory {
    private static final Map<CraftingInput, ImmutableList<String>> PATTERNS = Collections.synchronizedMap(new WeakHashMap<>());

    public static CraftingInput create(List<ItemStack> items, Collection<String> patterns) {
        CraftingInput input = CraftingInput.of(items.size(), 1, items);
        PATTERNS.put(input, ImmutableList.copyOf(patterns));
        return input;
    }

    @Nullable
    public static ImmutableList<String> getPatternsIfPresent(CraftingInput input) {
        return PATTERNS.get(input);
    }
}
