package com.mna.port.criterion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;

/**
 * Codec adapter for M&A's advancement criteria.
 *
 * <p>1.21.1 deserializes criteria through {@code SimpleCriterionTrigger#codec()} instead of the old
 * {@code createInstance(JsonObject, ContextAwarePredicate, DeserializationContext)} hook, but M&A's
 * datapack format is its own JSON dialect (spell predicates, affinities, ...). Rather than rewriting
 * 29 datapack schemas, the trigger instances keep their existing JSON parsing and the codec is a
 * pass-through that decodes with that parser and re-encodes from the original JSON, which the
 * instance carries for serialization back to clients.
 *
 * <p>The {@code player} predicate is decoded separately with {@link ContextAwarePredicate#CODEC},
 * which is the one part of the JSON that is still vanilla's.
 */
public final class LegacyCriterion {

    private LegacyCriterion() {}

    public static <I extends SimpleCriterionTrigger.SimpleInstance> Codec<I> codec(
            BiFunction<JsonObject, Optional<ContextAwarePredicate>, I> decoder, Function<I, JsonObject> encoder) {
        return Codec.PASSTHROUGH.xmap(
                dynamic -> {
                    JsonObject json = asJson(dynamic);
                    Optional<ContextAwarePredicate> player = Optional.empty();
                    JsonElement playerJson = json.get("player");
                    if (playerJson != null) {
                        player = ContextAwarePredicate.CODEC.parse(JsonOps.INSTANCE, playerJson).result();
                    }
                    return decoder.apply(json, player);
                },
                instance -> new Dynamic<>(JsonOps.INSTANCE, encoder.apply(instance)));
    }

    private static JsonObject asJson(Dynamic<?> dynamic) {
        JsonElement element = dynamic.convert(JsonOps.INSTANCE).getValue();
        return element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
    }
}
