package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.PlayerOwnershipRecord;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.artifice.EldrinMatrixBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.particles.types.movers.ParticleSphereOrbitMover;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;

public class EldrinMatrixTile extends BlockEntity {
    protected PlayerOwnershipRecord placedBy = PlayerOwnershipRecord.of((CompoundTag)null);
    private static final float GENERATION_RATE_PER_TICK = 0.005F;
    private static final float DIMINISHING_RETURNS_RATE = 0.5F;

    public EldrinMatrixTile(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
    }

    public EldrinMatrixTile(BlockPos pPos, BlockState pBlockState) {
        this(TileEntityInit.ELDRIN_MATRIX.get(), pPos, pBlockState);
    }

    public Affinity getGeneratingAffinity() {
        return this.getBlockState().getBlock() instanceof EldrinMatrixBlock emb ? emb.getGeneratingAffinity() : Affinity.UNKNOWN;
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, EldrinMatrixTile tile) {
        Affinity aff = tile.getGeneratingAffinity();
        if (aff != Affinity.UNKNOWN) {
            if (level.isClientSide()) {
                long ticks = level.getGameTime();
                MAParticleType particle = null;

                particle = switch (aff.getShiftAffinity()) {
                    case ENDER -> new MAParticleType(ParticleInit.ENDER.get());
                    case EARTH -> new MAParticleType(ParticleInit.DUST.get());
                    case WATER -> new MAParticleType(ParticleInit.FROST.get()).setColor(Affinity.WATER);
                    case FIRE -> new MAParticleType(ParticleInit.FLAME.get());
                    case WIND -> new MAParticleType(ParticleInit.AIR_VELOCITY.get()).setColor(30, 30, 30);
                    default -> new MAParticleType(ParticleInit.ARCANE.get());
                };
                Vec3 pPos = Vec3.atCenterOf(pos);
                level.addParticle(
                    particle.setMaxAge(200)
                        .setMover(new ParticleSphereOrbitMover(pPos.x, pPos.y, pPos.z, 0.05F, (180.0 / Math.PI) * (ticks % 360L), 0.1F)),
                    pPos.x,
                    pPos.y,
                    pPos.z,
                    0.0,
                    0.0,
                    0.0
                );
                level.addParticle(
                    new MAParticleType(ParticleInit.ENCHANT.get())
                        .setMaxAge(200)
                        .setScale(0.01F)
                        .setMover(new ParticleSphereOrbitMover(pPos.x, pPos.y, pPos.z, 0.1F, (180.0 / Math.PI) * (ticks % 360L), 0.15F)),
                    pPos.x,
                    pPos.y,
                    pPos.z,
                    0.0,
                    0.0,
                    0.0
                );
            } else {
                UUID placedBy = tile.getPlacedBy();
                if (placedBy == null) {
                    return;
                }

                Opt.of(WorldMagicProvider.get(level))
                    .ifPresent(m -> m.getWellspringRegistry().insertPowerDiminishing(placedBy, level, aff, 0.005F, 0.5F));
            }
        }
    }

    public void setPlacedBy(Player player) {
        this.placedBy = PlayerOwnershipRecord.of(player);
    }

    public UUID getPlacedBy() {
        return this.placedBy.getPlayerProfileID();
    }

    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.saveAdditional(pTag, pRegistries);
        pTag.put("owner", this.placedBy.save(this.getLevel()));
    }

    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);
        if (pTag.contains("owner")) {
            this.placedBy = PlayerOwnershipRecord.of(pTag.getCompound("owner"));
        }
    }
}
