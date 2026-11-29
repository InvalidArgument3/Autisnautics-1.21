package com.mna.items.artifice;


import net.minecraft.world.item.Item;
import com.mna.port.FluidItemProvider;
import com.mna.api.items.TieredBlockItem;
import com.mna.api.spells.targeting.SpellTargetHelper;
import com.mna.blocks.artifice.FluidJugBlock;
import com.mna.items.renderers.fluid_jugs.FluidJugItemRenderer;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import com.mna.port.capabilities.Opt;
import com.mna.port.NonNullLazy;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import net.neoforged.neoforge.common.NeoForgeMod;

public class FluidJug extends TieredBlockItem implements FluidItemProvider {
    public static final int CAPACITY = 16000;

    public FluidJug(FluidJugBlock forBlock) {
        super(forBlock, new Properties().stacksTo(1));
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new FluidJugItemRenderer(
                        Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                        Minecraft.getInstance().getEntityModels(),
                        FluidJug.this.isInfinite() ? FluidJugItemRenderer.jug_artifact : FluidJugItemRenderer.jug_base
                    )
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }

    @Override
    public IFluidHandlerItem getFluidHandler(ItemStack stack) {
        return new FluidHandlerItemStack(com.mna.ManaAndArtifice.FLUID_CONTENT, stack, 16000);
    }

    public IFluidHandlerItem getFluidHandler(ItemStack stack, @Nullable CompoundTag nbt) {
        return getFluidHandler(stack);
    }

    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, world, tooltip, flag);
        FluidStack fluidStack = this.getFluidTagData(stack);
        if (!fluidStack.isEmpty()) {
            int mb = fluidStack.getAmount();
            Component name = fluidStack.getDisplayName();
            tooltip.add(Component.translatable("block.mna.fluid_jug.contents", new Object[]{mb, name}));
        }
    }

    public FluidStack getFluidTagData(ItemStack stack) {
        Optional<FluidStack> contained = FluidUtil.getFluidContained(stack);
        return contained.isPresent() && !contained.get().isEmpty() ? contained.get() : FluidStack.EMPTY;
    }

    public boolean isInfinite() {
        return ((FluidJugBlock)this.getBlock()).is_infinite();
    }

    public InteractionResult useOn(UseOnContext context) {
        return context.getPlayer().isCrouching() ? super.useOn(context) : InteractionResult.PASS;
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        FluidStack flStack = this.getFluidTagData(itemstack);
        BlockHitResult rayTraceResult = getPlayerPOVHitResult(world, player, Fluid.SOURCE_ONLY);
        EntityHitResult cowHit = SpellTargetHelper.rayTraceEntities(
            world,
            player,
            player.getEyePosition(),
            player.getEyePosition().add(player.getForward().scale(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE))),
            player.getBoundingBox().inflate(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE)),
            e -> e instanceof Cow && e.isAlive()
        );
        if (cowHit != null) {
            FluidStack insertStack = new FluidStack(NeoForgeMod.MILK.get(), 1000);
            if (!flStack.getFluid().isSame(NeoForgeMod.MILK.get()) && !flStack.isEmpty()) {
                return InteractionResultHolder.fail(itemstack);
            }

            java.util.Optional<IFluidHandlerItem> handler = FluidUtil.getFluidHandler(itemstack);
            if (handler.isPresent()) {
                IFluidHandlerItem handlerResolved = handler.get();
                handlerResolved.fill(insertStack, FluidAction.EXECUTE);
            }

            return InteractionResultHolder.sidedSuccess(itemstack, world.isClientSide);
        } else {
            if (rayTraceResult.getType() == Type.MISS) {
                return InteractionResultHolder.pass(itemstack);
            }

            BlockPos blockpos = rayTraceResult.getBlockPos();
            Direction direction = rayTraceResult.getDirection();
            BlockPos offsetPos = blockpos.relative(direction);
            if (world.mayInteract(player, blockpos) && player.mayUseItemAt(offsetPos, direction, itemstack)) {
                FluidState worldFluid = world.getFluidState(blockpos);
                if (!worldFluid.isEmpty()
                    && (flStack.isEmpty() || worldFluid.is(flStack.getFluid()))
                    && (this.isInfinite() || flStack.getAmount() < 16000)) {
                    return this.pickupFluid(world, blockpos, itemstack, player, direction);
                }

                if (worldFluid.isEmpty() && !flStack.isEmpty()) {
                    return this.placeFluid(world, blockpos, offsetPos, player, rayTraceResult, itemstack, hand);
                }
            }

            return InteractionResultHolder.fail(itemstack);
        }
    }

    private InteractionResultHolder<ItemStack> pickupFluid(Level world, BlockPos blockpos, ItemStack itemstack, Player player, Direction dir) {
        FluidActionResult res = FluidUtil.tryPickUpFluid(itemstack, player, world, blockpos, dir);
        return res.success ? InteractionResultHolder.sidedSuccess(res.result, world.isClientSide) : InteractionResultHolder.fail(itemstack);
    }

    private InteractionResultHolder<ItemStack> placeFluid(
        Level world, BlockPos blockpos, BlockPos offsetPos, Player player, BlockHitResult rayTraceResult, ItemStack itemstack, InteractionHand hand
    ) {
        FluidStack myFluid = this.getFluidTagData(itemstack);
        BlockState worldState = world.getBlockState(blockpos);
        BlockPos resolvedOffset = this.canBlockContainFluid(world, blockpos, worldState, myFluid) ? blockpos : offsetPos;
        FluidActionResult res = FluidUtil.tryPlaceFluid(player, world, hand, resolvedOffset, itemstack, myFluid);
        return res.success ? InteractionResultHolder.sidedSuccess(res.result, world.isClientSide) : InteractionResultHolder.fail(itemstack);
    }

    private boolean canBlockContainFluid(Level worldIn, BlockPos posIn, BlockState blockstate, FluidStack myFluid) {
        return blockstate.getBlock() instanceof LiquidBlockContainer
            && ((LiquidBlockContainer)blockstate.getBlock()).canPlaceLiquid(null, worldIn, posIn, blockstate, myFluid.getFluid());
    }
}
