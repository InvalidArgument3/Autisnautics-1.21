package com.mna.items.armor;

import com.mna.items.ItemInit;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MAArmorMaterial {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
        DeferredRegister.create(BuiltInRegistries.ARMOR_MATERIAL, "mna");

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BROKEN = register(
        "broken", new int[]{0, 0, 0, 0}, 0, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F,
        () -> Ingredient.of(ItemInit.INFUSED_SILK.get())
    );
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> INFUSED_SILK = register(
        "infused_silk", new int[]{1, 2, 3, 1}, 15, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F,
        () -> Ingredient.of(ItemInit.INFUSED_SILK.get())
    );
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BONE = register(
        "bone", new int[]{3, 6, 8, 3}, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, 0.0F,
        () -> Ingredient.of(Items.WITHER_SKELETON_SKULL)
    );
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> DEMON = register(
        "demon", new int[]{3, 6, 8, 3}, 15, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.1F,
        () -> Ingredient.of(Items.NETHERITE_INGOT)
    );
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FEY = register(
        "fey", new int[]{2, 5, 6, 2}, 9, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F,
        () -> Ingredient.of(Blocks.MYCELIUM)
    );
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> COUNCIL = register(
        "council", new int[]{1, 4, 5, 2}, 12, SoundEvents.ARMOR_EQUIP_DIAMOND, 0.0F, 0.0F,
        () -> Ingredient.of(ItemInit.RUNIC_SILK.get())
    );

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> register(
        String name,
        int[] defense,
        int enchantability,
        Holder<SoundEvent> soundEvent,
        float toughness,
        float knockbackResistance,
        Supplier<Ingredient> repairMaterial
    ) {
        Map<Type, Integer> map = Util.make(new java.util.EnumMap<>(Type.class), m -> {
            m.put(Type.BOOTS, defense[0]);
            m.put(Type.LEGGINGS, defense[1]);
            m.put(Type.CHESTPLATE, defense[2]);
            m.put(Type.HELMET, defense[3]);
            m.put(Type.BODY, defense[2]);
        });
        List<ArmorMaterial.Layer> layers = List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath("mna", name)));
        return ARMOR_MATERIALS.register(
            name,
            () -> new ArmorMaterial(map, enchantability, soundEvent, repairMaterial, layers, toughness, knockbackResistance)
        );
    }

    private MAArmorMaterial() {}
}
