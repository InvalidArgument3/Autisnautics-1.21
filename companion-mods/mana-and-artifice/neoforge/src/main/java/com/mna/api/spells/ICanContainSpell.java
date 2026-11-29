package com.mna.api.spells;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.spells.base.ISpellDefinition;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.mna.port.Nbt;

public interface ICanContainSpell {
    String TRANSCRIBED = "isTranscribedSpellItem";

    default boolean containsSpell(ItemStack stack) {
        return ManaAndArtificeMod.getSpellHelper() == null ? false : ManaAndArtificeMod.getSpellHelper().containsSpell(stack);
    }

    @Nonnull
    @Deprecated(forRemoval = true)
    default ISpellDefinition getSpell(ItemStack stack) {
        return this.getSpell(stack, null);
    }

    @Nonnull
    default ISpellDefinition getSpell(ItemStack stack, @Nullable Player player) {
        return ManaAndArtificeMod.getSpellHelper() == null ? ISpellDefinition.EMPTY : ManaAndArtificeMod.getSpellHelper().parseSpellDefinition(stack, player);
    }

    default ItemStack setSpell(ItemStack stack, ISpellDefinition spell) {
        spell.writeToNBT(Nbt.getOrCreateTag(stack));
        return stack;
    }

    default boolean canAcceptSpell(ItemStack stack) {
        return true;
    }

    default boolean canAcceptSpell(ItemStack stack, ISpellDefinition spell) {
        return true;
    }

    default void setTranscribedSpell(ItemStack stack) {
        Nbt.getOrCreateTag(stack).putBoolean("isTranscribedSpellItem", true);
    }

    default boolean isTranscribedSpell(ItemStack stack) {
        return !Nbt.hasTag(stack) ? false : Nbt.getOrCreateTag(stack).getBoolean("isTranscribedSpellItem");
    }

    default boolean castFromCurioSlot(ItemStack curioStack, Player caster) {
        if (caster.isUsingItem()) {
            return false;
        }

        ISpellDefinition spell = this.getSpell(curioStack, caster);
        if (!spell.isValid()) {
            return false;
        }

        if (caster.getCooldowns().isOnCooldown(curioStack.getItem())) {
            return false;
        }

        if (spell.getShape().getPart().replacesHeldItem()) {
            caster.sendSystemMessage(Component.translatable("gui.mna.curio-cast.no-bound"));
            return false;
        }

        if (spell.isChanneled()) {
            caster.sendSystemMessage(Component.translatable("gui.mna.curio-cast.no-channeled"));
            return false;
        }

        boolean hasCharges = spell.isChargedSpell(curioStack);
        caster.swing(InteractionHand.OFF_HAND, true);
        SpellCastingResult result = ManaAndArtificeMod.getSpellHelper().playerCast(curioStack, caster, InteractionHand.OFF_HAND, !hasCharges, true);
        if (result.getCode().isConsideredSuccess() && hasCharges) {
            spell.consumeCharges(curioStack, caster);
        }

        ManaAndArtificeMod.getSpellHelper().setCooldown(curioStack, caster, spell);
        return true;
    }
}
