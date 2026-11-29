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

public class CompleteMultiblockTrigger extends SimpleCriterionTrigger<CompleteMultiblockTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("multiblock_complete");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<CompleteMultiblockTrigger.Instance> codec() {
        return CompleteMultiblockTrigger.Instance.CODEC;
    }

    public static CompleteMultiblockTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        ArrayList<ResourceLocation> structureIDs = new ArrayList<>();
        if (json.has("multiblockIDs") && json.get("multiblockIDs").isJsonArray()) {
            json.get("multiblockIDs").getAsJsonArray().forEach(e -> structureIDs.add(ResourceLocation.parse(e.getAsString())));
        }

        return new CompleteMultiblockTrigger.Instance(entityPredicate, structureIDs, json);
    }

    public void trigger(ServerPlayer player, ResourceLocation structureID) {
        this.trigger(player, instance -> instance.matches(structureID));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(CompleteMultiblockTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final ArrayList<ResourceLocation> structureIDs;

        public Instance(Optional<ContextAwarePredicate> player, ArrayList<ResourceLocation> structureIDs, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.structureIDs = structureIDs;
        }

        public boolean matches(ResourceLocation structureID) {
            return this.structureIDs != null && this.structureIDs.size() > 0 ? this.structureIDs.contains(structureID) : true;
        }
}
}
