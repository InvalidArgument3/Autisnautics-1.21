package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.ManaAndArtifice;
import com.mna.api.affinity.Affinity;
import com.mna.api.tools.RLoc;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class CaptureWellspringTrigger extends SimpleCriterionTrigger<CaptureWellspringTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("capture_wellspring");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<CaptureWellspringTrigger.Instance> codec() {
        return CaptureWellspringTrigger.Instance.CODEC;
    }

    public static CaptureWellspringTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        Affinity type = null;
        if (json.has("type")) {
            String val = json.get("type").getAsString();

            try {
                type = Affinity.valueOf(val);
            } catch (Throwable t) {
                ManaAndArtifice.LOGGER.warn("failed to process FROM directive in wellspring capture advancement trigger.  Value: " + val);
            }
        }

        return new CaptureWellspringTrigger.Instance(entityPredicate, type, json);
    }

    public void trigger(ServerPlayer player, Affinity type) {
        this.trigger(player, instance -> instance.matches(type));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(CaptureWellspringTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final Affinity type;

        public Instance(Optional<ContextAwarePredicate> player, Affinity type, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.type = type;
        }

        public boolean matches(Affinity type) {
            return this.type != null ? type == this.type : true;
        }
}
}
