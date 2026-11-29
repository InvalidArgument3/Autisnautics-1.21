package com.mna.rituals.effects;

import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.rituals.IRitualContext;
import com.mna.api.rituals.RitualEffect;
import com.mna.api.sound.SFX;
import com.mna.api.spells.SpellCraftingContext;
import com.mna.capabilities.playerdata.rote.PlayerRoteSpellsProvider;
import com.mna.entities.utility.PresentItem;
import com.mna.events.EventDispatcher;
import com.mna.items.ItemInit;
import com.mna.spells.crafting.SpellRecipe;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;

public class RitualEffectArcana extends RitualEffect {
    public RitualEffectArcana(ResourceLocation ritualName) {
        super(ritualName);
    }

    @Nullable
    private SpellRecipe getRecipe(IRitualContext context) {
        ItemStack recipeItem = ItemStack.EMPTY;

        for (ItemStack stack : context.getCollectedReagents()) {
            if (SpellRecipe.isReagentContainer(stack)) {
                recipeItem = stack;
                break;
            }
        }

        if (recipeItem == null) {
            return null;
        }

        SpellRecipe recipe = SpellRecipe.fromNBT(Nbt.getOrCreateTag(recipeItem));
        return recipe.isValid() ? recipe : null;
    }

    @Override
    public Component canRitualStart(IRitualContext context) {
        SpellRecipe recipe = this.getRecipe(context);
        if (recipe != null && context.getCaster() != null) {
            SpellCraftingContext spc = new SpellCraftingContext(context.getCaster());
            return recipe.getShape().getPart().isCraftable(spc)
                    && recipe.getModifiers().stream().allMatch(m -> m.isCraftable(spc))
                    && recipe.getComponents().stream().allMatch(c -> c.getPart().isCraftable(spc))
                ? null
                : Component.translatable("mna:rituals/arcana.start_failed");
        } else {
            return null;
        }
    }

    @Override
    protected boolean applyRitualEffect(IRitualContext context) {
        SpellRecipe recipe = this.getRecipe(context);
        if (recipe == null) {
            return false;
        }

        ItemStack spell = new ItemStack(ItemInit.SPELL.get());
        recipe.setMysterious(false);
        recipe.writeToNBT(Nbt.getOrCreateTag(spell));
        context.getLevel()
            .playSound(
                null,
                context.getCenter().getX(),
                context.getCenter().getY(),
                context.getCenter().getZ(),
                SFX.Event.Player.SPELL_CREATED,
                SoundSource.PLAYERS,
                1.0F,
                1.0F
            );
        if (context.getCaster() instanceof ServerPlayer) {
            CustomAdvancementTriggers.CRAFT_SPELL.trigger((ServerPlayer)context.getCaster(), recipe);
        }

        PresentItem item = new PresentItem(
            context.getLevel(),
            context.getCenter().above().getX() + 0.5F,
            context.getCenter().above().getY(),
            context.getCenter().above().getZ() + 0.5F,
            spell
        );
        context.getLevel().addFreshEntity(item);
        if (recipe.isValid()) {
            EventDispatcher.DispatchSpellCrafted(recipe, context.getCaster());
        }

        if (GeneralConfigValues.LiteMode) {
            Opt.of(PlayerRoteSpellsProvider.get(context.getCaster())).ifPresent(r -> {
                if (recipe.getShape() != null) {
                    r.addRoteXP(null, recipe.getShape().getPart(), recipe.getShape().getPart().requiredXPForRote());
                }

                recipe.iterateComponents(comp -> {
                    if (comp != null) {
                        r.addRoteXP(null, comp.getPart(), comp.getPart().requiredXPForRote());
                    }
                });
                recipe.getModifiers().forEach(m -> r.addRoteXP(null, m, m.requiredXPForRote()));
            });
        }

        return true;
    }

    @Override
    protected int getApplicationTicks(IRitualContext context) {
        return 0;
    }

    @Override
    protected boolean modifyRitualReagentsAndPatterns(ItemStack dataStack, IRitualContext context) {
        if (!SpellRecipe.isReagentContainer(dataStack)) {
            return false;
        }

        context.replaceReagents(ResourceLocation.parse("mna:dynamic-shape"), SpellRecipe.getShapeReagents(dataStack));
        context.replaceReagents(ResourceLocation.parse("mna:dynamic-component"), SpellRecipe.getComponentReagents(dataStack));
        context.replaceReagents(ResourceLocation.parse("mna:dynamic-modifier-1"), SpellRecipe.getModifierReagents(dataStack, 0));
        context.replaceReagents(ResourceLocation.parse("mna:dynamic-modifier-2"), SpellRecipe.getModifierReagents(dataStack, 1));
        context.replaceReagents(ResourceLocation.parse("mna:dynamic-modifier-3"), SpellRecipe.getModifierReagents(dataStack, 2));
        context.replacePatterns(SpellRecipe.getPatterns(dataStack));
        return true;
    }
}
