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

public class ManaweaveAltarCraftTrigger extends SimpleCriterionTrigger<ManaweaveAltarCraftTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("manaweave_altar_craft");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<ManaweaveAltarCraftTrigger.Instance> codec() {
        return ManaweaveAltarCraftTrigger.Instance.CODEC;
    }

    public static ManaweaveAltarCraftTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ItemPredicate itempredicate = ItemPredicate.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json.get("item")).result().orElseGet(() -> ItemPredicate.Builder.item().build());
        boolean matchFaction = json.has("mustMatchFaction") ? json.get("mustMatchFaction").getAsBoolean() : false;
        return new ManaweaveAltarCraftTrigger.Instance(entityPredicate, itempredicate, matchFaction, json);
    }

    public void trigger(ServerPlayer player, ItemStack pItem, boolean factionMatch) {
        this.trigger(player, instance -> instance.matches(pItem, factionMatch));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(ManaweaveAltarCraftTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ItemPredicate item;
        private final boolean matchFaction;

        public Instance(Optional<ContextAwarePredicate> player, ItemPredicate pItem, boolean matchFaction, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.item = pItem;
            this.matchFaction = matchFaction;
        }

        public boolean matches(ItemStack pItem, boolean factionMatch) {
            return this.item.test(pItem) && (!this.matchFaction || factionMatch);
        }
}
}
