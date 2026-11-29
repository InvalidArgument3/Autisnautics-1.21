package com.mna.loot;


import com.mojang.serialization.MapCodec;
import com.mna.ManaAndArtifice;
import com.mna.api.tools.RLoc;
import com.mna.loot.modifiers.AddChimeriteModifier;
import com.mna.loot.modifiers.BeheadingModifier;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import com.mna.port.DeferredRegister;
import com.mna.port.RegistryObject;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class GlobalLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(
        NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, "mna"
    );
    public static final RegistryObject<MapCodec<? extends IGlobalLootModifier>> DROPS_CHIMERITE = LOOT_MODIFIERS.register(
        "drops_chimerite", AddChimeriteModifier.CODEC
    );
    public static final RegistryObject<MapCodec<? extends IGlobalLootModifier>> BEHEADING = LOOT_MODIFIERS.register("beheading", BeheadingModifier.CODEC);

    /** Loot function types are registry entries in 1.21.1; SetupEvent is too late (frozen registry). */
    public static final DeferredRegister<LootItemFunctionType<?>> LOOT_FUNCTIONS =
            DeferredRegister.create(BuiltInRegistries.LOOT_FUNCTION_TYPE, "mna");

    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_SPELL_STAFF =
            LOOT_FUNCTIONS.register("random_spell_staff", () -> new LootItemFunctionType<>(RandomSpellStaff.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_JOURNAL_PAGE =
            LOOT_FUNCTIONS.register("random_journal_page", () -> new LootItemFunctionType<>(RandomJournalPage.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_MANAWEAVE_RECIPE =
            LOOT_FUNCTIONS.register("random_manaweave_recipe", () -> new LootItemFunctionType<>(RandomManaweaveRecipe.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_RUNESCRIBE_RECIPE =
            LOOT_FUNCTIONS.register("random_runescribe_recipe", () -> new LootItemFunctionType<>(RandomRunescribeRecipe.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_CONSTRUCT_PART =
            LOOT_FUNCTIONS.register("random_construct_part", () -> new LootItemFunctionType<>(RandomConstructPart.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_THAUMATURGIC_LINK =
            LOOT_FUNCTIONS.register("random_thaumaturgic_link", () -> new LootItemFunctionType<>(RandomThaumaturgicLink.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_JOKE_SPELL =
            LOOT_FUNCTIONS.register("random_joke_spell", () -> new LootItemFunctionType<>(RandomJokeSpell.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_ARTIFACT_SPELL =
            LOOT_FUNCTIONS.register("random_artifact_spell", () -> new LootItemFunctionType<>(RandomArtifactSpell.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_SILVER_SPELL =
            LOOT_FUNCTIONS.register("random_silver_spell", () -> new LootItemFunctionType<>(RandomSilverSpell.CODEC));
    public static final RegistryObject<LootItemFunctionType<?>> RANDOM_HAT =
            LOOT_FUNCTIONS.register("random_hat", () -> new LootItemFunctionType<>(RandomHat.CODEC));
}
