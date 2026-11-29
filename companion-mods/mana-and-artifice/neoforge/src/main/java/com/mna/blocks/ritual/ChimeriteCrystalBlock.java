package com.mna.blocks.ritual;

import com.mna.api.blocks.ISpellInteractibleBlock;
import com.mna.api.blocks.interfaces.ITranslucentBlock;
import com.mna.api.spells.base.IModifiedSpellPart;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.collections.Components;
import com.mna.api.spells.parts.SpellEffect;
import com.mna.blocks.FacingBlock;
import com.mna.entities.sorcery.AffinityIcon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChimeriteCrystalBlock extends FacingBlock implements ISpellInteractibleBlock<ChimeriteCrystalBlock>, ITranslucentBlock {
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);

    public ChimeriteCrystalBlock() {
        super(Properties.of().noOcclusion().strength(2.0F));
    }

    @Override
    public boolean onHitBySpell(Level world, BlockPos pos, ISpellDefinition spell) {
        for (IModifiedSpellPart<SpellEffect> c : spell.getComponents()) {
            if (c.getPart() == Components.BREAK) {
                return false;
            }
        }

        if (!world.isClientSide) {
            Vec3 entityPos = this.getPositionBasedOnState(world, pos);
            BlockPos search = BlockPos.containing(entityPos);
            world.getEntitiesOfClass(AffinityIcon.class, new AABB(search)).stream().forEach(e -> e.remove(RemovalReason.DISCARDED));
            AffinityIcon efi = new AffinityIcon(world);
            efi.setAffinity(spell.getHighestAffinity());
            efi.setPos(entityPos.x, entityPos.y, entityPos.z);
            world.addFreshEntity(efi);
        }

        return true;
    }

    @Override
    public BlockState playerWillDestroy(Level worldIn, BlockPos pos, BlockState state, Player player) {
        BlockState res = super.playerWillDestroy(worldIn, pos, state, player);
        this.removeEntities(worldIn, pos);
        return res;
    }

    public void onBlockExploded(BlockState state, Level world, BlockPos pos, Explosion explosion) {
        super.onBlockExploded(state, world, pos, explosion);
        this.removeEntities(world, pos);
    }

    private void removeEntities(Level world, BlockPos pos) {
        if (!world.isClientSide) {
            Vec3 entityPos = this.getPositionBasedOnState(world, pos);
            BlockPos search = BlockPos.containing(entityPos);
            world.getEntitiesOfClass(AffinityIcon.class, new AABB(search)).stream().forEach(e -> e.remove(RemovalReason.DISCARDED));
        }
    }

    private Vec3 getPositionBasedOnState(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        Vec3 basePos = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (state.hasProperty(SURFACE_TYPE) && state.hasProperty(FACING)) {
            int surfType = (Integer)state.getValue(SURFACE_TYPE);
            if (surfType == 1) {
                return basePos.add(0.0, 1.0, 0.0);
            }

            if (surfType == 2) {
                return basePos.add(0.0, -1.0, 0.0);
            }

            Direction facing = (Direction)state.getValue(FACING);
            return basePos.add(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        } else {
            return basePos;
        }
    }

    public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {
        return 15;
    }

    public VoxelShape getShape(BlockState p_60555_, BlockGetter p_60556_, BlockPos p_60557_, CollisionContext p_60558_) {
        return SHAPE;
    }
}
