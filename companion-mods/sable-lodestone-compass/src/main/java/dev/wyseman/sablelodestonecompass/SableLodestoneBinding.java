package dev.wyseman.sablelodestonecompass;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record SableLodestoneBinding(UUID subLevelUuid, BlockPos plotPos, ResourceKey<Level> dimension) {
    private static final String TAG_KEY = "sable_lodestone";
    private static final String KEY_UUID = "sublevel_uuid";
    private static final String KEY_X = "plot_x";
    private static final String KEY_Y = "plot_y";
    private static final String KEY_Z = "plot_z";
    private static final String KEY_DIM = "dim";

    @Nullable
    public static SableLodestoneBinding read(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        CompoundTag root = customData.copyTag();
        if (!root.contains(TAG_KEY, 10)) {
            return null;
        }
        CompoundTag tag = root.getCompound(TAG_KEY);
        if (!tag.hasUUID(KEY_UUID) || !tag.contains(KEY_DIM)) {
            return null;
        }
        ResourceLocation dimLoc = ResourceLocation.tryParse(tag.getString(KEY_DIM));
        if (dimLoc == null) {
            return null;
        }
        UUID uuid = tag.getUUID(KEY_UUID);
        BlockPos pos = new BlockPos(tag.getInt(KEY_X), tag.getInt(KEY_Y), tag.getInt(KEY_Z));
        return new SableLodestoneBinding(uuid, pos, ResourceKey.create(Registries.DIMENSION, dimLoc));
    }

    public static void write(ItemStack stack, SableLodestoneBinding binding) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag tag = new CompoundTag();
            tag.putUUID(KEY_UUID, binding.subLevelUuid);
            tag.putInt(KEY_X, binding.plotPos.getX());
            tag.putInt(KEY_Y, binding.plotPos.getY());
            tag.putInt(KEY_Z, binding.plotPos.getZ());
            tag.putString(KEY_DIM, binding.dimension.location().toString());
            root.put(TAG_KEY, tag);
        });
    }

    public static void clear(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return;
        }
        CompoundTag root = customData.copyTag();
        if (!root.contains(TAG_KEY)) {
            return;
        }
        root.remove(TAG_KEY);
        if (root.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        }
    }

    public static void bind(ItemStack stack, Level level, SubLevel sub, BlockPos plotPos) {
        BlockPos immutablePlot = plotPos.immutable();
        write(stack, new SableLodestoneBinding(sub.getUniqueId(), immutablePlot, level.dimension()));
        Vec3 worldVec = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(immutablePlot));
        BlockPos worldPos = BlockPos.containing(worldVec);
        stack.set(
            DataComponents.LODESTONE_TRACKER,
            new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), worldPos)), false)
        );
    }

    public static boolean isSameBinding(ItemStack oldStack, ItemStack newStack) {
        SableLodestoneBinding a = read(oldStack);
        if (a == null) {
            return false;
        }
        SableLodestoneBinding b = read(newStack);
        return b != null && Objects.equals(a.subLevelUuid, b.subLevelUuid) && Objects.equals(a.plotPos, b.plotPos);
    }

    public static void tickServer(ItemStack stack, ServerLevel holderLevel) {
        SableLodestoneBinding binding = read(stack);
        if (binding == null) {
            // Auto-migrate legacy compasses bound to a Sable plot before sablelodestonecompass
            // was installed so they track from any distance without needing to be re-bound.
            LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
            if (tracker != null && tracker.target().isPresent()) {
                GlobalPos target = tracker.target().get();
                ServerLevel targetLevel = holderLevel.getServer().getLevel(target.dimension());
                if (targetLevel != null) {
                    SubLevel sub = Sable.HELPER.getContaining(targetLevel, target.pos());
                    if (sub != null && !sub.isRemoved()) {
                        bind(stack, targetLevel, sub, target.pos());
                    }
                }
            }
            return;
        }
        MinecraftServer server = holderLevel.getServer();
        ServerLevel targetLevel = server.getLevel(binding.dimension);
        if (targetLevel == null) {
            targetLevel = holderLevel;
        }

        SubLevel sub = findSubLevel(targetLevel, binding);
        if (sub == null) {
            // Check if the ship moved through a portal into another dimension
            for (ServerLevel other : server.getAllLevels()) {
                if (other == targetLevel) {
                    continue;
                }
                SubLevel moved = SubLevelContainer.getContainer(other).getSubLevel(binding.subLevelUuid);
                if (moved != null && !moved.isRemoved()) {
                    sub = moved;
                    targetLevel = other;
                    binding = new SableLodestoneBinding(binding.subLevelUuid, binding.plotPos, other.dimension());
                    write(stack, binding);
                    break;
                }
            }
        }

        if (sub != null && !sub.isRemoved()) {
            if (targetLevel.isLoaded(binding.plotPos) && !targetLevel.getBlockState(binding.plotPos).is(Blocks.LODESTONE)) {
                // Lodestone was destroyed on the ship
                clear(stack);
                stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.empty(), true));
                return;
            }
            Vec3 worldVec = Sable.HELPER.projectOutOfSubLevel(targetLevel, Vec3.atCenterOf(binding.plotPos));
            BlockPos newWorldPos = BlockPos.containing(worldVec);
            GlobalPos newGlobal = GlobalPos.of(targetLevel.dimension(), newWorldPos);

            LodestoneTracker current = stack.get(DataComponents.LODESTONE_TRACKER);
            if (current == null || current.tracked() || current.target().isEmpty() || !current.target().get().equals(newGlobal)) {
                stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(newGlobal), false));
            }
            return;
        }

        // SubLevel is not loaded (either far away / unloaded chunks, or disassembled).
        // If the last known world position IS loaded and contains a Lodestone, the ship was
        // disassembled — convert seamlessly back into a vanilla tracked Lodestone Compass.
        LodestoneTracker current = stack.get(DataComponents.LODESTONE_TRACKER);
        if (current != null && current.target().isPresent()) {
            GlobalPos lastGlobal = current.target().get();
            ServerLevel lastLevel = server.getLevel(lastGlobal.dimension());
            if (lastLevel != null && lastLevel.isLoaded(lastGlobal.pos())
                && lastLevel.getBlockState(lastGlobal.pos()).is(Blocks.LODESTONE)) {
                clear(stack);
                stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(lastGlobal), true));
            }
        }
    }

    @Nullable
    private static SubLevel findSubLevel(ServerLevel level, SableLodestoneBinding binding) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container != null) {
            SubLevel byId = container.getSubLevel(binding.subLevelUuid);
            if (byId != null && !byId.isRemoved()) {
                return byId;
            }
        }
        SubLevel byPos = Sable.HELPER.getContaining(level, binding.plotPos);
        if (byPos != null && !byPos.isRemoved()) {
            return byPos;
        }
        return null;
    }

    @Nullable
    public static GlobalPos resolveClientTarget(Level clientLevel, ItemStack stack) {
        SableLodestoneBinding binding = read(stack);
        if (binding == null || !clientLevel.dimension().equals(binding.dimension)) {
            return null;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(clientLevel);
        SubLevel sub = container != null ? container.getSubLevel(binding.subLevelUuid) : null;
        if (sub == null) {
            sub = Sable.HELPER.getContaining(clientLevel, binding.plotPos);
        }
        if (sub == null || sub.isRemoved()) {
            return null;
        }
        Vec3 worldVec = Sable.HELPER.projectOutOfSubLevel(clientLevel, Vec3.atCenterOf(binding.plotPos));
        return GlobalPos.of(clientLevel.dimension(), BlockPos.containing(worldVec));
    }
}
