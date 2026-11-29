package com.mna.recipes;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;

public abstract class AMRecipeBaseSerializer<T extends AMRecipeBase> implements RecipeSerializer<T> {
    public final T fromJson(ResourceLocation recipeId, JsonObject json) {
        return this.readExtra(recipeId, json);
    }

    public final T fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
        T inst = this.readExtra(recipeId, buffer);
        inst.tier = buffer.readInt();
        return inst;
    }

    public final void toNetwork(FriendlyByteBuf buffer, T recipe) {
        this.writeExtra(buffer, recipe);
        buffer.writeInt(recipe.getTier());
    }

    protected abstract T readExtra(ResourceLocation var1, JsonObject var2);

    protected abstract T readExtra(ResourceLocation var1, FriendlyByteBuf var2);

    protected abstract void writeExtra(FriendlyByteBuf var1, T var2);

    private final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, T> streamCodec =
        net.minecraft.network.codec.StreamCodec.of(
            (buf, recipe) -> {
                buf.writeResourceLocation(recipe.getId());
                this.toNetwork(buf, recipe);
            },
            buf -> this.fromNetwork(buf.readResourceLocation(), buf)
        );

    @Override
    public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, T> streamCodec() {
        return this.streamCodec;
    }

    private final com.mojang.serialization.MapCodec<T> mapCodec = new com.mojang.serialization.MapCodec<T>() {
        @Override
        public <O> com.mojang.serialization.DataResult<T> decode(com.mojang.serialization.DynamicOps<O> ops, com.mojang.serialization.MapLike<O> input) {
            com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
            input.entries().forEach(pair -> {
                String key = ops.getStringValue(pair.getFirst()).result().orElse(null);
                if (key != null) {
                    obj.add(key, ops.convertTo(com.mojang.serialization.JsonOps.INSTANCE, pair.getSecond()));
                }
            });
            ResourceLocation id = obj.has("id") ? ResourceLocation.tryParse(obj.get("id").getAsString()) : ResourceLocation.fromNamespaceAndPath("mna", "recipe");
            return com.mojang.serialization.DataResult.success(AMRecipeBaseSerializer.this.fromJson(id, obj));
        }

        @Override
        public <O> com.mojang.serialization.RecordBuilder<O> encode(T input, com.mojang.serialization.DynamicOps<O> ops, com.mojang.serialization.RecordBuilder<O> prefix) {
            return prefix;
        }

        @Override
        public <O> java.util.stream.Stream<O> keys(com.mojang.serialization.DynamicOps<O> ops) {
            return java.util.stream.Stream.empty();
        }
    };

    @Override
    public com.mojang.serialization.MapCodec<T> codec() {
        return this.mapCodec;
    }
}
