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

public class MagicLevelTrigger extends SimpleCriterionTrigger<MagicLevelTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("magic_level");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<MagicLevelTrigger.Instance> codec() {
        return MagicLevelTrigger.Instance.CODEC;
    }

    public static MagicLevelTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        int minLevel = json.get("minLevel").getAsInt();
        return new MagicLevelTrigger.Instance(entityPredicate, minLevel, json);
    }

    public void trigger(ServerPlayer player, int magicLevel) {
        this.trigger(player, instance -> instance.test(magicLevel));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(MagicLevelTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final int minLevel;

        public Instance(Optional<ContextAwarePredicate> player, int minLevel, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.minLevel = minLevel;
        }

        public boolean test(int level) {
            return level >= this.minLevel;
        }
}
}
