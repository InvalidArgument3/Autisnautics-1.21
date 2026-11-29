package com.mna.loot;


import com.mojang.serialization.MapCodec;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mna.api.entities.construct.ItemConstructPart;
import com.mna.items.ItemInit;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class RandomConstructPart extends LootItemConditionalFunction {
    protected RandomConstructPart(List<LootItemCondition> conditionsIn) {
        super(conditionsIn);
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        List<ItemConstructPart> parts = ItemInit.ITEMS
            .getEntries()
            .stream()
            .filter(i -> i.isPresent() && i.get() instanceof ItemConstructPart && ((ItemConstructPart)i.get()).canBeInLoot(context))
            .map(i -> (ItemConstructPart)i.get())
            .collect(Collectors.toList());
        if (parts.size() == 0) {
            return ItemStack.EMPTY;
        }

        ItemConstructPart selected = parts.get((int)(Math.random() * parts.size()));
        return new ItemStack(selected);
    }

    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_CONTENTS;
    }

    public static final MapCodec<RandomConstructPart> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(inst -> commonFields(inst).apply(inst, RandomConstructPart::new));
}
