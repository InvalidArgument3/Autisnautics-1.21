package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.api.tools.RLoc;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class RunescribingTableCraftTrigger extends SimpleCriterionTrigger<RunescribingTableCraftTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("runescribe");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<RunescribingTableCraftTrigger.Instance> codec() {
        return RunescribingTableCraftTrigger.Instance.CODEC;
    }

    public static RunescribingTableCraftTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ItemPredicate itempredicate = ItemPredicate.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json.get("item")).result().orElseGet(() -> ItemPredicate.Builder.item().build());
        return new RunescribingTableCraftTrigger.Instance(entityPredicate, itempredicate, json);
    }

    public void trigger(ServerPlayer player, ItemStack pItem) {
        this.trigger(player, instance -> instance.matches(pItem));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(RunescribingTableCraftTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ItemPredicate item;

        public Instance(Optional<ContextAwarePredicate> player, ItemPredicate pItem, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.item = pItem;
        }

        public boolean matches(ItemStack pItem) {
            return this.item.test(pItem);
        }
}
}
