package com.mna.effects.harmful;


import com.mna.port.IMobEffectLifecycle;
import com.mna.api.config.GeneralConfigValues;
import com.mna.effects.interfaces.INoCreeperLingering;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import com.mna.port.Nbt;
import com.mna.port.Enchants;

public class EffectDisjunction extends SimpleHarmfulEffect implements IMobEffectLifecycle, INoCreeperLingering {
    public static final String NBT_DISJUNCTION = "disjunction";
    public static final String NBT_ENCHANTMENTS = "Enchantments";

    public void onEffectStarted(LivingEntity pLivingEntity, int pAmplifier) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ApplyDisjunction(pLivingEntity.getItemBySlot(slot), pAmplifier + 1);
        }
    }

    @Override
    public void onEffectRemoved(LivingEntity pLivingEntity, int pAmplifier) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            RemoveDisjunction(pLivingEntity.getItemBySlot(slot));
        }
    }

    public static void ApplyDisjunction(ItemStack stack, int maxLevels) {
        if (Nbt.hasTag(stack) && maxLevels >= 1 && !Nbt.getTag(stack).contains("disjunction")) {
            net.minecraft.world.item.enchantment.ItemEnchantments chants = stack.getTagEnchantments();
            if (!chants.isEmpty()) {
                net.minecraft.nbt.Tag encoded = net.minecraft.world.item.enchantment.ItemEnchantments.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, chants).result().orElse(new net.minecraft.nbt.CompoundTag());
                Nbt.getTag(stack).put("disjunction", encoded);
                var mut = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(chants);
                List<net.minecraft.core.Holder<Enchantment>> keys = new java.util.ArrayList<>(chants.keySet());
                Collections.shuffle(keys);
                int total = chants.entrySet().stream().mapToInt(e -> e.getIntValue()).sum();
                int suppression = (int)Math.min(Math.ceil((float)total / chants.size()), maxLevels);
                int totalSuppressed = 0;

                for (var e : keys) {
                    String keyStr = e.unwrapKey().map(k -> k.location().toString()).orElse("");
                    if (!GeneralConfigValues.DisjunctionBlacklist.contains(keyStr)) {
                        int existing = mut.getLevel(e);
                        int loopSuppression = Math.min(suppression, maxLevels - totalSuppressed);
                        if (existing > loopSuppression) {
                            totalSuppressed += loopSuppression;
                            mut.set(e, existing - loopSuppression);
                        } else {
                            totalSuppressed += existing;
                            mut.set(e, 0);
                        }

                        if (totalSuppressed >= maxLevels) {
                            break;
                        }
                    }
                }

                EnchantmentHelper.setEnchantments(stack, mut.toImmutable());
            }
        }
    }

    public static void RemoveDisjunction(ItemStack stack) {
        if (Nbt.hasTag(stack) && Nbt.getTag(stack).contains("disjunction")) {
            ListTag backup = Nbt.getTag(stack).getList("disjunction", 10);
            Nbt.getTag(stack).put("Enchantments", backup);
            Nbt.getTag(stack).remove("disjunction");
        }
    }
}
