package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.blocks.tile.IMultiblockDefinition;
import com.mna.api.blocks.tile.MultiblockTile;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.faction.IFaction;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.effects.EffectInit;
import com.mna.factions.Factions;
import com.mna.recipes.multiblock.MultiblockDefinition;
import com.mna.tools.render.MultiblockRenderer;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import com.mna.port.Nbt;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;

public class SanctumTile extends MultiblockTile {
    private IFaction alignedFaction;

    public SanctumTile(BlockPos pos, BlockState state) {
        super(TileEntityInit.CIRCLE_OF_POWER.get(), pos, state, null);
    }

    public void setFaction(IFaction faction) {
        this.alignedFaction = faction;
    }

    public boolean hasFaction() {
        return this.alignedFaction != null;
    }

    @Override
    protected Optional<IMultiblockDefinition> getDefinition() {
        ResourceLocation recipeId = this.alignedFaction.getSanctumStructure();
        if (this.hasFaction() && recipeId != null) {
            if (this._cachedMultiblockRecipe == null) {
                this.getLevel().getRecipeManager().byKey(recipeId).ifPresent(r -> {
                    if (r.value() instanceof MultiblockDefinition md) {
                        this._cachedMultiblockRecipe = md;
                    }
                });
            }

            return Optional.ofNullable(this._cachedMultiblockRecipe);
        } else {
            return Optional.empty();
        }
    }

    public static void ServerTick(Level level, BlockPos pos, BlockState state, SanctumTile tile) {
        MultiblockTile.Tick(level, pos, state, tile);
        if (!tile.getLevel().isClientSide() && tile.structureMatched && tile.getLevel().getGameTime() % 300L == 0L) {
            tile.getDefinition()
                .ifPresent(
                    r -> {
                        if (tile.alignedFaction != null) {
                            float sanctumScale = 32.0F;
                            int hX = (int)((Math.ceil(r.getSize().getX() / 2.0F) + 1.0) * sanctumScale);
                            int hZ = (int)((Math.ceil(r.getSize().getZ() / 2.0F) + 1.0) * sanctumScale);
                            AABB bb = new AABB(pos).expandTowards(hZ, (r.getSize().getY() + 1) * sanctumScale, hZ).expandTowards(-hX, 0.0, -hZ);
                            List<LivingEntity> entities = tile.getLevel().getEntitiesOfClass(LivingEntity.class, bb);
                            if (entities.size() > 0) {
                                entities.forEach(
                                    entity -> {
                                        if (entity instanceof Player) {
                                            Opt.of(PlayerProgressionProvider.get(entity))
                                                .ifPresent(
                                                    pr -> {
                                                        if (pr.getAlliedFaction() == null
                                                            || pr.getAlliedFaction() != tile.alignedFaction
                                                                && !pr.getAlliedFaction().isAlliedTo(tile.alignedFaction)) {
                                                            tile.setSacrifice(entity);
                                                        } else {
                                                            entity.addEffect(new MobEffectInstance(Effects.holder(EffectInit.CIRCLE_OF_POWER.get()), 600));
                                                        }
                                                    }
                                                );
                                        } else {
                                            tile.setSacrifice(entity);
                                        }
                                    }
                                );
                            }
                        }
                    }
                );
        }
    }

    @Override
    protected boolean advancementSelector(LivingEntity candidate) {
        if (this.alignedFaction == null) {
            return false;
        }

        if (!(candidate instanceof ServerPlayer)) {
            return false;
        }

        IPlayerProgression progression = Opt.of(PlayerProgressionProvider.get(candidate)).orElse(null);
        return progression == null ? false : progression.getAlliedFaction() == this.alignedFaction;
    }

    private void setSacrifice(LivingEntity entity) {
        if (this.alignedFaction != null) {
            float sacrificeDistance = 9.0F;
            if ((this.alignedFaction == Factions.UNDEAD || this.alignedFaction.isAlliedTo(Factions.UNDEAD))
                && entity.blockPosition().distSqr(this.getBlockPos()) <= sacrificeDistance) {
                entity.addEffect(new MobEffectInstance(Effects.holder(EffectInit.SOUL_VULNERABILITY.get()), 100, 0, true, true));
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    public void setGhostMultiblock() {
        this.getDefinition().ifPresent(r -> {
            BlockPos anchorPos = this.worldPosition.above();
            MultiblockRenderer.setMultiblock(r, Component.translatable(r.getId().toString()), false);
            MultiblockRenderer.anchorTo(anchorPos, Rotation.NONE);
        });
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag data = super.getUpdateTag(pRegistries);
        this.writeFactionToNBT(data);
        return data;
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag nbt = pkt.getTag();
        this.readFactionFromNBT(nbt);
    }

    @Override
    public void saveAdditional(CompoundTag data, HolderLookup.Provider pRegistries) {
        this.writeFactionToNBT(data);
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider pRegistries) {
        super.loadAdditional(nbt, pRegistries);
        this.readFactionFromNBT(nbt);
    }

    private void writeFactionToNBT(CompoundTag nbt) {
        if (this.alignedFaction != null) {
            nbt.putString("faction", Registries.Factions.get().getKey(this.alignedFaction).toString());
        }
    }

    private void readFactionFromNBT(CompoundTag nbt) {
        if (nbt.contains("faction")) {
            try {
                this.alignedFaction = Registries.Factions.get().getValue(ResourceLocation.parse(nbt.getString("faction")));
            } catch (Exception ex) {
                ManaAndArtifice.LOGGER.error("Error parsing aligned faction on Circle of Power, setting to NONE.");
                ManaAndArtifice.LOGGER.error(ex);
                this.alignedFaction = null;
            }
        }
    }

    @Override
    protected BlockPos getMatchOrigin() {
        return this.getBlockPos().above();
    }
}
