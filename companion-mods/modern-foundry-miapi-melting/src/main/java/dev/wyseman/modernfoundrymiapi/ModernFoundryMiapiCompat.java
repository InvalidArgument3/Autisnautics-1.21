package dev.wyseman.modernfoundrymiapi;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import modernmods.hilt.recipe.helper.SimpleRecipeSerializer;
import org.slf4j.Logger;

@Mod(ModernFoundryMiapiCompat.MOD_ID)
public final class ModernFoundryMiapiCompat {
    public static final String MOD_ID = "modernfoundrymiapi";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MiapiFoundryMeltingRecipe>> MELTING_SERIALIZER =
            SERIALIZERS.register("truly_modular_melting", () -> new SimpleRecipeSerializer<>(MiapiFoundryMeltingRecipe::new));

    public ModernFoundryMiapiCompat(IEventBus modBus, ModContainer container) {
        SERIALIZERS.register(modBus);
    }
}
