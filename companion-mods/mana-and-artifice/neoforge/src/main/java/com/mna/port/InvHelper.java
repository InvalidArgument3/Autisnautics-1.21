package com.mna.port;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.21.1's {@code ContainerHelper.saveAllItems/loadAllItems} take a {@code HolderLookup.Provider}
 * because item data components can reference dynamic registries. The mod's ~20 call sites were written
 * for the 1.20.1 signature, so this supplies the provider from the running server.
 */
public final class InvHelper {

    private InvHelper() {}

    private static HolderLookup.Provider providers() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? RegistryAccess.EMPTY : server.registryAccess();
    }

    public static CompoundTag saveAllItems(CompoundTag tag, NonNullList<ItemStack> items) {
        return ContainerHelper.saveAllItems(tag, items, providers());
    }

    public static CompoundTag saveAllItems(CompoundTag tag, NonNullList<ItemStack> items, boolean alwaysWrite) {
        return ContainerHelper.saveAllItems(tag, items, alwaysWrite, providers());
    }

    public static void loadAllItems(CompoundTag tag, NonNullList<ItemStack> items) {
        ContainerHelper.loadAllItems(tag, items, providers());
    }
}
