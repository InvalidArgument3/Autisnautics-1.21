package net.autisnautics.shipclaims;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ShipClaimConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue MAX_CLAIMED_SHIPS_PER_PLAYER;
    public static final ModConfigSpec.IntValue MAX_CHUNKS_PER_SHIP;
    public static final ModConfigSpec.BooleanValue OPS_BYPASS_SHIP_LIMIT;
    public static final ModConfigSpec.BooleanValue ALLOW_PLOT_CHUNK_FORCE_LOAD;
    public static final ModConfigSpec.BooleanValue ALLOW_PHYSICS_FORCE_LOAD;
    public static final ModConfigSpec.IntValue MAX_FORCELOADED_SHIPS_PER_PLAYER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        MAX_CLAIMED_SHIPS_PER_PLAYER = builder
                .comment("Maximum number of ships a player can have claimed at once across all dimensions (0 = unlimited). Independent of OPAC land claim chunks.")
                .defineInRange("max_claimed_ships_per_player", 5, 0, 1000);

        MAX_CHUNKS_PER_SHIP = builder
                .comment("Safety cap on Sable plot chunks protected per claimed ship (0 = unlimited).")
                .defineInRange("max_chunks_per_ship", 256, 0, 16384);

        OPS_BYPASS_SHIP_LIMIT = builder
                .comment("Allow operators (permission level 2+) to bypass max_claimed_ships_per_player and max_forceloaded_ships_per_player.")
                .define("ops_bypass_ship_limit", true);

        ALLOW_PLOT_CHUNK_FORCE_LOAD = builder
                .comment("Allow claimed ships to enable OPAC chunk force-loading for their Sable plot chunks.")
                .define("allow_plot_chunk_force_load", false);

        ALLOW_PHYSICS_FORCE_LOAD = builder
                .comment("Allow force-loaded ships to also hold a Sable physics loading ticket.")
                .define("allow_physics_force_load", false);

        MAX_FORCELOADED_SHIPS_PER_PLAYER = builder
                .comment("Maximum number of ships a player can force-load at once when allow_plot_chunk_force_load is enabled (0 = unlimited).")
                .defineInRange("max_forceloaded_ships_per_player", 1, 0, 100);

        SPEC = builder.build();
    }

    private ShipClaimConfig() {}
}
