package com.mna.items;

import com.mna.api.affinity.Affinity;
import com.mna.api.entities.construct.ConstructMaterial;
import com.mna.api.faction.FactionIDs;
import com.mna.api.items.MACreativeTabs;
import com.mna.api.items.TieredItem;
import com.mna.api.sound.Music;
import com.mna.api.tools.MATags;
import com.mna.blocks.BlockInit;
import com.mna.items.armor.BoneArmorItem;
import com.mna.items.armor.BrokenMageArmor;
import com.mna.items.armor.CouncilArmorItem;
import com.mna.items.armor.DemonArmorItem;
import com.mna.items.armor.DyeableMageArmor;
import com.mna.items.armor.FeyArmorItem;
import com.mna.items.armor.MAArmorMaterial;
import com.mna.items.artifact.AllfatherAxe;
import com.mna.items.artifact.AllfatherAxeControl;
import com.mna.items.artifice.ArcaneCrown;
import com.mna.items.artifice.BubbleBoatItem;
import com.mna.items.artifice.CrystalOfMemories;
import com.mna.items.artifice.DowsingRod;
import com.mna.items.artifice.EnderDisk;
import com.mna.items.artifice.EnderguardAmulet;
import com.mna.items.artifice.FactionSpecificSpellModifierRing;
import com.mna.items.artifice.FluidJug;
import com.mna.items.artifice.FortuneRing;
import com.mna.items.artifice.HealingPoultice;
import com.mna.items.artifice.HellfireStaff;
import com.mna.items.artifice.HellfireTrident;
import com.mna.items.artifice.InfiniteFluidJug;
import com.mna.items.artifice.ItemFactionHorn;
import com.mna.items.artifice.ItemTransitoryTunnel;
import com.mna.items.artifice.Manifest;
import com.mna.items.artifice.PatterningPrism;
import com.mna.items.artifice.PilgrimStaff;
import com.mna.items.artifice.RecipeCopyBook;
import com.mna.items.artifice.SpectralElytra;
import com.mna.items.artifice.SpellModifierRing;
import com.mna.items.artifice.ThaumaturgicCompass;
import com.mna.items.artifice.WardingAmulet;
import com.mna.items.artifice.WitherguardAmulet;
import com.mna.items.artifice.charms.BoneFeatherCharm;
import com.mna.items.artifice.charms.CoalFeatherCharm;
import com.mna.items.artifice.charms.ContingencyCharm;
import com.mna.items.artifice.charms.EnderfeatherCharm;
import com.mna.items.artifice.charms.ReedFeatherCharm;
import com.mna.items.artifice.curio.AntidoteBracelet;
import com.mna.items.artifice.curio.EldrinBracelet;
import com.mna.items.artifice.curio.EmberglowBracelet;
import com.mna.items.artifice.curio.FortifyingAmulet;
import com.mna.items.artifice.curio.ItemEldritchOrb;
import com.mna.items.artifice.curio.PrismaticAmulet;
import com.mna.items.artifice.curio.TrickeryBracelet;
import com.mna.items.base.INoCreativeTab;
import com.mna.items.constructs.BellOfBidding;
import com.mna.items.constructs.ConstructRepairKit;
import com.mna.items.constructs.ItemMagicBroom;
import com.mna.items.constructs.parts.arms.ConstructPartAxeArmLeft;
import com.mna.items.constructs.parts.arms.ConstructPartAxeArmRight;
import com.mna.items.constructs.parts.arms.ConstructPartBladeArmLeft;
import com.mna.items.constructs.parts.arms.ConstructPartBladeArmRight;
import com.mna.items.constructs.parts.arms.ConstructPartCasterArmLeft;
import com.mna.items.constructs.parts.arms.ConstructPartCasterArmRight;
import com.mna.items.constructs.parts.arms.ConstructPartFishingArmLeft;
import com.mna.items.constructs.parts.arms.ConstructPartFishingArmRight;
import com.mna.items.constructs.parts.arms.ConstructPartFluidNozzleLeft;
import com.mna.items.constructs.parts.arms.ConstructPartFluidNozzleRight;
import com.mna.items.constructs.parts.arms.ConstructPartGrabberArmLeft;
import com.mna.items.constructs.parts.arms.ConstructPartGrabberArmRight;
import com.mna.items.constructs.parts.arms.ConstructPartHammerArmLeft;
import com.mna.items.constructs.parts.arms.ConstructPartHammerArmRight;
import com.mna.items.constructs.parts.arms.ConstructPartManaCannonLeft;
import com.mna.items.constructs.parts.arms.ConstructPartManaCannonRight;
import com.mna.items.constructs.parts.arms.ConstructPartShieldArmLeft;
import com.mna.items.constructs.parts.arms.ConstructPartShieldArmRight;
import com.mna.items.constructs.parts.head.ConstructPartBasicHead;
import com.mna.items.constructs.parts.head.ConstructPartHornHead;
import com.mna.items.constructs.parts.head.ConstructPartSmartHead;
import com.mna.items.constructs.parts.legs.ConstructPartBasicLegs;
import com.mna.items.constructs.parts.legs.ConstructPartEnderLegs;
import com.mna.items.constructs.parts.legs.ConstructPartReinforcedLegs;
import com.mna.items.constructs.parts.legs.ConstructPartRocketLegs;
import com.mna.items.constructs.parts.torso.ConstructPartArmorTorso;
import com.mna.items.constructs.parts.torso.ConstructPartBasicTorso;
import com.mna.items.constructs.parts.torso.ConstructPartManaTorso;
import com.mna.items.constructs.parts.torso.ConstructPartStorageTorso;
import com.mna.items.constructs.parts.torso.ConstructPartTankTorso;
import com.mna.items.food.ClayMug;
import com.mna.items.food.ManaTea;
import com.mna.items.manaweaving.ItemManaweaveBottle;
import com.mna.items.manaweaving.ItemManaweaverWand;
import com.mna.items.manaweaving.ManaweavingPatternPaper;
import com.mna.items.relic.AstroBlade;
import com.mna.items.relic.BoundCharm;
import com.mna.items.relic.CrystallizedWind;
import com.mna.items.relic.MithionsMagnificentMbag;
import com.mna.items.relic.RunicMalus;
import com.mna.items.relic.ScrollOfIcarianFlight;
import com.mna.items.ritual.FlatLandsBook;
import com.mna.items.ritual.Mote;
import com.mna.items.ritual.PlayerCharm;
import com.mna.items.ritual.PractitionersPatch;
import com.mna.items.ritual.PractitionersPouch;
import com.mna.items.ritual.PractitionersPouchPatches;
import com.mna.items.ritual.PurifiedVinteumDust;
import com.mna.items.ritual.ThaumaturgicLink;
import com.mna.items.ritual.WizardChalk;
import com.mna.items.ritual.WorldCharm;
import com.mna.items.runes.BookOfMarks;
import com.mna.items.runes.ItemRuneMarking;
import com.mna.items.runes.MetalRitualRune;
import com.mna.items.runes.Rune;
import com.mna.items.runes.RuneMarkingPair;
import com.mna.items.runes.RunePattern;
import com.mna.items.runes.RunescribingRecipePaper;
import com.mna.items.runes.StoneRune;
import com.mna.items.sorcery.AnimusDust;
import com.mna.items.sorcery.Bangle;
import com.mna.items.sorcery.BoneScythe;
import com.mna.items.sorcery.BookOfRote;
import com.mna.items.sorcery.CrystalPhylactery;
import com.mna.items.sorcery.EnchantedVellum;
import com.mna.items.sorcery.EntityCrystal;
import com.mna.items.sorcery.FoxStaff;
import com.mna.items.sorcery.Grimoire;
import com.mna.items.sorcery.ItemManaGem;
import com.mna.items.sorcery.ItemModifierBook;
import com.mna.items.sorcery.ItemSpell;
import com.mna.items.sorcery.ItemTornJournalPage;
import com.mna.items.sorcery.MagicStaff;
import com.mna.items.sorcery.PhylacteryStaff;
import com.mna.items.sorcery.SightUnguent;
import com.mna.items.sorcery.SpellBook;
import com.mna.items.sorcery.Vellum;
import com.mna.items.sorcery.bound.BoundAxe;
import com.mna.items.sorcery.bound.BoundBow;
import com.mna.items.sorcery.bound.BoundShield;
import com.mna.items.sorcery.bound.BoundSword;
import com.mna.items.villager_lootables.LootPouch;
import com.mna.items.worldgen.ItemCloudBottle;
import com.mna.items.worldgen.WakebloomItem;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import com.mna.port.DeferredRegister;
import com.mna.port.RegistryObject;
import net.minecraft.core.registries.BuiltInRegistries;

@EventBusSubscriber(modid = "mna", bus = Bus.MOD)
public class ItemInit {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, "mna");
    public static final RegistryObject<Item> __DEBUG = ITEMS.register("debug_wand", () -> new MnADebugStick());
    public static final RegistryObject<CodexArcana> GUIDE_BOOK = ITEMS.register("guide_book", () -> new CodexArcana());
    public static final RegistryObject<Item> COUNCIL_HUD_BADGE = ITEMS.register("council_hud_badge_item", () -> new Item(new Properties()));
    public static final RegistryObject<Item> FEY_SUMMER_HUD_BADGE = ITEMS.register("fey_summer_hud_badge_item", () -> new Item(new Properties()));
    public static final RegistryObject<Item> FEY_WINTER_HUD_BADGE = ITEMS.register("fey_winter_hud_badge_item", () -> new Item(new Properties()));
    public static final RegistryObject<Item> UNDEAD_HUD_BADGE = ITEMS.register("undead_hud_badge_item", () -> new Item(new Properties()));
    public static final RegistryObject<Item> WAKEBLOOM_BLOCK_ITEM = ITEMS.register(
        "wakebloom", () -> new WakebloomItem(BlockInit.WAKEBLOOM.get(), new Properties())
    );
    public static final RegistryObject<AnimusDust> ANIMUS_DUST = ITEMS.register("animus_dust", () -> new AnimusDust());
    public static final RegistryObject<Item> ANIMATED_QUILL = ITEMS.register("animated_quill", () -> new Item(new Properties()));
    public static final RegistryObject<TieredItem> ARCANE_ASH = ITEMS.register("arcane_ash", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> ARCANE_COMPOUND = ITEMS.register("arcane_compound", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> ARCANIST_INK = ITEMS.register("arcanist_ink", () -> new TieredItem(new Properties().durability(128)));
    public static final RegistryObject<Vellum> VELLUM = ITEMS.register("vellum", () -> new Vellum());
    public static final RegistryObject<EnchantedVellum> ENCHANTED_VELLUM = ITEMS.register(
        "enchanted_vellum", () -> new EnchantedVellum(new Properties().rarity(Rarity.UNCOMMON).stacksTo(1))
    );
    public static final RegistryObject<Grimoire> GRIMOIRE = ITEMS.register("grimoire", () -> new Grimoire());
    public static final RegistryObject<Grimoire> GRIMOIRE_COUNCIL = ITEMS.register("grimoire_council", () -> new Grimoire(FactionIDs.COUNCIL, true));
    public static final RegistryObject<Grimoire> GRIMOIRE_FEY = ITEMS.register("grimoire_fey", () -> new Grimoire(FactionIDs.FEY, true));
    public static final RegistryObject<Grimoire> GRIMOIRE_UNDEAD = ITEMS.register("grimoire_undead", () -> new Grimoire(FactionIDs.UNDEAD, true));
    public static final RegistryObject<Grimoire> GRIMOIRE_DEMON = ITEMS.register("grimoire_demon", () -> new Grimoire(FactionIDs.DEMONS, true));
    public static final RegistryObject<BookOfMarks> BOOK_MARKS = ITEMS.register("book_marks", () -> new BookOfMarks());
    public static final RegistryObject<PhylacteryStaff> STAFF_PHYLACTERY = ITEMS.register("staff_phylactery", () -> new PhylacteryStaff());
    public static final RegistryObject<SpellBook> SPELL_BOOK = ITEMS.register("spell_book", () -> new SpellBook(false));
    public static final RegistryObject<ItemSpell> SPELL = ITEMS.register("spell", () -> new ItemSpell());
    public static final RegistryObject<RecipeCopyBook> RECIPE_COPY_BOOK = ITEMS.register("recipe_copy_book", () -> new RecipeCopyBook());
    public static final RegistryObject<Bangle> BANGLE = ITEMS.register("bangle", () -> new Bangle(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_AMETHYST = ITEMS.register("staff_amethyst", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_AUM = ITEMS.register("staff_aum", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_BLUEICE = ITEMS.register("staff_blueice", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_CERUBLOSSOM = ITEMS.register("staff_cerublossom", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_CHIMERITE = ITEMS.register("staff_chimerite", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_DESERTNOVA = ITEMS.register("staff_desertnova", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_EMERALD = ITEMS.register("staff_emerald", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_GLASS = ITEMS.register("staff_glass", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_GOLD = ITEMS.register("staff_gold", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_ICE = ITEMS.register("staff_ice", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_IRON = ITEMS.register("staff_iron", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_LAPIS = ITEMS.register("staff_lapis", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_NETHERQUARTZ = ITEMS.register("staff_netherquartz", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_PRISMARINECRYSTAL = ITEMS.register("staff_prismarinecrystal", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_PRISMARINESHARD = ITEMS.register("staff_prismarineshard", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_REDSTONE = ITEMS.register("staff_redstone", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_SKULL = ITEMS.register("staff_skull", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_SKULL_ALT = ITEMS.register("staff_skull_alt", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_TARMA = ITEMS.register("staff_tarma", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_VINTEUM = ITEMS.register("staff_vinteum", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_WAKEBLOOM = ITEMS.register("staff_wakebloom", () -> new MagicStaff(4.0F));
    public static final RegistryObject<MagicStaff> STAFF_FOX = ITEMS.register("staff_fox", () -> new FoxStaff(4.0F));
    public static final RegistryObject<MagicStaff> BONE_SCYTHE = ITEMS.register("bone_scythe", () -> new BoneScythe(6.0F));
    public static final RegistryObject<ItemCloudBottle> CLOUD_IN_A_BOTTLE = ITEMS.register("cloud_in_a_bottle", () -> new ItemCloudBottle());
    public static final RegistryObject<PrismaticAmulet> PROJECTILE_AMULET = ITEMS.register("projectile_amulet", () -> new PrismaticAmulet(250.0F));
    public static final RegistryObject<FortifyingAmulet> CRIT_IMMUNITY_AMULET = ITEMS.register("crit_immune", () -> new FortifyingAmulet(250.0F));
    public static final RegistryObject<PatterningPrism> LODESTAR_COPIER = ITEMS.register("lodestar_copier", () -> new PatterningPrism());
    public static final RegistryObject<TieredItem> BONE_ASH = ITEMS.register("bone_ash", () -> new TieredItem(new Properties()));
    public static final RegistryObject<Item> RAW_VINTEUM = ITEMS.register("raw_vinteum", () -> new Item(new Properties()));
    public static final RegistryObject<BubbleBoatItem> BUBBLE_BOAT = ITEMS.register("bubble_boat", () -> new BubbleBoatItem(0));
    public static final RegistryObject<BubbleBoatItem> BRIMSTONE_BOAT = ITEMS.register("brimstone_boat", () -> new BubbleBoatItem(1));
    public static final RegistryObject<Item> CHIMERITE_GEM = ITEMS.register("chimerite_gem", () -> new Item(new Properties()));
    public static final RegistryObject<Item> TRANSMUTED_SILVER = ITEMS.register("transmuted_silver", () -> new Item(new Properties()));
    public static final RegistryObject<CrystalPhylactery> CRYSTAL_PHYLACTERY = ITEMS.register("crystal_phylactery", () -> new CrystalPhylactery());
    public static final RegistryObject<CrystalOfMemories> CRYSTAL_OF_MEMORIES = ITEMS.register("crystal_of_memories", () -> new CrystalOfMemories());
    public static final RegistryObject<ItemEldritchOrb> ELDRITCH_ORB = ITEMS.register("eldritch_orb", () -> new ItemEldritchOrb());
    public static final RegistryObject<TieredItem> COWL_OF_CONSUMPTION = ITEMS.register(
        "cowl_of_consumption", () -> new TieredItem(new Properties().rarity(Rarity.EPIC))
    );
    public static final RegistryObject<EnderDisk> ENDER_DISK = ITEMS.register("ender_disc", () -> new EnderDisk());
    public static final RegistryObject<EntityCrystal> ENTITY_ENTRAPMENT_CRYSTAL = ITEMS.register("entrapment_crystal", () -> new EntityCrystal());
    public static final RegistryObject<Item> FLAT_LANDS_BOOK = ITEMS.register("flat_lands_book", () -> new FlatLandsBook());
    public static final RegistryObject<Manifest> FILTER_ITEM = ITEMS.register("filter_item", () -> new Manifest());
    public static final RegistryObject<HellfireStaff> HELLFIRE_STAFF = ITEMS.register("hellfire_staff", () -> new HellfireStaff());
    public static final RegistryObject<HealingPoultice> HEALING_POULTICE = ITEMS.register("healing_poultice", () -> new HealingPoultice());
    public static final RegistryObject<LootPouch> HERBALIST_POUCH = ITEMS.register("herbalist_pouch", () -> new LootPouch(MATags.Items.HERBALIST_POUCH_ITEMS));
    public static final RegistryObject<LootPouch> INSCRIPTIONIST_POUCH = ITEMS.register(
        "inscriptionist_pouch", () -> new LootPouch(MATags.Items.INSCRIPTIONIST_POUCH_ITEMS)
    );
    public static final RegistryObject<LootPouch> WEAVERS_POUCH = ITEMS.register("weaver_pouch", () -> new LootPouch(MATags.Items.WEAVER_POUCH_ITEMS, is -> {
        if (is.getItem() == ItemInit.MANAWEAVE_BOTTLE.get()) {
            ItemManaweaveBottle.setRandomPattern(is);
        }
    }));
    public static final RegistryObject<TieredItem> SACHET_EARTH = ITEMS.register("sachet_earth", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> SACHET_AIR = ITEMS.register("sachet_air", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> SACHET_WATER = ITEMS.register("sachet_water", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> SACHET_FIRE = ITEMS.register("sachet_fire", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> SACHET_ENDER = ITEMS.register("sachet_ender", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> SACHET_ARCANE = ITEMS.register("sachet_arcane", () -> new TieredItem(new Properties()));
    public static final RegistryObject<ItemTornJournalPage> TORN_JOURNAL_PAGE = ITEMS.register("torn_journal_page", () -> new ItemTornJournalPage(false));
    public static final RegistryObject<ItemTornJournalPage> SPELL_PART_THESIS = ITEMS.register("spell_part_thesis", () -> new ItemTornJournalPage(true));
    public static final RegistryObject<TieredItem> MARK_OF_THE_FEY = ITEMS.register("mark_of_the_fey", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> MARK_OF_THE_COUNCIL = ITEMS.register("mark_of_the_council", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> MARK_OF_THE_NETHER = ITEMS.register("mark_of_the_nether", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> MARK_OF_THE_UNDEAD = ITEMS.register("mark_of_the_undead", () -> new TieredItem(new Properties()));
    public static final RegistryObject<ItemFactionHorn> FACTION_HORN_COUNCIL = ITEMS.register(
        "faction_horn_council", () -> new ItemFactionHorn(FactionIDs.COUNCIL)
    );
    public static final RegistryObject<ItemFactionHorn> FACTION_HORN_DEMONS = ITEMS.register(
        "faction_horn_demons", () -> new ItemFactionHorn(FactionIDs.DEMONS)
    );
    public static final RegistryObject<ItemFactionHorn> FACTION_HORN_FEY = ITEMS.register("faction_horn_fey", () -> new ItemFactionHorn(FactionIDs.FEY));
    public static final RegistryObject<ItemFactionHorn> FACTION_HORN_UNDEAD = ITEMS.register(
        "faction_horn_undead", () -> new ItemFactionHorn(FactionIDs.UNDEAD)
    );
    public static final RegistryObject<ItemMagicBroom> MAGIC_BROOM = ITEMS.register("magic_broom", () -> new ItemMagicBroom(0));
    public static final RegistryObject<ItemMagicBroom> VORTEX_BROOM = ITEMS.register("vortex_broom", () -> new ItemMagicBroom(1));
    public static final RegistryObject<ItemManaGem> MANA_CRYSTAL_FRAGMENT = ITEMS.register(
        "mana_crystal_fragment", () -> new ItemManaGem(new Properties(), 250.0F)
    );
    public static final RegistryObject<ItemManaGem> MINOR_MANA_GEM = ITEMS.register("minor_mana_gem", () -> new ItemManaGem(new Properties(), 1500.0F));
    public static final RegistryObject<ItemManaGem> MAJOR_MANA_GEM = ITEMS.register("major_mana_gem", () -> new ItemManaGem(new Properties(), 15000.0F));
    public static final RegistryObject<ItemManaweaverWand> MANAWEAVER_WAND = ITEMS.register(
        "manaweaver_wand", () -> new ItemManaweaverWand(new Properties().durability(100))
    );
    public static final RegistryObject<ItemManaweaverWand> MANAWEAVER_WAND_ADVANCED = ITEMS.register("manaweaver_wand_advanced", () -> new ItemManaweaverWand());
    public static final RegistryObject<ItemManaweaverWand> MANAWEAVER_WAND_IMPROVISED = ITEMS.register(
        "improvised_manaweaver_wand", () -> new ItemManaweaverWand(new Properties().durability(5))
    );
    public static final RegistryObject<ItemManaweaveBottle> MANAWEAVE_BOTTLE = ITEMS.register("manaweave_bottle", () -> new ItemManaweaveBottle());
    public static final RegistryObject<ItemModifierBook> MODIFIER_BOOK = ITEMS.register("modifier_book", () -> new ItemModifierBook());
    public static final RegistryObject<RunescribingRecipePaper> RECIPE_SCRAP_RUNESCRIBING = ITEMS.register(
        "runescribing_recipe_paper", () -> new RunescribingRecipePaper()
    );
    public static final RegistryObject<ManaweavingPatternPaper> RECIPE_SCRAP_MANAWEAVING_PATTERN = ITEMS.register(
        "manaweaving_pattern_recipe_paper", () -> new ManaweavingPatternPaper()
    );
    public static final RegistryObject<ThaumaturgicLink> THAUMATURGIC_LINK = ITEMS.register("thaumaturgic_link", () -> new ThaumaturgicLink());
    public static final RegistryObject<ThaumaturgicCompass> THAUMATURGIC_COMPASS = ITEMS.register("thaumaturgic_compass", () -> new ThaumaturgicCompass());
    public static final RegistryObject<PlayerCharm> PLAYER_CHARM = ITEMS.register("player_charm", () -> new PlayerCharm());
    public static final RegistryObject<TieredItem> RITUAL_FOCUS_MINOR = ITEMS.register("ritual_focus_minor", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> RITUAL_FOCUS_LESSER = ITEMS.register("ritual_focus_lesser", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> RITUAL_FOCUS_GREATER = ITEMS.register("ritual_focus_greater", () -> new TieredItem(new Properties()));
    public static final RegistryObject<PractitionersPouch> PRACTITIONERS_POUCH = ITEMS.register("practitioners_pouch", () -> new PractitionersPouch());
    public static final RegistryObject<MithionsMagnificentMbag> MITHIONS_MAGNIFICENT_MBAG = ITEMS.register(
        "mithions_magnificent_mbag", () -> new MithionsMagnificentMbag()
    );
    public static final RegistryObject<PractitionersPatch> PATCH_DEPTH = ITEMS.register(
        "patch_depth", () -> new PractitionersPatch(PractitionersPouchPatches.DEPTH, 1, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_DEPTH_2 = ITEMS.register(
        "patch_depth_2", () -> new PractitionersPatch(PractitionersPouchPatches.DEPTH, 2, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_SPEED = ITEMS.register(
        "patch_speed", () -> new PractitionersPatch(PractitionersPouchPatches.SPEED, 1, false)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_SPEED_2 = ITEMS.register(
        "patch_speed_2", () -> new PractitionersPatch(PractitionersPouchPatches.SPEED, 2, false)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_SPEED_3 = ITEMS.register(
        "patch_speed_3", () -> new PractitionersPatch(PractitionersPouchPatches.SPEED, 3, false)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_GLYPH = ITEMS.register(
        "patch_glyph", () -> new PractitionersPatch(PractitionersPouchPatches.GLYPH, 1, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_MOTE = ITEMS.register(
        "patch_mote", () -> new PractitionersPatch(PractitionersPouchPatches.MOTE, 1, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_CONVEYANCE = ITEMS.register(
        "patch_conveyance", () -> new PractitionersPatch(PractitionersPouchPatches.CONVEYANCE, 1, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_RIFT = ITEMS.register(
        "patch_rift", () -> new PractitionersPatch(PractitionersPouchPatches.RIFT, 1, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_WEAVE = ITEMS.register(
        "patch_weave", () -> new PractitionersPatch(PractitionersPouchPatches.WEAVE, 1, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_COLLECTION = ITEMS.register(
        "patch_collection", () -> new PractitionersPatch(PractitionersPouchPatches.COLLECTION, 1, true)
    );
    public static final RegistryObject<PractitionersPatch> PATCH_VOID = ITEMS.register(
        "patch_void", () -> new PractitionersPatch(PractitionersPouchPatches.VOID, 1, true)
    );
    public static final RegistryObject<BookOfRote> ROTE_BOOK = ITEMS.register("book_of_rote", () -> new BookOfRote());
    public static final RegistryObject<TieredItem> CLAY_RUNE_PLATE = ITEMS.register("rune_clay_plate", () -> new TieredItem(new Properties()));
    public static final RegistryObject<RunePattern> RUNE_PATTERN = ITEMS.register("rune_pattern", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNESMITH_HAMMER = ITEMS.register(
        "runesmith_hammer", () -> new TieredItem(new Properties().durability(512)).setSneakBypass()
    );
    public static final RegistryObject<TieredItem> RUNESMITH_CHISEL = ITEMS.register("runesmith_chisel", () -> new TieredItem(new Properties().durability(256)));
    public static final RegistryObject<TieredItem> RUNIC_SILK = ITEMS.register("runic_silk", () -> new TieredItem(new Properties()));
    public static final RegistryObject<MetalRitualRune> RUNE_RITUAL_METAL = ITEMS.register("rune_ritual_metal", () -> new MetalRitualRune());
    public static final RegistryObject<RunePattern> RUNE_PATTERN_RITUAL_METAL = ITEMS.register("rune_pattern_ritual_metal", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_DEFENSE = ITEMS.register("rune_defense", () -> new Rune());
    public static final RegistryObject<RunePattern> RUNE_PATTERN_DEFENSE = ITEMS.register("rune_pattern_defense", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_AURA = ITEMS.register("rune_aura", () -> new Rune());
    public static final RegistryObject<RunePattern> RUNE_PATTERN_AURA = ITEMS.register("rune_pattern_aura", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_PROJECTION = ITEMS.register("rune_projection", () -> new Rune());
    public static final RegistryObject<RunePattern> RUNE_PATTERN_PROJECTION = ITEMS.register("rune_pattern_projection", () -> new RunePattern());
    public static final RegistryObject<ItemRuneMarking> RUNE_MARKING = ITEMS.register("rune_marking", () -> new ItemRuneMarking());
    public static final RegistryObject<RunePattern> RUNE_PATTERN_MARKING = ITEMS.register("rune_pattern_marking", () -> new RunePattern());
    public static final RegistryObject<RuneMarkingPair> RUNE_MARKING_PAIR = ITEMS.register("rune_marking_pair", () -> new RuneMarkingPair());
    public static final RegistryObject<TieredItem> CHARM_PATTERN_BASE = ITEMS.register("charm_pattern_base", () -> new RunePattern());
    public static final RegistryObject<TieredItem> CHARM_PATTERN = ITEMS.register("charm_pattern", () -> new Rune());
    public static final RegistryObject<TieredItem> RUNE_PATTERN_AIR = ITEMS.register("rune_pattern_air", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_AIR = ITEMS.register("rune_air", () -> new Rune());
    public static final RegistryObject<TieredItem> RUNE_PATTERN_EARTH = ITEMS.register("rune_pattern_earth", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_EARTH = ITEMS.register("rune_earth", () -> new Rune());
    public static final RegistryObject<TieredItem> RUNE_PATTERN_WATER = ITEMS.register("rune_pattern_water", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_WATER = ITEMS.register("rune_water", () -> new Rune());
    public static final RegistryObject<TieredItem> RUNE_PATTERN_FIRE = ITEMS.register("rune_pattern_fire", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_FIRE = ITEMS.register("rune_fire", () -> new Rune());
    public static final RegistryObject<TieredItem> RUNE_PATTERN_ENDER = ITEMS.register("rune_pattern_ender", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_ENDER = ITEMS.register("rune_ender", () -> new Rune());
    public static final RegistryObject<TieredItem> RUNE_PATTERN_ARCANE = ITEMS.register("rune_pattern_arcane", () -> new RunePattern());
    public static final RegistryObject<TieredItem> RUNE_ARCANE = ITEMS.register("rune_arcane", () -> new Rune());
    public static final RegistryObject<SpectralElytra> SPECTRAL_ELYTRA = ITEMS.register("spectral_elytra", () -> new SpectralElytra());
    public static final RegistryObject<StoneRune> STONE_RUNE_BLACK = ITEMS.register("stone_rune_black", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_BLANK = ITEMS.register("stone_rune_blank", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_BLUE = ITEMS.register("stone_rune_blue", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_BROWN = ITEMS.register("stone_rune_brown", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_CYAN = ITEMS.register("stone_rune_cyan", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_GRAY = ITEMS.register("stone_rune_gray", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_GREEN = ITEMS.register("stone_rune_green", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_LIGHT_BLUE = ITEMS.register("stone_rune_light_blue", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_LIGHT_GRAY = ITEMS.register("stone_rune_light_gray", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_LIME = ITEMS.register("stone_rune_lime", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_MAGENTA = ITEMS.register("stone_rune_magenta", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_ORANGE = ITEMS.register("stone_rune_orange", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_PINK = ITEMS.register("stone_rune_pink", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_PURPLE = ITEMS.register("stone_rune_purple", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_RED = ITEMS.register("stone_rune_red", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_WHITE = ITEMS.register("stone_rune_white", () -> new StoneRune());
    public static final RegistryObject<StoneRune> STONE_RUNE_YELLOW = ITEMS.register("stone_rune_yellow", () -> new StoneRune());
    public static final RegistryObject<PilgrimStaff> STAFF_PILGRIM = ITEMS.register("pilgrim_staff", () -> new PilgrimStaff());
    public static final RegistryObject<SightUnguent> SIGHT_UNGUENT = ITEMS.register("eldrin_sight_unguent", () -> new SightUnguent(new Properties(), 1));
    public static final RegistryObject<SightUnguent> WELLSPRING_SIGHT_UNGUENT = ITEMS.register(
        "wellspring_sight_unguent", () -> new SightUnguent(new Properties(), 0)
    );
    public static final RegistryObject<DowsingRod> WELLSPRING_DOWSING_ROD = ITEMS.register("dowsing_rod", () -> new DowsingRod());
    public static final RegistryObject<ItemTransitoryTunnel> TRANSITORY_TUNNEL = ITEMS.register("transitory_tunnel", () -> new ItemTransitoryTunnel());
    public static final RegistryObject<TieredItem> VINTEUM_DUST = ITEMS.register("vinteum_dust", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> VINTEUM_COATED_IRON = ITEMS.register("vinteum_coated_iron", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> VINTEUM_INGOT = ITEMS.register("vinteum_ingot", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> VINTEUM_INGOT_SUPERHEATED = ITEMS.register(
        "superheated_vinteum_ingot", () -> new TieredItem(new Properties())
    );
    public static final RegistryObject<PurifiedVinteumDust> PURIFIED_VINTEUM_DUST = ITEMS.register(
        "purified_vinteum_dust", () -> new PurifiedVinteumDust(new Properties())
    );
    public static final RegistryObject<Item> PURIFIED_VINTEUM_COATED_IRON = ITEMS.register(
        "purified_vinteum_coated_iron", () -> new TieredItem(new Properties())
    );
    public static final RegistryObject<TieredItem> PURIFIED_VINTEUM_INGOT = ITEMS.register("purified_vinteum_ingot", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> VINTEUM_INGOT_PURIFIED_SUPERHEATED = ITEMS.register(
        "superheated_purified_vinteum_ingot", () -> new TieredItem(new Properties())
    );
    public static final RegistryObject<MagicStaff> WAND_AMETHYST = ITEMS.register("wand_amethyst", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_AUM = ITEMS.register("wand_aum", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_BLUEICE = ITEMS.register("wand_blueice", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_CERUBLOSSOM = ITEMS.register("wand_cerublossom", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_CHIMERITE = ITEMS.register("wand_chimerite", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_DESERTNOVA = ITEMS.register("wand_desertnova", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_EMERALD = ITEMS.register("wand_emerald", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_GLASS = ITEMS.register("wand_glass", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_GOLD = ITEMS.register("wand_gold", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_ICE = ITEMS.register("wand_ice", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_IRON = ITEMS.register("wand_iron", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_LAPIS = ITEMS.register("wand_lapis", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_NETHERQUARTZ = ITEMS.register("wand_netherquartz", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_PRISMARINECRYSTAL = ITEMS.register("wand_prismarinecrystal", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_PRISMARINESHARD = ITEMS.register("wand_prismarineshard", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_REDSTONE = ITEMS.register("wand_redstone", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_SKULL = ITEMS.register("wand_skull", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_SKULL_ALT = ITEMS.register("wand_skull_alt", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_TARMA = ITEMS.register("wand_tarma", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_VINTEUM = ITEMS.register("wand_vinteum", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<MagicStaff> WAND_WAKEBLOOM = ITEMS.register("wand_wakebloom", () -> new MagicStaff(2.0F, -2.0F));
    public static final RegistryObject<WizardChalk> WIZARD_CHALK = ITEMS.register("wizard_chalk", () -> new WizardChalk());
    public static final RegistryObject<WandOfCloning> WAND_CLONE = ITEMS.register("wand_clone", () -> new WandOfCloning());
    public static final RegistryObject<FluidJug> FLUID_JUG = ITEMS.register("fluid_jug", () -> new FluidJug(BlockInit.FLUID_JUG.get()));
    public static final RegistryObject<InfiniteFluidJug> FLUID_JUG_INFINITE_WATER = ITEMS.register(
        "fluid_jug_infinite_water", () -> new InfiniteFluidJug(BlockInit.FLUID_JUG_INFINITE_WATER.get(), Fluids.WATER, false)
    );
    public static final RegistryObject<InfiniteFluidJug> FLUID_JUG_INFINITE_LAVA = ITEMS.register(
        "fluid_jug_infinite_lava", () -> new InfiniteFluidJug(BlockInit.FLUID_JUG_INFINITE_LAVA.get(), Fluids.LAVA, true)
    );
    public static final RegistryObject<RunicMalus> RUNIC_MALUS = ITEMS.register("runic_malus", () -> new RunicMalus());
    public static final RegistryObject<AstroBlade> ASTRO_BLADE = ITEMS.register("astro_blade", () -> new AstroBlade());
    public static final RegistryObject<HellfireTrident> HELLFIRE_TRIDENT = ITEMS.register("hellfire_trident", () -> new HellfireTrident());
    public static final RegistryObject<ScrollOfIcarianFlight> ICARIAN_FLIGHT = ITEMS.register("icarian_flight", () -> new ScrollOfIcarianFlight());
    public static final RegistryObject<CrystallizedWind> CRYSTALLIZED_WIND = ITEMS.register("crystallized_wind", () -> new CrystallizedWind());
    public static final RegistryObject<BoundCharm> BOUND_CHARM = ITEMS.register("bound_charm", () -> new BoundCharm());
    public static final RegistryObject<TieredItem> WITHERBONE = ITEMS.register("witherbone", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> LIVING_FLAME = ITEMS.register("living_flame", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> IRONBARK = ITEMS.register("ironbark", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> ELDRIN_RIFT = ITEMS.register("eldrin_rift", () -> new TieredItem(new Properties()));
    public static final RegistryObject<Item> RESONATING_LUMP = ITEMS.register("resonating_lump", () -> new Item(new Properties()));
    public static final RegistryObject<Item> RESONATING_DUST = ITEMS.register("resonating_dust", () -> new Item(new Properties()));
    public static final RegistryObject<ClayMug> CLAY_MUG = ITEMS.register("clay_mug", () -> new ClayMug());
    public static final RegistryObject<ManaTea> MANA_TEA = ITEMS.register("mana_coffee", () -> new ManaTea());
    public static final RegistryObject<Mote> MOTE_AIR = ITEMS.register("mote_air", () -> new Mote(Affinity.WIND, new Properties()));
    public static final RegistryObject<Mote> MOTE_EARTH = ITEMS.register("mote_earth", () -> new Mote(Affinity.EARTH, new Properties()));
    public static final RegistryObject<Mote> MOTE_FIRE = ITEMS.register("mote_fire", () -> new Mote(Affinity.FIRE, new Properties()));
    public static final RegistryObject<Mote> MOTE_WATER = ITEMS.register("mote_water", () -> new Mote(Affinity.WATER, new Properties()));
    public static final RegistryObject<Mote> MOTE_ARCANE = ITEMS.register("mote_arcane", () -> new Mote(Affinity.ARCANE, new Properties()));
    public static final RegistryObject<Mote> MOTE_ENDER = ITEMS.register("mote_ender", () -> new Mote(Affinity.ENDER, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_AIR = ITEMS.register("greater_mote_air", () -> new Mote(Affinity.WIND, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_EARTH = ITEMS.register("greater_mote_earth", () -> new Mote(Affinity.EARTH, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_FIRE = ITEMS.register("greater_mote_fire", () -> new Mote(Affinity.FIRE, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_WATER = ITEMS.register("greater_mote_water", () -> new Mote(Affinity.WATER, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_ARCANE = ITEMS.register("greater_mote_arcane", () -> new Mote(Affinity.ARCANE, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_ENDER = ITEMS.register("greater_mote_ender", () -> new Mote(Affinity.ENDER, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_LIGHTNING = ITEMS.register(
        "greater_mote_lightning", () -> new Mote(Affinity.LIGHTNING, new Properties())
    );
    public static final RegistryObject<Mote> GREATER_MOTE_ICE = ITEMS.register("greater_mote_ice", () -> new Mote(Affinity.ICE, new Properties()));
    public static final RegistryObject<Mote> GREATER_MOTE_HELLFIRE = ITEMS.register(
        "greater_mote_hellfire", () -> new Mote(Affinity.HELLFIRE, new Properties())
    );
    public static final RegistryObject<Mote> GREATER_MOTE_BLOOD = ITEMS.register("greater_mote_blood", () -> new Mote(Affinity.BLOOD, new Properties()));
    public static final RegistryObject<EnderfeatherCharm> BED_CHARM = ITEMS.register("bed_charm", () -> new EnderfeatherCharm());
    public static final RegistryObject<CoalFeatherCharm> BURN_CHARM = ITEMS.register("burn_charm", () -> new CoalFeatherCharm());
    public static final RegistryObject<ReedFeatherCharm> DROWN_CHARM = ITEMS.register("drown_charm", () -> new ReedFeatherCharm());
    public static final RegistryObject<TieredItem> BRIMSTONE_CHARM = ITEMS.register("brimstone_charm", () -> new TieredItem(new Properties()));
    public static final RegistryObject<BoneFeatherCharm> FALL_CHARM = ITEMS.register("fall_charm", () -> new BoneFeatherCharm());
    public static final RegistryObject<WorldCharm> WORLD_CHARM = ITEMS.register("world_charm", () -> new WorldCharm());
    public static final RegistryObject<ContingencyCharm> CC_DAMAGE_MINOR = ITEMS.register(
        "damage_charm_minor", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.DAMAGE, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_DEATH_MINOR = ITEMS.register(
        "death_charm_minor", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.DEATH, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_RAID_MINOR = ITEMS.register(
        "raid_charm_minor", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.FACTION_RAID, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_FALL_MINOR = ITEMS.register(
        "pre_fall_charm_minor", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.FALL, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_LOW_CR_MINOR = ITEMS.register(
        "low_cr_charm_minor", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.LOW_CASTING_RESOURCE, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_LOW_HEALTH_MINOR = ITEMS.register(
        "low_health_charm_minor", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.LOW_HEALTH, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_SUFFOCATE_MINOR = ITEMS.register(
        "suffocation_charm_minor", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.SUFFOCATION, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_DAMAGE_MAJOR = ITEMS.register(
        "damage_charm_major", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.DAMAGE, false, 20)
    );
    public static final RegistryObject<ContingencyCharm> CC_DEATH_MAJOR = ITEMS.register(
        "death_charm_major", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.DEATH, false)
    );
    public static final RegistryObject<ContingencyCharm> CC_RAID_MAJOR = ITEMS.register(
        "raid_charm_major", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.FACTION_RAID, false, 3)
    );
    public static final RegistryObject<ContingencyCharm> CC_FALL_MAJOR = ITEMS.register(
        "pre_fall_charm_major", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.FALL, false, 50)
    );
    public static final RegistryObject<ContingencyCharm> CC_LOW_CR_MAJOR = ITEMS.register(
        "low_cr_charm_major", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.LOW_CASTING_RESOURCE, false, 5)
    );
    public static final RegistryObject<ContingencyCharm> CC_LOW_HEALTH_MAJOR = ITEMS.register(
        "low_health_charm_major", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.LOW_HEALTH, false, 3)
    );
    public static final RegistryObject<ContingencyCharm> CC_SUFFOCATE_MAJOR = ITEMS.register(
        "suffocation_charm_major", () -> new ContingencyCharm(ContingencyCharm.ContingencyEvent.SUFFOCATION, false, 5)
    );
    public static final RegistryObject<ArcaneCrown> ARCANE_CROWN = ITEMS.register("arcane_crown", () -> new ArcaneCrown());
    public static final RegistryObject<BrokenMageArmor> BROKEN_HOOD = ITEMS.register("broken_hood", () -> new BrokenMageArmor(Type.HELMET));
    public static final RegistryObject<BrokenMageArmor> BROKEN_ROBES = ITEMS.register("broken_robes", () -> new BrokenMageArmor(Type.CHESTPLATE));
    public static final RegistryObject<BrokenMageArmor> BROKEN_LEGGINGS = ITEMS.register("broken_leggings", () -> new BrokenMageArmor(Type.LEGGINGS));
    public static final RegistryObject<BrokenMageArmor> BROKEN_BOOTS = ITEMS.register("broken_boots", () -> new BrokenMageArmor(Type.BOOTS));
    public static final RegistryObject<TieredItem> INFUSED_SILK = ITEMS.register("infused_silk", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> INFUSED_THREAD = ITEMS.register("infused_thread", () -> new TieredItem(new Properties()));
    public static final RegistryObject<DyeableMageArmor> MAGE_HOOD = ITEMS.register(
        "mage_hood", () -> new DyeableMageArmor(MAArmorMaterial.INFUSED_SILK, Type.HELMET, new Properties(), 0.25F, 0.01F)
    );
    public static final RegistryObject<DyeableMageArmor> MAGE_ROBES = ITEMS.register(
        "mage_robes", () -> new DyeableMageArmor(MAArmorMaterial.INFUSED_SILK, Type.CHESTPLATE, new Properties(), 0.25F, 0.01F)
    );
    public static final RegistryObject<DyeableMageArmor> MAGE_LEGGINGS = ITEMS.register(
        "mage_leggings", () -> new DyeableMageArmor(MAArmorMaterial.INFUSED_SILK, Type.LEGGINGS, new Properties(), 0.25F, 0.01F)
    );
    public static final RegistryObject<DyeableMageArmor> MAGE_BOOTS = ITEMS.register(
        "mage_boots", () -> new DyeableMageArmor(MAArmorMaterial.INFUSED_SILK, Type.BOOTS, new Properties(), 0.25F, 0.01F)
    );
    public static final RegistryObject<TieredItem> PATTERN_VINTEUM_NEEDLE = ITEMS.register(
        "pattern_vinteum_needle", () -> new TieredItem(new Properties().durability(4))
    );
    public static final RegistryObject<TieredItem> SORCEROUS_SEWING_SET = ITEMS.register(
        "sorcerous_sewing_set", () -> new TieredItem(new Properties().durability(4))
    );
    public static final RegistryObject<TieredItem> VINTEUM_NEEDLE = ITEMS.register("vinteum_needle", () -> new TieredItem(new Properties()));
    public static final RegistryObject<BoneArmorItem> BONE_ARMOR_HEAD = ITEMS.register(
        "bone_armor_head", () -> new BoneArmorItem(MAArmorMaterial.BONE, Type.HELMET, new Properties())
    );
    public static final RegistryObject<BoneArmorItem> BONE_ARMOR__CHEST = ITEMS.register(
        "bone_armor_chest", () -> new BoneArmorItem(MAArmorMaterial.BONE, Type.CHESTPLATE, new Properties())
    );
    public static final RegistryObject<BoneArmorItem> BONE_ARMOR__LEGGINGS = ITEMS.register(
        "bone_armor_leggings", () -> new BoneArmorItem(MAArmorMaterial.BONE, Type.LEGGINGS, new Properties())
    );
    public static final RegistryObject<BoneArmorItem> BONE_ARMOR__BOOTS = ITEMS.register(
        "bone_armor_boots", () -> new BoneArmorItem(MAArmorMaterial.BONE, Type.BOOTS, new Properties())
    );
    public static final RegistryObject<FeyArmorItem> FEY_ARMOR_HEAD = ITEMS.register(
        "fey_armor_head", () -> new FeyArmorItem(MAArmorMaterial.FEY, Type.HELMET, new Properties())
    );
    public static final RegistryObject<FeyArmorItem> FEY_ARMOR_CHEST = ITEMS.register(
        "fey_armor_chest", () -> new FeyArmorItem(MAArmorMaterial.FEY, Type.CHESTPLATE, new Properties())
    );
    public static final RegistryObject<FeyArmorItem> FEY_ARMOR_LEGGINGS = ITEMS.register(
        "fey_armor_leggings", () -> new FeyArmorItem(MAArmorMaterial.FEY, Type.LEGGINGS, new Properties())
    );
    public static final RegistryObject<FeyArmorItem> FEY_ARMOR_BOOTS = ITEMS.register(
        "fey_armor_boots", () -> new FeyArmorItem(MAArmorMaterial.FEY, Type.BOOTS, new Properties())
    );
    public static final RegistryObject<DemonArmorItem> DEMON_ARMOR_HEAD = ITEMS.register(
        "demon_armor_head", () -> new DemonArmorItem(MAArmorMaterial.DEMON, Type.HELMET, new Properties())
    );
    public static final RegistryObject<DemonArmorItem> DEMON_ARMOR_CHEST = ITEMS.register(
        "demon_armor_chest", () -> new DemonArmorItem(MAArmorMaterial.DEMON, Type.CHESTPLATE, new Properties())
    );
    public static final RegistryObject<DemonArmorItem> DEMON_ARMOR_LEGGINGS = ITEMS.register(
        "demon_armor_leggings", () -> new DemonArmorItem(MAArmorMaterial.DEMON, Type.LEGGINGS, new Properties())
    );
    public static final RegistryObject<DemonArmorItem> DEMON_ARMOR_BOOTS = ITEMS.register(
        "demon_armor_boots", () -> new DemonArmorItem(MAArmorMaterial.DEMON, Type.BOOTS, new Properties())
    );
    public static final RegistryObject<CouncilArmorItem> COUNCIL_ARMOR_HEAD = ITEMS.register(
        "council_armor_head", () -> new CouncilArmorItem(MAArmorMaterial.COUNCIL, Type.HELMET, new Properties())
    );
    public static final RegistryObject<CouncilArmorItem> COUNCIL_ARMOR__CHEST = ITEMS.register(
        "council_armor_chest", () -> new CouncilArmorItem(MAArmorMaterial.COUNCIL, Type.CHESTPLATE, new Properties())
    );
    public static final RegistryObject<CouncilArmorItem> COUNCIL_ARMOR__LEGGINGS = ITEMS.register(
        "council_armor_leggings", () -> new CouncilArmorItem(MAArmorMaterial.COUNCIL, Type.LEGGINGS, new Properties())
    );
    public static final RegistryObject<CouncilArmorItem> COUNCIL_ARMOR__BOOTS = ITEMS.register(
        "council_armor_boots", () -> new CouncilArmorItem(MAArmorMaterial.COUNCIL, Type.BOOTS, new Properties())
    );
    public static final RegistryObject<BookOfRote> PUNKIN_STAFF = ITEMS.register("pumpkin_staff", () -> new BookOfRote());
    public static final RegistryObject<AllfatherAxe> ALLFATHER_AXE = ITEMS.register("allfather_axe", () -> new AllfatherAxe());
    public static final RegistryObject<AllfatherAxeControl> ALLFATHER_AXE_CONTROL = ITEMS.register("allfather_axe_control", () -> new AllfatherAxeControl());
    public static final RegistryObject<Item> DEMON_LORD_AXE = ITEMS.register("demon_lord_axe", () -> new Item(new Properties().fireResistant()));
    public static final RegistryObject<Item> DEMON_LORD_SWORD = ITEMS.register("demon_lord_sword", () -> new Item(new Properties().fireResistant()));
    public static final RegistryObject<BoundSword> BOUND_SWORD = ITEMS.register("bound_sword", () -> new BoundSword(2.0F, -1.0F));
    public static final RegistryObject<BoundAxe> BOUND_AXE = ITEMS.register("bound_axe", () -> new BoundAxe(3.0F, -3.0F));
    public static final RegistryObject<BoundBow> BOUND_BOW = ITEMS.register("bound_bow", () -> new BoundBow());
    public static final RegistryObject<BoundShield> BOUND_SHIELD = ITEMS.register("bound_shield", () -> new BoundShield());
    public static final RegistryObject<Shuriken> SKELETON_SHURIKEN = ITEMS.register("skeleton_assassin_shuriken", () -> new Shuriken(new Properties()));
    public static final RegistryObject<Item> HAT_FEZ = ITEMS.register("hat_fez", () -> new Item(new Properties()));
    public static final RegistryObject<Item> HAT_TALL_COWBOY = ITEMS.register("hat_tall_cowboy", () -> new Item(new Properties()));
    public static final RegistryObject<Item> HAT_LARGE_WITCH = ITEMS.register("hat_large_witch", () -> new Item(new Properties()));
    public static final RegistryObject<Item> HAT_STYLED_SKULL = ITEMS.register("hat_styled_skull", () -> new Item(new Properties()));
    public static final RegistryObject<TieredItem> MUNDANE_BRACELET = ITEMS.register("mundane_bracelet", () -> new TieredItem(new Properties()));
    public static final RegistryObject<RunePattern> MUNDANE_BRACELET_PATTERN = ITEMS.register(
        "mundane_bracelet_pattern", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<AntidoteBracelet> ANTIDOTE_BRACELET = ITEMS.register("antidote_bracelet", () -> new AntidoteBracelet());
    public static final RegistryObject<EmberglowBracelet> EMBERGLOW_BRACELET = ITEMS.register(
        "emberglow_bracelet", () -> new EmberglowBracelet(new Properties().fireResistant().setNoRepair().rarity(Rarity.UNCOMMON), 1000.0F)
    );
    public static final RegistryObject<EldrinBracelet> ELDRIN_BRACELET = ITEMS.register(
        "eldrin_bracelet", () -> new EldrinBracelet(new Properties().setNoRepair().rarity(Rarity.UNCOMMON), 500.0F)
    );
    public static final RegistryObject<TrickeryBracelet> TRICKERY_BRACELET = ITEMS.register("trickery_bracelet", () -> new TrickeryBracelet());
    public static final RegistryObject<TieredItem> MUNDANE_RING = ITEMS.register("mundane_ring", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> BREAK_RING_LESSER = ITEMS.register("break_ring_lesser", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> BREAK_RING_GREATER = ITEMS.register("break_ring_greater", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> COLLECTOR_RING_LESSER = ITEMS.register("collector_ring_lesser", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> COLLECTOR_RING_GREATER = ITEMS.register("collector_ring_greater", () -> new TieredItem(new Properties()));
    public static final RegistryObject<RunePattern> MUNDANE_RING_PATTERN = ITEMS.register("mundane_ring_pattern", () -> new RunePattern(new Properties()));
    public static final RegistryObject<FortuneRing> FORTUNE_RING_MINOR = ITEMS.register(
        "fortune_ring_minor", () -> new FortuneRing(new Properties().rarity(Rarity.UNCOMMON), 250.0F)
    );
    public static final RegistryObject<FortuneRing> FORTUNE_RING = ITEMS.register(
        "fortune_ring", () -> new FortuneRing(new Properties().rarity(Rarity.RARE), 500.0F)
    );
    public static final RegistryObject<FortuneRing> FORTUNE_RING_GREATER = ITEMS.register(
        "fortune_ring_greater", () -> new FortuneRing(new Properties().rarity(Rarity.EPIC), 750.0F)
    );
    public static final RegistryObject<SpellModifierRing> SILK_TOUCH_RING = ITEMS.register(
        "silk_touch_ring", () -> new SpellModifierRing(new Properties().rarity(Rarity.RARE), 2500.0F)
    );
    public static final RegistryObject<SpellModifierRing> BLINK_PRECISION_RING = ITEMS.register(
        "blink_precision_ring", () -> new SpellModifierRing(new Properties().rarity(Rarity.EPIC), 1000.0F)
    );
    public static final RegistryObject<SpellModifierRing> AIR_CAST_RING = ITEMS.register(
        "air_cast_ring", () -> new SpellModifierRing(new Properties().rarity(Rarity.EPIC), 1500.0F)
    );
    public static final RegistryObject<FactionSpecificSpellModifierRing> BONE_RING = ITEMS.register(
        "bone_ring", () -> new FactionSpecificSpellModifierRing(new Properties().rarity(Rarity.EPIC), 1500.0F, FactionIDs.UNDEAD)
    );
    public static final RegistryObject<TieredItem> BELT_BUCKLE = ITEMS.register("belt_buckle", () -> new Rune());
    public static final RegistryObject<TieredItem> BELT_BUCKLE_PATTERN = ITEMS.register("pattern_belt_buckle", () -> new RunePattern());
    public static final RegistryObject<TieredItem> BELT_AFFINITY_LOCK = ITEMS.register("affinity_lock_belt", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> BELT_SELFISHNESS = ITEMS.register("selfish_belt", () -> new TieredItem(new Properties()));
    public static final RegistryObject<TieredItem> MUNDANE_AMULET_PATTERN = ITEMS.register("mundane_amulet_pattern", () -> new RunePattern(new Properties()));
    public static final RegistryObject<TieredItem> MUNDANE_AMULET = ITEMS.register("mundane_amulet", () -> new TieredItem(new Properties()));
    public static final RegistryObject<WardingAmulet> WARDING_AMULET = ITEMS.register("warding_amulet", () -> new WardingAmulet(new Properties(), 1000.0F));
    public static final RegistryObject<TieredItem> BATTLEMAGE_AMULET = ITEMS.register("battlemage_amulet", () -> new TieredItem(new Properties()));
    public static final RegistryObject<EnderguardAmulet> ENDERGUARD_AMULET = ITEMS.register(
        "enderguard_amulet", () -> new EnderguardAmulet(new Properties(), 1000.0F)
    );
    public static final RegistryObject<WitherguardAmulet> WITHERGUARD_AMULET = ITEMS.register(
        "witherguard_amulet", () -> new WitherguardAmulet(new Properties(), 150.0F)
    );
    public static final RegistryObject<Item> DANCE_MIX = ITEMS.register(
        "strange_record", () -> new Item(new Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.JUKEBOX_SONG, com.mna.api.tools.RLoc.create("music_big_car_theft"))))
    );
    public static final RegistryObject<BellOfBidding> BELL_OF_BIDDING = ITEMS.register("bell_of_bidding", () -> new BellOfBidding());
    public static final RegistryObject<ConstructRepairKit> CONSTRUCT_REPAIR_KIT = ITEMS.register("construct_repair_kit", () -> new ConstructRepairKit());
    public static final RegistryObject<Rune> CONSTRUCT_RUNE_ROD = ITEMS.register("constructs/rune_rod", () -> new Rune(new Properties()));
    public static final RegistryObject<Rune> CONSTRUCT_RUNE_TORSO = ITEMS.register("constructs/rune_torso", () -> new Rune(new Properties()));
    public static final RegistryObject<Rune> CONSTRUCT_RUNE_HIPS = ITEMS.register("constructs/rune_hips", () -> new Rune(new Properties()));
    public static final RegistryObject<Rune> CONSTRUCT_RUNE_HAMMER = ITEMS.register("constructs/rune_hammer", () -> new Rune(new Properties()));
    public static final RegistryObject<Rune> CONSTRUCT_RUNE_CLAW = ITEMS.register("constructs/rune_claw", () -> new Rune(new Properties()));
    public static final RegistryObject<Rune> CONSTRUCT_RUNE_HEAD = ITEMS.register("constructs/rune_head", () -> new Rune(new Properties()));
    public static final RegistryObject<Rune> CONSTRUCT_RUNE_AXE = ITEMS.register("constructs/rune_axe", () -> new Rune(new Properties()));
    public static final RegistryObject<RunePattern> CONSTRUCT_RUNE_PATTERN_ROD = ITEMS.register(
        "constructs/rune_pattern_rod", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<RunePattern> CONSTRUCT_RUNE_PATTERN_TORSO = ITEMS.register(
        "constructs/rune_pattern_torso", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<RunePattern> CONSTRUCT_RUNE_PATTERN_HIPS = ITEMS.register(
        "constructs/rune_pattern_hips", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<RunePattern> CONSTRUCT_RUNE_PATTERN_HAMMER = ITEMS.register(
        "constructs/rune_pattern_hammer", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<RunePattern> CONSTRUCT_RUNE_PATTERN_CLAW = ITEMS.register(
        "constructs/rune_pattern_claw", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<RunePattern> CONSTRUCT_RUNE_PATTERN_HEAD = ITEMS.register(
        "constructs/rune_pattern_head", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<RunePattern> CONSTRUCT_RUNE_PATTERN_AXE = ITEMS.register(
        "constructs/rune_pattern_axe", () -> new RunePattern(new Properties())
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_WICKERWOOD = ITEMS.register(
        "constructs/construct_basic_head_wickerwood", () -> new ConstructPartBasicHead(ConstructMaterial.WICKERWOOD)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_WICKERWOOD = ITEMS.register(
        "constructs/construct_basic_torso_wickerwood", () -> new ConstructPartBasicTorso(ConstructMaterial.WICKERWOOD)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_WICKERWOOD = ITEMS.register(
        "constructs/construct_storage_torso_wickerwood", () -> new ConstructPartStorageTorso(ConstructMaterial.WICKERWOOD)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_WICKERWOOD = ITEMS.register(
        "constructs/construct_basic_legs_wickerwood", () -> new ConstructPartBasicLegs(ConstructMaterial.WICKERWOOD)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_WICKERWOOD = ITEMS.register(
        "constructs/construct_fishing_rod_left_wickerwood", () -> new ConstructPartFishingArmLeft(ConstructMaterial.WICKERWOOD)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_WICKERWOOD = ITEMS.register(
        "constructs/construct_fishing_rod_right_wickerwood", () -> new ConstructPartFishingArmRight(ConstructMaterial.WICKERWOOD)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_WICKERWOOD = ITEMS.register(
        "constructs/construct_blade_arm_left_wickerwood", () -> new ConstructPartBladeArmLeft(ConstructMaterial.WICKERWOOD, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_WICKERWOOD = ITEMS.register(
        "constructs/construct_blade_arm_right_wickerwood", () -> new ConstructPartBladeArmRight(ConstructMaterial.WICKERWOOD, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_WICKERWOOD = ITEMS.register(
        "constructs/construct_hammer_arm_left_wickerwood", () -> new ConstructPartHammerArmLeft(ConstructMaterial.WICKERWOOD, 1.0F, -2.8F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_WICKERWOOD = ITEMS.register(
        "constructs/construct_hammer_arm_right_wickerwood", () -> new ConstructPartHammerArmRight(ConstructMaterial.WICKERWOOD, 1.0F, -2.8F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_WICKERWOOD = ITEMS.register(
        "constructs/construct_grabber_arm_left_wickerwood", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.WICKERWOOD, 1)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_WICKERWOOD = ITEMS.register(
        "constructs/construct_grabber_arm_right_wickerwood", () -> new ConstructPartGrabberArmRight(ConstructMaterial.WICKERWOOD, 1)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_WICKERWOOD = ITEMS.register(
        "constructs/construct_axe_arm_left_wickerwood", () -> new ConstructPartAxeArmLeft(ConstructMaterial.WICKERWOOD, 6.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_WICKERWOOD = ITEMS.register(
        "constructs/construct_axe_arm_right_wickerwood", () -> new ConstructPartAxeArmRight(ConstructMaterial.WICKERWOOD, 6.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_WOOD = ITEMS.register(
        "constructs/construct_basic_head_wood", () -> new ConstructPartBasicHead(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartSmartHead> CONSTRUCT_SMART_HEAD_WOOD = ITEMS.register(
        "constructs/construct_smart_head_wood", () -> new ConstructPartSmartHead(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartHornHead> CONSTRUCT_HORN_HEAD_WOOD = ITEMS.register(
        "constructs/construct_horn_head_wood", () -> new ConstructPartHornHead(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_WOOD = ITEMS.register(
        "constructs/construct_basic_torso_wood", () -> new ConstructPartBasicTorso(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_WOOD = ITEMS.register(
        "constructs/construct_basic_legs_wood", () -> new ConstructPartBasicLegs(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartReinforcedLegs> CONSTRUCT_REINFORCED_LEGS_WOOD = ITEMS.register(
        "constructs/construct_reinforced_legs_wood", () -> new ConstructPartReinforcedLegs(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartEnderLegs> CONSTRUCT_ENDER_LEGS_WOOD = ITEMS.register(
        "constructs/construct_ender_legs_wood", () -> new ConstructPartEnderLegs(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartRocketLegs> CONSTRUCT_ROCKET_LEGS_WOOD = ITEMS.register(
        "constructs/construct_rocket_legs_wood", () -> new ConstructPartRocketLegs(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_WOOD = ITEMS.register(
        "constructs/construct_fishing_rod_left_wood", () -> new ConstructPartFishingArmLeft(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_fishing_rod_right_wood", () -> new ConstructPartFishingArmRight(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_WOOD = ITEMS.register(
        "constructs/construct_blade_arm_left_wood", () -> new ConstructPartBladeArmLeft(ConstructMaterial.WOOD, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_blade_arm_right_wood", () -> new ConstructPartBladeArmRight(ConstructMaterial.WOOD, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_WOOD = ITEMS.register(
        "constructs/construct_hammer_arm_left_wood", () -> new ConstructPartHammerArmLeft(ConstructMaterial.WOOD, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_hammer_arm_right_wood", () -> new ConstructPartHammerArmRight(ConstructMaterial.WOOD, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_WOOD = ITEMS.register(
        "constructs/construct_grabber_arm_left_wood", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.WOOD, 1)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_grabber_arm_right_wood", () -> new ConstructPartGrabberArmRight(ConstructMaterial.WOOD, 1)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_WOOD = ITEMS.register(
        "constructs/construct_axe_arm_left_wood", () -> new ConstructPartAxeArmLeft(ConstructMaterial.WOOD, 6.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_axe_arm_right_wood", () -> new ConstructPartAxeArmRight(ConstructMaterial.WOOD, 6.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartShieldArmLeft> CONSTRUCT_SHIELD_ARM_LEFT_WOOD = ITEMS.register(
        "constructs/construct_shield_arm_left_wood", () -> new ConstructPartShieldArmLeft(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartShieldArmRight> CONSTRUCT_SHIELD_ARM_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_shield_arm_right_wood", () -> new ConstructPartShieldArmRight(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartManaCannonLeft> CONSTRUCT_MANA_CANNON_LEFT_WOOD = ITEMS.register(
        "constructs/construct_mana_cannon_left_wood", () -> new ConstructPartManaCannonLeft(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartManaCannonRight> CONSTRUCT_MANA_CANNON_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_mana_cannon_right_wood", () -> new ConstructPartManaCannonRight(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartFluidNozzleLeft> CONSTRUCT_FLUID_NOZZLE_LEFT_WOOD = ITEMS.register(
        "constructs/construct_fluid_nozzle_left_wood", () -> new ConstructPartFluidNozzleLeft(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartFluidNozzleRight> CONSTRUCT_FLUID_NOZZLE_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_fluid_nozzle_right_wood", () -> new ConstructPartFluidNozzleRight(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartCasterArmLeft> CONSTRUCT_CASTER_ARM_LEFT_WOOD = ITEMS.register(
        "constructs/construct_caster_arm_left_wood", () -> new ConstructPartCasterArmLeft(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartCasterArmRight> CONSTRUCT_CASTER_ARM_RIGHT_WOOD = ITEMS.register(
        "constructs/construct_caster_arm_right_wood", () -> new ConstructPartCasterArmRight(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartArmorTorso> CONSTRUCT_ARMOR_TORSO_WOOD = ITEMS.register(
        "constructs/construct_armor_torso_wood", () -> new ConstructPartArmorTorso(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartManaTorso> CONSTRUCT_MANA_TORSO_WOOD = ITEMS.register(
        "constructs/construct_mana_torso_wood", () -> new ConstructPartManaTorso(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_WOOD = ITEMS.register(
        "constructs/construct_storage_torso_wood", () -> new ConstructPartStorageTorso(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartTankTorso> CONSTRUCT_TANK_TORSO_WOOD = ITEMS.register(
        "constructs/construct_tank_torso_wood", () -> new ConstructPartTankTorso(ConstructMaterial.WOOD)
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_STONE = ITEMS.register(
        "constructs/construct_basic_head_stone", () -> new ConstructPartBasicHead(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartSmartHead> CONSTRUCT_SMART_HEAD_STONE = ITEMS.register(
        "constructs/construct_smart_head_stone", () -> new ConstructPartSmartHead(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartHornHead> CONSTRUCT_HORN_HEAD_STONE = ITEMS.register(
        "constructs/construct_horn_head_stone", () -> new ConstructPartHornHead(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_STONE = ITEMS.register(
        "constructs/construct_basic_torso_stone", () -> new ConstructPartBasicTorso(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_STONE = ITEMS.register(
        "constructs/construct_basic_legs_stone", () -> new ConstructPartBasicLegs(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartReinforcedLegs> CONSTRUCT_REINFORCED_LEGS_STONE = ITEMS.register(
        "constructs/construct_reinforced_legs_stone", () -> new ConstructPartReinforcedLegs(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartEnderLegs> CONSTRUCT_ENDER_LEGS_STONE = ITEMS.register(
        "constructs/construct_ender_legs_stone", () -> new ConstructPartEnderLegs(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartRocketLegs> CONSTRUCT_ROCKET_LEGS_STONE = ITEMS.register(
        "constructs/construct_rocket_legs_stone", () -> new ConstructPartRocketLegs(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_STONE = ITEMS.register(
        "constructs/construct_fishing_rod_left_stone", () -> new ConstructPartFishingArmLeft(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_STONE = ITEMS.register(
        "constructs/construct_fishing_rod_right_stone", () -> new ConstructPartFishingArmRight(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_STONE = ITEMS.register(
        "constructs/construct_blade_arm_left_stone", () -> new ConstructPartBladeArmLeft(ConstructMaterial.STONE, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_STONE = ITEMS.register(
        "constructs/construct_blade_arm_right_stone", () -> new ConstructPartBladeArmRight(ConstructMaterial.STONE, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_STONE = ITEMS.register(
        "constructs/construct_hammer_arm_left_stone", () -> new ConstructPartHammerArmLeft(ConstructMaterial.STONE, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_STONE = ITEMS.register(
        "constructs/construct_hammer_arm_right_stone", () -> new ConstructPartHammerArmRight(ConstructMaterial.STONE, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_STONE = ITEMS.register(
        "constructs/construct_grabber_arm_left_stone", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.STONE, 2)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_STONE = ITEMS.register(
        "constructs/construct_grabber_arm_right_stone", () -> new ConstructPartGrabberArmRight(ConstructMaterial.STONE, 2)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_STONE = ITEMS.register(
        "constructs/construct_axe_arm_left_stone", () -> new ConstructPartAxeArmLeft(ConstructMaterial.STONE, 7.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_STONE = ITEMS.register(
        "constructs/construct_axe_arm_right_stone", () -> new ConstructPartAxeArmRight(ConstructMaterial.STONE, 7.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartShieldArmLeft> CONSTRUCT_SHIELD_ARM_LEFT_STONE = ITEMS.register(
        "constructs/construct_shield_arm_left_stone", () -> new ConstructPartShieldArmLeft(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartShieldArmRight> CONSTRUCT_SHIELD_ARM_RIGHT_STONE = ITEMS.register(
        "constructs/construct_shield_arm_right_stone", () -> new ConstructPartShieldArmRight(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartManaCannonLeft> CONSTRUCT_MANA_CANNON_LEFT_STONE = ITEMS.register(
        "constructs/construct_mana_cannon_left_stone", () -> new ConstructPartManaCannonLeft(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartManaCannonRight> CONSTRUCT_MANA_CANNON_RIGHT_STONE = ITEMS.register(
        "constructs/construct_mana_cannon_right_stone", () -> new ConstructPartManaCannonRight(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartFluidNozzleLeft> CONSTRUCT_FLUID_NOZZLE_LEFT_STONE = ITEMS.register(
        "constructs/construct_fluid_nozzle_left_stone", () -> new ConstructPartFluidNozzleLeft(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartFluidNozzleRight> CONSTRUCT_FLUID_NOZZLE_RIGHT_STONE = ITEMS.register(
        "constructs/construct_fluid_nozzle_right_stone", () -> new ConstructPartFluidNozzleRight(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartCasterArmLeft> CONSTRUCT_CASTER_ARM_LEFT_STONE = ITEMS.register(
        "constructs/construct_caster_arm_left_stone", () -> new ConstructPartCasterArmLeft(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartCasterArmRight> CONSTRUCT_CASTER_ARM_RIGHT_STONE = ITEMS.register(
        "constructs/construct_caster_arm_right_stone", () -> new ConstructPartCasterArmRight(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartArmorTorso> CONSTRUCT_ARMOR_TORSO_STONE = ITEMS.register(
        "constructs/construct_armor_torso_stone", () -> new ConstructPartArmorTorso(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartManaTorso> CONSTRUCT_MANA_TORSO_STONE = ITEMS.register(
        "constructs/construct_mana_torso_stone", () -> new ConstructPartManaTorso(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_STONE = ITEMS.register(
        "constructs/construct_storage_torso_stone", () -> new ConstructPartStorageTorso(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartTankTorso> CONSTRUCT_TANK_TORSO_STONE = ITEMS.register(
        "constructs/construct_tank_torso_stone", () -> new ConstructPartTankTorso(ConstructMaterial.STONE)
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_BONE = ITEMS.register(
        "constructs/construct_basic_head_bone", () -> new ConstructPartBasicHead(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartSmartHead> CONSTRUCT_SMART_HEAD_BONE = ITEMS.register(
        "constructs/construct_smart_head_bone", () -> new ConstructPartSmartHead(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartHornHead> CONSTRUCT_HORN_HEAD_BONE = ITEMS.register(
        "constructs/construct_horn_head_bone", () -> new ConstructPartHornHead(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_BONE = ITEMS.register(
        "constructs/construct_basic_torso_bone", () -> new ConstructPartBasicTorso(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_BONE = ITEMS.register(
        "constructs/construct_basic_legs_bone", () -> new ConstructPartBasicLegs(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartReinforcedLegs> CONSTRUCT_REINFORCED_LEGS_BONE = ITEMS.register(
        "constructs/construct_reinforced_legs_bone", () -> new ConstructPartReinforcedLegs(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartEnderLegs> CONSTRUCT_ENDER_LEGS_BONE = ITEMS.register(
        "constructs/construct_ender_legs_bone", () -> new ConstructPartEnderLegs(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartRocketLegs> CONSTRUCT_ROCKET_LEGS_BONE = ITEMS.register(
        "constructs/construct_rocket_legs_bone", () -> new ConstructPartRocketLegs(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_BONE = ITEMS.register(
        "constructs/construct_fishing_rod_left_bone", () -> new ConstructPartFishingArmLeft(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_BONE = ITEMS.register(
        "constructs/construct_fishing_rod_right_bone", () -> new ConstructPartFishingArmRight(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_BONE = ITEMS.register(
        "constructs/construct_blade_arm_left_bone", () -> new ConstructPartBladeArmLeft(ConstructMaterial.BONE, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_BONE = ITEMS.register(
        "constructs/construct_blade_arm_right_bone", () -> new ConstructPartBladeArmRight(ConstructMaterial.BONE, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_BONE = ITEMS.register(
        "constructs/construct_hammer_arm_left_bone", () -> new ConstructPartHammerArmLeft(ConstructMaterial.BONE, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_BONE = ITEMS.register(
        "constructs/construct_hammer_arm_right_bone", () -> new ConstructPartHammerArmRight(ConstructMaterial.BONE, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_BONE = ITEMS.register(
        "constructs/construct_grabber_arm_left_bone", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.BONE, 1)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_BONE = ITEMS.register(
        "constructs/construct_grabber_arm_right_bone", () -> new ConstructPartGrabberArmRight(ConstructMaterial.BONE, 1)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_BONE = ITEMS.register(
        "constructs/construct_axe_arm_left_bone", () -> new ConstructPartAxeArmLeft(ConstructMaterial.BONE, 6.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_BONE = ITEMS.register(
        "constructs/construct_axe_arm_right_bone", () -> new ConstructPartAxeArmRight(ConstructMaterial.BONE, 6.0F, -3.2F)
    );
    public static final RegistryObject<ConstructPartShieldArmLeft> CONSTRUCT_SHIELD_ARM_LEFT_BONE = ITEMS.register(
        "constructs/construct_shield_arm_left_bone", () -> new ConstructPartShieldArmLeft(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartShieldArmRight> CONSTRUCT_SHIELD_ARM_RIGHT_BONE = ITEMS.register(
        "constructs/construct_shield_arm_right_bone", () -> new ConstructPartShieldArmRight(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartManaCannonLeft> CONSTRUCT_MANA_CANNON_LEFT_BONE = ITEMS.register(
        "constructs/construct_mana_cannon_left_bone", () -> new ConstructPartManaCannonLeft(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartManaCannonRight> CONSTRUCT_MANA_CANNON_RIGHT_BONE = ITEMS.register(
        "constructs/construct_mana_cannon_right_bone", () -> new ConstructPartManaCannonRight(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartFluidNozzleLeft> CONSTRUCT_FLUID_NOZZLE_LEFT_BONE = ITEMS.register(
        "constructs/construct_fluid_nozzle_left_bone", () -> new ConstructPartFluidNozzleLeft(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartFluidNozzleRight> CONSTRUCT_FLUID_NOZZLE_RIGHT_BONE = ITEMS.register(
        "constructs/construct_fluid_nozzle_right_bone", () -> new ConstructPartFluidNozzleRight(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartCasterArmLeft> CONSTRUCT_CASTER_ARM_LEFT_BONE = ITEMS.register(
        "constructs/construct_caster_arm_left_bone", () -> new ConstructPartCasterArmLeft(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartCasterArmRight> CONSTRUCT_CASTER_ARM_RIGHT_BONE = ITEMS.register(
        "constructs/construct_caster_arm_right_bone", () -> new ConstructPartCasterArmRight(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartArmorTorso> CONSTRUCT_ARMOR_TORSO_BONE = ITEMS.register(
        "constructs/construct_armor_torso_bone", () -> new ConstructPartArmorTorso(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartManaTorso> CONSTRUCT_MANA_TORSO_BONE = ITEMS.register(
        "constructs/construct_mana_torso_bone", () -> new ConstructPartManaTorso(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_BONE = ITEMS.register(
        "constructs/construct_storage_torso_bone", () -> new ConstructPartStorageTorso(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartTankTorso> CONSTRUCT_TANK_TORSO_BONE = ITEMS.register(
        "constructs/construct_tank_torso_bone", () -> new ConstructPartTankTorso(ConstructMaterial.BONE)
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_IRON = ITEMS.register(
        "constructs/construct_basic_head_iron", () -> new ConstructPartBasicHead(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartSmartHead> CONSTRUCT_SMART_HEAD_IRON = ITEMS.register(
        "constructs/construct_smart_head_iron", () -> new ConstructPartSmartHead(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartHornHead> CONSTRUCT_HORN_HEAD_IRON = ITEMS.register(
        "constructs/construct_horn_head_iron", () -> new ConstructPartHornHead(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_IRON = ITEMS.register(
        "constructs/construct_basic_torso_iron", () -> new ConstructPartBasicTorso(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_IRON = ITEMS.register(
        "constructs/construct_basic_legs_iron", () -> new ConstructPartBasicLegs(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartReinforcedLegs> CONSTRUCT_REINFORCED_LEGS_IRON = ITEMS.register(
        "constructs/construct_reinforced_legs_iron", () -> new ConstructPartReinforcedLegs(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartEnderLegs> CONSTRUCT_ENDER_LEGS_IRON = ITEMS.register(
        "constructs/construct_ender_legs_iron", () -> new ConstructPartEnderLegs(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartRocketLegs> CONSTRUCT_ROCKET_LEGS_IRON = ITEMS.register(
        "constructs/construct_rocket_legs_iron", () -> new ConstructPartRocketLegs(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_IRON = ITEMS.register(
        "constructs/construct_fishing_rod_left_iron", () -> new ConstructPartFishingArmLeft(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_IRON = ITEMS.register(
        "constructs/construct_fishing_rod_right_iron", () -> new ConstructPartFishingArmRight(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_IRON = ITEMS.register(
        "constructs/construct_blade_arm_left_iron", () -> new ConstructPartBladeArmLeft(ConstructMaterial.IRON, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_IRON = ITEMS.register(
        "constructs/construct_blade_arm_right_iron", () -> new ConstructPartBladeArmRight(ConstructMaterial.IRON, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_IRON = ITEMS.register(
        "constructs/construct_hammer_arm_left_iron", () -> new ConstructPartHammerArmLeft(ConstructMaterial.IRON, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_IRON = ITEMS.register(
        "constructs/construct_hammer_arm_right_iron", () -> new ConstructPartHammerArmRight(ConstructMaterial.IRON, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_IRON = ITEMS.register(
        "constructs/construct_grabber_arm_left_iron", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.IRON, 3)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_IRON = ITEMS.register(
        "constructs/construct_grabber_arm_right_iron", () -> new ConstructPartGrabberArmRight(ConstructMaterial.IRON, 3)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_IRON = ITEMS.register(
        "constructs/construct_axe_arm_left_iron", () -> new ConstructPartAxeArmLeft(ConstructMaterial.IRON, 6.0F, -3.1F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_IRON = ITEMS.register(
        "constructs/construct_axe_arm_right_iron", () -> new ConstructPartAxeArmRight(ConstructMaterial.IRON, 6.0F, -3.1F)
    );
    public static final RegistryObject<ConstructPartShieldArmLeft> CONSTRUCT_SHIELD_ARM_LEFT_IRON = ITEMS.register(
        "constructs/construct_shield_arm_left_iron", () -> new ConstructPartShieldArmLeft(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartShieldArmRight> CONSTRUCT_SHIELD_ARM_RIGHT_IRON = ITEMS.register(
        "constructs/construct_shield_arm_right_iron", () -> new ConstructPartShieldArmRight(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartManaCannonLeft> CONSTRUCT_MANA_CANNON_LEFT_IRON = ITEMS.register(
        "constructs/construct_mana_cannon_left_iron", () -> new ConstructPartManaCannonLeft(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartManaCannonRight> CONSTRUCT_MANA_CANNON_RIGHT_IRON = ITEMS.register(
        "constructs/construct_mana_cannon_right_iron", () -> new ConstructPartManaCannonRight(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartFluidNozzleLeft> CONSTRUCT_FLUID_NOZZLE_LEFT_IRON = ITEMS.register(
        "constructs/construct_fluid_nozzle_left_iron", () -> new ConstructPartFluidNozzleLeft(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartFluidNozzleRight> CONSTRUCT_FLUID_NOZZLE_RIGHT_IRON = ITEMS.register(
        "constructs/construct_fluid_nozzle_right_iron", () -> new ConstructPartFluidNozzleRight(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartCasterArmLeft> CONSTRUCT_CASTER_ARM_LEFT_IRON = ITEMS.register(
        "constructs/construct_caster_arm_left_iron", () -> new ConstructPartCasterArmLeft(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartCasterArmRight> CONSTRUCT_CASTER_ARM_RIGHT_IRON = ITEMS.register(
        "constructs/construct_caster_arm_right_iron", () -> new ConstructPartCasterArmRight(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartArmorTorso> CONSTRUCT_ARMOR_TORSO_IRON = ITEMS.register(
        "constructs/construct_armor_torso_iron", () -> new ConstructPartArmorTorso(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartManaTorso> CONSTRUCT_MANA_TORSO_IRON = ITEMS.register(
        "constructs/construct_mana_torso_iron", () -> new ConstructPartManaTorso(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_IRON = ITEMS.register(
        "constructs/construct_storage_torso_iron", () -> new ConstructPartStorageTorso(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartTankTorso> CONSTRUCT_TANK_TORSO_IRON = ITEMS.register(
        "constructs/construct_tank_torso_iron", () -> new ConstructPartTankTorso(ConstructMaterial.IRON)
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_GOLD = ITEMS.register(
        "constructs/construct_basic_head_gold", () -> new ConstructPartBasicHead(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartSmartHead> CONSTRUCT_SMART_HEAD_GOLD = ITEMS.register(
        "constructs/construct_smart_head_gold", () -> new ConstructPartSmartHead(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartHornHead> CONSTRUCT_HORN_HEAD_GOLD = ITEMS.register(
        "constructs/construct_horn_head_gold", () -> new ConstructPartHornHead(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_GOLD = ITEMS.register(
        "constructs/construct_basic_torso_gold", () -> new ConstructPartBasicTorso(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_GOLD = ITEMS.register(
        "constructs/construct_basic_legs_gold", () -> new ConstructPartBasicLegs(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartReinforcedLegs> CONSTRUCT_REINFORCED_LEGS_GOLD = ITEMS.register(
        "constructs/construct_reinforced_legs_gold", () -> new ConstructPartReinforcedLegs(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartEnderLegs> CONSTRUCT_ENDER_LEGS_GOLD = ITEMS.register(
        "constructs/construct_ender_legs_gold", () -> new ConstructPartEnderLegs(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartRocketLegs> CONSTRUCT_ROCKET_LEGS_GOLD = ITEMS.register(
        "constructs/construct_rocket_legs_gold", () -> new ConstructPartRocketLegs(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_GOLD = ITEMS.register(
        "constructs/construct_fishing_rod_left_gold", () -> new ConstructPartFishingArmLeft(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_fishing_rod_right_gold", () -> new ConstructPartFishingArmRight(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_GOLD = ITEMS.register(
        "constructs/construct_blade_arm_left_gold", () -> new ConstructPartBladeArmLeft(ConstructMaterial.GOLD, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_blade_arm_right_gold", () -> new ConstructPartBladeArmRight(ConstructMaterial.GOLD, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_GOLD = ITEMS.register(
        "constructs/construct_hammer_arm_left_gold", () -> new ConstructPartHammerArmLeft(ConstructMaterial.GOLD, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_hammer_arm_right_gold", () -> new ConstructPartHammerArmRight(ConstructMaterial.GOLD, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_GOLD = ITEMS.register(
        "constructs/construct_grabber_arm_left_gold", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.GOLD, 3)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_grabber_arm_right_gold", () -> new ConstructPartGrabberArmRight(ConstructMaterial.GOLD, 3)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_GOLD = ITEMS.register(
        "constructs/construct_axe_arm_left_gold", () -> new ConstructPartAxeArmLeft(ConstructMaterial.GOLD, 6.0F, -3.0F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_axe_arm_right_gold", () -> new ConstructPartAxeArmRight(ConstructMaterial.GOLD, 6.0F, -3.0F)
    );
    public static final RegistryObject<ConstructPartShieldArmLeft> CONSTRUCT_SHIELD_ARM_LEFT_GOLD = ITEMS.register(
        "constructs/construct_shield_arm_left_gold", () -> new ConstructPartShieldArmLeft(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartShieldArmRight> CONSTRUCT_SHIELD_ARM_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_shield_arm_right_gold", () -> new ConstructPartShieldArmRight(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartManaCannonLeft> CONSTRUCT_MANA_CANNON_LEFT_GOLD = ITEMS.register(
        "constructs/construct_mana_cannon_left_gold", () -> new ConstructPartManaCannonLeft(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartManaCannonRight> CONSTRUCT_MANA_CANNON_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_mana_cannon_right_gold", () -> new ConstructPartManaCannonRight(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartFluidNozzleLeft> CONSTRUCT_FLUID_NOZZLE_LEFT_GOLD = ITEMS.register(
        "constructs/construct_fluid_nozzle_left_gold", () -> new ConstructPartFluidNozzleLeft(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartFluidNozzleRight> CONSTRUCT_FLUID_NOZZLE_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_fluid_nozzle_right_gold", () -> new ConstructPartFluidNozzleRight(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartCasterArmLeft> CONSTRUCT_CASTER_ARM_LEFT_GOLD = ITEMS.register(
        "constructs/construct_caster_arm_left_gold", () -> new ConstructPartCasterArmLeft(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartCasterArmRight> CONSTRUCT_CASTER_ARM_RIGHT_GOLD = ITEMS.register(
        "constructs/construct_caster_arm_right_gold", () -> new ConstructPartCasterArmRight(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartArmorTorso> CONSTRUCT_ARMOR_TORSO_GOLD = ITEMS.register(
        "constructs/construct_armor_torso_gold", () -> new ConstructPartArmorTorso(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartManaTorso> CONSTRUCT_MANA_TORSO_GOLD = ITEMS.register(
        "constructs/construct_mana_torso_gold", () -> new ConstructPartManaTorso(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_GOLD = ITEMS.register(
        "constructs/construct_storage_torso_gold", () -> new ConstructPartStorageTorso(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartTankTorso> CONSTRUCT_TANK_TORSO_GOLD = ITEMS.register(
        "constructs/construct_tank_torso_gold", () -> new ConstructPartTankTorso(ConstructMaterial.GOLD)
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_DIAMOND = ITEMS.register(
        "constructs/construct_basic_head_diamond", () -> new ConstructPartBasicHead(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartSmartHead> CONSTRUCT_SMART_HEAD_DIAMOND = ITEMS.register(
        "constructs/construct_smart_head_diamond", () -> new ConstructPartSmartHead(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartHornHead> CONSTRUCT_HORN_HEAD_DIAMOND = ITEMS.register(
        "constructs/construct_horn_head_diamond", () -> new ConstructPartHornHead(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_DIAMOND = ITEMS.register(
        "constructs/construct_basic_torso_diamond", () -> new ConstructPartBasicTorso(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_DIAMOND = ITEMS.register(
        "constructs/construct_basic_legs_diamond", () -> new ConstructPartBasicLegs(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartReinforcedLegs> CONSTRUCT_REINFORCED_LEGS_DIAMOND = ITEMS.register(
        "constructs/construct_reinforced_legs_diamond", () -> new ConstructPartReinforcedLegs(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartEnderLegs> CONSTRUCT_ENDER_LEGS_DIAMOND = ITEMS.register(
        "constructs/construct_ender_legs_diamond", () -> new ConstructPartEnderLegs(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartRocketLegs> CONSTRUCT_ROCKET_LEGS_DIAMOND = ITEMS.register(
        "constructs/construct_rocket_legs_diamond", () -> new ConstructPartRocketLegs(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_fishing_rod_left_diamond", () -> new ConstructPartFishingArmLeft(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_fishing_rod_right_diamond", () -> new ConstructPartFishingArmRight(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_blade_arm_left_diamond", () -> new ConstructPartBladeArmLeft(ConstructMaterial.DIAMOND, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_blade_arm_right_diamond", () -> new ConstructPartBladeArmRight(ConstructMaterial.DIAMOND, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_hammer_arm_left_diamond", () -> new ConstructPartHammerArmLeft(ConstructMaterial.DIAMOND, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_hammer_arm_right_diamond", () -> new ConstructPartHammerArmRight(ConstructMaterial.DIAMOND, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_grabber_arm_left_diamond", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.DIAMOND, 4)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_grabber_arm_right_diamond", () -> new ConstructPartGrabberArmRight(ConstructMaterial.DIAMOND, 4)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_axe_arm_left_diamond", () -> new ConstructPartAxeArmLeft(ConstructMaterial.DIAMOND, 5.0F, -3.0F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_axe_arm_right_diamond", () -> new ConstructPartAxeArmRight(ConstructMaterial.DIAMOND, 5.0F, -3.0F)
    );
    public static final RegistryObject<ConstructPartShieldArmLeft> CONSTRUCT_SHIELD_ARM_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_shield_arm_left_diamond", () -> new ConstructPartShieldArmLeft(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartShieldArmRight> CONSTRUCT_SHIELD_ARM_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_shield_arm_right_diamond", () -> new ConstructPartShieldArmRight(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartManaCannonLeft> CONSTRUCT_MANA_CANNON_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_mana_cannon_left_diamond", () -> new ConstructPartManaCannonLeft(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartManaCannonRight> CONSTRUCT_MANA_CANNON_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_mana_cannon_right_diamond", () -> new ConstructPartManaCannonRight(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartFluidNozzleLeft> CONSTRUCT_FLUID_NOZZLE_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_fluid_nozzle_left_diamond", () -> new ConstructPartFluidNozzleLeft(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartFluidNozzleRight> CONSTRUCT_FLUID_NOZZLE_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_fluid_nozzle_right_diamond", () -> new ConstructPartFluidNozzleRight(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartCasterArmLeft> CONSTRUCT_CASTER_ARM_LEFT_DIAMOND = ITEMS.register(
        "constructs/construct_caster_arm_left_diamond", () -> new ConstructPartCasterArmLeft(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartCasterArmRight> CONSTRUCT_CASTER_ARM_RIGHT_DIAMOND = ITEMS.register(
        "constructs/construct_caster_arm_right_diamond", () -> new ConstructPartCasterArmRight(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartArmorTorso> CONSTRUCT_ARMOR_TORSO_DIAMOND = ITEMS.register(
        "constructs/construct_armor_torso_diamond", () -> new ConstructPartArmorTorso(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartManaTorso> CONSTRUCT_MANA_TORSO_DIAMOND = ITEMS.register(
        "constructs/construct_mana_torso_diamond", () -> new ConstructPartManaTorso(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_DIAMOND = ITEMS.register(
        "constructs/construct_storage_torso_diamond", () -> new ConstructPartStorageTorso(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartTankTorso> CONSTRUCT_TANK_TORSO_DIAMOND = ITEMS.register(
        "constructs/construct_tank_torso_diamond", () -> new ConstructPartTankTorso(ConstructMaterial.DIAMOND)
    );
    public static final RegistryObject<ConstructPartBasicHead> CONSTRUCT_BASIC_HEAD_OBSIDIAN = ITEMS.register(
        "constructs/construct_basic_head_obsidian", () -> new ConstructPartBasicHead(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartSmartHead> CONSTRUCT_SMART_HEAD_OBSIDIAN = ITEMS.register(
        "constructs/construct_smart_head_obsidian", () -> new ConstructPartSmartHead(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartHornHead> CONSTRUCT_HORN_HEAD_OBSIDIAN = ITEMS.register(
        "constructs/construct_horn_head_obsidian", () -> new ConstructPartHornHead(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartBasicTorso> CONSTRUCT_BASIC_TORSO_OBSIDIAN = ITEMS.register(
        "constructs/construct_basic_torso_obsidian", () -> new ConstructPartBasicTorso(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartBasicLegs> CONSTRUCT_BASIC_LEGS_OBSIDIAN = ITEMS.register(
        "constructs/construct_basic_legs_obsidian", () -> new ConstructPartBasicLegs(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartReinforcedLegs> CONSTRUCT_REINFORCED_LEGS_OBSIDIAN = ITEMS.register(
        "constructs/construct_reinforced_legs_obsidian", () -> new ConstructPartReinforcedLegs(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartEnderLegs> CONSTRUCT_ENDER_LEGS_OBSIDIAN = ITEMS.register(
        "constructs/construct_ender_legs_obsidian", () -> new ConstructPartEnderLegs(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartRocketLegs> CONSTRUCT_ROCKET_LEGS_OBSIDIAN = ITEMS.register(
        "constructs/construct_rocket_legs_obsidian", () -> new ConstructPartRocketLegs(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartFishingArmLeft> CONSTRUCT_FISHING_ARM_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_fishing_rod_left_obsidian", () -> new ConstructPartFishingArmLeft(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartFishingArmRight> CONSTRUCT_FISHING_ARM_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_fishing_rod_right_obsidian", () -> new ConstructPartFishingArmRight(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartBladeArmLeft> CONSTRUCT_BLADE_ARM_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_blade_arm_left_obsidian", () -> new ConstructPartBladeArmLeft(ConstructMaterial.OBSIDIAN, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartBladeArmRight> CONSTRUCT_BLADE_ARM_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_blade_arm_right_obsidian", () -> new ConstructPartBladeArmRight(ConstructMaterial.OBSIDIAN, 3, -2.4F)
    );
    public static final RegistryObject<ConstructPartHammerArmLeft> CONSTRUCT_HAMMER_ARM_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_hammer_arm_left_obsidian", () -> new ConstructPartHammerArmLeft(ConstructMaterial.OBSIDIAN, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartHammerArmRight> CONSTRUCT_HAMMER_ARM_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_hammer_arm_right_obsidian", () -> new ConstructPartHammerArmRight(ConstructMaterial.OBSIDIAN, 8.0F, -5.6F)
    );
    public static final RegistryObject<ConstructPartGrabberArmLeft> CONSTRUCT_GRABBER_ARM_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_grabber_arm_left_obsidian", () -> new ConstructPartGrabberArmLeft(ConstructMaterial.OBSIDIAN, 4)
    );
    public static final RegistryObject<ConstructPartGrabberArmRight> CONSTRUCT_GRABBER_ARM_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_grabber_arm_right_obsidian", () -> new ConstructPartGrabberArmRight(ConstructMaterial.OBSIDIAN, 4)
    );
    public static final RegistryObject<ConstructPartAxeArmLeft> CONSTRUCT_AXE_ARM_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_axe_arm_left_obsidian", () -> new ConstructPartAxeArmLeft(ConstructMaterial.OBSIDIAN, 5.0F, -3.0F)
    );
    public static final RegistryObject<ConstructPartAxeArmRight> CONSTRUCT_AXE_ARM_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_axe_arm_right_obsidian", () -> new ConstructPartAxeArmRight(ConstructMaterial.OBSIDIAN, 5.0F, -3.0F)
    );
    public static final RegistryObject<ConstructPartShieldArmLeft> CONSTRUCT_SHIELD_ARM_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_shield_arm_left_obsidian", () -> new ConstructPartShieldArmLeft(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartShieldArmRight> CONSTRUCT_SHIELD_ARM_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_shield_arm_right_obsidian", () -> new ConstructPartShieldArmRight(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartManaCannonLeft> CONSTRUCT_MANA_CANNON_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_mana_cannon_left_obsidian", () -> new ConstructPartManaCannonLeft(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartManaCannonRight> CONSTRUCT_MANA_CANNON_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_mana_cannon_right_obsidian", () -> new ConstructPartManaCannonRight(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartFluidNozzleLeft> CONSTRUCT_FLUID_NOZZLE_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_fluid_nozzle_left_obsidian", () -> new ConstructPartFluidNozzleLeft(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartFluidNozzleRight> CONSTRUCT_FLUID_NOZZLE_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_fluid_nozzle_right_obsidian", () -> new ConstructPartFluidNozzleRight(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartCasterArmLeft> CONSTRUCT_CASTER_ARM_LEFT_OBSIDIAN = ITEMS.register(
        "constructs/construct_caster_arm_left_obsidian", () -> new ConstructPartCasterArmLeft(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartCasterArmRight> CONSTRUCT_CASTER_ARM_RIGHT_OBSIDIAN = ITEMS.register(
        "constructs/construct_caster_arm_right_obsidian", () -> new ConstructPartCasterArmRight(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartArmorTorso> CONSTRUCT_ARMOR_TORSO_OBSIDIAN = ITEMS.register(
        "constructs/construct_armor_torso_obsidian", () -> new ConstructPartArmorTorso(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartManaTorso> CONSTRUCT_MANA_TORSO_OBSIDIAN = ITEMS.register(
        "constructs/construct_mana_torso_obsidian", () -> new ConstructPartManaTorso(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartStorageTorso> CONSTRUCT_STORAGE_TORSO_OBSIDIAN = ITEMS.register(
        "constructs/construct_storage_torso_obsidian", () -> new ConstructPartStorageTorso(ConstructMaterial.OBSIDIAN)
    );
    public static final RegistryObject<ConstructPartTankTorso> CONSTRUCT_TANK_TORSO_OBSIDIAN = ITEMS.register(
        "constructs/construct_tank_torso_obsidian", () -> new ConstructPartTankTorso(ConstructMaterial.OBSIDIAN)
    );

    @SubscribeEvent
    public static void FillCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        List<Item> _excluded = Arrays.asList(
            GREATER_MOTE_HELLFIRE.get(),
            GREATER_MOTE_LIGHTNING.get(),
            GREATER_MOTE_ICE.get(),
            GREATER_MOTE_BLOOD.get(),
            COUNCIL_HUD_BADGE.get(),
            FEY_SUMMER_HUD_BADGE.get(),
            FEY_WINTER_HUD_BADGE.get(),
            UNDEAD_HUD_BADGE.get()
        );
        if (event.getTab() == MACreativeTabs.GENERAL) {
            ITEMS.getEntries().stream().map(RegistryObject::get).filter(item -> isInCreativeTab(item, _excluded)).forEach(item -> event.accept(item));
        }
    }

    private static boolean isInCreativeTab(Item item, List<Item> excluded) {
        return !(item instanceof INoCreativeTab) && !excluded.contains(item);
    }
}
