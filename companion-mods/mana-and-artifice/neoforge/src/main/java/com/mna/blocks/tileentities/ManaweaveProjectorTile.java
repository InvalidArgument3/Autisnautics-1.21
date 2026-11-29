package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.BlockInit;
import com.mna.blocks.manaweaving.ManaweaveProjectorBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.blocks.tileentities.pylon.ManaPylonTile;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.manaweaving.Manaweave;
import com.mna.events.EventDispatcher;
import com.mna.recipes.manaweaving.ManaweavingPattern;
import com.mna.recipes.manaweaving.ManaweavingPatternHelper;
import java.util.ArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;
import com.mna.port.Nbt;
import com.mna.port.capabilities.Opt;

public class ManaweaveProjectorTile extends BlockEntity {
    private static final String NBT_PATTERN_ID = "manaweave_pattern_id";
    public static final float MAX_MANA = 100.0F;
    private static final float maxStealPerSecond = 5.0F;
    private static final int RADIUS = 2;
    private static final int PYLON_RADIUS = 8;
    private int tickCount = 0;
    private float mana = 0.0F;
    private ResourceLocation __patternRLoc = null;
    private ManaweavingPattern __pattern;
    private boolean spawning = false;
    private LivingEntity activator;
    private ArrayList<BlockPos> knownPylonPositions = new ArrayList<>();
    private ArrayList<BlockPos> toRemove = new ArrayList<>();

    public ManaweaveProjectorTile(BlockPos pos, BlockState state) {
        super(TileEntityInit.MANAWEAVE_PROJECTOR.get(), pos, state);
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, ManaweaveProjectorTile tile) {
        tile.tickCount++;
        if (level.isClientSide()) {
            tile.spawnParticles();
        } else {
            tile.runLogic_server();
        }
    }

    private void spawnParticles() {
        BlockPos blockPos = this.getBlockPos();
        if ((Boolean)this.getBlockState().getValue(ManaweaveProjectorBlock.PROJECTING)) {
            this.getLevel()
                .addParticle(
                    new MAParticleType(ParticleInit.SPARKLE_VELOCITY.get()),
                    blockPos.getX() + 0.5F,
                    blockPos.getY() + 0.5F,
                    blockPos.getZ() + 0.5F,
                    -0.1F + Math.random() * 0.2F,
                    0.15F,
                    -0.1F + Math.random() * 0.2F
                );
        } else if ((Integer)this.getBlockState().getValue(ManaweaveProjectorBlock.FILL_LEVEL) != 4) {
            if (this.tickCount % 40 == 0) {
                this.scanForNearbyPylons(8);
            }

            if (this.tickCount % 2 == 0) {
                for (Player player : this.level.getEntitiesOfClass(Player.class, new AABB(this.getBlockPos()).inflate(2.0))) {
                    Vec3 pos = player.position();
                    this.getLevel()
                        .addParticle(
                            new MAParticleType(ParticleInit.SPARKLE_LERP_POINT.get()),
                            pos.x(),
                            pos.y() + 1.2F,
                            pos.z(),
                            blockPos.getX() + 0.5F,
                            blockPos.getY() + 0.5F,
                            blockPos.getZ() + 0.5F
                        );
                }

                this.toRemove.clear();

                for (BlockPos pos : this.knownPylonPositions) {
                    if (this.getLevel().isLoaded(pos)) {
                        if (this.getLevel().getBlockState(pos).getBlock() == BlockInit.PYLON_MANA.get()) {
                            this.getLevel()
                                .addParticle(
                                    new MAParticleType(ParticleInit.SPARKLE_LERP_POINT.get()),
                                    pos.getX() + 0.5F,
                                    pos.getY() + 1.2F,
                                    pos.getZ() + 0.5F,
                                    blockPos.getX() + 0.5F,
                                    blockPos.getY() + 0.5F,
                                    blockPos.getZ() + 0.5F
                                );
                        } else {
                            this.toRemove.add(pos);
                        }
                    }
                }

                this.knownPylonPositions.removeAll(this.toRemove);
            }
        }
    }

    private void runLogic_server() {
        if (!this.spawning) {
            if (this.mana < 100.0F && !this.getLevel().hasNeighborSignal(this.getBlockPos())) {
                if (this.tickCount % 40 == 0) {
                    this.scanForNearbyPylons(8);
                }

                if (this.tickCount % 2 == 0) {
                    this.getManaFromAllNearby();
                    this.getManaFromPylons();
                    this.updateBlockState();
                }
            }
        } else {
            this.mana--;
            if (this.mana <= 0.0F) {
                this.mana = 0.0F;
                if (!EventDispatcher.DispatchManaweavePatternDrawn(this.getPattern(), this.activator)) {
                    return;
                }

                BlockPos spawnPos = this.getBlockPos();
                Manaweave weave = new Manaweave(this.getLevel());
                weave.setPos(spawnPos.getX() + 0.5, spawnPos.getY() + 1, spawnPos.getZ() + 0.5);
                weave.setPattern(this.getPattern().getId());
                weave.setCaster(this.activator, InteractionHand.MAIN_HAND);
                this.getLevel().addFreshEntity(weave);
                this.activator = null;
                this.spawning = false;
                this.scanForNearbyPylons(8);
            }

            this.updateBlockState();
        }
    }

    private void updateBlockState() {
        if (!this.getLevel().isClientSide()) {
            BlockState state = this.getBlockState();
            boolean hasChange = false;
            if ((Boolean)state.getValue(ManaweaveProjectorBlock.PROJECTING) != this.spawning) {
                state = (BlockState)state.setValue(ManaweaveProjectorBlock.PROJECTING, this.spawning);
                hasChange = true;
            }

            int fillAmt = (int)Math.floor(this.mana / 100.0F * 4.0F);
            if ((Integer)state.getValue(ManaweaveProjectorBlock.FILL_LEVEL) != fillAmt) {
                state = (BlockState)state.setValue(ManaweaveProjectorBlock.FILL_LEVEL, fillAmt);
                hasChange = true;
            }

            if (hasChange) {
                this.getLevel().setBlock(this.getBlockPos(), state, 2);
                this.getLevel().updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            }
        }
    }

    public void trySpawnManaweaveEntity(Player player) {
        if (!(this.mana < 100.0F) && !this.getLevel().isClientSide() && this.getPattern() != null && !this.spawning) {
            this.activator = player;
            this.spawning = true;
            this.updateBlockState();
        }
    }

    private void getManaFromAllNearby() {
        for (Player player : this.level.getEntitiesOfClass(Player.class, new AABB(this.getBlockPos()).inflate(2.0))) {
            this.getManaFromPlayer(player);
        }
    }

    private void getManaFromPylons() {
        this.toRemove.clear();

        for (BlockPos pos : this.knownPylonPositions) {
            if (this.getLevel().isLoaded(pos)) {
                if (!(this.getLevel().getBlockState(pos).getBlock() == BlockInit.PYLON_MANA.get() && this.getLevel().getBlockEntity(pos) instanceof ManaPylonTile tile)) {
                    this.toRemove.add(pos);
                } else if (tile.isActiveAndPoweredUp()) {
                    float consumed = tile.consumePower(0.25F) * 40.0F;
                    this.mana = Math.min(this.mana + consumed, 100.0F);
                }
            }
        }

        this.knownPylonPositions.removeAll(this.toRemove);
    }

    private void scanForNearbyPylons(int radius) {
        this.knownPylonPositions.clear();

        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                for (int k = -radius; k <= radius; k++) {
                    BlockPos pos = this.getBlockPos().offset(i, j, k);
                    if (this.getLevel().isLoaded(pos) && this.level.getBlockState(pos).getBlock() == BlockInit.PYLON_MANA.get()) {
                        this.knownPylonPositions.add(pos);
                    }
                }
            }
        }
    }

    private void getManaFromPlayer(Player player) {
        float stealAmount = Math.min(100.0F - this.mana, 5.0F);
        if (stealAmount != 0.0F) {
            Opt<IPlayerMagic> magicContainer = Opt.of(PlayerMagicProvider.get(player));
            if (magicContainer.isPresent()) {
                IPlayerMagic magic = magicContainer.orElse(null);
                if (magic.getCastingResource().getAmount() < stealAmount) {
                    stealAmount = magic.getCastingResource().getAmount();
                }

                magic.getCastingResource().consume(player, stealAmount);
                this.mana += stealAmount;
            }
        }
    }

    private void lookupManaweavePattern(ResourceLocation rLoc) {
        this.__pattern = ManaweavingPatternHelper.GetManaweavingRecipe(this.getLevel(), rLoc);
    }

    public float getMana() {
        return this.mana;
    }

    public void saveAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        compound.putFloat("mana", this.mana);
        compound.putString(
            "manaweave_pattern_id",
            this.__pattern != null ? this.__pattern.getId().toString() : (this.__patternRLoc != null ? this.__patternRLoc.toString() : "")
        );
    }

    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider pRegistries) {
        if (compound.contains("mana")) {
            this.mana = compound.getFloat("mana");
        }

        if (compound.contains("manaweave_pattern_id")) {
            this.__patternRLoc = ResourceLocation.parse(compound.getString("manaweave_pattern_id"));
        }

        super.loadAdditional(compound, pRegistries);
    }

    @Nullable
    public ManaweavingPattern getPattern() {
        if (this.__pattern == null) {
            this.lookupManaweavePattern(this.__patternRLoc != null ? this.__patternRLoc : ResourceLocation.fromNamespaceAndPath("mna", "manaweave_patterns/triangle"));
        }

        return this.__pattern;
    }

    public void setPattern(ResourceLocation rLoc, @Nullable Player player) {
        if (player != null) {
            ManaweavingPattern newPattern = ManaweavingPatternHelper.GetManaweavingRecipe(this.getLevel(), rLoc);
            IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(player)).orElse(null);
            if (progression != null && newPattern != null && newPattern.getTier() > progression.getTier()) {
                player.sendSystemMessage(Component.translatable("item.mna.manaweaver_wand.low_tier"));
                return;
            }
        }

        this.__patternRLoc = rLoc;
        this.__pattern = null;
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag base = super.getUpdateTag(pRegistries);
        base.putString(
            "manaweave_pattern_id",
            this.__pattern != null ? this.__pattern.getId().toString() : (this.__patternRLoc != null ? this.__patternRLoc.toString() : "")
        );
        return base;
    }

    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        this.setPattern(ResourceLocation.parse(tag.getString("manaweave_pattern_id")), null);
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag data = pkt.getTag();
        this.setPattern(ResourceLocation.parse(data.getString("manaweave_pattern_id")), null);
    }
}
