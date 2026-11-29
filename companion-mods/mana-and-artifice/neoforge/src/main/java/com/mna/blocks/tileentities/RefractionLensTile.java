package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.MultiblockTile;
import com.mna.api.capabilities.WellspringNode;
import com.mna.api.events.GenericProgressionEvent;
import com.mna.api.events.ProgressionEventIDs;
import com.mna.api.tools.RLoc;
import com.mna.blocks.artifice.RefractionLensBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.network.ClientMessageDispatcher;
import com.mna.network.messages.to_client.ShowDidYouKnow;
import com.mna.tools.render.MultiblockRenderer;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.NeoForge;
import com.mna.port.capabilities.Opt;

public class RefractionLensTile extends MultiblockTile {
    private Affinity affinity;
    private UUID placedBy;
    private ResourceLocation placedByFaction;
    private boolean initialRequest = false;

    public RefractionLensTile(BlockEntityType<?> type, BlockPos pos, BlockState state, Affinity aff) {
        super(type, pos, state, RLoc.create("multiblock/wellspring_capture"));
        this.affinity = aff;
        this.placedBy = null;
        this.placedByFaction = null;
    }

    public RefractionLensTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        this(type, pos, state, Affinity.UNKNOWN);
    }

    public RefractionLensTile(BlockPos pos, BlockState state) {
        this(TileEntityInit.REFRACTION_LENS.get(), pos, state);
    }

    public RefractionLensTile(Affinity affinity, BlockPos pos, BlockState state) {
        this(TileEntityInit.REFRACTION_LENS.get(), pos, state, affinity);
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, RefractionLensTile tile) {
        boolean wasValid = tile.structureMatched;
        MultiblockTile.Tick(level, pos, state, tile);
        if (level.isClientSide()) {
            if (!tile.initialRequest) {
                tile.initialRequest = true;
                ClientMessageDispatcher.sendRequestWellspringNetworkSyncMessage(true);
            }
        } else if (wasValid && !tile.structureMatched) {
            tile.removePowerFromNetwork();
        } else if (!wasValid && tile.structureMatched) {
            tile.addPowerToNetwork();
        }
    }

    public void onBlockBroken() {
        if (!this.getLevel().isClientSide()) {
            this.removePowerFromNetwork();
        }
    }

    @Override
    protected BlockPos getMatchOrigin() {
        return this.getBlockPos().below(4);
    }

    @Override
    public void saveAdditional(CompoundTag nbt, HolderLookup.Provider pRegistries) {
        nbt.putString("affinity", this.affinity.name());
        if (this.placedBy != null) {
            nbt.putString("placedBy", this.placedBy.toString());
        }

        if (this.placedByFaction != null) {
            nbt.putString("placedByFaction", this.placedByFaction.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider pRegistries) {
        if (nbt.contains("affinity")) {
            this.affinity = Affinity.valueOf(nbt.getString("affinity"));
        }

        if (nbt.contains("placedByFaction")) {
            this.placedByFaction = ResourceLocation.parse(nbt.getString("placedByFaction"));
        }

        if (nbt.contains("placedBy")) {
            this.placedBy = UUID.fromString(nbt.getString("placedBy"));
        }

        super.loadAdditional(nbt, pRegistries);
    }

    private void addPowerToNetwork() {
        if (this.placedBy != null && this.level instanceof ServerLevel) {
            Player crafter = this.level.getPlayerByUUID(this.placedBy);
            if (this.placedByFaction == null) {
                if (crafter != null) {
                    crafter.sendSystemMessage(Component.translatable("gui.mna.wellspring-no-faction"));
                }
            } else {
                if (crafter != null) {
                    NeoForge.EVENT_BUS.post(new GenericProgressionEvent(crafter, ProgressionEventIDs.CAPTURE_WELLSPRING));
                    if (crafter instanceof ServerPlayer) {
                        CustomAdvancementTriggers.CAPTURE_WELLSPRING.trigger((ServerPlayer)crafter, this.affinity);
                    }
                }

                com.mna.port.capabilities.Opt.of(WorldMagicProvider.get(this.getLevel()))
                    .ifPresent(
                        m -> {
                            Optional<WellspringNode> entry = m.getWellspringRegistry().getNodeAt(this.getBlockPos());
                            entry.ifPresent(
                                n -> {
                                    if (n.getAffinity().getShiftAffinity() != this.affinity && n.getAffinity() != Affinity.UNKNOWN) {
                                        this.getLevel().setBlockAndUpdate(this.getBlockPos(), (BlockState)this.getBlockState().setValue(RefractionLensBlock.INVALID, true));
                                        ManaAndArtifice.instance.proxy.showDidYouKnow(crafter, ShowDidYouKnow.Messages.LENS_CAPTURE);
                                    } else if (!m.getWellspringRegistry()
                                        .claimNode((ServerLevel)this.getLevel(), this.placedBy, this.placedByFaction, this.getBlockPos(), this.affinity)) {
                                        this.getLevel().setBlockAndUpdate(this.getBlockPos(), (BlockState)this.getBlockState().setValue(RefractionLensBlock.INVALID, true));
                                    } else {
                                        this.getLevel().setBlockAndUpdate(this.getBlockPos(), (BlockState)this.getBlockState().setValue(RefractionLensBlock.INVALID, false));
                                    }
                                }
                            );
                            if (!entry.isPresent()) {
                                this.getLevel().setBlockAndUpdate(this.getBlockPos(), (BlockState)this.getBlockState().setValue(RefractionLensBlock.INVALID, true));
                            }
                        }
                    );
            }
        }
    }

    private void removePowerFromNetwork() {
        com.mna.port.capabilities.Opt.of(WorldMagicProvider.get(this.getLevel()))
            .ifPresent(m -> m.getWellspringRegistry().unclaimNode((ServerLevel)this.level, this.getBlockPos()));
    }

    public void setPlacedBy(Player player) {
        if (!this.getLevel().isClientSide()) {
            this.placedBy = player.getUUID();
            Opt.of(PlayerProgressionProvider.get(player)).ifPresent(p -> {
                if (p.getAlliedFaction() != null) {
                    this.placedByFaction = Registries.Factions.get().getKey(p.getAlliedFaction());
                }
            });
        }
    }

    @OnlyIn(Dist.CLIENT)
    public void setGhostMultiblock() {
        this.getDefinition().ifPresent(r -> {
            BlockPos anchorPos = this.getMatchOrigin();
            MultiblockRenderer.setMultiblock(r, Component.translatable(r.getId().toString()), false);
            MultiblockRenderer.anchorTo(anchorPos, Rotation.NONE);
        });
    }
}
