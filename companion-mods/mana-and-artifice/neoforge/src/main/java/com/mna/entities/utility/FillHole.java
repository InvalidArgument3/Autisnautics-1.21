package com.mna.entities.utility;

import com.mna.entities.EntityInit;
import com.mna.tools.BlockUtils;
import com.mna.tools.InventoryUtilities;
import java.util.ArrayList;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.minecraft.core.registries.BuiltInRegistries;

public class FillHole extends Entity {
    private static final String NBT_BLOCK = "place_block";
    private static final String NBT_POSITIONS = "positions";
    private static final String NBT_INDEX = "place_index";
    private static final String NBT_RADIUS = "radius";
    private static final String NBT_HEIGHT = "height";
    private static final String NBT_FINISHED_SCAN = "finished_scan";
    private static final String NBT_PLAYER_ID = "player_uuid";
    private Block placeBlock;
    private ArrayList<BlockPos> positions;
    private int placeIndex = 0;
    private byte radius = 0;
    private byte height = 0;
    private boolean isValid = false;
    private boolean finishedScan = false;
    private UUID playerID = null;
    private Player player = null;

    public FillHole(EntityType<?> p_i48580_1_, Level p_i48580_2_) {
        super(p_i48580_1_, p_i48580_2_);
        this.positions = new ArrayList<>();
        this.blocksBuilding = false;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    public FillHole(Level world, Block toPlace, BlockPos center, Player caster, int height, int radius) {
        this(EntityInit.FILL_HOLE.get(), world);
        this.setData(toPlace, center, caster, height, radius);
    }

    public void tick() {
        if (!this.level().isClientSide()) {
            if (!this.isValid) {
                this.discard();
            } else {
                if (!this.finishedScan) {
                    if (this.placeIndex < this.height) {
                        if (!this.scanLayer(this.blockPosition().offset(0, this.placeIndex++, 0))) {
                            this.positions = this.positions
                                .stream()
                                .map(bp -> bp.asLong())
                                .distinct()
                                .map(l -> BlockPos.of(l))
                                .collect(Collectors.toCollection(ArrayList::new));
                            this.finishedScan = true;
                            this.placeIndex = 0;
                        }
                    } else {
                        this.positions = this.positions
                            .stream()
                            .map(bp -> bp.asLong())
                            .distinct()
                            .map(l -> BlockPos.of(l))
                            .collect(Collectors.toCollection(ArrayList::new));
                        this.placeIndex = 0;
                        this.finishedScan = true;
                    }
                } else if (!this.tryPlaceBlock()) {
                    this.discard();
                }
            }
        }
    }

    private boolean tryPlaceBlock() {
        Player player = this.resolvePlayer();
        if (player == null) {
            return false;
        } else if (this.placeIndex >= this.positions.size()) {
            return false;
        } else {
            BlockPos placePos = this.positions.get(this.placeIndex++);
            ItemStack stack = new ItemStack(this.placeBlock);
            BlockHitResult bhr = new BlockHitResult(Vec3.atCenterOf(placePos), this.getDirection(), placePos, true);
            BlockPlaceContext ctx = new BlockPlaceContext(player, InteractionHand.OFF_HAND, stack, bhr);
            BlockState prevState = this.level().getBlockState(placePos);
            if (this.level().isUnobstructed(this)
                && prevState.canBeReplaced(ctx)
                && BlockUtils.placeBlock((ServerLevel)this.level(), placePos, Direction.DOWN, this.placeBlock.defaultBlockState(), player)
                && !player.isCreative()
                && !InventoryUtilities.removeItemFromInventory(stack, true, true, new InvWrapper(player.getInventory()))) {
                this.level().setBlock(placePos, prevState, 3);
                return false;
            } else {
                return true;
            }
        }
    }

    @Nullable
    private Player resolvePlayer() {
        if (this.playerID == null) {
            return null;
        }

        if (this.player == null) {
            this.player = this.level().getPlayerByUUID(this.playerID);
        }

        return this.player;
    }

    public void setData(Block toPlace, BlockPos center, Player caster, int height, int radius) {
        this.placeBlock = toPlace;
        this.setPos(center.getX() + 0.5F, center.getY() + 0.5F, center.getZ() + 0.5F);
        this.height = (byte)height;
        this.radius = (byte)radius;
        if (caster.getGameProfile() != null) {
            this.playerID = caster.getGameProfile().getId();
            this.player = caster;
            this.isValid = true;
        } else {
            this.isValid = false;
        }
    }

    private boolean scanLayer(BlockPos center) {
        ArrayList<BlockPos> foundPositions = new ArrayList<>();
        BlockHitResult posZ = this.level()
            .clip(
                new ClipContext(
                    Vec3.atCenterOf(center),
                    Vec3.atCenterOf(center.offset(0, 0, this.radius)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    Fluid.NONE,
                    (net.minecraft.world.entity.Entity) null
                )
            );
        BlockHitResult negZ = this.level()
            .clip(
                new ClipContext(
                    Vec3.atCenterOf(center),
                    Vec3.atCenterOf(center.offset(0, 0, -this.radius)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    Fluid.NONE,
                    (net.minecraft.world.entity.Entity) null
                )
            );
        BlockHitResult posX = this.level()
            .clip(
                new ClipContext(
                    Vec3.atCenterOf(center),
                    Vec3.atCenterOf(center.offset(this.radius, 0, 0)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    Fluid.NONE,
                    (net.minecraft.world.entity.Entity) null
                )
            );
        BlockHitResult negX = this.level()
            .clip(
                new ClipContext(
                    Vec3.atCenterOf(center),
                    Vec3.atCenterOf(center.offset(-this.radius, 0, 0)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    Fluid.NONE,
                    (net.minecraft.world.entity.Entity) null
                )
            );
        if (posZ.getType() != Type.MISS && negZ.getType() != Type.MISS || posX.getType() != Type.MISS && negX.getType() != Type.MISS) {
            int rPZ = posZ.getType() == Type.MISS ? this.radius : Math.abs(center.getZ() - posZ.getBlockPos().getZ());
            int rNZ = negZ.getType() == Type.MISS ? -this.radius : -Math.abs(center.getZ() - negZ.getBlockPos().getZ());
            int rPX = posX.getType() == Type.MISS ? this.radius : Math.abs(center.getX() - posX.getBlockPos().getX());
            int rNX = negX.getType() == Type.MISS ? -this.radius : -Math.abs(center.getX() - negX.getBlockPos().getX());
            int zLen = rPZ - rNZ;
            int xLen = rPX - rNX;
            boolean zAxis = zLen >= xLen;

            for (int i = zAxis ? rNZ : rNX; i < (zAxis ? rPZ : rPX); i++) {
                BlockPos offsetPos = center.offset(zAxis ? 0 : i, 0, zAxis ? i : 0);
                BlockPos rayEndPos = offsetPos.offset(zAxis ? this.radius : 0, 0, zAxis ? 0 : this.radius);
                BlockPos rayEndNeg = offsetPos.offset(zAxis ? -this.radius : 0, 0, zAxis ? 0 : -this.radius);
                BlockHitResult posPass = this.level()
                    .clip(
                        new ClipContext(
                            Vec3.atCenterOf(offsetPos), Vec3.atCenterOf(rayEndPos), net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, (net.minecraft.world.entity.Entity) null
                        )
                    );
                BlockHitResult negPass = this.level()
                    .clip(
                        new ClipContext(
                            Vec3.atCenterOf(offsetPos), Vec3.atCenterOf(rayEndNeg), net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, (net.minecraft.world.entity.Entity) null
                        )
                    );
                if (posPass.getType() != Type.MISS || negPass.getType() != Type.MISS) {
                    int posPassOffset = posPass.getType() == Type.MISS ? 0 : (int)Math.sqrt(offsetPos.distSqr(posPass.getBlockPos()));
                    int negPassOffset = negPass.getType() == Type.MISS ? 0 : (int)(-Math.sqrt(offsetPos.distSqr(negPass.getBlockPos())));

                    for (int o = negPassOffset + 1; o <= posPassOffset; o++) {
                        BlockPos passStepOffset = offsetPos.offset(zAxis ? o : 0, 0, zAxis ? 0 : o);
                        foundPositions.add(passStepOffset);
                    }
                }
            }

            this.positions.addAll(foundPositions);
            return true;
        } else {
            return false;
        }
    }

    protected void defineSynchedData() {
    }

    protected void readAdditionalSaveData(CompoundTag nbt) {
        if (nbt.contains("place_block")
            && nbt.contains("positions")
            && nbt.contains("place_index")
            && nbt.contains("radius")
            && nbt.contains("height")
            && nbt.contains("finished_scan")
            && nbt.contains("player_uuid")) {
            this.placeBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(nbt.getString("place_block")));
            if (this.placeBlock != null) {
                ListTag list = nbt.getList("positions", 4);
                list.forEach(l -> this.positions.add(BlockPos.of(((LongTag)l).getAsLong())));
                this.placeIndex = nbt.getInt("place_index");
                this.radius = nbt.getByte("radius");
                this.height = nbt.getByte("height");
                this.finishedScan = nbt.getBoolean("finished_scan");
                this.playerID = UUID.fromString(nbt.getString("player_uuid"));
                this.isValid = true;
            }
        }
    }

    protected void addAdditionalSaveData(CompoundTag nbt) {
        if (this.placeBlock != null || this.isValid) {
            nbt.putString("place_block", BuiltInRegistries.BLOCK.getKey(this.placeBlock).toString());
            nbt.putInt("place_index", this.placeIndex);
            nbt.putByte("height", this.height);
            nbt.putByte("radius", this.radius);
            nbt.putString("player_uuid", this.playerID.toString());
            nbt.putBoolean("finished_scan", this.finishedScan);
            ListTag positions = new ListTag();
            this.positions.forEach(bp -> positions.add(LongTag.valueOf(bp.asLong())));
            nbt.put("positions", positions);
        }
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }
}
