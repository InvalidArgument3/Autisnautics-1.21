package com.mna.items.sorcery.bound;


import net.minecraft.world.item.Item;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.interop.CuriosInterop;
import com.mna.items.ItemInit;
import com.mna.items.base.INoCreativeTab;
import com.mna.items.renderers.bound.BoundAxeItemRenderer;
import com.mna.spells.crafting.SpellRecipe;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.NonNullLazy;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;
import top.theillusivec4.curios.api.SlotTypePreset;
import com.mna.port.Nbt;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class BoundAxe extends AxeItem implements IBoundItem, INoCreativeTab {
    public AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

    public BoundAxe(float attackDamageIn, float attackSpeedIn) {
        super(Tiers.DIAMOND, new Properties().attributes(AxeItem.createAttributes(Tiers.DIAMOND, attackDamageIn, attackSpeedIn)));
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new BoundAxeItemRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }

    public int getDamage(ItemStack stack) {
        return 0;
    }

    @Override
    public float getPassiveManaDrain(Entity entity) {
        return entity instanceof Player p && CuriosInterop.IsItemInCurioSlot(ItemInit.BATTLEMAGE_AMULET.get(), p, SlotTypePreset.NECKLACE) ? 0.0F : 0.2F;
    }

    @Override
    public net.minecraft.world.item.component.ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        net.minecraft.world.item.component.ItemAttributeModifiers baseAttrs = super.getDefaultAttributeModifiers(stack);
        if (!Nbt.hasTag(stack)) {
            return baseAttrs;
        }

        SpellRecipe recipe = SpellRecipe.fromNBT(Nbt.getTag(stack));
        if (!recipe.isValid()) {
            return baseAttrs;
        }

        var builder = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
        int damage = (int)recipe.getShape().getValue(com.mna.api.spells.attributes.Attribute.DAMAGE);
        builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage, Operation.ADD_VALUE), net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND);
        int range = (int)recipe.getShape().getValue(com.mna.api.spells.attributes.Attribute.RANGE);
        builder.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mna", "bound_axe_range"), range, Operation.ADD_VALUE), net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND);
        baseAttrs.modifiers().forEach(entry -> {
            if (!entry.attribute().equals(Attributes.ENTITY_INTERACTION_RANGE) && !entry.attribute().equals(Attributes.ATTACK_DAMAGE)) {
                builder.add(entry.attribute(), entry.modifier(), entry.slot());
            }
        });
        return builder.build();
    }

    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        SpellRecipe recipe = this.getRecipe(stack);
        if (attacker instanceof Player && recipe.isValid()) {
            Player player = (Player)attacker;
            if (!player.getCooldowns().isOnCooldown(this)) {
                Opt.of(PlayerMagicProvider.get(player))
                    .ifPresent(
                        c -> {
                            if (c.getCastingResource().hasEnoughAbsolute(player, recipe.getManaCost())
                                && this.affectTarget(recipe, attacker, target, InteractionHand.MAIN_HAND)) {
                                c.getCastingResource().consume(player, recipe.getManaCost());
                            }
                        }
                    );
                player.getCooldowns().addCooldown(this, (int)(recipe.getCooldown(player) * 0.75F));
            }
        }

        return super.hurtEnemy(stack, target, attacker);
    }

    public void inventoryTick(ItemStack stack, Level worldIn, Entity entityIn, int itemSlot, boolean isSelected) {
        this.handleInventoryTick(stack, worldIn, entityIn, itemSlot, isSelected);
        super.inventoryTick(stack, worldIn, entityIn, itemSlot, isSelected);
    }

    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            SpellRecipe recipe = this.getRecipe(stack);
            recipe.addItemTooltip(stack, worldIn.level(), tooltip, mc.player);
            super.appendHoverText(stack, worldIn, tooltip, flagIn);
        }
    }

    public ItemStack createFromSpell(LivingEntity caster, ItemStack original, ISpellDefinition recipe) {
        return IBoundItem.super.createFromSpell(caster, this, original, recipe);
    }

    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        ItemStack restored = this.restoreItem(item);
        player.getInventory().setItem(player.getInventory().selected, restored);
        return false;
    }

    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        registrar.add(new AnimationController<>(this, state -> state.setAndContinue(RawAnimation.begin().thenLoop("animation.bound_swordaxe.idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }
}
