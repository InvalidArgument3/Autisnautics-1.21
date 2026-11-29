package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.api.tools.RLoc;
import java.util.ArrayList;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class StudyDeskRoteTrigger extends SimpleCriterionTrigger<StudyDeskRoteTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("study_desk_rote");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<StudyDeskRoteTrigger.Instance> codec() {
        return StudyDeskRoteTrigger.Instance.CODEC;
    }

    public static StudyDeskRoteTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        float percent = 0.0F;
        ArrayList<ResourceLocation> parts = new ArrayList<>();
        if (json.has("progress")) {
            percent = json.get("progress").getAsFloat();
        }

        if (json.has("parts") && json.get("parts").isJsonArray()) {
            json.get("parts").getAsJsonArray().forEach(e -> parts.add(ResourceLocation.parse(e.getAsString())));
        }

        return new StudyDeskRoteTrigger.Instance(entityPredicate, parts, percent, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation part, float progress) {
        this.trigger(player, instance -> instance.matches(part, progress));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(StudyDeskRoteTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ArrayList<ResourceLocation> parts;
        private final float percent;

        public Instance(Optional<ContextAwarePredicate> player, ArrayList<ResourceLocation> parts, float percent, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.parts = parts;
            this.percent = percent;
        }

        public boolean matches(ResourceLocation part, float progress) {
            if (progress < this.percent) {
                return false;
            } else {
                return this.parts != null && this.parts.size() > 0 ? this.parts.contains(part) : true;
            }
        }
}
}
