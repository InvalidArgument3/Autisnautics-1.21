package com.mna.entities.utility;

import com.mna.api.entities.DamageHelper;
import com.mna.enchantments.framework.EnchantmentInit;
import com.mna.entities.EntityInit;
import com.mna.items.ItemInit;
import com.mna.tools.InventoryUtilities;
import java.util.Map;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class ImpulseProjectile extends ThrowableItemProjectile implements IEntityWithComplexSpawn {
    ItemStack defaultStack;
    float damage;
    float chanceForItemBack = 0.0F;

    public ImpulseProjectile(EntityType<? extends ImpulseProjectile> p_i50159_1_, Level p_i50159_2_) {
        super(p_i50159_1_, p_i50159_2_);
        this.defaultStack = new ItemStack(ItemInit.RUNE_PATTERN.get());
    }

    public ImpulseProjectile(Level worldIn, LivingEntity throwerIn, ItemStack stack, float damage) {
        super(EntityInit.IMPULSE_PROJECTILE.get(), throwerIn, worldIn);
        this.defaultStack = stack.copy();
        this.defaultStack.setCount(1);
        this.damage = damage;
    }

    public ImpulseProjectile(Level worldIn, double x, double y, double z, ItemStack stack, float damage) {
        super(EntityInit.IMPULSE_PROJECTILE.get(), x, y, z, worldIn);
        this.defaultStack = stack.copy();
        this.defaultStack.setCount(1);
        this.damage = damage;
    }

    protected Item getDefaultItem() {
        return this.defaultStack.getItem();
    }

    public void setChanceForRecovery(float chance) {
        this.chanceForItemBack = chance;
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    @OnlyIn(Dist.CLIENT)
    private ParticleOptions makeParticle() {
        return new ItemParticleOption(ParticleTypes.ITEM, this.defaultStack);
    }

    @OnlyIn(Dist.CLIENT)
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            ParticleOptions iparticledata = this.makeParticle();

            for (int i = 0; i < 8; i++) {
                this.level().addParticle(iparticledata, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            }
        }
    }

    protected void onHit(HitResult result) {
        Entity owner = this.getOwner();
        if (result instanceof EntityHitResult && owner instanceof LivingEntity) {
            Entity e = ((EntityHitResult)result).getEntity();
            if (e == owner) {
                return;
            }

            if (e instanceof LivingEntity) {
                ((LivingEntity)e).hurt(DamageHelper.createSourcedType(DamageTypes.FALLING_STALACTITE, e.level().registryAccess(), owner), this.damage);
            }
        }

        if (result.getType() != Type.MISS) {
            if (this.defaultStack.getItem() instanceof BlockItem) {
                Block block = ((BlockItem)this.defaultStack.getItem()).getBlock();
                SoundEvent sound = block.defaultBlockState().getSoundType(this.level(), this.blockPosition(), this).getPlaceSound();
                this.playSound(sound, 1.0F, 1.0F);
            } else {
                this.gameEvent(GameEvent.PROJECTILE_LAND, this.getOwner());
            }
        }

        ItemStack dropStack = this.defaultStack.copy();
        var enchants = dropStack.getTagEnchantments();
        if (owner != null && owner instanceof Player && !((Player)owner).isCreative()
            && (enchants.getLevel(this.level().registryAccess().holderOrThrow(Enchantments.LOYALTY)) > 0
                || enchants.getLevel(EnchantmentInit.RETURNING.asHolder()) > 0)) {
            dropStack = InventoryUtilities.mergeToPlayerInvPrioritizeOffhand((Player)owner, dropStack);
        }

        if (dropStack.getCount() > 0 && (this.chanceForItemBack > Math.random() || result instanceof BlockHitResult) && !this.level().isClientSide()) {
            ItemEntity returnedItem = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), dropStack);
            this.level().addFreshEntity(returnedItem);
        }

        this.remove(RemovalReason.DISCARDED);
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public void addAdditionalSaveData(CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        CompoundTag item = new CompoundTag();
        com.mna.port.ItemHelper.save(this.defaultStack, item);
        pCompound.put("item", item);
        pCompound.putFloat("recoveryChance", this.chanceForItemBack);
        pCompound.putFloat("damage", this.damage);
    }

    public void readAdditionalSaveData(CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        if (pCompound.contains("item")) {
            this.defaultStack = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, pCompound.getCompound("item"));
        }

        if (pCompound.contains("recoveryChance")) {
            this.chanceForItemBack = pCompound.getFloat("recoveryChance");
        }

        if (pCompound.contains("damage")) {
            this.damage = pCompound.getFloat("damage");
        }
    }

        @Override
        public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, this.defaultStack);
    }

        @Override
        public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        this.defaultStack = net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(additionalData);
    }
}
