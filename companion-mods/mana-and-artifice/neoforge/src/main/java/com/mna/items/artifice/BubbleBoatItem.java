package com.mna.items.artifice;


import net.minecraft.world.item.Item;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.items.TieredItem;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.entities.constructs.BubbleBoat;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class BubbleBoatItem extends TieredItem {
    public static final int UPGRADE_NONE = 0;
    public static final int UPGRADE_LAVA = 1;
    private static final Predicate<Entity> ENTITY_PREDICATE = EntitySelector.NO_SPECTATORS.and(Entity::isPickable);
    private int upgrade;

    public BubbleBoatItem(int upgrade) {
        super(new Properties().stacksTo(1));
        this.upgrade = upgrade;
    }

    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    public boolean isFireResistant() {
        return this.upgrade == 1;
    }

    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return stack.getItem() == this && armorType == EquipmentSlot.HEAD;
    }

    public void onArmorTick(ItemStack stack, Level world, Player player) {
        if (player.isInWater() && player.getEffect(MobEffects.WATER_BREATHING) == null) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0, false, false));
        }

        if (this.upgrade == 1 && (player.isInLava() || player.isOnFire()) && player.getEffect(MobEffects.FIRE_RESISTANCE) == null) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false));
        }
    }

    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack itemstack = playerIn.getItemInHand(handIn);
        IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(playerIn)).orElse(null);
        if (!magic.isMagicUnlocked()) {
            return InteractionResultHolder.fail(itemstack);
        }

        HitResult raytraceresult = getPlayerPOVHitResult(worldIn, playerIn, Fluid.ANY);
        if (raytraceresult.getType() == Type.MISS) {
            return InteractionResultHolder.pass(itemstack);
        }

        Vec3 vec3d = playerIn.getViewVector(1.0F);
        List<Entity> list = worldIn.getEntities(playerIn, playerIn.getBoundingBox().expandTowards(vec3d.scale(5.0)).inflate(1.0), ENTITY_PREDICATE);
        if (!list.isEmpty()) {
            Vec3 vec3d1 = playerIn.getEyePosition(1.0F);

            for (Entity entity : list) {
                AABB axisalignedbb = entity.getBoundingBox().inflate(entity.getPickRadius());
                if (axisalignedbb.contains(vec3d1)) {
                    return InteractionResultHolder.pass(itemstack);
                }
            }
        }

        if (raytraceresult.getType() == Type.BLOCK) {
            BubbleBoat boatentity = new BubbleBoat(
                worldIn, raytraceresult.getLocation().x, raytraceresult.getLocation().y + 0.5, raytraceresult.getLocation().z
            );
            if (this.upgrade == 1) {
                boatentity = boatentity.setBrimstone();
            }

            boatentity.setYRot(playerIn.getYRot());
            if (!worldIn.noCollision(boatentity, boatentity.getBoundingBox().inflate(-0.1))) {
                return InteractionResultHolder.fail(itemstack);
            }

            if (!worldIn.isClientSide) {
                worldIn.addFreshEntity(boatentity);
                if (!playerIn.getAbilities().instabuild) {
                    itemstack.shrink(1);
                }
            }

            playerIn.awardStat(Stats.ITEM_USED.get(this));
            return InteractionResultHolder.success(itemstack);
        } else {
            return InteractionResultHolder.pass(itemstack);
        }
    }
}
