package com.mna.rituals.effects;

import com.mna.items.ItemInit;
import com.mojang.datafixers.util.Pair;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;

public class WorldUtils {
    @Nullable
    public static BlockPos locateBiome(ServerLevel world, BlockPos center, ItemStack thaumLink) {
        ResourceLocation biomeLoc = ItemInit.THAUMATURGIC_LINK.get().getLocationKey(thaumLink);
        return biomeLoc == null ? null : locateBiome(world, center, biomeLoc);
    }

    @Nullable
    public static BlockPos locateBiome(ServerLevel world, BlockPos center, ResourceLocation biomeLoc) {
        Registry<Biome> registry = world.registryAccess().registryOrThrow(Registries.BIOME);
        Biome biome = (Biome)registry.get(biomeLoc);
        if (biome == null) {
            return null;
        }

        Pair<BlockPos, Holder<Biome>> result = world.findClosestBiome3d(b -> b.isBound() && b.value().equals(biome), center, 6400, 8, 64);
        return result == null ? null : (BlockPos)result.getFirst();
    }

    @Nullable
    public static BlockPos locateStructure(ServerLevel world, BlockPos center, ItemStack thaumLink) {
        ResourceLocation structureLoc = ItemInit.THAUMATURGIC_LINK.get().getLocationKey(thaumLink);
        return structureLoc == null ? null : locateStructure(world, center, structureLoc, false);
    }

    @Nullable
    public static BlockPos locateStructure(ServerLevel world, BlockPos center, ResourceLocation structureLoc, boolean ignoreExisting) {
        Registry<Structure> registry = world.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure pStructure = (Structure)registry.get(structureLoc);
        int pStructureId = registry.getId(pStructure);

        try {
            HolderSet<Structure> holderset = registry.getHolder(pStructureId).map(p_214491_ -> HolderSet.direct(new Holder[]{p_214491_})).get();
            Pair<BlockPos, Holder<Structure>> pair = world.getChunkSource().getGenerator().findNearestMapStructure(world, holderset, center, 100, ignoreExisting);
            if (pair != null) {
                return (BlockPos)pair.getFirst();
            }
        } catch (Throwable var9) {
        }

        return null;
    }
}
