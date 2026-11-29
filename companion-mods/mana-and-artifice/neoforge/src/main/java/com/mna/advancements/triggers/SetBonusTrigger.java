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

public class SetBonusTrigger extends SimpleCriterionTrigger<SetBonusTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("set_bonus");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<SetBonusTrigger.Instance> codec() {
        return SetBonusTrigger.Instance.CODEC;
    }

    public static SetBonusTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ResourceLocation setID = null;
        if (json.has("set")) {
            setID = ResourceLocation.parse(json.get("set").getAsString());
        }

        return new SetBonusTrigger.Instance(entityPredicate, setID, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation setID) {
        this.trigger(player, instance -> instance.test(setID));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(SetBonusTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ResourceLocation setID;

        public Instance(Optional<ContextAwarePredicate> player, ResourceLocation setID, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.setID = setID;
        }

        public boolean test(ResourceLocation setID) {
            if (setID == null) {
                return false;
            } else {
                return this.setID != null ? this.setID.equals(setID) : true;
            }
        }
}
}
