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

public class NotSoEasyTrigger extends SimpleCriterionTrigger<NotSoEasyTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("not_so_easy");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<NotSoEasyTrigger.Instance> codec() {
        return NotSoEasyTrigger.Instance.CODEC;
    }

    public static NotSoEasyTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        return new NotSoEasyTrigger.Instance(entityPredicate, json);
    }

    public void trigger(ServerPlayer player) {
        this.trigger(player, instance -> instance.test());
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(NotSoEasyTrigger::fromJson, Instance::raw);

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

        public boolean test() {
            return true;
        }
}
}
