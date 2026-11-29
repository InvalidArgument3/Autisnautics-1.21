package com.mna.loot;



import java.util.List;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mna.items.sorcery.MagicStaff;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class RandomSpellStaff extends LootItemConditionalFunction {
    private final float chanceForForceSelf;
    private final float chanceForSkipTags;
    private final boolean allowMessWithMori;

    protected RandomSpellStaff(List<LootItemCondition> conditionsIn, float chanceForForceSelf, float chanceForSkipTags, boolean allowMessWithMori) {
        super(conditionsIn);
        this.chanceForForceSelf = chanceForForceSelf;
        this.chanceForSkipTags = chanceForSkipTags;
        this.allowMessWithMori = allowMessWithMori;
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        return MagicStaff.buildRandomSpellStaff(this.chanceForForceSelf, this.chanceForSkipTags, this.allowMessWithMori, context.getLevel());
    }

    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_CONTENTS;
    }

    public static final MapCodec<RandomSpellStaff> CODEC = RecordCodecBuilder.mapCodec(
        inst -> commonFields(inst)
            .and(Codec.FLOAT.optionalFieldOf("chanceForForceSelf", 0.0F).forGetter(f -> f.chanceForForceSelf))
            .and(Codec.FLOAT.optionalFieldOf("chanceForSkipTags", 0.0F).forGetter(f -> f.chanceForSkipTags))
            .and(Codec.BOOL.optionalFieldOf("allowMessWithMori", false).forGetter(f -> f.allowMessWithMori))
            .apply(inst, RandomSpellStaff::new)
    );
}
