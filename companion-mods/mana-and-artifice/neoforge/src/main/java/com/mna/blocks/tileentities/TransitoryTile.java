package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.ManaAndArtifice;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.sorcery.TransitoryTileBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.mna.port.Nbt;

public class TransitoryTile extends BlockEntity {
    private float topFaceAlpha = 0.0F;
    private boolean wasSteppedOn = false;
    private byte neighborMatrix = 0;
    private int age = 0;
    private int color = -1;

    public TransitoryTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public TransitoryTile(BlockPos pos, BlockState state) {
        super(TileEntityInit.TRANSITORY_TILE.get(), pos, state);
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, TransitoryTile tile) {
        tile.age++;
        if (tile.getLevel().isClientSide()) {
            if (tile.getLevel().getEntitiesOfClass(Entity.class, new AABB(tile.worldPosition.above())).size() > 0) {
                tile.topFaceAlpha = 1.0F;
            } else {
                tile.topFaceAlpha -= 0.05F;
            }

            if (!tile.wasSteppedOn && tile.topFaceAlpha > 0.0F) {
                tile.particleBurst();
            }

            tile.wasSteppedOn = tile.topFaceAlpha > 0.0F;

            for (Direction d : Direction.values()) {
                if (!tile.hasNeighborOnSide(d)) {
                    tile.SpawnParticlesForFace(pos, d);
                }
            }
        } else if (tile.age > (Integer)tile.getBlockState().getValue(TransitoryTileBlock.DURATION) * 20) {
            tile.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private void SpawnParticlesForFace(BlockPos pos, Direction face) {
        if (!ManaAndArtifice.instance.proxy.isGamePaused()) {
            Vec3 offset = null;
            RandomSource rand = this.level.random;
            switch (face) {
                case DOWN:
                    if (rand.nextBoolean()) {
                        if (!this.hasNeighborOnSide(Direction.EAST) && !this.hasNeighborOnSide(Direction.WEST)) {
                            offset = new Vec3(rand.nextBoolean() ? 1.0 : 0.0, 0.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.EAST)) {
                            offset = new Vec3(1.0, 0.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.WEST)) {
                            offset = new Vec3(0.0, 0.0, rand.nextDouble());
                        }
                    } else if (!this.hasNeighborOnSide(Direction.NORTH) && !this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(rand.nextDouble(), 0.0, rand.nextBoolean() ? 1.0 : 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.NORTH)) {
                        offset = new Vec3(rand.nextDouble(), 0.0, 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(rand.nextDouble(), 0.0, 1.0);
                    }
                    break;
                case EAST:
                    if (rand.nextBoolean()) {
                        if (!this.hasNeighborOnSide(Direction.UP) && !this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(1.0, rand.nextBoolean() ? 1.0 : 0.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.UP)) {
                            offset = new Vec3(1.0, 1.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(1.0, 0.0, rand.nextDouble());
                        }
                    } else if (!this.hasNeighborOnSide(Direction.NORTH) && !this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(1.0, rand.nextDouble(), rand.nextBoolean() ? 1.0 : 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.NORTH)) {
                        offset = new Vec3(1.0, rand.nextDouble(), 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(1.0, rand.nextDouble(), 1.0);
                    }
                    break;
                case WEST:
                    if (rand.nextBoolean()) {
                        if (!this.hasNeighborOnSide(Direction.UP) && !this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(0.0, rand.nextBoolean() ? 1.0 : 0.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.UP)) {
                            offset = new Vec3(0.0, 1.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(0.0, 0.0, rand.nextDouble());
                        }
                    } else if (!this.hasNeighborOnSide(Direction.NORTH) && !this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(0.0, rand.nextDouble(), rand.nextBoolean() ? 1.0 : 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.NORTH)) {
                        offset = new Vec3(0.0, rand.nextDouble(), 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(0.0, rand.nextDouble(), 1.0);
                    }
                    break;
                case NORTH:
                    if (rand.nextBoolean()) {
                        if (!this.hasNeighborOnSide(Direction.UP) && !this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(rand.nextDouble(), rand.nextBoolean() ? 1.0 : 0.0, 0.0);
                        } else if (!this.hasNeighborOnSide(Direction.UP)) {
                            offset = new Vec3(rand.nextDouble(), 1.0, 0.0);
                        } else if (!this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(rand.nextDouble(), 0.0, 0.0);
                        }
                    } else if (!this.hasNeighborOnSide(Direction.EAST) && !this.hasNeighborOnSide(Direction.WEST)) {
                        offset = new Vec3(rand.nextBoolean() ? 1.0 : 0.0, rand.nextDouble(), 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.EAST)) {
                        offset = new Vec3(1.0, rand.nextDouble(), 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.WEST)) {
                        offset = new Vec3(0.0, rand.nextDouble(), 0.0);
                    }
                    break;
                case SOUTH:
                    if (rand.nextBoolean()) {
                        if (!this.hasNeighborOnSide(Direction.UP) && !this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(rand.nextDouble(), rand.nextBoolean() ? 1.0 : 0.0, 1.0);
                        } else if (!this.hasNeighborOnSide(Direction.UP)) {
                            offset = new Vec3(rand.nextDouble(), 1.0, 1.0);
                        } else if (!this.hasNeighborOnSide(Direction.DOWN)) {
                            offset = new Vec3(rand.nextDouble(), 0.0, 1.0);
                        }
                    } else if (!this.hasNeighborOnSide(Direction.EAST) && !this.hasNeighborOnSide(Direction.WEST)) {
                        offset = new Vec3(rand.nextBoolean() ? 1.0 : 0.0, rand.nextDouble(), 1.0);
                    } else if (!this.hasNeighborOnSide(Direction.EAST)) {
                        offset = new Vec3(1.0, rand.nextDouble(), 1.0);
                    } else if (!this.hasNeighborOnSide(Direction.WEST)) {
                        offset = new Vec3(0.0, rand.nextDouble(), 1.0);
                    }
                    break;
                case UP:
                    if (rand.nextBoolean()) {
                        if (!this.hasNeighborOnSide(Direction.EAST) && !this.hasNeighborOnSide(Direction.WEST)) {
                            offset = new Vec3(rand.nextBoolean() ? 1.0 : 0.0, 1.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.EAST)) {
                            offset = new Vec3(1.0, 1.0, rand.nextDouble());
                        } else if (!this.hasNeighborOnSide(Direction.WEST)) {
                            offset = new Vec3(0.0, 1.0, rand.nextDouble());
                        }
                    } else if (!this.hasNeighborOnSide(Direction.NORTH) && !this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(rand.nextDouble(), 1.0, rand.nextBoolean() ? 1.0 : 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.NORTH)) {
                        offset = new Vec3(rand.nextDouble(), 1.0, 0.0);
                    } else if (!this.hasNeighborOnSide(Direction.SOUTH)) {
                        offset = new Vec3(rand.nextDouble(), 1.0, 1.0);
                    }
            }

            if (offset != null) {
                MAParticleType pfx = new MAParticleType(ParticleInit.ARCANE_MAGELIGHT.get());
                if (this.color != -1) {
                    pfx.setColor(ARGB32.red(this.color), ARGB32.green(this.color), ARGB32.blue(this.color));
                }

                this.getLevel()
                    .addParticle(pfx, pos.getX() + offset.x, pos.getY() + offset.y, pos.getZ() + offset.z, 0.0, 0.0, 0.0);
            }
        }
    }

    public void setNeighborOnSide(Direction side) {
        if (side != null) {
            this.neighborMatrix = (byte)(this.neighborMatrix | 1 << side.ordinal());
            if (!this.getLevel().isClientSide()) {
                this.getLevel().sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            }
        }
    }

    public void clearNeighborOnSide(Direction side) {
        if (side != null) {
            this.neighborMatrix = (byte)(this.neighborMatrix & ~(1 << side.ordinal()));
            if (!this.getLevel().isClientSide()) {
                this.getLevel().sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            }
        }
    }

    public boolean hasNeighborOnSide(Direction side) {
        if (side == null) {
            return false;
        }

        byte value = (byte)(1 << side.ordinal());
        return (this.neighborMatrix & value) != 0;
    }

    public float topFaceAlpha() {
        return this.topFaceAlpha;
    }

    public void saveAdditional(CompoundTag data, HolderLookup.Provider pRegistries) {
        data.putByte("neighbors", this.neighborMatrix);
        data.putInt("color", this.color);
    }

    protected void loadAdditional(CompoundTag data, HolderLookup.Provider pRegistries) {
        super.loadAdditional(data, pRegistries);
        if (data.contains("neighbors")) {
            this.neighborMatrix = data.getByte("neighbors");
        }

        if (data.contains("color")) {
            this.color = data.getInt("color");
        }
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, pRegistries);
        return tag;
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag data = pkt.getTag();
        if (data.contains("neighbors")) {
            this.neighborMatrix = data.getByte("neighbors");
        }

        if (data.contains("color")) {
            this.color = data.getInt("color");
        }
    }

    private void particleBurst() {
        float velocityMod = 0.2F;

        for (int i = 0; i < 5; i++) {
            MAParticleType pfx = new MAParticleType(ParticleInit.BLUE_SPARKLE_GRAVITY.get());
            if (this.color != -1) {
                pfx.setColor(ARGB32.red(this.color), ARGB32.green(this.color), ARGB32.blue(this.color));
            }

            this.getLevel()
                .addParticle(
                    pfx,
                    this.worldPosition.getX() + Math.random(),
                    this.worldPosition.getY() + Math.random(),
                    this.worldPosition.getZ() + Math.random(),
                    (Math.random() - 0.5) * velocityMod,
                    Math.random() * velocityMod,
                    (Math.random() - 0.5) * velocityMod
                );
        }
    }

    public void setColor(int color) {
        this.color = color;
        if (!this.getLevel().isClientSide()) {
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }
}
