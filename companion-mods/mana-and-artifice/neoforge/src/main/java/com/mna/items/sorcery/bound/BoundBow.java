package com.mna.items.sorcery.bound;


import net.minecraft.world.item.Item;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.spells.adjusters.SpellCastStage;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.EntityInit;
import com.mna.entities.sorcery.targeting.BoundBowProjectile;
import com.mna.interop.CuriosInterop;
import com.mna.items.ItemInit;
import com.mna.items.base.INoCreativeTab;
import com.mna.items.renderers.bound.BoundBowItemRenderer;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import com.mna.port.NonNullLazy;
import org.apache.commons.lang3.mutable.MutableObject;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import top.theillusivec4.curios.api.SlotTypePreset;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class BoundBow extends BowItem implements IBoundItem, INoCreativeTab {
    private static final RawAnimation DRAW = RawAnimation.begin().thenPlay("animation.bound_bow.draw").thenLoop("animation.bound_bow.draw_idle");
    private static final RawAnimation FIRE = RawAnimation.begin().thenPlay("animation.bound_bow.fire").thenLoop("animation.bound_bow.idle");
    private static final String controller_id = "bound_bow_fire";
    AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

    public BoundBow() {
        super(new Properties());
        software.bernie.geckolib.animatable.SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new BoundBowItemRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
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

    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return 72000;
    }

    public int manaPerShot(Player player, InteractionHand hand, ItemStack stack) {
        SpellRecipe recipe = this.getRecipe(stack);
        SpellCaster.applyAdjusters(stack, player, hand, false, recipe, SpellCastStage.CALCULATING_MANA_COST);
        return (int)recipe.getManaCost();
    }

    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack itemstack = playerIn.getItemInHand(handIn);
        MutableObject<InteractionResultHolder<ItemStack>> returnValue = new MutableObject(InteractionResultHolder.fail(itemstack));
        SpellRecipe recipe = SpellRecipe.fromNBT(Nbt.getTag(itemstack));
        if (!this.canCastSpell(recipe, playerIn, handIn)) {
            return InteractionResultHolder.fail(itemstack);
        }

        Opt.of(PlayerMagicProvider.get(playerIn)).ifPresent(m -> {
            if (playerIn.getAbilities().instabuild || m.getCastingResource().hasEnough(playerIn, this.manaPerShot(playerIn, handIn, itemstack))) {
                playerIn.startUsingItem(handIn);
                if (worldIn instanceof ServerLevel serverLevel) {
                    this.triggerAnim(playerIn, GeoItem.getOrAssignId(itemstack, serverLevel), "bound_bow_fire", "draw");
                }

                returnValue.setValue(InteractionResultHolder.consume(itemstack));
            }
        });
        return (InteractionResultHolder<ItemStack>)returnValue.getValue();
    }

    public static float getArrowVelocity(int charge) {
        float f = charge / 20.0F;
        f = (f * f + f * 2.0F) / 3.0F;
        if (f > 1.0F) {
            f = 1.0F;
        }

        return f;
    }

    public void releaseUsing(ItemStack stack, Level worldIn, LivingEntity entityLiving, int timeLeft) {
        if (entityLiving instanceof Player playerentity) {
            if (worldIn instanceof ServerLevel serverLevel) {
                this.triggerAnim(playerentity, GeoItem.getOrAssignId(stack, serverLevel), "bound_bow_fire", "fire");
            }

            int i = this.getUseDuration(stack, entityLiving) - timeLeft;
            if (i < 0) {
                return;
            }

            float f = getArrowVelocity(i);
            if (!(f < 0.1)) {
                Opt.of(PlayerMagicProvider.get(playerentity))
                    .ifPresent(
                        m -> {
                            int mana = this.manaPerShot(playerentity, InteractionHand.MAIN_HAND, stack);
                            if (m.getCastingResource().hasEnough(entityLiving, mana)) {
                                SpellRecipe recipe = this.getRecipe(stack);
                                if (!worldIn.isClientSide) {
                                    BoundBowProjectile shot = new BoundBowProjectile(EntityInit.BOUND_BOW_PROJECTILE.get(), worldIn);
                                    shot.setPos(playerentity.getX(), playerentity.getY() + playerentity.getEyeHeight(), playerentity.getZ());
                                    shot.setOwner(playerentity);
                                    shot.shootFromRotation(playerentity, playerentity.getXRot(), playerentity.getYRot(), 0.0F, f * 3.0F, 1.0F);
                                    shot.setSpell(recipe);
                                    worldIn.addFreshEntity(shot);
                                }

                                m.getCastingResource().consume(playerentity, mana);
                                IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(playerentity))
                                    .orElse(null);
                                if (progression != null && !recipe.canFactionCraft(progression)) {
                                    this.getRecipe(stack).usedByPlayer(playerentity);
                                }

                                worldIn.playSound(
                                    (Player)null,
                                    playerentity.getX(),
                                    playerentity.getY(),
                                    playerentity.getZ(),
                                    SoundEvents.ARROW_SHOOT,
                                    SoundSource.PLAYERS,
                                    1.0F,
                                    1.0F / (worldIn.random.nextFloat() * 0.4F + 1.2F) + f * 0.5F
                                );
                                playerentity.getCooldowns().addCooldown(this, (int)(recipe.getCooldown(playerentity) * 0.75F));
                            }
                        }
                    );
            }
        }
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        registrar.add(new AnimationController<>(this, "bound_bow_fire", 0, state -> PlayState.STOP).triggerableAnim("draw", DRAW).triggerableAnim("fire", FIRE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }
}
