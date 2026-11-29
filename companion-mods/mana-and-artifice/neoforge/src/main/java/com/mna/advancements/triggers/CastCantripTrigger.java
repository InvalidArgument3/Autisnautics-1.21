package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.api.tools.RLoc;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class CastCantripTrigger extends SimpleCriterionTrigger<CastCantripTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("cast_cantrip");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<CastCantripTrigger.Instance> codec() {
        return CastCantripTrigger.Instance.CODEC;
    }

    public static CastCantripTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ArrayList<ResourceLocation> cantripIDs = new ArrayList<>();
        int tier = 0;
        if (json.has("cantripID")) {
            cantripIDs.add(ResourceLocation.parse(json.get("cantripID").getAsString()));
        }

        if (json.has("cantripIDs") && json.get("cantripIDs").isJsonArray()) {
            json.get("cantripIDs").getAsJsonArray().forEach(e -> cantripIDs.add(ResourceLocation.parse(e.getAsString())));
        }

        if (json.has("tier")) {
            tier = json.get("tier").getAsInt();
        }

        return new CastCantripTrigger.Instance(entityPredicate, cantripIDs, tier, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation cantripId, int cantripTier) {
        this.trigger(player, instance -> instance.matches(cantripId, cantripTier));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(CastCantripTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final List<ResourceLocation> cantripIDs;
        private final int tier;

        public Instance(Optional<ContextAwarePredicate> player, List<ResourceLocation> cantripIDs, int tier, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.cantripIDs = cantripIDs;
            this.tier = tier;
        }

        public boolean matches(ResourceLocation cantripId, int cantripTier) {
            if (cantripTier < this.tier) {
                return false;
            } else {
                return this.cantripIDs != null && this.cantripIDs.size() > 0 ? this.cantripIDs.contains(cantripId) : true;
            }
        }
}
}
