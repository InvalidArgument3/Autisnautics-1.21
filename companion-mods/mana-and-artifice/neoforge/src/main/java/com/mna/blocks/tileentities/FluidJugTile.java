package com.mna.blocks.tileentities;


import net.minecraft.core.HolderLookup;
import com.mna.blocks.artifice.FluidJugBlock;
import com.mna.blocks.tileentities.init.TileEntityInit;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.mna.port.capabilities.Opt;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.Nbt;

public class FluidJugTile extends BlockEntity implements IFluidHandler {
    private FluidStack infiniteFluid = null;
    private FluidStack containedFluid = FluidStack.EMPTY;
    private int capacity = 16000;
    private final IFluidHandler holder = this;

    public FluidJugTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public FluidJugTile(BlockPos pos, BlockState state) {
        this(TileEntityInit.FLUID_JUG.get(), pos, state);
    }

    private void spawnFluidFillParticles() {
        int numParticles = this.containedFluid.getAmount() == this.capacity ? 50 : 1;

        for (int i = 0; i < numParticles; i++) {
            this.getLevel()
                .addParticle(
                    ParticleTypes.SPLASH,
                    this.getBlockPos().getX() + 0.5,
                    this.getBlockPos().getY() + 1,
                    this.getBlockPos().getZ() + 0.5,
                    (this.getLevel().getRandom().nextFloat() - 0.5) * 2.0,
                    this.getLevel().getRandom().nextFloat(),
                    (this.getLevel().getRandom().nextFloat() - 0.5) * 2.0
                );
        }
    }

    public boolean isInfinite() {
        Block block = this.getBlockState().getBlock();
        return block instanceof FluidJugBlock ? ((FluidJugBlock)block).is_infinite() : false;
    }

    private FluidStack infiniteFluidType() {
        if (this.infiniteFluid == null) {
            this.infiniteFluid = FluidStack.EMPTY;
            Block block = this.getBlockState().getBlock();
            if (block instanceof FluidJugBlock) {
                ResourceLocation flType = ((FluidJugBlock)block).getFluidType();
                if (BuiltInRegistries.FLUID.containsKey(flType)) {
                    this.infiniteFluid = new FluidStack(BuiltInRegistries.FLUID.get(flType), this.capacity);
                }
            }
        }

        return this.infiniteFluid;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return this.isInfinite() ? this.infiniteFluidType() : this.containedFluid;
    }

    @Override
    public int getTankCapacity(int tank) {
        return this.capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return this.isInfinite() ? stack.getFluid().equals(this.infiniteFluidType().getFluid()) : true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (this.isInfinite()) {
            return resource.getFluid().equals(this.infiniteFluidType().getFluid()) ? resource.getAmount() : 0;
        }

        if (resource.isEmpty()) {
            return 0;
        }

        if (!this.containedFluid.isEmpty() && !this.containedFluid.isFluidEqual(resource)) {
            return 0;
        }

        int amount = Math.min(resource.getAmount(), this.capacity - this.containedFluid.getAmount());
        if (action != FluidAction.SIMULATE) {
            if (this.containedFluid.isEmpty()) {
                this.containedFluid = new FluidStack(resource.getFluid(), 0);
            }

            this.containedFluid.setAmount(this.containedFluid.getAmount() + amount);
            if (!this.getLevel().isClientSide()) {
                this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
            }
        }

        return amount;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return this.isInfinite() || !this.containedFluid.isEmpty() && this.containedFluid.isFluidEqual(resource)
            ? this.drain(resource.getAmount(), action)
            : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (this.isInfinite()) {
            FluidStack flOutput = this.infiniteFluidType().copy();
            flOutput.setAmount(maxDrain);
            return flOutput;
        }

        if (this.containedFluid.isEmpty()) {
            return FluidStack.EMPTY;
        }

        int amount = Math.min(maxDrain, this.containedFluid.getAmount());
        FluidStack output = new FluidStack(this.containedFluid.getFluid(), amount);
        if (action != FluidAction.SIMULATE) {
            this.containedFluid.shrink(amount);
            if (this.containedFluid.getAmount() <= 0) {
                this.containedFluid = FluidStack.EMPTY;
            }

            if (!this.getLevel().isClientSide()) {
                this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
            }
        }

        return output;
    }

    public float getFillPct() {
        return this.isInfinite() ? 1.0F : (float)this.containedFluid.getAmount() / this.capacity;
    }

    public FluidStack getContainedFluid() {
        return this.getFluidInTank(0);
    }

    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider pRegistries) {
        super.loadAdditional(tag, pRegistries);
        this.containedFluid = FluidStack.parseOptional(pRegistries, tag);
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider pRegistries) {
        super.saveAdditional(tag, pRegistries);
        if (!this.containedFluid.isEmpty() && this.containedFluid.save(pRegistries) instanceof CompoundTag ct) {
            tag.merge(ct);
        }
    }

    /** 1.21.1 exposes this through CapabilitiesInit instead of an ICapabilityProvider override. */
    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction facing) {
        return this.holder;
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        CompoundTag base = super.getUpdateTag(pRegistries);
        this.saveAdditional(base, pRegistries);
        return base;
    }

    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        int prevAmt = this.containedFluid.getAmount();
        this.loadAdditional(tag, registries);
        if (this.containedFluid.getAmount() != prevAmt && this.getLevel().isClientSide()) {
            this.spawnFluidFillParticles();
        }
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag tag = pkt.getTag();
        int prevAmt = this.containedFluid.getAmount();
        this.loadAdditional(tag, registries);
        if (this.containedFluid.getAmount() > prevAmt && this.getLevel().isClientSide()) {
            this.spawnFluidFillParticles();
        }
    }
}
