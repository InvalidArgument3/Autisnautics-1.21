package com.mna.blocks.artifice;

import com.mna.api.blocks.WaterloggableBlock;
import com.mna.api.blocks.interfaces.ITranslucentBlock;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.OcculusTile;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.gui.containers.providers.NamedOcculus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class OcculusBlock extends WaterloggableBlock implements ITranslucentBlock, EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(TableBlock.STANDALONE, Block.box(4.0, 16.0, 4.0, 12.0, 18.0, 12.0));

    public OcculusBlock() {
        super(Properties.of().pushReaction(PushReaction.BLOCK).noOcclusion().strength(3.0F).isSuffocating(BlockInit.NEVER), false);
    }

    public InteractionResult use(BlockState state, Level worldIn, BlockPos pos, Player player, InteractionHand handIn, BlockHitResult hit) {
        if (worldIn.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        IPlayerMagic magic = Opt.of(PlayerMagicProvider.get(player)).orElse(null);
        if (magic != null && magic.isMagicUnlocked()) {
            player.openMenu(new NamedOcculus());
        } else {
            player.sendSystemMessage(Component.translatable("block.mna.occulus.confusion"));
        }

        return InteractionResult.SUCCESS;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OcculusTile(pos, state);
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return SHAPE;
    }
}
