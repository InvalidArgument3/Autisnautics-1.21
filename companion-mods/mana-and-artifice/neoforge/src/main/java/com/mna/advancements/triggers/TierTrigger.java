package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.api.tools.RLoc;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class TierTrigger extends SimpleCriterionTrigger<TierTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("tier");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<TierTrigger.Instance> codec() {
        return TierTrigger.Instance.CODEC;
    }

    public static TierTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        int minLevel = json.get("tier").getAsInt();
        return new TierTrigger.Instance(entityPredicate, minLevel, json);
    }

    public void trigger(ServerPlayer player, int tier) {
        this.trigger(player, instance -> instance.test(tier));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(TierTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final int tier;

        public Instance(Optional<ContextAwarePredicate> player, int tier, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.tier = tier;
        }

        public boolean test(int tier) {
            return tier >= this.tier;
        }
}
}
