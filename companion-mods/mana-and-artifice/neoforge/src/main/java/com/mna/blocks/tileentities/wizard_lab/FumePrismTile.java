package com.mna.blocks.tileentities.wizard_lab;

import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FumePrismTile extends BlockEntity implements GeoBlockEntity {
    protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.fume_prism.idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public FumePrismTile(BlockPos pPos, BlockState pBlockState) {
        super(TileEntityInit.FUME_PRISM.get(), pPos, pBlockState);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        AnimationController<FumePrismTile> controller = new AnimationController<>(this, this::animationControl);
        controllers.add(controller);
    }

    protected <E extends FumePrismTile> PlayState animationControl(AnimationState<E> state) {
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
