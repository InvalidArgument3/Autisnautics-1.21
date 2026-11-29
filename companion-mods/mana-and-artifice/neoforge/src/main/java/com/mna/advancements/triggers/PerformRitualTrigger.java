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

public class PerformRitualTrigger extends SimpleCriterionTrigger<PerformRitualTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("perform_ritual");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<PerformRitualTrigger.Instance> codec() {
        return PerformRitualTrigger.Instance.CODEC;
    }

    public static PerformRitualTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ArrayList<ResourceLocation> ritualIDs = new ArrayList<>();
        int tier = 0;
        if (json.has("ritualID")) {
            ritualIDs.add(ResourceLocation.parse(json.get("ritualID").getAsString()));
        }

        if (json.has("ritualIDs") && json.get("ritualIDs").isJsonArray()) {
            json.get("ritualIDs").getAsJsonArray().forEach(e -> ritualIDs.add(ResourceLocation.parse(e.getAsString())));
        }

        if (json.has("tier")) {
            tier = json.get("tier").getAsInt();
        }

        return new PerformRitualTrigger.Instance(entityPredicate, ritualIDs, tier, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation ritualId, int tier) {
        this.trigger(player, instance -> instance.matches(ritualId, tier));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(PerformRitualTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final List<ResourceLocation> ritualIds;
        private final int tier;

        public Instance(Optional<ContextAwarePredicate> player, List<ResourceLocation> ritualIds, int tier, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.ritualIds = ritualIds;
            this.tier = tier;
        }

        public boolean matches(ResourceLocation patternId, int tier) {
            if (tier < this.tier) {
                return false;
            } else {
                return this.ritualIds != null && this.ritualIds.size() > 0 ? this.ritualIds.contains(patternId) : true;
            }
        }
}
}
