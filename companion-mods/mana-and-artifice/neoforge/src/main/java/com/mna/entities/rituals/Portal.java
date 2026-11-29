package com.mna.entities.rituals;

import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.faction.IFaction;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.items.ItemInit;
import com.mna.tools.TeleportHelper;
import com.mojang.datafixers.util.Pair;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class Portal extends Entity {
    private static final String KEY_AGE = "age";
    private static final String KEY_PERMANENT = "permanent";
    private static final String KEY_RTP = "rtp";
    private static final String KEY_COLOR = "color";
    private static final String KEY_FACTION_ID = "faction_id";
    private static final String KEY_FACTION_IDX = "faction_idx";
    private static final String KEY_TP_X = "teleport_pos_x";
    private static final String KEY_TP_Y = "teleport_pos_y";
    private static final String KEY_TP_Z = "teleport_pos_z";
    private static final String KEY_TP_DIM_KEYTYPE = "dimension_key_type";
    private static final String KEY_TP_DIM_KEY = "dimension_key";
    private static final EntityDataAccessor<BlockPos> TELEPORT_POS = SynchedEntityData.defineId(Portal.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> DYE_COLOR = SynchedEntityData.defineId(Portal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RTP = SynchedEntityData.defineId(Portal.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> FACTION_ID = SynchedEntityData.defineId(Portal.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Byte> FACTION_IDX = SynchedEntityData.defineId(Portal.class, EntityDataSerializers.BYTE);
    private ResourceKey<Level> dimension;
    private int age = 0;
    private int maxAge = 200;
    private boolean permanent = false;
    private Pair<IFaction, Byte> _renderData = null;

    public Portal(EntityType<?> entityTypeIn, Level worldIn) {
        super(entityTypeIn, worldIn);
    }

    public void tick() {
        this.age++;
        this.level().getEntities(this, this.getBoundingBox(), e -> e.isAlive() && e instanceof ItemEntity).stream().map(e -> (ItemEntity)e).forEach(e -> {
            ItemStack stack = e.getItem();
            if (stack.getItem() == ItemInit.RUNE_MARKING.get()) {
                if (this.level().isClientSide()) {
                    this.level().addParticle(new MAParticleType(ParticleInit.SPARKLE_GRAVITY.get()), e.getX(), e.getY(), e.getZ(), 0.0, 0.0, 0.0);
                } else {
                    this.maxAge = this.age + 20;
                    this.permanent = false;
                    e.remove(RemovalReason.DISCARDED);
                }
            }
        });
        if (!this.level().isClientSide() && !this.permanent && this.getAge() >= this.maxAge) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    public void baseTick() {
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(TELEPORT_POS, BlockPos.ZERO);
        builder.define(DYE_COLOR, -1);
        builder.define(RTP, false);
        builder.define(FACTION_ID, "");
        builder.define(FACTION_IDX, (byte)0);
    }

    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("age")) {
            this.age = compound.getInt("age");
        }

        if (compound.contains("teleport_pos_x")
            && compound.contains("teleport_pos_y")
            && compound.contains("teleport_pos_z")
            && compound.contains("dimension_key")
            && compound.contains("dimension_key_type")) {
            this.setTeleportBlockPos(
                new BlockPos(compound.getInt("teleport_pos_x"), compound.getInt("teleport_pos_y"), compound.getInt("teleport_pos_z")),
                ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(compound.getString("dimension_key_type")))
            );
        }

        if (compound.contains("permanent")) {
            this.permanent = compound.getBoolean("permanent");
        }

        if (compound.contains("rtp")) {
            this.entityData.set(RTP, compound.getBoolean("rtp"));
        }

        if (compound.contains("color")) {
            this.entityData.set(DYE_COLOR, compound.getInt("color"));
        }

        if (compound.contains("faction_id")) {
            this.entityData.set(FACTION_ID, compound.getString("faction_id"));
        }

        if (compound.contains("faction_idx")) {
            this.entityData.set(FACTION_IDX, compound.getByte("faction_idx"));
        }
    }

    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("age", this.getAge());
        compound.putBoolean("permanent", this.permanent);
        compound.putBoolean("rtp", (Boolean)this.entityData.get(RTP));
        compound.putInt("color", (Integer)this.entityData.get(DYE_COLOR));
        compound.putString("faction_id", (String)this.entityData.get(FACTION_ID));
        compound.putByte("faction_idx", (Byte)this.entityData.get(FACTION_IDX));
        compound.putInt("teleport_pos_x", this.getTeleportBlockPos().getX());
        compound.putInt("teleport_pos_y", this.getTeleportBlockPos().getY());
        compound.putInt("teleport_pos_z", this.getTeleportBlockPos().getZ());
        if (this.dimension != null) {
            compound.putString("dimension_key", this.dimension.registry().toString());
            compound.putString("dimension_key_type", this.dimension.location().toString());
        }
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public boolean isAttackable() {
        return false;
    }

    public boolean isPickable() {
        return false;
    }

    public void setTeleportBlockPos(BlockPos pos, ResourceKey<Level> dimension) {
        this.entityData.set(TELEPORT_POS, pos);
        this.dimension = dimension;
    }

    public BlockPos getTeleportBlockPos() {
        return (BlockPos)this.entityData.get(TELEPORT_POS);
    }

    public ResourceKey<Level> getDimension() {
        return this.dimension;
    }

    public void playerTouch(Player entityIn) {
        if (this.getAge() >= 40) {
            if (!entityIn.isShiftKeyDown()) {
                Opt<IPlayerMagic> magicContainer = Opt.of(PlayerMagicProvider.get(entityIn));
                if (magicContainer.isPresent()) {
                    if (magicContainer.orElse(null).getPortalCooldown() <= 0) {
                        if ((Boolean)this.entityData.get(RTP)) {
                            if (!this.level().isClientSide() && !TeleportHelper.randomTeleport(entityIn, GeneralConfigValues.RTPDistance, 10)) {
                                entityIn.sendSystemMessage(Component.translatable("gui.mna.portal.rtp_failed"));
                            }

                            magicContainer.orElse(null).setPortalCooldown(100);
                        } else {
                            BlockPos tpPos = this.getTeleportBlockPos();
                            if (tpPos != BlockPos.ZERO) {
                                if (!entityIn.level().isClientSide()) {
                                    entityIn.getServer().getAllLevels().iterator().forEachRemaining(sw -> {
                                        if (this.dimension.toString().equals(sw.dimension().toString())) {
                                            this.dimension = sw.dimension();
                                        }
                                    });
                                    TeleportHelper.teleportEntity(
                                        entityIn, this.dimension, new Vec3(tpPos.getX() + 0.5F, tpPos.getY() + 0.5F, tpPos.getZ() + 0.5F)
                                    );
                                } else {
                                    for (int i = 0; i < 10; i++) {
                                        this.level()
                                            .addParticle(
                                                new MAParticleType(ParticleInit.SPARKLE_RANDOM.get()),
                                                entityIn.getX() - 1.0 + Math.random() * 2.0,
                                                entityIn.getY() + Math.random() * 2.0,
                                                entityIn.getZ() - 1.0 + Math.random() * 2.0,
                                                0.1F,
                                                0.1F,
                                                0.1F
                                            );
                                    }
                                }

                                magicContainer.orElse(null).setPortalCooldown(100);
                            }
                        }
                    }
                }
            }
        }
    }

    public int getAge() {
        return this.age;
    }

    public int getMaxAge() {
        return this.maxAge;
    }

    @Nullable
    public DyeColor getDyeColor() {
        int color = (Integer)this.entityData.get(DYE_COLOR);
        return color == -1 ? null : DyeColor.byId(color);
    }

    public void setDyeColor(DyeColor color) {
        this.entityData.set(DYE_COLOR, color.getId());
    }

    public void setPermanent() {
        this.permanent = true;
    }

    public void setRTP() {
        this.entityData.set(RTP, true);
    }

    public boolean isRTP() {
        return (Boolean)this.entityData.get(RTP);
    }

    public Pair<IFaction, Byte> getRenderData() {
        if (this._renderData == null) {
            this._renderData = new Pair(
                com.mna.Registries.Factions.get().getValue(ResourceLocation.parse((String)this.entityData.get(FACTION_ID))),
                (Byte)this.entityData.get(FACTION_IDX)
            );
        }

        return this._renderData;
    }

    public void setRenderData(IFaction faction, byte idx) {
        ResourceLocation key = faction == null ? null : com.mna.Registries.Factions.get().getKey(faction);
        this.entityData.set(FACTION_ID, key == null ? null : key.toString());
        this.entityData.set(FACTION_IDX, idx);
    }
}
