package com.mna.items.artifice.charms;


import net.minecraft.world.item.Item;
import com.mna.ManaAndArtifice;
import com.mna.api.spells.ICanContainSpell;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.mutable.MutableInt;
import top.theillusivec4.curios.api.CuriosApi;
import com.mna.port.Curios;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

public class ContingencyCharm extends CharmBaseItem implements ICanContainSpell {
    private static final String NBT_CHARGES = "charm_charges";
    private final ContingencyCharm.ContingencyEvent event;
    private final boolean breakOnZeroCharges;
    private final int maxCharges;

    public ContingencyCharm(ContingencyCharm.ContingencyEvent event, boolean breakOnZeroCharges) {
        this(event, breakOnZeroCharges, 1);
    }

    public ContingencyCharm(ContingencyCharm.ContingencyEvent event, boolean breakOnZeroCharges, int maxCharges) {
        this.event = event;
        this.breakOnZeroCharges = breakOnZeroCharges;
        this.maxCharges = maxCharges;
    }

    public boolean isFor(ContingencyCharm.ContingencyEvent event) {
        return this.event == event;
    }

    public boolean isReady(ItemStack stack, ContingencyCharm.ContingencyEvent event) {
        return this.getCharges(stack) > 0 && this.isFor(event);
    }

    @Override
    public boolean consume(ServerPlayer player) {
        MutableInt charges = new MutableInt(0);
        Curios.findCurios(player, this).stream().findFirst().ifPresent(slot -> {
            ISpellDefinition spell = this.getSpell(slot.stack());
            if (spell.isValid()) {
                SpellCaster.PlayerCast(slot.stack(), player, InteractionHand.OFF_HAND, player.position(), player.getForward(), player.level(), false, true);
            }

            charges.setValue(this.consumeCharge(slot.stack(), player));
            if (charges.getValue() <= 0) {
                if (this.breakOnZeroCharges) {
                    ItemHelper.hurtAndBreak(slot.stack(), 1, player, e -> {});
                } else {
                    SpellRecipe.removeSpellFromTag(Nbt.getOrCreateTag(slot.stack()));
                }
            }
        });
        return false;
    }

    @Override
    public boolean consume(ServerPlayer player, InteractionHand hand) {
        return false;
    }

    private int consumeCharge(ItemStack stack, Player player) {
        int newCharges = this.getCharges(stack) - 1;
        this.setCharges(stack, newCharges);
        return newCharges;
    }

    @Override
    public boolean canAcceptSpell(ItemStack stack, ISpellDefinition spell) {
        if (spell.isChanneled()) {
            return false;
        }

        if (this.getCharges(stack) >= this.maxCharges) {
            return false;
        }

        ISpellDefinition curSpell = this.getSpell(stack);
        return !curSpell.isValid() || curSpell.isSame(spell, false, true, true);
    }

    @Override
    public ItemStack setSpell(ItemStack stack, ISpellDefinition spell) {
        if (this.containsSpell(stack)) {
            ISpellDefinition curSpell = this.getSpell(stack);
            if (curSpell.isSame(spell, false, true, true)) {
                this.setCharges(stack, this.getCharges(stack) + 1);
                return stack;
            }
        }

        this.setCharges(stack, 1);
        return ICanContainSpell.super.setSpell(stack, spell);
    }

    private void setCharges(ItemStack stack, int charges) {
        Nbt.getOrCreateTag(stack).putInt("charm_charges", Mth.clamp(charges, 0, this.maxCharges));
    }

    public int getCharges(ItemStack stack) {
        return Nbt.hasTag(stack) ? Nbt.getTag(stack).getInt("charm_charges") : 0;
    }

    public static void CheckAndConsumeCharmCharge(ServerPlayer player, ContingencyCharm.ContingencyEvent event) {
        Curios.findCurios(player, is -> is.getItem() instanceof ContingencyCharm && ((ContingencyCharm)is.getItem()).isReady(is, event))
            .stream()
            .forEach(slot -> ((ContingencyCharm)slot.stack().getItem()).consume(player));
    }

    public void appendHoverText(ItemStack pStack, Item.TooltipContext pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
        Player player = ManaAndArtifice.instance.proxy.getClientPlayer();
        if (player != null) {
            ISpellDefinition recipe = this.getSpell(pStack);
            recipe.addItemTooltip(pStack, pLevel.level(), pTooltipComponents, player);
        }

        pTooltipComponents.add(
            Component.translatable("item.mna.contingency_charm.charges_display", new Object[]{this.getCharges(pStack), this.maxCharges})
                .withStyle(ChatFormatting.AQUA)
        );
        if (this.breakOnZeroCharges) {
            pTooltipComponents.add(Component.translatable("item.mna.contingency_charm.consume_on_trigger").withStyle(ChatFormatting.GRAY));
        }
    }

    public enum ContingencyEvent {
        LOW_HEALTH,
        DEATH,
        DAMAGE,
        FALL,
        FACTION_RAID,
        LOW_CASTING_RESOURCE,
        SUFFOCATION;
    }
}
