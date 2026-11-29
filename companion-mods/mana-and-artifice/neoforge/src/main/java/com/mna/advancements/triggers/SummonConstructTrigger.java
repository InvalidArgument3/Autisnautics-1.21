package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.advancements.predicates.SummonConstructPredicate;
import com.mna.api.tools.RLoc;
import com.mna.entities.constructs.animated.Construct;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class SummonConstructTrigger extends SimpleCriterionTrigger<SummonConstructTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("summon_construct");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<SummonConstructTrigger.Instance> codec() {
        return SummonConstructTrigger.Instance.CODEC;
    }

    public static SummonConstructTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        SummonConstructPredicate predicate = null;
        if (json.has("construction")) {
            predicate = SummonConstructPredicate.fromJSON(json.get("construction").getAsJsonObject());
        }

        return new SummonConstructTrigger.Instance(entityPredicate, predicate, json);
    }

    public void trigger(ServerPlayer player, Construct construct) {
        this.trigger(player, instance -> instance.test(construct));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(SummonConstructTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final SummonConstructPredicate predicate;

        public Instance(Optional<ContextAwarePredicate> player, SummonConstructPredicate predicate, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.predicate = predicate;
        }

        public boolean test(Construct construct) {
            return this.predicate != null ? this.predicate.test(construct) : true;
        }
}
}
