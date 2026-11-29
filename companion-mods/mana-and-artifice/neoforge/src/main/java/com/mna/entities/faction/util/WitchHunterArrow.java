package com.mna.entities.faction.util;

import com.mna.entities.EntityInit;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WitchHunterArrow extends AbstractArrow {
    private int ticksInGround = 0;

    public WitchHunterArrow(EntityType<? extends WitchHunterArrow> type, Level worldIn) {
        super(type, worldIn);
    }

    public WitchHunterArrow(Level worldIn, double x, double y, double z) {
        super(EntityInit.WITCH_HUNTER_ARROW.get(), x, y, z, worldIn, ItemStack.EMPTY, null);
    }

    public WitchHunterArrow(Level worldIn, LivingEntity shooter) {
        super(EntityInit.WITCH_HUNTER_ARROW.get(), shooter, worldIn, ItemStack.EMPTY, null);
    }

    protected boolean canHitEntity(Entity target) {
        return target.getType() != EntityInit.SPELLBREAKER.get() && target.getType() != EntityInit.WITCH_HUNTER.get() ? super.canHitEntity(target) : false;
    }

    protected ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    protected void tickDespawn() {
        this.ticksInGround++;
        if (this.ticksInGround >= 60) {
            this.remove(RemovalReason.DISCARDED);
        }
    }
}
