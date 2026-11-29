package com.mna.loot;



import java.util.List;
import com.mojang.serialization.MapCodec;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mna.api.tools.MATags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class RandomHat extends LootItemConditionalFunction {
    protected RandomHat(List<LootItemCondition> conditionsIn) {
        super(conditionsIn);
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        return MATags.getRandomItemFrom(MATags.Items.Constructs.HATS);
    }

    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_CONTENTS;
    }

    public static final MapCodec<RandomHat> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(inst -> commonFields(inst).apply(inst, RandomHat::new));
}
