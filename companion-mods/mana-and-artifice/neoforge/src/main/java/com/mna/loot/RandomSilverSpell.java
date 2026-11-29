package com.mna.loot;



import java.util.List;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mna.Registries;
import com.mna.api.spells.SpellCraftingContext;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.items.ItemInit;
import java.util.ArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class RandomSilverSpell extends LootItemConditionalFunction {
    ResourceLocation factionID;

    protected RandomSilverSpell(List<LootItemCondition> conditionsIn, ResourceLocation factionID, boolean thesis) {
        super(conditionsIn);
        this.factionID = factionID;
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        ArrayList<ISpellComponent> candidates = new ArrayList<>();
        SpellCraftingContext scc = new SpellCraftingContext(null);
        Registries.Shape.get().forEach(s -> {
            if (s.isCraftable(scc)) {
                if (s.isSilverSpell() && (this.factionID == null || s.getFactionRequirement() == null || s.getFactionRequirement().is(this.factionID))) {
                    candidates.add(s);
                }
            }
        });
        Registries.SpellEffect.get().forEach(s -> {
            if (s.isCraftable(scc)) {
                if (s.isSilverSpell() && (this.factionID == null || s.getFactionRequirement() == null || s.getFactionRequirement().is(this.factionID))) {
                    candidates.add(s);
                }
            }
        });
        Registries.Modifier.get().forEach(s -> {
            if (s.isCraftable(scc)) {
                if (s.isSilverSpell() && (this.factionID == null || s.getFactionRequirement() == null || s.getFactionRequirement().is(this.factionID))) {
                    candidates.add(s);
                }
            }
        });
        if (candidates.size() == 0) {
            return stack;
        }

        ISpellComponent selected = candidates.get((int)(Math.random() * candidates.size()));
        ItemInit.SPELL_PART_THESIS.get().setComponent(stack, selected);
        return stack;
    }

    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_CONTENTS;
    }

    public static final MapCodec<RandomSilverSpell> CODEC = RecordCodecBuilder.mapCodec(
        inst -> commonFields(inst)
            .and(ResourceLocation.CODEC.fieldOf("faction").forGetter(f -> f.factionID))
            .and(Codec.BOOL.optionalFieldOf("thesis", false).forGetter(f -> false))
            .apply(inst, RandomSilverSpell::new)
    );
}
