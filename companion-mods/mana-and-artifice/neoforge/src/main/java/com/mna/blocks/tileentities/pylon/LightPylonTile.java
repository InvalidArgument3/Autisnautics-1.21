package com.mna.blocks.tileentities.pylon;


import net.minecraft.core.HolderLookup;
import com.mna.api.blocks.tile.pylon.PylonTileBase;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.tools.RLoc;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.init.TileEntityInit;
import java.util.ArrayList;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.ticks.TickPriority;

public class LightPylonTile extends PylonTileBase {
    private static final ResourceLocation icon = RLoc.create("textures/gui/pylon/light.png");
    private static final int MAX_LIGHTS_UPDATED_PER_TICK = 100;
    private HashSet<Long> knownLightPositions = new HashSet<>();
    private ArrayList<Long> knownLightPositions_traversable = new ArrayList<>();
    private int lastKnownUpdateIndex = 0;

    public LightPylonTile(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
    }

    public LightPylonTile(BlockPos pPos, BlockState pBlockState) {
        this(TileEntityInit.LIGHT_PYLON.get(), pPos, pBlockState);
    }

    @Override
    public ResourceLocation getIcon() {
        return icon;
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, LightPylonTile tile) {
        if (tile.tick() && tile.powerUpTicks == 60) {
            tile.update_known_lights();
            tile.forAllBlocks(100, (cPos, cState) -> {
                if (cState.getBlock() == BlockInit.INVISIBLE_LIGHT_BLOCK.get()) {
                    long lPos = cPos.asLong();
                    if (tile.knownLightPositions.add(lPos)) {
                        tile.knownLightPositions_traversable.add(lPos);
                    }
                } else if (cState.isAir()) {
                    long lPos = cPos.asLong();
                    int light = level.getBrightness(LightLayer.BLOCK, cPos);
                    if (light < GeneralConfigValues.LightPylonBrightnessThreshold) {
                        level.setBlock(cPos, BlockInit.INVISIBLE_LIGHT_BLOCK.get().defaultBlockState(), 23);
                        level.scheduleTick(cPos, BlockInit.INVISIBLE_LIGHT_BLOCK.get(), 2400, TickPriority.EXTREMELY_LOW);
                        if (tile.knownLightPositions.add(lPos)) {
                            tile.knownLightPositions_traversable.add(lPos);
                        }
                    }
                }
            });
        }
    }

    private void update_known_lights() {
        for (int i = 0; i < 100; i++) {
            if (this.lastKnownUpdateIndex >= this.knownLightPositions_traversable.size()) {
                this.lastKnownUpdateIndex = 0;
                break;
            }

            long uPosL = this.knownLightPositions_traversable.get(this.lastKnownUpdateIndex++);
            BlockPos uPos = BlockPos.of(uPosL);
            if (this.level.isLoaded(uPos)) {
                BlockState uState = this.level.getBlockState(uPos);
                if (uState.getBlock() != BlockInit.INVISIBLE_LIGHT_BLOCK.get()) {
                    this.knownLightPositions.remove(uPosL);

                    while (this.knownLightPositions_traversable.remove(uPosL)) {
                    }
                } else {
                    this.level.setBlockAndUpdate(uPos, (BlockState)uState.setValue(BlockStateProperties.DELAY, 4));
                    if (!this.level.getBlockTicks().hasScheduledTick(uPos, BlockInit.INVISIBLE_LIGHT_BLOCK.get())) {
                        this.level.scheduleTick(uPos, BlockInit.INVISIBLE_LIGHT_BLOCK.get(), 1200, TickPriority.EXTREMELY_LOW);
                    }
                }
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.saveAdditional(pTag, pRegistries);
        pTag.putLongArray("positions", this.knownLightPositions.stream().mapToLong(Number::longValue).toArray());
        pTag.putInt("idx", this.lastKnownUpdateIndex);
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(pTag, pRegistries);
        if (pTag.contains("positions")) {
            this.knownLightPositions.clear();
            long[] positions = pTag.getLongArray("positions");

            for (long p : positions) {
                this.knownLightPositions.add(p);
                this.knownLightPositions_traversable.add(p);
            }
        }

        if (pTag.contains("idx")) {
            this.lastKnownUpdateIndex = pTag.getInt("idx");
        }
    }
}
