package com.mna.advancements.triggers;

import com.google.gson.JsonObject;
import com.mna.advancements.predicates.CraftSpellPredicate;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.tools.RLoc;
import java.util.Optional;
import com.mna.port.criterion.LegacyCriterion;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class TranscribeSpellTrigger extends SimpleCriterionTrigger<TranscribeSpellTrigger.Instance> {
    private static final ResourceLocation ID = RLoc.create("transcribe_spell");

    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public Codec<TranscribeSpellTrigger.Instance> codec() {
        return TranscribeSpellTrigger.Instance.CODEC;
    }

    public static TranscribeSpellTrigger.Instance fromJson(JsonObject json, Optional<ContextAwarePredicate> entityPredicate) {
        CraftSpellPredicate spellPredicate = null;
        ItemPredicate itemPredicate = null;
        if (json.has("spell") && json.get("spell").isJsonObject()) {
            spellPredicate = CraftSpellPredicate.fromJSON(json.get("spell").getAsJsonObject());
        }

        if (json.has("item") && json.get("item").isJsonObject()) {
            itemPredicate = ItemPredicate.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json.get("item").getAsJsonObject()).result().orElseGet(() -> ItemPredicate.Builder.item().build());
        }

        return new TranscribeSpellTrigger.Instance(entityPredicate, spellPredicate, itemPredicate, json);
    }

    public void trigger(ServerPlayer player, ISpellDefinition spell, ItemStack destination) {
        this.trigger(player, instance -> instance.test(spell, player.level(), destination));
    }

    public static class Instance implements SimpleCriterionTrigger.SimpleInstance {
        private final Optional<ContextAwarePredicate> player;
        private final JsonObject raw;
        public static final Codec<Instance> CODEC = LegacyCriterion.codec(TranscribeSpellTrigger::fromJson, Instance::raw);

        @Override
        public Optional<ContextAwarePredicate> player() {
            return this.player;
        }

        public JsonObject raw() {
            return this.raw;
        }

        private final CraftSpellPredicate spellPredicate;
        private final ItemPredicate itemPredicate;

        public Instance(Optional<ContextAwarePredicate> player, CraftSpellPredicate spellPredicate, ItemPredicate itemPredicate, JsonObject raw) {
            this.player = player;
            this.raw = raw;
            this.spellPredicate = spellPredicate;
            this.itemPredicate = itemPredicate;
        }

        public boolean test(ISpellDefinition spell, Level world, ItemStack destinationStack) {
            boolean success = true;
            if (this.spellPredicate != null) {
                success &= this.spellPredicate.test(spell, world);
            }

            if (this.itemPredicate != null) {
                success &= this.itemPredicate.test(destinationStack);
            }

            return success;
        }
}
}
