package com.mna.items;

import com.mna.api.tools.RLoc;
import com.mna.blocks.tileentities.models.RunescribingTableModel;
import com.mna.items.renderers.AstroBladeRenderer;
import com.mna.items.renderers.CrystallizedWindRenderer;
import com.mna.items.renderers.ItemSpellRenderer;
import com.mna.items.renderers.MarkingRuneRenderer;
import com.mna.items.renderers.fluid_jugs.FluidJugItemRenderer;
import com.mna.items.renderers.obj_gecko.EnderDiscRenderer;
import com.mna.items.renderers.obj_gecko.RunicMalusRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.client.resources.model.ModelResourceLocation;

public class ItemClientInit {
    @SubscribeEvent
    public static void onRegisterSpecialModels(RegisterAdditional event) {
        event.register(new ModelResourceLocation(ItemSpellRenderer.location_spell, "standalone"));
        event.register(new ModelResourceLocation(ItemSpellRenderer.location_bangle, "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/manaweave_bottle_texture"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/spell_book_texture"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/rote_book_texture"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/grimoire_texture"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/thaumaturgic_link_biome"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/guide_book_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/guide_book_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/alteration_book_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/alteration_book_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/mark_book_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/mark_book_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/flat_lands_book_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/flat_lands_book_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/spell_book_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/spell_book_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/spell_book_open_2"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/spell_book_closed_2"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/rote_book_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/rote_book_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/rote_book_open_2"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/rote_book_closed_2"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_basic_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_basic_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_basic_open_2"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_basic_closed_2"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_council_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_council_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_fey_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_fey_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_undead_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_undead_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_demon_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/grimoire_demon_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/recipe_copy_book_open"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/recipe_copy_book_closed"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/recipe_copy_book_open_2"), "standalone"));
        event.register(new ModelResourceLocation(RLoc.create("item/special/recipe_copy_book_closed_2"), "standalone"));
        event.register(new ModelResourceLocation(MarkingRuneRenderer.markingRuneItemModel, "standalone"));
        event.register(new ModelResourceLocation(EnderDiscRenderer.disk_model, "standalone"));
        event.register(new ModelResourceLocation(RunicMalusRenderer.hammer_model, "standalone"));
        event.register(new ModelResourceLocation(AstroBladeRenderer.blade_model, "standalone"));
        event.register(new ModelResourceLocation(AstroBladeRenderer.handle_model, "standalone"));
        event.register(new ModelResourceLocation(AstroBladeRenderer.blade_model_warden, "standalone"));
        event.register(new ModelResourceLocation(AstroBladeRenderer.handle_model_warden, "standalone"));
        event.register(new ModelResourceLocation(FluidJugItemRenderer.jug_artifact, "standalone"));
        event.register(new ModelResourceLocation(FluidJugItemRenderer.jug_base, "standalone"));
        event.register(new ModelResourceLocation(RunescribingTableModel.hammer, "standalone"));
        event.register(new ModelResourceLocation(RunescribingTableModel.chisel, "standalone"));
        event.register(new ModelResourceLocation(CrystallizedWindRenderer.gem_model, "standalone"));
        event.register(new ModelResourceLocation(CrystallizedWindRenderer.wisps_model, "standalone"));

        for (ResourceLocation spell : SpellIconList.ALL) {
            event.register(new ModelResourceLocation(spell, "standalone"));
        }
    }

    @SubscribeEvent
    public static void registerItemColors(Item event) {
        event.register(
            (stack, layer) -> layer > 0 ? -1 : net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, -1),
            ItemInit.MAGE_BOOTS.get(),
            ItemInit.MAGE_ROBES.get(),
            ItemInit.MAGE_LEGGINGS.get(),
            ItemInit.MAGE_HOOD.get(),
            ItemInit.PRACTITIONERS_POUCH.get(),
            ItemInit.SPELL_BOOK.get(),
            ItemInit.RECIPE_COPY_BOOK.get(),
            ItemInit.GRIMOIRE.get(),
            ItemInit.ROTE_BOOK.get(),
            ItemInit.BANGLE.get(),
            ItemInit.RUNE_MARKING.get(),
            ItemInit.RUNE_MARKING_PAIR.get()
        );
    }
}
