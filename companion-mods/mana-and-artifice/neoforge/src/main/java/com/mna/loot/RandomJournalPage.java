package com.mna.loot;



import java.util.List;
import com.mojang.serialization.MapCodec;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mna.items.sorcery.ItemTornJournalPage;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class RandomJournalPage extends LootItemConditionalFunction {
    protected RandomJournalPage(List<LootItemCondition> conditionsIn) {
        super(conditionsIn);
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        return ItemTornJournalPage.getRandomPage(context.getRandom());
    }

    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_CONTENTS;
    }

    public static final MapCodec<RandomJournalPage> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(inst -> commonFields(inst).apply(inst, RandomJournalPage::new));
}
