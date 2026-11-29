package com.mna.api.items;


import net.minecraft.world.item.Item;
import java.util.function.Function;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public class OffsetPlacerItem extends TieredBlockItem {
    Function<BlockPlaceContext, BlockPlaceContext> adjuster;

    public OffsetPlacerItem(Block forBlock, Properties properties, Function<BlockPlaceContext, BlockPlaceContext> adjuster) {
        super(forBlock, properties);
        this.adjuster = adjuster;
    }

    public InteractionResult place(BlockPlaceContext context) {
        return this.adjuster != null ? super.place(this.adjuster.apply(context)) : super.place(context);
    }
}
