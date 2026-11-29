package com.mna.blocks.decoration;

import com.mna.api.blocks.interfaces.ITranslucentBlock;
import com.mna.blocks.BlockInit;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

public class StainedRunicGlassPaneBlock extends StainedGlassPaneBlock implements ITranslucentBlock {
    public StainedRunicGlassPaneBlock(DyeColor pDyeColor) {
        super(
            pDyeColor,
            Properties.of()
                .instrument(NoteBlockInstrument.HAT)
                .strength(0.3F)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .isValidSpawn((state, lel, pos, type) -> false)
                .isRedstoneConductor(BlockInit.NEVER)
                .isSuffocating(BlockInit.NEVER)
                .isViewBlocking(BlockInit.NEVER)
                .lightLevel(s -> 15)
        );
    }
}
