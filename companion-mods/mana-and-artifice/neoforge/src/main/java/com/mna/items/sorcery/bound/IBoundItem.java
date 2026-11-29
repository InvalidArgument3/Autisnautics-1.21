package com.mna.items.sorcery.bound;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.events.BoundItemDismissedEvent;
import com.mna.api.events.BoundItemSummonedEvent;
import com.mna.api.items.IShowHud;
import com.mna.api.spells.ComponentApplicationResult;
import com.mna.api.spells.adjusters.SpellCastStage;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.api.spells.targeting.SpellContext;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedSpellEffect;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.interop.CuriosInterop;
import com.mna.items.relic.BoundCharm;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.commons.lang3.mutable.MutableBoolean;
import software.bernie.geckolib.animatable.GeoItem;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public interface IBoundItem extends GeoItem, IShowHud {
    UUID BASE_RANGE_UUID = UUID.fromString("84468043-330D-428A-A8A3-688DB03E029F");

    float getPassiveManaDrain(Entity var1);

    default ItemStack createFromSpell(LivingEntity caster, Item outputItem, ItemStack originalItem, ISpellDefinition spell) {
        CompoundTag nbt = new CompoundTag();
        com.mna.port.ItemHelper.save(originalItem, nbt);
        ItemStack bound = new ItemStack(outputItem);
        Nbt.getOrCreateTag(bound).put("original_item", nbt);
        Nbt.setHoverName(bound, originalItem.getHoverName());
        spell.writeToNBT(Nbt.getOrCreateTag(bound));
        CuriosInterop.GetSingleItem(caster, BoundCharm.class).ifPresent(slotResult -> {
            EnchantmentHelper.setEnchantments(bound, slotResult.stack().getTagEnchantments());
        });
        NeoForge.EVENT_BUS.post(new BoundItemSummonedEvent(bound));
        return bound;
    }

    default ItemStack restoreItem(ItemStack stack) {
        ItemStack restored = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, Nbt.getOrCreateTagElement(stack, "original_item"));
        NeoForge.EVENT_BUS.post(new BoundItemDismissedEvent(stack, restored));
        return restored;
    }

    default SpellRecipe getRecipe(ItemStack stack) {
        return SpellRecipe.fromNBT(Nbt.getOrCreateTag(stack));
    }

    default void handleInventoryTick(ItemStack stack, Level worldIn, Entity entityIn, int itemSlot, boolean isSelected) {
        if (entityIn instanceof Player player) {
            Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> {
                if (!m.getCastingResource().hasEnoughAbsolute(player, this.getPassiveManaDrain(entityIn))) {
                    int restoreSlot = itemSlot;
                    if (restoreSlot == 0 && ((ItemStack)player.getInventory().offhand.get(0)).hashCode() == stack.hashCode()) {
                        restoreSlot = 40;
                    }

                    player.getInventory().setItem(restoreSlot, this.restoreItem(stack));
                } else {
                    m.getCastingResource().consume(player, this.getPassiveManaDrain(entityIn));
                }
            });
        }
    }

    default boolean canCastSpell(ISpellDefinition recipe, LivingEntity attacker, InteractionHand hand) {
        if (!(attacker instanceof Player caster)) {
            return false;
        } else {
            MutableBoolean canCast = new MutableBoolean(true);
            Opt.of(PlayerProgressionProvider.get(caster)).ifPresent(p -> {
                if (!caster.isCreative()) {
                    if (recipe.getComplexity() > p.getTierMaxComplexity() || recipe.getShape().getPart().getTier(attacker.level()) > p.getTier()) {
                        canCast.setFalse();
                    }

                    recipe.iterateComponents(c -> {
                        if (c.getPart().getTier(attacker.level()) > p.getTier()) {
                            canCast.setFalse();
                        }
                    });
                }
            });
            return canCast.booleanValue();
        }
    }

    default boolean affectTarget(ISpellDefinition recipe, LivingEntity attacker, LivingEntity target, InteractionHand hand) {
        MutableBoolean applied = new MutableBoolean(false);
        if (!attacker.level().isClientSide() && recipe.isValid()) {
            if (!this.canCastSpell(recipe, attacker, hand)) {
                return false;
            }

            SpellContext context = new SpellContext(attacker.level(), recipe);
            SpellSource source = new SpellSource(attacker, hand);
            SpellCaster.applyAdjusters(attacker.getItemInHand(hand), attacker, hand, false, recipe, SpellCastStage.CASTING);
            ArrayList<SpellEffect> appliedEffects = new ArrayList<>();
            recipe.iterateComponents(
                c -> {
                    int delay = (int)(c.getValue(Attribute.DELAY) * 20.0F);
                    boolean appliedComponent = false;
                    if (delay > 0) {
                        DelayedEventQueue.pushEvent(
                            attacker.level(),
                            new TimedDelayedSpellEffect(c.getPart().getRegistryName().toString(), delay, source, new SpellTarget(target), c, context)
                        );
                        applied.setTrue();
                        appliedComponent = true;
                    } else if (c.getPart().ApplyEffect(source, new SpellTarget(target), c, context) == ComponentApplicationResult.SUCCESS) {
                        applied.setTrue();
                        appliedEffects.add(c.getPart());
                        appliedComponent = true;
                    }

                    if (appliedComponent && attacker instanceof Player) {
                        SpellCaster.addComponentRoteProgress((Player)attacker, c.getPart());
                    }
                }
            );
            if (applied.isTrue() && !attacker.level().isClientSide()) {
                SpellCaster.spawnClientFX(attacker.level(), attacker.position(), Vec3.ZERO, source, appliedEffects);
            }

            if (attacker instanceof Player && applied.isTrue()) {
                IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(((Player)attacker))).orElse(null);
                if (progression != null && !recipe.canFactionCraft(progression) && recipe instanceof SpellRecipe) {
                    ((SpellRecipe)recipe).usedByPlayer((Player)attacker);
                }
            }
        }

        return applied.booleanValue();
    }
}
