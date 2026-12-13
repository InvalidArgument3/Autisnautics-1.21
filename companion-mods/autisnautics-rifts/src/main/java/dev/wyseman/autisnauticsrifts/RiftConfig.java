package dev.wyseman.autisnauticsrifts;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class RiftConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue BEDROCK_ONLY_AT_RIFTS;
    public static final ModConfigSpec.BooleanValue RIFT_ONLY_PORTAL_LOADING;
    public static final ModConfigSpec.IntValue PORTAL_LOAD_MARGIN_BLOCKS;
    public static final ModConfigSpec.IntValue PORTAL_LOAD_VERTICAL_RANGE;
    public static final ModConfigSpec.BooleanValue SKIP_CLIENT_RENDER_WITHOUT_CHUNKS;
    public static final ModConfigSpec.BooleanValue ADAPTIVE_DIMENSION_STACK;
    public static final ModConfigSpec.IntValue ADAPTIVE_BAND_THICKNESS;
    public static final ModConfigSpec.IntValue RIFT_GRID_SPACING;
    public static final ModConfigSpec.IntValue MIN_RIFT_RADIUS;
    public static final ModConfigSpec.IntValue MAX_RIFT_RADIUS;
    public static final ModConfigSpec.BooleanValue MADE_IN_ABYSS_MODE;
    public static final ModConfigSpec.IntValue MADE_IN_ABYSS_RADIUS;
    public static final ModConfigSpec.BooleanValue MADE_IN_ABYSS_DISABLES_CELLULAR_RIFTS;
    public static final ModConfigSpec.BooleanValue MADE_IN_ABYSS_END_CEILING_ONLY;
    public static final ModConfigSpec.BooleanValue CATACLYSM_BOSS_PLUGS;
    public static final ModConfigSpec.IntValue BOSS_UNSEAL_SEARCH_RADIUS;
    public static final ModConfigSpec.IntValue BOSS_RESPAWN_DELAY_MINUTES;
    public static final ModConfigSpec.IntValue COBBLEMON_LEVELS_PER_DEPTH;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("bedrock");
        BEDROCK_ONLY_AT_RIFTS = b
            .comment("If true, overrides Immersive Portals' blanket bedrock replacement so bedrock is preserved everywhere except inside dimensional rifts (and the Made in Abyss central shaft).")
            .define("bedrockOnlyAtRifts", true);
        b.pop();

        b.push("portal_gating");
        RIFT_ONLY_PORTAL_LOADING = b
            .comment("If true, gates Immersive Portals DimStack (VerticalConnectingPortal) chunk loading so adjacent dimensions are only loaded when a player is horizontally near a rift on that boundary. Prevents loading neighboring dimensions when mining near bedrock or exploring far from rifts.")
            .define("riftOnlyPortalLoading", true);
        PORTAL_LOAD_MARGIN_BLOCKS = b
            .comment("Extra horizontal margin (in blocks) beyond a rift's outer radius within which the adjacent dimension's DimStack portal activates and loads chunks. Default 96.")
            .defineInRange("portalLoadMarginBlocks", 96, 16, 512);
        PORTAL_LOAD_VERTICAL_RANGE = b
            .comment("Maximum vertical distance (in blocks) from the DimStack portal plane within which the portal activates. Default 280 (covers the Overworld ocean down to bedrock while keeping high Skylands islands from loading Deepsea).")
            .defineInRange("portalLoadVerticalRange", 280, 64, 1024);
        SKIP_CLIENT_RENDER_WITHOUT_CHUNKS = b
            .comment("If true, skips client-side rendering of a VerticalConnectingPortal when the destination dimension has no loaded chunks near the camera (which happens automatically when gated off by the server).")
            .define("skipClientRenderWithoutChunks", true);
        b.pop();

        b.push("adaptive");
        ADAPTIVE_DIMENSION_STACK = b
            .comment("If true, dynamically adapts rift carving and the Rift Compass to any arbitrary Immersive Portals dimension stack (reading live VerticalConnectingPortal floor/ceiling links).")
            .define("adaptiveDimensionStack", true);
        ADAPTIVE_BAND_THICKNESS = b
            .comment("Vertical thickness (in blocks) of floor/ceiling rift openings for dynamically discovered dimensions.")
            .defineInRange("adaptiveBandThickness", 25, 8, 64);
        b.pop();

        b.push("density");
        RIFT_GRID_SPACING = b
            .comment("Horizontal Voronoi cell size (in blocks) between rifts. Smaller = higher rift density (more rifts); larger = sparser rifts. Default 2236.")
            .defineInRange("riftGridSpacing", 2236, 256, 8192);
        MIN_RIFT_RADIUS = b
            .comment("Minimum rift disc radius in blocks. Default 50.")
            .defineInRange("minRiftRadius", 50, 8, 256);
        MAX_RIFT_RADIUS = b
            .comment("Maximum rift disc radius in blocks. Default 109.")
            .defineInRange("maxRiftRadius", 109, 8, 512);
        b.pop();

        b.push("made_in_abyss");
        MADE_IN_ABYSS_MODE = b
            .comment("If true, carves a massive circular central shaft around (0, 0) through every dimension in the stack, stopping at 3/4 depth in the bottom dimension.")
            .define("madeInAbyssMode", false);
        MADE_IN_ABYSS_RADIUS = b
            .comment("Radius in blocks of the Made in Abyss central shaft around (0, 0).")
            .defineInRange("madeInAbyssRadius", 128, 16, 1024);
        MADE_IN_ABYSS_DISABLES_CELLULAR_RIFTS = b
            .comment("If true (while madeInAbyssMode is enabled), disables scattered cellular rifts so the central abyssal shaft is the sole vertical descent.")
            .define("madeInAbyssDisablesCellularRifts", false);
        MADE_IN_ABYSS_END_CEILING_ONLY = b
            .comment("If true and the bottom dimension is minecraft:the_end, the Made in Abyss central shaft stops right after piercing The End's ceiling instead of carving 3/4 of the way down.")
            .define("madeInAbyssEndCeilingOnly", true);
        b.pop();

        b.push("boss_plugs");
        CATACLYSM_BOSS_PLUGS = b
            .comment("If true and L_Ender's Cataclysm is installed, floor rifts for boundaries 1_2 through 7_8 (Deep Sea down to The Nether) are sealed and plugged with their corresponding Cataclysm boss structures. Defeating the boss unseals and fully clears the structure and rift disc. Automatically disabled if Cataclysm is not installed.")
            .define("cataclysmBossPlugs", true);
        BOSS_UNSEAL_SEARCH_RADIUS = b
            .comment("Maximum horizontal distance (in blocks) from a defeated Cataclysm boss to its sealed rift center to unseal the rift. Default 256.")
            .defineInRange("bossUnsealSearchRadius", 256, 64, 512);
        BOSS_RESPAWN_DELAY_MINUTES = b
            .comment("Real-time delay in minutes after defeating the Ender Dragon before all Rift Bosses and the Ender Dragon respawn at the next Infernal prestige tier. Default 360 (6 hours).")
            .defineInRange("bossRespawnDelayMinutes", 360, 1, 10080);
        b.pop();

        b.push("cobblemon");
        COBBLEMON_LEVELS_PER_DEPTH = b
            .comment("Average Cobblemon level increase added per dimension stack depth layer (0 = Overworld, 1 = Deep Sea, ..., 9 = The End). Set to 0 to disable. Default 10.")
            .defineInRange("cobblemonLevelsPerDepth", 10, 0, 50);
        b.pop();

        SPEC = b.build();
    }

    private RiftConfig() {}
}
