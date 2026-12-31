package dev.wyseman.packfixes;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

@Mod("packfixes")
public final class PackFixes {
    private static final Logger LOGGER = LoggerFactory.getLogger("packfixes");

    public PackFixes() {
        NeoForge.EVENT_BUS.addListener(PackFixes::onAddReloadListeners);
    }

    // NuclearCraft NeoHaul only injects Light/Medium/Heavy Radiation Shielding armor recipes during
    // ServerAboutToStartEvent, so /reload wipes them until server restart. Re-apply on datapack reload.
    private static void onAddReloadListeners(AddReloadListenerEvent event) {
        RecipeManager recipeManager = event.getServerResources().getRecipeManager();
        event.addListener((ResourceManagerReloadListener) rm -> reapplyRadArmorRecipes(recipeManager));
    }

    private static void reapplyRadArmorRecipes(RecipeManager recipeManager) {
        try {
            Class<?> radArmor = Class.forName("com.nred.nuclearcraft.radiation.RadArmor");
            Method addRecipes = radArmor.getMethod("addArmorShieldingRecipes", RecipeManager.class);
            addRecipes.invoke(null, recipeManager);
        } catch (ClassNotFoundException ignored) {
            // NuclearCraft NeoHaul not installed
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Failed to re-apply NuclearCraft armor radiation shielding recipes on reload", e);
        }
    }
}
