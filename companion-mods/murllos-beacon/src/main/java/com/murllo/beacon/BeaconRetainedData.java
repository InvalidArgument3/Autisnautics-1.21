package com.murllo.beacon;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Serialization and item-component helpers for retaining a beacon's paid tier, selected power,
 * Dimensional Rift unlock, waypoint name, and custom visuals across block breaks and replacements.
 */
public final class BeaconRetainedData {
    public static final String ROOT_TAG_KEY = "murllo_beacon_retained";

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private BeaconRetainedData() {
    }

    public record Data(
        int paidTier,
        @Nullable ResourceLocation effectId,
        int amplifier,
        boolean dimensionalUnlocked,
        String waypointName,
        BeaconVisualStyle visualStyle
    ) {
        public static final Data EMPTY = new Data(0, null, 0, false, "", BeaconVisualStyle.DEFAULT);

        public Data {
            paidTier = Math.clamp(paidTier, 0, BeaconRules.MAX_PYRAMID_LEVELS);
            amplifier = Math.clamp(amplifier, 0, BeaconRules.MAX_PYRAMID_LEVELS - 1);
            waypointName = BeaconWarpRules.sanitizeName(waypointName);
            visualStyle = visualStyle != null ? visualStyle.validated() : BeaconVisualStyle.DEFAULT;
        }

        public boolean isEmpty() {
            return this.paidTier <= 0
                && this.effectId == null
                && !this.dimensionalUnlocked
                && this.waypointName.isEmpty()
                && !this.visualStyle.customized();
        }

        @Nullable
        public Holder<MobEffect> resolveEffect() {
            if (this.effectId == null) return null;
            ResourceKey<MobEffect> key = ResourceKey.create(Registries.MOB_EFFECT, this.effectId);
            return BuiltInRegistries.MOB_EFFECT.getHolder(key)
                .filter(e -> BeaconRules.findEffectSpec(e) != null)
                .orElse(null);
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            if (this.paidTier > 0) {
                tag.putInt("paid_tier", this.paidTier);
            }
            if (this.effectId != null) {
                tag.putString("effect", this.effectId.toString());
                tag.putInt("amplifier", this.amplifier);
            }
            if (this.dimensionalUnlocked) {
                tag.putBoolean("dimensional_unlocked", true);
            }
            if (!this.waypointName.isEmpty()) {
                tag.putString("waypoint_name", this.waypointName);
            }
            if (this.visualStyle.customized()) {
                tag.put("visual_style", this.visualStyle.toTag());
            }
            return tag;
        }

        public static Data fromTag(@Nullable CompoundTag tag) {
            if (tag == null || tag.isEmpty()) {
                return EMPTY;
            }
            int paidTier = Math.clamp(tag.getInt("paid_tier"), 0, BeaconRules.MAX_PYRAMID_LEVELS);
            ResourceLocation effectId = tag.contains("effect") ? ResourceLocation.tryParse(tag.getString("effect")) : null;
            int amplifier = Math.clamp(tag.getInt("amplifier"), 0, BeaconRules.MAX_PYRAMID_LEVELS - 1);
            boolean dimUnlocked = tag.getBoolean("dimensional_unlocked");
            String name = tag.contains("waypoint_name") ? BeaconWarpRules.sanitizeName(tag.getString("waypoint_name")) : "";
            BeaconVisualStyle style = tag.contains("visual_style")
                ? BeaconVisualStyle.fromTag(tag.getCompound("visual_style"))
                : BeaconVisualStyle.DEFAULT;
            return new Data(paidTier, effectId, amplifier, dimUnlocked, name, style);
        }
    }

    public static void writeToStack(ItemStack stack, Data data) {
        if (stack == null || stack.isEmpty() || data == null || data.isEmpty()) {
            return;
        }
        CompoundTag payload = data.toTag();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(ROOT_TAG_KEY, payload));
    }

    public static void writeToComponentBuilder(DataComponentMap.Builder builder, Data data) {
        if (builder == null || data == null || data.isEmpty()) {
            return;
        }
        CompoundTag root = new CompoundTag();
        root.put(ROOT_TAG_KEY, data.toTag());
        builder.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public static Data readFromStack(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Data.EMPTY;
        }
        return readFromCustomData(stack.get(DataComponents.CUSTOM_DATA));
    }

    public static Data readFromCustomData(@Nullable CustomData customData) {
        if (customData == null || customData.isEmpty()) {
            return Data.EMPTY;
        }
        CompoundTag root = customData.copyTag();
        if (!root.contains(ROOT_TAG_KEY, CompoundTag.TAG_COMPOUND)) {
            return Data.EMPTY;
        }
        return Data.fromTag(root.getCompound(ROOT_TAG_KEY));
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (stack == null || !stack.is(Items.BEACON)) {
            return;
        }
        Data data = readFromStack(stack);
        if (data.isEmpty()) {
            return;
        }
        Holder<MobEffect> effect = data.resolveEffect();
        if (effect != null) {
            String roman = data.amplifier() >= 0 && data.amplifier() < ROMAN.length
                ? ROMAN[data.amplifier()]
                : String.valueOf(data.amplifier() + 1);
            MutableComponent effectLabel = Component.translatable(effect.value().getDescriptionId())
                .append(" " + roman)
                .withStyle(ChatFormatting.AQUA);
            tooltip.add(Component.literal("Retained Power: ").withStyle(ChatFormatting.GRAY).append(effectLabel));
        }
        if (data.paidTier() > 0) {
            tooltip.add(Component.literal("Paid Tier: " + data.paidTier() + "/" + BeaconRules.MAX_PYRAMID_LEVELS)
                .withStyle(ChatFormatting.GREEN));
        }
        if (data.dimensionalUnlocked()) {
            tooltip.add(Component.literal("Dimensional Rift: Unlocked").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (!data.waypointName().isEmpty()) {
            tooltip.add(Component.literal("Waypoint: " + data.waypointName()).withStyle(ChatFormatting.GRAY));
        }
        if (data.visualStyle().customized()) {
            tooltip.add(Component.literal("Custom Visuals Saved").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
