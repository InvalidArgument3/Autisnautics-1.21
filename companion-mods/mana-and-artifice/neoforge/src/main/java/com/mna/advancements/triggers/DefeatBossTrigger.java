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

public class DefeatBossTrigger extends SimpleCriterionTrigger<DefeatBossTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("defeat_boss");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<DefeatBossTrigger.Instance> codec() {
        return DefeatBossTrigger.Instance.CODEC;
    }

    public static DefeatBossTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ResourceLocation entityID = ResourceLocation.parse(json.get("entityType").getAsString());
        int count = json.has("count") ? json.get("count").getAsInt() : 0;
        return new DefeatBossTrigger.Instance(entityPredicate, entityID, count, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation entityID, int numDefeated) {
        this.trigger(player, instance -> instance.test(entityID, numDefeated));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(DefeatBossTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ResourceLocation entityID;
        private final int count;

        public Instance(Optional<ContextAwarePredicate> player, ResourceLocation entityID, int count, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.entityID = entityID;
            this.count = count;
        }

        public boolean test(ResourceLocation entityID, int numDefeated) {
            return entityID.equals(this.entityID) && numDefeated >= this.count;
        }
}
}
