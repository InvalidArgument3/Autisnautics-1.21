package com.mna.blocks.tileentities.wizard_lab;

import com.mna.api.sound.SFX;
import com.mna.blocks.artifice.FumeBellowsBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController.SoundKeyframeHandler;
import software.bernie.geckolib.animation.keyframe.event.SoundKeyframeEvent;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FumeBellowsTile extends BlockEntity implements GeoBlockEntity, SoundKeyframeHandler<FumeBellowsTile> {
    protected static final RawAnimation BELLOW = RawAnimation.begin().thenLoop("animation.fume_filter_bellows.bellow");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public FumeBellowsTile(BlockPos pPos, BlockState pBlockState) {
        super(TileEntityInit.FUME_BELLOWS.get(), pPos, pBlockState);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        AnimationController<FumeBellowsTile> controller = new AnimationController<>(this, this::animationControl);
        controller.setSoundKeyframeHandler(this);
        controllers.add(controller);
    }

    protected <E extends FumeBellowsTile> PlayState animationControl(AnimationState<E> state) {
        return this.isModifiedFumeActive() ? state.setAndContinue(BELLOW) : PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public boolean isModifiedFumeActive() {
        BlockState state = this.getBlockState();
        BlockPos pos = this.getBlockPos();
        Direction dir = (Direction)state.getValue(HorizontalDirectionalBlock.FACING);
        if ((Boolean)state.getValue(FumeBellowsBlock.FUME_RIGHT)) {
            BlockPos rightOffset = pos.offset(dir.getClockWise().getNormal());
            BlockEntity rightEntity = this.level.getBlockEntity(rightOffset);
            if (rightEntity != null && rightEntity instanceof EldrinFumeTile fume) {
                return fume.isActive();
            }
        } else if ((Boolean)state.getValue(FumeBellowsBlock.FUME_LEFT)) {
            BlockPos leftOffset = pos.offset(dir.getCounterClockWise().getNormal());
            BlockEntity leftEntity = this.level.getBlockEntity(leftOffset);
            if (leftEntity != null && leftEntity instanceof EldrinFumeTile fume) {
                return fume.isActive();
            }
        }

        return false;
    }

    @Override
    public void handle(SoundKeyframeEvent<FumeBellowsTile> event) {
        if (event.getKeyframeData().getSound().equals("bellow")) {
            BlockPos pos = this.getBlockPos();
            double d0 = pos.getX() + 0.5;
            double d1 = pos.getY();
            double d2 = pos.getZ() + 0.5;
            this.level.playLocalSound(d0, d1, d2, SFX.Block.FUME_BELLOWS, SoundSource.BLOCKS, 0.25F, 1.0F, false);
        }
    }
}
