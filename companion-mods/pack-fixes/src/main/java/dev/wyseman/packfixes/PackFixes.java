package dev.wyseman.packfixes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod("packfixes")
public final class PackFixes {
    public static final String MOD_ID = "packfixes";
    private static final Logger LOGGER = LoggerFactory.getLogger("PackFixes");

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ArmorShieldingRecipe>> ARMOR_SHIELDING_SERIALIZER =
            RECIPE_SERIALIZERS.register("armor_radiation_shielding", ArmorShieldingRecipe.Serializer::new);

    public PackFixes(IEventBus modBus) {
        RECIPE_SERIALIZERS.register(modBus);
        NeoForge.EVENT_BUS.addListener(PackFixes::onServerAboutToStart);
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        ResourceLocation filterId = ResourceLocation.fromNamespaceAndPath("create", "filter");
        if (!BuiltInRegistries.ITEM.containsKey(filterId)) {
            LOGGER.error("[packfixes] Missing registry item {} at ServerAboutToStart!", filterId);
        }
    }
}
