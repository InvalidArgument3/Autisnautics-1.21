package com.mna.loot.modifiers;


import com.mojang.serialization.MapCodec;
import com.google.common.base.Suppliers;
import com.mna.enchantments.framework.EnchantmentInit;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.minecraft.core.registries.BuiltInRegistries;

public class BeheadingModifier extends LootModifier {
    public static final Supplier<MapCodec<BeheadingModifier>> CODEC = Suppliers.memoize(
        () -> RecordCodecBuilder.mapCodec(
            inst -> codecStart(inst)
                .and(Codec.FLOAT.fieldOf("chancePerLevel").forGetter(m -> m.chancePerLevel))
                .and(BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("mobType").forGetter(m -> m.mobType))
                .and(BuiltInRegistries.ITEM.byNameCodec().fieldOf("head").forGetter(m -> m.head))
                .apply(inst, BeheadingModifier::new)
        )
    );
    private final float chancePerLevel;
    private final Item head;
    private final EntityType<?> mobType;

    public BeheadingModifier(LootItemCondition[] conditions, float chancePerLevel, EntityType<?> mobType, Item head) {
        super(conditions);
        this.chancePerLevel = chancePerLevel;
        this.head = head;
        this.mobType = mobType;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        Entity dead = (Entity)context.getParamOrNull(LootContextParams.THIS_ENTITY);
        Entity killer = (Entity)context.getParamOrNull(LootContextParams.ATTACKING_ENTITY);
        if (dead != null && killer != null && killer instanceof LivingEntity && dead.getType().equals(this.mobType)) {
            LivingEntity killerLiving = (LivingEntity)killer;
            int level = Math.max(
                killerLiving.getMainHandItem().getEnchantmentLevel(EnchantmentInit.BEHEADING.asHolder()),
                killerLiving.getOffhandItem().getEnchantmentLevel(EnchantmentInit.BEHEADING.asHolder())
            );
            if (level > 0 && Math.random() < level * this.chancePerLevel && generatedLoot.stream().noneMatch(i -> i.getItem() == this.head)) {
                generatedLoot.add(new ItemStack(this.head));
            }
        }

        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
