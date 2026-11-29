package com.mna.entities;

import com.mna.api.entities.possession.PossessionActions;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.collections.Components;
import com.mna.api.spells.collections.Shapes;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.items.ItemInit;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class PossessionActionInit {
    @SubscribeEvent
    public static void loadCompleteEventHandler(FMLLoadCompleteEvent event) {
        PossessionActions.RegisterLeftClickAction(EntityType.CREEPER, c -> c.ignite());
        PossessionActions.RegisterLeftClickAction(EntityType.ENDERMAN, e -> {
            SpellRecipe recipe = new SpellRecipe();
            recipe.setShape(Shapes.SELF);
            recipe.addComponent(Components.BLINK);
            recipe.getComponent(0).setValue(Attribute.RANGE, 16.0F);
            ItemStack spell = new ItemStack(ItemInit.SPELL.get());
            recipe.writeToNBT(Nbt.getOrCreateTag(spell));
            SpellCaster.Affect(spell, recipe, e.level(), new SpellSource(e, InteractionHand.MAIN_HAND));
        });
        PossessionActions.RegisterLeftClickAction(EntityType.GHAST, e -> {
            Vec3 vector3d = e.getViewVector(1.0F);
            e.level().levelEvent((Player)null, 1016, e.blockPosition(), 0);
            LargeFireball fireballentity = new LargeFireball(e.level(), e, new Vec3(vector3d.x, vector3d.y, vector3d.z), e.getExplosionPower());
            fireballentity.setPos(e.getX() + vector3d.x * 4.0, e.getY(0.5) + 0.5, fireballentity.getZ() + vector3d.z * 4.0);
            e.level().addFreshEntity(fireballentity);
        });
        PossessionActions.RegisterLeftClickAction(
            EntityType.WITCH,
            e -> {
                Vec3 vector3d = e.getViewVector(1.0F);
                ThrownPotion potionentity = new ThrownPotion(e.level(), e);
                potionentity.setItem(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.POISON));
                potionentity.setXRot(potionentity.getXRot() - 20.0F);
                potionentity.shoot(vector3d.x, vector3d.y, vector3d.z, 0.75F, 8.0F);
                e.level()
                    .playSound(
                        (Player)null,
                        e.getX(),
                        e.getY(),
                        e.getZ(),
                        SoundEvents.WITCH_THROW,
                        e.getSoundSource(),
                        1.0F,
                        0.8F + e.level().getRandom().nextFloat() * 0.4F
                    );
                e.level().addFreshEntity(potionentity);
            }
        );
        PossessionActions.RegisterLeftClickAction(EntityType.SKELETON, e -> {
            ItemStack itemstack = e.getProjectile(e.getItemInHand(ProjectileUtil.getWeaponHoldingHand(e, item -> item == Items.BOW)));
            AbstractArrow abstractarrowentity = ProjectileUtil.getMobArrow(e, itemstack, BowItem.getPowerForTime(40), e.getMainHandItem());
            if (e.getMainHandItem().getItem() instanceof BowItem) {
                abstractarrowentity = ((BowItem)e.getMainHandItem().getItem()).customArrow(abstractarrowentity, itemstack, e.getMainHandItem());
            }

            Vec3 fwd = Vec3.directionFromRotation(e.getRotationVector()).normalize();
            abstractarrowentity.shoot(fwd.x, fwd.y, fwd.z, 1.6F, 14 - e.level().getDifficulty().getId() * 4);
            e.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (e.getRandom().nextFloat() * 0.4F + 0.8F));
            e.level().addFreshEntity(abstractarrowentity);
        });
        PossessionActions.RegisterLeftClickAction(EntityType.BEE, e -> {
            ClipContext ctx = new ClipContext(e.position(), e.position().add(e.getForward().scale(4.0)), Block.OUTLINE, Fluid.NONE, e);
            BlockHitResult bhr = e.level().clip(ctx);
            if (bhr.getType() == Type.MISS) {
                PossessionActions.InvokeDefault(e);
            } else {
                BlockState clickState = e.level().getBlockState(bhr.getBlockPos());
                if (clickState.is(BlockTags.FLOWERS)) {
                    e.setHasNectar(true);
                }
            }
        });
        PossessionActions.RegisterLeftClickAction(EntityType.ILLUSIONER, e -> {
            SpellRecipe recipe = new SpellRecipe();
            recipe.setShape(Shapes.BOLT);
            recipe.addComponent(Components.BLIND);
            recipe.addComponent(Components.MAGIC_DAMAGE);
            recipe.getShape().setValue(Attribute.RANGE, 16.0F);
            ItemStack spell = new ItemStack(ItemInit.SPELL.get());
            recipe.writeToNBT(Nbt.getOrCreateTag(spell));
            SpellCaster.Affect(spell, recipe, e.level(), new SpellSource(e, InteractionHand.MAIN_HAND));
        });
        PossessionActions.RegisterLeftClickAction(EntityType.EVOKER, e -> {
            BlockPos blockpos = e.blockPosition();
            boolean flag = false;
            double d0 = 0.0;
            Vec3 forward = e.getForward().normalize();
            Vec3 summonPos = e.position().add(forward.x, 0.0, forward.z);

            do {
                BlockPos blockpos1 = blockpos.below();
                BlockState blockstate = e.level().getBlockState(blockpos1);
                if (blockstate.isFaceSturdy(e.level(), blockpos1, Direction.UP)) {
                    if (!e.level().isEmptyBlock(blockpos)) {
                        BlockState blockstate1 = e.level().getBlockState(blockpos);
                        VoxelShape voxelshape = blockstate1.getCollisionShape(e.level(), blockpos);
                        if (!voxelshape.isEmpty()) {
                            d0 = voxelshape.max(Axis.Y);
                        }
                    }

                    flag = true;
                    break;
                }

                blockpos = blockpos.below();
            } while (blockpos.getY() >= Mth.floor(summonPos.z) - 1);

            if (flag) {
                for (int i = 0; i < 8; i++) {
                    Vec3 scaledFwd = forward.scale(i * 1.25F);
                    Vec3 pos = summonPos.add(scaledFwd.x, 0.0, scaledFwd.z);
                    e.level().addFreshEntity(new EvokerFangs(e.level(), pos.x, blockpos.getY() + d0, pos.z, e.getYRot(), i * 2, e));
                }
            }
        });
    }
}
