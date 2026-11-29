package com.mna.entities.constructs.ai.conditionals;

import com.mna.Registries;
import com.mna.api.blocks.DirectionalPoint;
import com.mna.api.entities.construct.IConstruct;
import com.mna.api.entities.construct.IConstructDiagnostics;
import com.mna.api.entities.construct.ai.ConstructAITask;
import com.mna.api.entities.construct.ai.parameter.ConstructAITaskParameter;
import com.mna.api.entities.construct.ai.parameter.ConstructTaskIntegerParameter;
import com.mna.api.entities.construct.ai.parameter.ConstructTaskItemStackParameter;
import com.mna.api.entities.construct.ai.parameter.ConstructTaskPointParameter;
import com.mna.entities.constructs.ai.base.ConstructTasks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import com.mna.port.Caps;

public class ConstructIsFluidInContainer extends ConstructConditional<ConstructIsFluidInContainer> {
    private DirectionalPoint pos;
    private ItemStack fluid = ItemStack.EMPTY;
    private int minPct;

    public ConstructIsFluidInContainer(IConstruct<?> construct, ResourceLocation guiIcon) {
        super(construct, guiIcon);
    }

    @Override
    protected boolean evaluate() {
        if (this.pos == null) {
            return false;
        }

        FluidStack searchFluid = FluidStack.EMPTY;
        Opt<IFluidHandlerItem> itemHandler = Caps.fluidHandlerItem(this.fluid);
        if (itemHandler.isPresent()) {
            IFluidHandlerItem flHItem = itemHandler.resolve().get();

            for (int i = 0; i < flHItem.getTanks(); i++) {
                searchFluid = flHItem.getFluidInTank(i);
                if (!searchFluid.isEmpty()) {
                    break;
                }
            }

            if (searchFluid.isEmpty()) {
                return false;
            }
        }

        Level world = this.construct.asEntity().level();
        if (!world.isLoaded(this.pos.getPosition())) {
            return false;
        }

        BlockState state = world.getBlockState(this.pos.getPosition());
        if (state.getBlock() instanceof LayeredCauldronBlock) {
            Fluid fluid = state.getBlock() == Blocks.LAVA_CAULDRON ? Fluids.LAVA : (state.getBlock() == Blocks.WATER_CAULDRON ? Fluids.WATER : Fluids.EMPTY);
            int amount = ((LayeredCauldronBlock)state.getBlock()).isFull(state) ? 1000 : (Integer)state.getValue(LayeredCauldronBlock.LEVEL) * 333;
            FluidStack contained = new FluidStack(fluid, amount);
            if ((searchFluid.isEmpty() || searchFluid.isFluidEqual(contained)) && amount > 0) {
                this.construct
                    .getDiagnostics()
                    .pushTaskUpdate(this.getId(), this.guiIcon, IConstructDiagnostics.Status.SUCCESS, Vec3.atCenterOf(this.pos.getPosition()));
                return true;
            }
        }

        java.util.Optional<IFluidHandler> handler = FluidUtil.getFluidHandler(world, this.pos.getPosition(), this.pos.getDirection());
        if (!handler.isPresent()) {
            this.construct
                .getDiagnostics()
                .pushTaskUpdate(this.getId(), this.guiIcon, IConstructDiagnostics.Status.FAILURE, Vec3.atCenterOf(this.pos.getPosition()));
            return false;
        }

        IFluidHandler tank = handler.get();

        for (int i = 0; i < tank.getTanks(); i++) {
            FluidStack contained = tank.getFluidInTank(i);
            int capacity = tank.getTankCapacity(i);
            float pct = (float)contained.getAmount() / capacity * 100.0F;
            if (searchFluid.isEmpty()) {
                if (!contained.isEmpty() && pct >= this.minPct) {
                    this.construct
                        .getDiagnostics()
                        .pushTaskUpdate(this.getId(), this.guiIcon, IConstructDiagnostics.Status.SUCCESS, Vec3.atCenterOf(this.pos.getPosition()));
                    return true;
                }
            } else if (contained.getFluid() == searchFluid.getFluid() && pct >= this.minPct) {
                this.construct
                    .getDiagnostics()
                    .pushTaskUpdate(this.getId(), this.guiIcon, IConstructDiagnostics.Status.SUCCESS, Vec3.atCenterOf(this.pos.getPosition()));
                return true;
            }
        }

        this.construct.getDiagnostics().pushTaskUpdate(this.getId(), this.guiIcon, IConstructDiagnostics.Status.FAILURE, Vec3.atCenterOf(this.pos.getPosition()));
        return false;
    }

    @Override
    public void inflateParameters() {
        this.getParameter("fluid_in_container.filter").ifPresent(param -> {
            if (param instanceof ConstructTaskItemStackParameter) {
                this.fluid = ((ConstructTaskItemStackParameter)param).getStack();
            }
        });
        this.getParameter("fluid_in_container.pos").ifPresent(param -> {
            if (param instanceof ConstructTaskPointParameter) {
                this.pos = ((ConstructTaskPointParameter)param).getPoint();
            }
        });
        this.getParameter("fluid_in_container.pct").ifPresent(param -> {
            if (param instanceof ConstructTaskIntegerParameter) {
                this.minPct = ((ConstructTaskIntegerParameter)param).getValue();
            }
        });
    }

    @Override
    protected List<ConstructAITaskParameter> instantiateParameters() {
        ArrayList<ConstructAITaskParameter> output = new ArrayList<>();
        output.add(new ConstructTaskItemStackParameter("fluid_in_container.filter"));
        output.add(new ConstructTaskPointParameter("fluid_in_container.pos"));
        output.add(new ConstructTaskIntegerParameter("fluid_in_container.pct", 0, 100));
        return output;
    }

    @Override
    public ResourceLocation getType() {
        return Registries.ConstructTasks.get().getKey(ConstructTasks.Conditions.CONTAINER_FLUID);
    }

    public ConstructIsFluidInContainer copyFrom(ConstructAITask<?> other) {
        if (other instanceof ConstructIsFluidInContainer flOther) {
            this.pos = flOther.pos;
            this.fluid = flOther.fluid.copy();
            this.minPct = flOther.minPct;
        }

        return this;
    }

    public ConstructIsFluidInContainer duplicate() {
        ConstructIsFluidInContainer output = new ConstructIsFluidInContainer(this.construct, this.guiIcon);
        output.copyFrom(this);
        return output;
    }

    @Override
    public boolean isFullyConfigured() {
        return this.pos != null && this.pos.isValid();
    }
}
