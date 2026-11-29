package com.mna.gui.containers.block;

import com.mna.api.affinity.Affinity;
import com.mna.api.capabilities.IWellspringNodeRegistry;
import com.mna.api.capabilities.IWorldMagic;
import com.mna.blocks.tileentities.wizard_lab.EldrinFumeTile;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.gui.containers.ContainerInit;
import com.mna.gui.containers.slots.NonStupidFurnaceFuelSlot;
import java.util.HashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import com.mna.port.capabilities.Opt;

public class ContainerEldrinFume extends SimpleWizardLabContainer<ContainerEldrinFume, EldrinFumeTile> {
    public ContainerEldrinFume(int i, Inventory playerInventory, FriendlyByteBuf packetBuffer) {
        super(ContainerInit.ELDRIN_FUME.get(), i, playerInventory, packetBuffer);
    }

    public ContainerEldrinFume(int id, Inventory playerInventory, EldrinFumeTile tile) {
        super(ContainerInit.ELDRIN_FUME.get(), id, playerInventory, tile);
    }

    @Override
    protected int addInventorySlots() {
        InvWrapper wrapper = new InvWrapper(this.tile);
        this.addSlot(new NonStupidFurnaceFuelSlot(wrapper, 0, 80, 52));
        this.addSlot(new Slot(this.tile, 1, 80, 14));
        return 2;
    }

    @Override
    protected int playerInventoryXStart() {
        return 8;
    }

    @Override
    protected int playerInventoryYStart() {
        return 76;
    }

    public float getMotePctRemaining() {
        return this.tile.getMotePctRemaining();
    }

    public float getFuelPctRemaining() {
        return this.tile.getFuelPctRemaining();
    }

    public Affinity[] getGeneratingAffinities() {
        return this.tile.getGeneratingAffinities();
    }

    public float getPowerPerSecond(Affinity which) {
        return this.tile.getPowerPerTick(which) * 20.0F;
    }

    public boolean isPowerFull(Level level) {
        if (this.user == null) {
            return false;
        }

        boolean allFull = true;
        Affinity[] generating = this.getGeneratingAffinities();

        for (Affinity toGenerate : generating) {
            if (toGenerate != Affinity.UNKNOWN) {
                IWorldMagic worldMagic = Opt.of(WorldMagicProvider.get(level)).orElse(null);
                if (worldMagic == null) {
                    return false;
                }

                IWellspringNodeRegistry wellspringNetwork = worldMagic.getWellspringRegistry();
                if (wellspringNetwork == null) {
                    return false;
                }

                HashMap<Affinity, Float> curAmt = wellspringNetwork.getNodeNetworkAmountFor(this.user.getUUID(), level);
                allFull &= curAmt.getOrDefault(generating, 0.0F) >= 5000.0F;
            }
        }

        return allFull;
    }
}
