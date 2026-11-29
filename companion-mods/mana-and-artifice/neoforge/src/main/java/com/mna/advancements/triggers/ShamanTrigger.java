package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.api.tools.RLoc;
import com.mna.items.ItemInit;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

public class ShamanTrigger extends SimpleCriterionTrigger<ShamanTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("shaman");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<ShamanTrigger.Instance> codec() {
        return ShamanTrigger.Instance.CODEC;
    }

    public static ShamanTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        return new ShamanTrigger.Instance(entityPredicate, json);
    }

    public void trigger(ServerPlayer player) {
        this.trigger(player, instance -> instance.test(player));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(ShamanTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        public Instance(Optional<ContextAwarePredicate> player, JsonObject raw) {
            this.player = player;
            this.raw = raw;
        }

        public boolean test(ServerPlayer player) {
            return player.getStats().getValue(Stats.ITEM_USED.get(ItemInit.FALL_CHARM.get())) > 0
                && player.getStats().getValue(Stats.ITEM_USED.get(ItemInit.BED_CHARM.get())) > 0
                && player.getStats().getValue(Stats.ITEM_USED.get(ItemInit.BURN_CHARM.get())) > 0
                && player.getStats().getValue(Stats.ITEM_USED.get(ItemInit.DROWN_CHARM.get())) > 0;
        }
}
}
