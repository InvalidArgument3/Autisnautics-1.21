package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.advancements.predicates.CraftSpellPredicate;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.tools.RLoc;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class CraftSpellTrigger extends SimpleCriterionTrigger<CraftSpellTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("craft_spell");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<CraftSpellTrigger.Instance> codec() {
        return CraftSpellTrigger.Instance.CODEC;
    }

    public static CraftSpellTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        CraftSpellPredicate predicate = null;
        if (json.has("spell") && json.get("spell").isJsonObject()) {
            predicate = CraftSpellPredicate.fromJSON(json.get("spell").getAsJsonObject());
        }

        return new CraftSpellTrigger.Instance(entityPredicate, predicate, json);
    }

    public void trigger(ServerPlayer player, ISpellDefinition spell) {
        this.trigger(player, instance -> instance.test(spell, player.level()));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(CraftSpellTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final CraftSpellPredicate predicate;

        public Instance(Optional<ContextAwarePredicate> player, CraftSpellPredicate predicate, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.predicate = predicate;
        }

        public boolean test(ISpellDefinition spell, Level world) {
            return this.predicate != null ? this.predicate.test(spell, world) : true;
        }
}
}
