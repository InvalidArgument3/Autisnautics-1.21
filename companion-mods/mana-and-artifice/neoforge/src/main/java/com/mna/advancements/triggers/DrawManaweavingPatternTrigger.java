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

public class DrawManaweavingPatternTrigger extends SimpleCriterionTrigger<DrawManaweavingPatternTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("draw_manaweave_pattern");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<DrawManaweavingPatternTrigger.Instance> codec() {
        return DrawManaweavingPatternTrigger.Instance.CODEC;
    }

    public static DrawManaweavingPatternTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ResourceLocation patternId = null;
        if (json.has("patternId")) {
            patternId = ResourceLocation.parse(json.get("patternId").getAsString());
        }

        return new DrawManaweavingPatternTrigger.Instance(entityPredicate, patternId, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation patternId) {
        this.trigger(player, instance -> instance.matches(patternId));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(DrawManaweavingPatternTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ResourceLocation patternId;

        public Instance(Optional<ContextAwarePredicate> player, ResourceLocation patternId, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.patternId = patternId;
        }

        public boolean matches(ResourceLocation patternId) {
            return this.patternId != null ? this.patternId.equals(patternId) : true;
        }
}
}
