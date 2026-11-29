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

public class FactionJoinTrigger extends SimpleCriterionTrigger<FactionJoinTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("faction_join");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<FactionJoinTrigger.Instance> codec() {
        return FactionJoinTrigger.Instance.CODEC;
    }

    public static FactionJoinTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ResourceLocation factionID = null;
        if (json.has("faction")) {
            factionID = ResourceLocation.parse(json.get("faction").getAsString());
        }

        return new FactionJoinTrigger.Instance(entityPredicate, factionID, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation faction) {
        this.trigger(player, instance -> instance.test(faction));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(FactionJoinTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ResourceLocation faction;

        public Instance(Optional<ContextAwarePredicate> player, ResourceLocation faction, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.faction = faction;
        }

        public boolean test(ResourceLocation factionID) {
            if (factionID == null) {
                return false;
            } else {
                return this.faction != null ? this.faction.equals(factionID) : true;
            }
        }
}
}
