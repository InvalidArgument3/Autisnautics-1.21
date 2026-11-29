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

public class OpenManaweaveCacheTrigger extends SimpleCriterionTrigger<OpenManaweaveCacheTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("open_manaweave_cache");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<OpenManaweaveCacheTrigger.Instance> codec() {
        return OpenManaweaveCacheTrigger.Instance.CODEC;
    }

    public static OpenManaweaveCacheTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        int tier = 0;
        if (json.has("tier")) {
            tier = json.get("tier").getAsInt();
        }

        return new OpenManaweaveCacheTrigger.Instance(entityPredicate, tier, json);
    }

    public void trigger(ServerPlayer player, int cacheTier) {
        this.trigger(player, instance -> instance.matches(cacheTier));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(OpenManaweaveCacheTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final int tier;

        public Instance(Optional<ContextAwarePredicate> player, int tier, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.tier = tier;
        }

        public boolean matches(int cacheTier) {
            return cacheTier >= this.tier;
        }
}
}
