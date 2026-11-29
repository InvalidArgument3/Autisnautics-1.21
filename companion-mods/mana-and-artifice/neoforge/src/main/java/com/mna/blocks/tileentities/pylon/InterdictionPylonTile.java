package com.mna.blocks.tileentities.pylon;


import net.minecraft.core.HolderLookup;
import com.mna.api.blocks.tile.pylon.PylonTileBase;
import com.mna.api.tools.RLoc;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.capabilities.worlddata.InterdictionData;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import com.mna.port.capabilities.Opt;

public class InterdictionPylonTile extends PylonTileBase {
    private static final ResourceLocation icon_in = RLoc.create("textures/gui/pylon/interdiction_in.png");
    private static final ResourceLocation icon_out = RLoc.create("textures/gui/pylon/interdiction_out.png");
    private boolean in = true;

    public InterdictionPylonTile(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
        this.color = new int[]{56, 6, 92};
    }

    public InterdictionPylonTile(BlockPos pPos, BlockState pBlockState) {
        this(TileEntityInit.INTERDICTION_PYLON.get(), pPos, pBlockState);
    }

    public InterdictionPylonTile setDirection(boolean in) {
        this.in = in;
        return this;
    }

    @Override
    public ResourceLocation getIcon() {
        return this.in ? icon_in : icon_out;
    }

    @Override
    public String getFactionCheckboxTooltip() {
        return "gui.mna.pylon.faction_included";
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, InterdictionPylonTile tile) {
        if (!level.isClientSide()) {
            int prevTicks = tile.powerUpTicks;
            if (tile.tick() && tile.powerUpTicks == 60) {
                if (prevTicks < tile.powerUpTicks) {
                    tile.UpdateInterdiction(pos, tile.getBounds());
                }
            } else if (prevTicks == 60 && tile.powerUpTicks < 60) {
                tile.RemoveInterdiction(pos);
            }
        } else {
            tile.tick();
        }
    }

    @Override
    protected void onBoundsChanged() {
        this.UpdateInterdiction(this.getBlockPos(), this.getBounds());
    }

    @Override
    protected void onFactionOnlyChanged() {
        this.UpdateInterdiction(this.getBlockPos(), this.getBounds());
    }

    @Override
    public void setMapMakerMode() {
        super.setMapMakerMode();
        this.UpdateInterdiction(this.getBlockPos(), this.getBounds());
    }

    private void UpdateInterdiction(BlockPos tePos, AABB area) {
        if (!this.level.isClientSide()) {
            com.mna.port.capabilities.Opt.of(WorldMagicProvider.get(this.level))
                .ifPresent(magic -> magic.addInterdictionZone(tePos, new InterdictionData(this.getOwnershipData(), area, this.in, this.isFactionOnly())));
        }
    }

    public void RemoveInterdiction(BlockPos tePos) {
        if (!this.level.isClientSide()) {
            Opt.of(WorldMagicProvider.get(this.level)).ifPresent(magic -> magic.removeInterdictionZone(tePos));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag base = super.getUpdateTag(pRegistries);
        base.putBoolean("in", this.in);
        return base;
    }

    
    public void handleUpdateTag(net.minecraft.core.HolderLookup.Provider registries, CompoundTag tag) {
        this.in = tag.getBoolean("in");
    }

    @Override
    public void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.saveAdditional(pTag, pRegistries);
        pTag.putBoolean("in", this.in);
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);
        this.in = pTag.getBoolean("in");
    }
}
