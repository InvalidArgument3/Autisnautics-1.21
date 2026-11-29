package com.mna.items.artifice;


import net.minecraft.world.item.Item;
import com.mna.ManaAndArtifice;
import com.mna.rituals.effects.WorldUtils;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import com.mna.port.Nbt;

public class ThaumaturgicCompass extends CompassItem {
    public static final String trackingKey = "tracking_key";
    public static final String trackingType = "tracking_type";
    public static final String trackingId = "tracking_id";
    public static final String trackingMode = "tracking_mode";

    private static Optional<ResourceKey<Level>> getLodestoneDimension(CompoundTag pCompoundTag) {
        return Level.RESOURCE_KEY_CODEC.parse(NbtOps.INSTANCE, pCompoundTag.get("LodestoneDimension")).result();
    }

    public ThaumaturgicCompass() {
        super(new Properties());
    }

    public void inventoryTick(ItemStack stack, Level worldIn, Entity entityIn, int itemSlot, boolean isSelected) {
    }

    public InteractionResult useOn(UseOnContext context) {
        return InteractionResult.SUCCESS;
    }

    public String getDescriptionId(ItemStack stack) {
        return this.getDescriptionId();
    }

    @Nullable
    public BlockPos getTrackedPosition(ItemStack stack, ResourceKey<Level> dimension) {
        if (!stack.has(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER)) {
            return null;
        }

        Optional<ResourceKey<Level>> world = getLodestoneDimension(Nbt.getTag(stack));
        return world.isPresent() && world.get().equals(dimension) ? NbtUtils.readBlockPos(Nbt.getTag(stack), "LodestonePos").orElse(null) : null;
    }

    public Rarity getRarity(ItemStack stack) {
        return Rarity.UNCOMMON;
    }

    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        CompoundTag tag = Nbt.getTag(stack);
        if (tag != null) {
            if (tag.contains("tracking_key")) {
                tooltip.add(Component.translatable("item.mna.thaumaturgic_compass.locating", new Object[]{Component.translatable(tag.getString("tracking_key"))}));
            }

            if (getTrackMode(stack)) {
                tooltip.add(Component.translatable("item.mna.thaumaturgic_compass.mode_new"));
            } else {
                tooltip.add(Component.translatable("item.mna.thaumaturgic_compass.mode_existing"));
            }

            if (getTrackType(stack) == ThaumaturgicCompass.TrackType.Structure) {
                tooltip.add(Component.translatable("item.mna.thaumaturgic_compass.mode_hint_structure"));
            } else {
                tooltip.add(Component.translatable("item.mna.thaumaturgic_compass.mode_hint_biome"));
            }
        }
    }

    @Nonnull
    @OnlyIn(Dist.CLIENT)
    public static String getLocalizedStructureName(@Nonnull String resource) {
        if (resource.equals("")) {
            return "";
        }

        int split = resource.indexOf(":");
        if (split == -1) {
            return resource;
        }

        String source = resource.substring(0, split);
        String name = resource.substring(split + 1);
        return I18n.get(String.format("structure.%s.%s", source, name), new Object[0]);
    }

    @Nonnull
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide) {
            if (player.isCrouching()) {
                switch (getTrackType(stack)) {
                    case Biome:
                        search_biome((ServerPlayer)player, stack);
                        break;
                    case Structure:
                        search_structure((ServerPlayer)player, stack, getTrackMode(stack));
                }
            } else if (getTrackType(stack) == ThaumaturgicCompass.TrackType.Structure) {
                boolean newmode = !getTrackMode(stack);
                Nbt.getTag(stack).putBoolean("tracking_mode", newmode);
                player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.mode_changed"));
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
    }

    public static void setTrackedPosition(
        ItemStack stack, ResourceKey<Level> dimension, BlockPos position, ResourceLocation trackedID, ThaumaturgicCompass.TrackType trackType
    ) {
        CompoundTag stackTag = Nbt.getOrCreateTag(stack);
        stackTag.putBoolean("tracking_mode", false);
        stackTag.putInt("tracking_type", trackType.ordinal());
        stackTag.putString("tracking_key", trackedID.toString());
        stackTag.put("LodestonePos", NbtUtils.writeBlockPos(position));
        Level.RESOURCE_KEY_CODEC
            .encodeStart(NbtOps.INSTANCE, dimension)
            .resultOrPartial(ManaAndArtifice.LOGGER::error)
            .ifPresent(inbt -> stackTag.put("LodestoneDimension", inbt));
        stackTag.putBoolean("LodestoneTracked", true);
    }

    @Nullable
    public static ResourceLocation getTrackedID(ItemStack stack) {
        return Nbt.hasTag(stack) && Nbt.getTag(stack).contains("tracking_key") ? ResourceLocation.parse(Nbt.getTag(stack).getString("tracking_key")) : null;
    }

    public static ThaumaturgicCompass.TrackType getTrackType(ItemStack stack) {
        return Nbt.hasTag(stack) && Nbt.getTag(stack).contains("tracking_type")
            ? ThaumaturgicCompass.TrackType.values()[Nbt.getTag(stack).getInt("tracking_type") % ThaumaturgicCompass.TrackType.values().length]
            : ThaumaturgicCompass.TrackType.Unset;
    }

    public static boolean getTrackMode(ItemStack stack) {
        return Nbt.hasTag(stack) && Nbt.getTag(stack).contains("tracking_mode") ? Nbt.getTag(stack).getBoolean("tracking_mode") : false;
    }

    public static void search_structure(ServerPlayer player, ItemStack stack, boolean skipGeneratedChunks) {
        if (getTrackType(stack) == ThaumaturgicCompass.TrackType.Structure) {
            ResourceLocation structureRegistryName = getTrackedID(stack);
            ServerLevel world = (ServerLevel)player.level();
            player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.searching"));

            try {
                BlockPos blockpos = BlockPos.containing(player.position());
                BlockPos locatedPos = WorldUtils.locateStructure(world, blockpos, structureRegistryName, skipGeneratedChunks);
                if (locatedPos == null) {
                    player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.search_fail"));
                } else {
                    player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.search_success"));
                    setTrackedPosition(stack, world.dimension(), locatedPos, structureRegistryName, ThaumaturgicCompass.TrackType.Structure);
                }
            } catch (Throwable t) {
                player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.search_fail"));
            }
        }
    }

    public static void search_biome(ServerPlayer player, ItemStack stack) {
        if (getTrackType(stack) == ThaumaturgicCompass.TrackType.Biome) {
            ResourceLocation biomeLoc = getTrackedID(stack);
            ServerLevel world = (ServerLevel)player.level();
            player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.searching"));
            BlockPos locatedPos = WorldUtils.locateBiome(world, player.blockPosition(), biomeLoc);
            if (locatedPos == null) {
                player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.search_fail"));
            } else {
                player.sendSystemMessage(Component.translatable("item.mna.thaumaturgic_compass.search_success"));
                setTrackedPosition(stack, world.dimension(), locatedPos, biomeLoc, ThaumaturgicCompass.TrackType.Structure);
            }
        }
    }

    public enum TrackType {
        Unset,
        Structure,
        Biome;
    }
}
