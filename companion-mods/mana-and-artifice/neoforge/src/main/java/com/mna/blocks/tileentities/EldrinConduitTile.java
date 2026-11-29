package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.EldrinCapacitorTile;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.particles.types.movers.ParticleOrbitMover;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class EldrinConduitTile extends EldrinCapacitorTile {
    public static final float CRYSTAL_OFFSET_LESSER = 1.5F;
    public static final float CRYSTAL_OFFSET = 0.75F;
    private boolean isLesser;

    public EldrinConduitTile(BlockEntityType<?> type, Affinity affinity, float capacity, boolean isLesser, BlockPos pos, BlockState state) {
        super(type, pos, state, capacity, affinity);
        this.isLesser = isLesser;
    }

    public EldrinConduitTile(Affinity affinity, float capacity, boolean isLesser, BlockPos pos, BlockState state) {
        this(TileEntityInit.ELDRIN_CONDUIT_TILE.get(), affinity, capacity, isLesser, pos, state);
    }

    public EldrinConduitTile(BlockPos pos, BlockState state) {
        this(Affinity.UNKNOWN, 1.0F, false, pos, state);
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, EldrinConduitTile tile) {
        if (level.isClientSide()) {
            switch ((Affinity)tile.getAffinities().get(0)) {
                case FIRE:
                case HELLFIRE:
                    tile.spawnFireParticles();
                    break;
                case WATER:
                case ICE:
                    tile.spawnWaterParticles();
                    break;
                case WIND:
                    tile.spawnWindParticles();
                    break;
                case EARTH:
                    tile.spawnEarthParticles();
                    break;
                case ENDER:
                    tile.spawnEnderParticles();
                    break;
                case ARCANE:
                default:
                    tile.spawnArcaneParticles();
            }

            int[] color = tile.getAffinities().get(0).getColor();

            for (int i = 0; i < 5; i++) {
                tile.getLevel()
                    .addParticle(
                        new MAParticleType(ParticleInit.LIGHT_VELOCITY.get()).setColor(color[0], color[1], color[2]),
                        tile.getBlockPos().getX() + 0.4F + Math.random() * 0.2F,
                        tile.getBlockPos().getY() + 1.4F,
                        tile.getBlockPos().getZ() + 0.4F + Math.random() * 0.2F,
                        0.0,
                        0.01,
                        0.0
                    );
            }
        } else {
            EldrinCapacitorTile.Tick(level, pos, state, tile);
        }
    }

    @Override
    public float getChargeRate() {
        return this.isLesser ? 0.05F : 2.5F;
    }

    @Override
    public float getDispersalRadius() {
        return this.isLesser ? 8.0F : 16.0F;
    }

    @Override
    public float getRateLimit() {
        return this.isLesser ? 0.05F : 2.5F;
    }

    public boolean isLesser() {
        return this.isLesser;
    }

    private void spawnFireParticles() {
        this.getLevel()
            .addParticle(
                new MAParticleType(ParticleInit.FLAME.get()),
                this.getBlockPos().getX() + 0.5F,
                this.getBlockPos().getY() + this.getCrystalOffset(),
                this.getBlockPos().getZ() + 0.5F,
                0.0,
                0.01,
                0.0
            );
    }

    private void spawnWaterParticles() {
        Vec3 center = new Vec3(this.getBlockPos().getX() + 0.5F, this.getBlockPos().getY() + this.getCrystalOffset(), this.getBlockPos().getZ() + 0.5F);
        this.getLevel()
            .addParticle(
                new MAParticleType(ParticleInit.WATER.get())
                    .setMaxAge(2)
                    .setMover(new ParticleOrbitMover(center.x, center.y, center.z, 0.25, 0.0, 0.05)),
                center.x,
                center.y,
                center.z,
                0.0,
                0.0,
                0.0
            );
    }

    private void spawnWindParticles() {
        Vec3 center = new Vec3(
            this.getBlockPos().getX() + 0.5F, this.getBlockPos().getY() + this.getCrystalOffset() - 0.2F, this.getBlockPos().getZ() + 0.5F
        );
        this.getLevel()
            .addParticle(
                new MAParticleType(ParticleInit.AIR_VELOCITY.get())
                    .setMaxAge(2)
                    .setScale(0.04F)
                    .setColor(10, 10, 10)
                    .setMover(new ParticleOrbitMover(center.x, center.y, center.z, 0.25, 0.01, 0.05)),
                center.x,
                center.y,
                center.z,
                0.0,
                0.0,
                0.0
            );
    }

    private void spawnEarthParticles() {
        Vec3 center = new Vec3(
            this.getBlockPos().getX() + 0.5F, this.getBlockPos().getY() + this.getCrystalOffset() + 0.35F, this.getBlockPos().getZ() + 0.5F
        );
        this.getLevel()
            .addParticle(new MAParticleType(ParticleInit.DUST.get()).setGravity(0.002F), center.x, center.y, center.z, 0.0, 0.0, 0.0);
    }

    private void spawnArcaneParticles() {
        this.getLevel()
            .addParticle(
                new MAParticleType(ParticleInit.ARCANE.get()).setScale(0.1F).setMaxAge(13),
                this.getBlockPos().getX() + 0.5F,
                this.getBlockPos().getY() + this.getCrystalOffset(),
                this.getBlockPos().getZ() + 0.5F,
                0.0,
                0.0,
                0.0
            );
    }

    private void spawnEnderParticles() {
        BlockPos bp = this.getBlockPos();
        float angle = (float)(this.getLevel().getGameTime() % 36L * 10L);
        Vec3 rotationOffset = new Vec3(0.25, 0.0, 0.0);
        Vec3 point = rotationOffset.yRot((float)(angle * Math.PI / 180.0));
        this.getLevel()
            .addParticle(
                new MAParticleType(ParticleInit.ENDER.get()),
                bp.getX() + 0.5F + point.x,
                bp.getY() + this.getCrystalOffset(),
                bp.getZ() + 0.5F + point.z,
                bp.getX() + 0.5F,
                bp.getY() + this.getCrystalOffset(),
                bp.getZ() + 0.5F
            );
    }

    private float getCrystalOffset() {
        return this.isLesser() ? 1.5F : 0.75F;
    }

    @Override
    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.saveAdditional(pTag, pRegistries);
        pTag.putBoolean("lesser", this.isLesser);
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);
        if (pTag.contains("lesser")) {
            this.isLesser = pTag.getBoolean("lesser");
        }
    }
}
