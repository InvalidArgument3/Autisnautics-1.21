package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.ManaAndArtifice;
import com.mna.api.affinity.Affinity;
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

public class LightEldrinFumeTrigger extends SimpleCriterionTrigger<LightEldrinFumeTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("light_fume");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<LightEldrinFumeTrigger.Instance> codec() {
        return LightEldrinFumeTrigger.Instance.CODEC;
    }

    public static LightEldrinFumeTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ArrayList<Affinity> affinities = new ArrayList<>();
        if (json.has("affinities") && json.get("affinities").isJsonArray()) {
            json.get("affinities").getAsJsonArray().forEach(e -> {
                String val = e.getAsString();

                try {
                    affinities.add(Affinity.valueOf(val));
                } catch (Throwable t) {
                    ManaAndArtifice.LOGGER.warn("failed to parse affinity enum value in light fume advancement trigger.  Value:" + val);
                }
            });
        }

        return new LightEldrinFumeTrigger.Instance(entityPredicate, affinities, json);
    }

    public void trigger(ServerPlayer player, Affinity type) {
        this.trigger(player, instance -> instance.matches(type));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(LightEldrinFumeTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final List<Affinity> affinities;

        public Instance(Optional<ContextAwarePredicate> player, List<Affinity> affinities, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.affinities = affinities;
        }

        public boolean matches(Affinity type) {
            return this.affinities != null && this.affinities.size() > 0 ? this.affinities.contains(type) : true;
        }
}
}
