package com.mna.api.capabilities;

import com.mojang.datafixers.util.Pair;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface IChunkMagic {
    int WARD_RESULT_DENIED = 0;
    int WARD_RESULT_ADDED = 1;
    int WARD_RESULT_REMOVED = 2;

    void addResidualMagic(float var1);

    void removeResidualMagic(float var1);

    float getResidualMagic();

    void setResidualMagic(float var1);

    void pushKnownEldrinSupplier(BlockPos var1);

    void popKnownEldrinSupplier(BlockPos var1);

    List<Long> getKnownEldrinSuppliers();

    boolean blockInteractionFor(BlockPos var1, @Nullable Player var2);

    boolean wardBlock(BlockPos var1, Player var2, ItemStack var3);

    boolean removeBlockWard(BlockPos var1, Player var2);

    boolean isWarded(long var1);

    void removeBlockWard(BlockPos var1);

    HashMap<Long, Pair<UUID, ResourceLocation>> getWards();

    void setWards(HashMap<Long, Pair<UUID, ResourceLocation>> var1);
}
