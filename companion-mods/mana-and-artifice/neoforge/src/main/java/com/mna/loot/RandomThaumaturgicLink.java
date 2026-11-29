package com.mna.loot;



import java.util.List;
import com.mojang.serialization.MapCodec;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mna.items.ItemInit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class RandomThaumaturgicLink extends LootItemConditionalFunction {
    protected RandomThaumaturgicLink(List<LootItemCondition> conditionsIn) {
        super(conditionsIn);
    }

    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_CONTENTS;
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        return ItemInit.THAUMATURGIC_LINK.get().getRandomLink(context.getLevel());
    }

    public static final MapCodec<RandomThaumaturgicLink> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(inst -> commonFields(inst).apply(inst, RandomThaumaturgicLink::new));
}
