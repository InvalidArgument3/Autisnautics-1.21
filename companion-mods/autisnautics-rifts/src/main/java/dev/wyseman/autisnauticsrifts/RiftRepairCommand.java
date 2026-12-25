package dev.wyseman.autisnauticsrifts;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class RiftRepairCommand {
    private static final int HARD_CAP = 2048;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static int serial = 0;
    private static final Map<String, PreviewSnapshot> PREVIEWS = new HashMap<>();

    private record PreviewSnapshot(String token, String dim, int cx, int cz, String boundary, Map<String, Integer> counts) {}

    private RiftRepairCommand() {}

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("autisnautics_rift")
            .then(Commands.literal("link_sky")
                .requires(src -> src.hasPermission(4))
                .executes(ctx -> SkyLinkCommand.run(ctx.getSource()))
            )
            .then(Commands.literal("locate")
                .executes(ctx -> locate(ctx, false))
                .then(Commands.literal("floor").executes(ctx -> locate(ctx, false)))
                .then(Commands.literal("ceiling").executes(ctx -> locate(ctx, true)))
            )
            .then(Commands.literal("plug")
                .requires(src -> src.hasPermission(2))
                .executes(RiftRepairCommand::plugNearest)
            )
            .then(Commands.literal("unseal")
                .requires(src -> src.hasPermission(2))
                .executes(RiftRepairCommand::unsealNearest)
                .then(Commands.literal("nearest").executes(RiftRepairCommand::unsealNearest))
                .then(Commands.literal("dimension").executes(RiftRepairCommand::unsealDimension))
                .then(Commands.literal("all").executes(RiftRepairCommand::unsealAll))
            )
            .then(Commands.literal("reseal")
                .requires(src -> src.hasPermission(2))
                .executes(RiftRepairCommand::resealNearest)
                .then(Commands.literal("nearest").executes(RiftRepairCommand::resealNearest))
                .then(Commands.literal("all").executes(RiftRepairCommand::resealAll))
            )
            .then(Commands.literal("prestige")
                .executes(RiftRepairCommand::prestigeStatus)
                .then(Commands.literal("status").executes(RiftRepairCommand::prestigeStatus))
                .then(Commands.literal("trigger_now")
                    .requires(src -> src.hasPermission(2))
                    .executes(RiftRepairCommand::prestigeTriggerNow)
                )
                .then(Commands.literal("set")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("level", IntegerArgumentType.integer(0, 100))
                        .executes(RiftRepairCommand::prestigeSet)
                    )
                )
            )
            .then(Commands.literal("preview")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("dimension", StringArgumentType.string())
                    .then(Commands.argument("chunkX", IntegerArgumentType.integer())
                        .then(Commands.argument("chunkZ", IntegerArgumentType.integer())
                            .then(Commands.argument("boundary", StringArgumentType.string())
                                .executes(RiftRepairCommand::preview)
                            )
                        )
                    )
                )
            )
            .then(Commands.literal("apply")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("dimension", StringArgumentType.string())
                    .then(Commands.argument("chunkX", IntegerArgumentType.integer())
                        .then(Commands.argument("chunkZ", IntegerArgumentType.integer())
                            .then(Commands.argument("boundary", StringArgumentType.string())
                                .then(Commands.argument("allowlist", StringArgumentType.string())
                                    .then(Commands.argument("maxBlocks", IntegerArgumentType.integer(1, HARD_CAP))
                                        .then(Commands.argument("token", StringArgumentType.string())
                                            .then(Commands.literal("confirm").executes(RiftRepairCommand::apply))
                                        )
                                    )
                                )
                            )
                        )
                    )
                )
            )
        );
    }

    private static int prestigeStatus(CommandContext<CommandSourceStack> ctx) {
        RiftPrestigeSavedData data = RiftPrestigeSavedData.get(ctx.getSource().getServer());
        if (data == null) {
            ctx.getSource().sendFailure(Component.literal("Prestige data unavailable."));
            return 0;
        }
        int active = data.getActivePrestigeLevel();
        int kills = data.getDragonKills();
        int dragons = RiftPrestigeSavedData.bossCountForLevel(active);
        String msg = "Rift Prestige — Dragon Defeats: " + kills
            + " | Active Ender Dragon Infernal Tier: " + active
            + " | Ender Dragons: " + dragons;
        if (data.isRespawnPending()) {
            long remSec = Math.max(0L, (data.getRespawnAtEpochMs() - System.currentTimeMillis()) / 1000L);
            long h = remSec / 3600L;
            long m = (remSec % 3600L) / 60L;
            long s = remSec % 60L;
            msg += String.format(" | Next Respawn in: %dh %02dm %02ds", h, m, s);
        }
        String finalMsg = msg;
        ctx.getSource().sendSuccess(() -> Component.literal(finalMsg), false);
        return 1;
    }

    private static int prestigeTriggerNow(CommandContext<CommandSourceStack> ctx) {
        RiftPrestigeSavedData data = RiftPrestigeSavedData.get(ctx.getSource().getServer());
        if (data == null) return 0;
        if (data.getDragonKills() <= 0) {
            data.incrementDragonKillsAndScheduleRespawn(1000L);
        }
        RiftBossPrestigeManager.triggerPrestigeRespawnNow(ctx.getSource().getServer(), data);
        return 1;
    }

    private static int prestigeSet(CommandContext<CommandSourceStack> ctx) {
        int lvl = IntegerArgumentType.getInteger(ctx, "level");
        RiftPrestigeSavedData data = RiftPrestigeSavedData.get(ctx.getSource().getServer());
        if (data == null) return 0;
        data.setPrestigeLevelImmediate(lvl);
        int bosses = RiftPrestigeSavedData.bossCountForLevel(lvl);
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Set Ender Dragon Prestige to Tier " + lvl + " (" + bosses + " dragon(s) in The End). Other sealed rift bosses stay at their base tier; opened rifts stay open."
        ), true);
        return 1;
    }

    private static int plugNearest(CommandContext<CommandSourceStack> ctx) {
        if (!RiftBossPlugs.isActive()) {
            ctx.getSource().sendFailure(Component.literal("Cataclysm boss plugs are disabled (check config or Cataclysm install)."));
            return 0;
        }
        ServerLevel level = ctx.getSource().getLevel();
        RiftBoundary.Face floor = RiftBoundary.resolveFace(level, false);
        RiftBossPlugs.PlugSpec spec = RiftBossPlugs.specForFace(floor);
        if (spec == null) {
            ctx.getSource().sendFailure(Component.literal("No Cataclysm boss plug is configured for " + level.dimension().location() + " floor."));
            return 0;
        }
        BlockPos origin = BlockPos.containing(ctx.getSource().getPosition());
        BlockPos center = RiftBossPlugs.resolveRiftCenter(level, floor, origin.getX(), origin.getZ());
        if (center == null) {
            ctx.getSource().sendFailure(Component.literal("No floor rift found near your position."));
            return 0;
        }
        var box = RiftBossPlugs.placePlugStructure(level, floor, spec, center);
        if (box == null) {
            ctx.getSource().sendFailure(Component.literal("Could not place " + spec.structureId() + " at (" + center.getX() + ", " + center.getZ() + ") (already unsealed or missing structure)."));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Placed " + spec.structureId() + " (" + spec.bossName() + ") plugging rift at (" + center.getX() + ", " + center.getZ() + ")."), true);
        return 1;
    }

    private static int resealNearest(CommandContext<CommandSourceStack> ctx) {
        if (!RiftBossPlugs.isActive()) {
            ctx.getSource().sendFailure(Component.literal("Cataclysm boss plugs are disabled (check config or Cataclysm install)."));
            return 0;
        }
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos origin = BlockPos.containing(ctx.getSource().getPosition());
        BlockPos center = RiftBossPlugs.resealNearest(level, origin);
        if (center == null) {
            ctx.getSource().sendFailure(Component.literal("No Cataclysm boss-plugged floor rift found near your position in " + level.dimension().location() + "."));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Resealed rift at (" + center.getX() + ", " + center.getZ() + ") in " + level.dimension().location()
                + " and scheduled boss dungeon + bedrock seal regeneration."
        ), true);
        return 1;
    }

    private static int resealAll(CommandContext<CommandSourceStack> ctx) {
        if (!RiftBossPlugs.isActive()) {
            ctx.getSource().sendFailure(Component.literal("Cataclysm boss plugs are disabled (check config or Cataclysm install)."));
            return 0;
        }
        int count = RiftBossPlugs.resealAllDimensions(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Resealed " + count + " rift(s) across all dimensions. Boss dungeons & 3-layer seals will regenerate immediately for loaded rifts and lazily as players approach unloaded ones."
        ), true);
        return 1;
    }

    private static int unsealNearest(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos origin = BlockPos.containing(ctx.getSource().getPosition());
        RiftBossPlugs.ManualUnsealNearestResult res = RiftBossPlugs.manualUnsealNearest(level, origin);
        if (res == null) {
            ctx.getSource().sendFailure(Component.literal("No floor rift found near your position in " + level.dimension().location() + "."));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Unsealed and clearing rift at (" + res.center().getX() + ", " + res.center().getZ() + ") in "
                + level.dimension().location() + " (despawned " + res.bossesDespawned() + " boss"
                + (res.bossesDespawned() == 1 ? "" : "es") + ")."
        ), true);
        return 1;
    }

    private static int unsealDimension(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        RiftBossPlugs.UnsealResult res = RiftBossPlugs.manualUnsealDimension(level);
        if (res.riftsUnsealed() == 0) {
            ctx.getSource().sendFailure(Component.literal("No discovered boss-plugged floor rifts found in " + level.dimension().location() + "."));
            return 0;
        }
        String extra = res.deferredUnloaded() > 0
            ? " (" + res.deferredUnloaded() + " unloaded rift(s) will despawn bosses & clear automatically when loaded)"
            : "";
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Unsealed " + res.riftsUnsealed() + " rift(s) in " + level.dimension().location()
                + ", despawned " + res.bossesDespawned() + " boss(es)" + extra + "."
        ), true);
        return 1;
    }

    private static int unsealAll(CommandContext<CommandSourceStack> ctx) {
        RiftBossPlugs.UnsealResult res = RiftBossPlugs.manualUnsealAllDimensions(ctx.getSource().getServer());
        if (res.riftsUnsealed() == 0) {
            ctx.getSource().sendFailure(Component.literal("No discovered boss-plugged floor rifts found in any dimension."));
            return 0;
        }
        String extra = res.deferredUnloaded() > 0
            ? " (" + res.deferredUnloaded() + " unloaded rift(s) will despawn bosses & clear automatically when loaded)"
            : "";
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Unsealed " + res.riftsUnsealed() + " rift(s) across all dimensions, despawned "
                + res.bossesDespawned() + " boss(es)" + extra + "."
        ), true);
        return 1;
    }

    private static int locate(CommandContext<CommandSourceStack> ctx, boolean ceiling) {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos origin = BlockPos.containing(ctx.getSource().getPosition());
        RiftTarget target = RiftLocator.findNearestRift(level, origin, ceiling);
        if (!target.found()) {
            ctx.getSource().sendSuccess(() -> Component.literal("No dimensional rift found in " + level.dimension().location()), false);
            return 0;
        }
        RiftBoundary.Face face = RiftBoundary.resolveFace(level, target.ceilingMode());
        String dir = (face != null && face.isCeiling()) ? "Ceiling (↑ " : "Floor (↓ ";
        String neighbor = face != null ? face.neighborName() : target.boundary();
        double dx = target.targetX() - origin.getX();
        double dz = target.targetZ() - origin.getZ();
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Nearest " + dir + neighbor + ") Rift: X " + target.targetX() + ", Z " + target.targetZ() + " (" + dist + "m)"
        ), false);
        return 1;
    }

    private static ServerLevel findLevel(CommandContext<CommandSourceStack> ctx, String dim) {
        for (ServerLevel lvl : ctx.getSource().getServer().getAllLevels()) {
            if (lvl.dimension().location().toString().equals(dim)) return lvl;
        }
        return null;
    }

    private static int preview(CommandContext<CommandSourceStack> ctx) {
        String dim = StringArgumentType.getString(ctx, "dimension");
        int cx = IntegerArgumentType.getInteger(ctx, "chunkX");
        int cz = IntegerArgumentType.getInteger(ctx, "chunkZ");
        String boundary = StringArgumentType.getString(ctx, "boundary");

        ServerLevel level = findLevel(ctx, dim);
        if (level == null) {
            ctx.getSource().sendFailure(Component.literal("Unknown dimension: " + dim));
            return 0;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) {
            ctx.getSource().sendFailure(Component.literal("Chunk (" + cx + ", " + cz + ") is not loaded."));
            return 0;
        }
        DensityFunction density = level.getChunkSource().randomState().router().finalDensity();
        List<RiftBoundary.Face> faces = new ArrayList<>();
        for (RiftBoundary.Face f : RiftBoundary.resolveAllFaces(level)) {
            if ("all".equals(boundary) || f.boundary().equals(boundary)) faces.add(f);
        }
        if (faces.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("No matching boundary " + boundary + " in " + dim));
            return 0;
        }

        Map<String, Integer> counts = new HashMap<>();
        int total = 0;
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight();
        for (RiftBoundary.Face s : faces) {
            int lo = Math.max(s.clearLo(), minY);
            int hi = Math.min(s.clearHi(), maxY);
            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    int x = cx * 16 + lx;
                    int z = cz * 16 + lz;
                    if (!RiftLocator.isRiftColumn(level, density, s, x, z)) continue;
                    for (int y = lo; y < hi; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState state = chunk.getBlockState(pos);
                        if (state.hasBlockEntity() || chunk.getBlockEntity(pos) != null) continue;
                        if (s.wantsFluidAt(y)) {
                            if (state.is(s.fillBlockStateAt(y).getBlock())) continue;
                        } else if (state.isAir()) continue;
                        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                        counts.merge(id, 1, Integer::sum);
                        total++;
                    }
                }
            }
        }
        String token = String.valueOf(++serial);
        if (PREVIEWS.size() > 64) PREVIEWS.clear();
        PREVIEWS.put(token, new PreviewSnapshot(token, dim, cx, cz, boundary, counts));
        final int finalTotal = total;
        ctx.getSource().sendSuccess(() -> Component.literal(
            "[RiftRepair] preview token=" + token + " total=" + finalTotal + " types=" + counts
        ), false);
        return 1;
    }

    private static int apply(CommandContext<CommandSourceStack> ctx) {
        String dim = StringArgumentType.getString(ctx, "dimension");
        int cx = IntegerArgumentType.getInteger(ctx, "chunkX");
        int cz = IntegerArgumentType.getInteger(ctx, "chunkZ");
        String boundary = StringArgumentType.getString(ctx, "boundary");
        String allowCsv = StringArgumentType.getString(ctx, "allowlist");
        int maxBlocks = Math.min(HARD_CAP, IntegerArgumentType.getInteger(ctx, "maxBlocks"));
        String token = StringArgumentType.getString(ctx, "token");

        PreviewSnapshot snap = PREVIEWS.get(token);
        if (snap == null || !snap.dim().equals(dim) || snap.cx() != cx || snap.cz() != cz || !snap.boundary().equals(boundary)) {
            ctx.getSource().sendFailure(Component.literal("Invalid or mismatched preview token."));
            return 0;
        }
        ServerLevel level = findLevel(ctx, dim);
        if (level == null) return 0;
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) return 0;

        Set<String> allowed = new HashSet<>(Arrays.asList(allowCsv.split(",")));
        DensityFunction density = level.getChunkSource().randomState().router().finalDensity();
        int changed = 0;
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight();

        for (RiftBoundary.Face s : RiftBoundary.resolveAllFaces(level)) {
            if (!s.boundary().equals(boundary)) continue;
            int lo = Math.max(s.clearLo(), minY);
            int hi = Math.min(s.clearHi(), maxY);
            for (int lx = 0; lx < 16 && changed < maxBlocks; lx++) {
                for (int lz = 0; lz < 16 && changed < maxBlocks; lz++) {
                    int x = cx * 16 + lx;
                    int z = cz * 16 + lz;
                    if (!RiftLocator.isRiftColumn(level, density, s, x, z)) continue;
                    for (int y = lo; y < hi && changed < maxBlocks; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState state = chunk.getBlockState(pos);
                        if (state.hasBlockEntity() || chunk.getBlockEntity(pos) != null) continue;
                        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                        if (!allowed.contains(id)) continue;
                        if (s.wantsFluidAt(y)) {
                            BlockState targetState = s.fillBlockStateAt(y);
                            if (state.is(targetState.getBlock())) continue;
                            level.setBlock(pos, targetState, QUIET);
                        } else {
                            if (state.isAir()) continue;
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
                        }
                        changed++;
                    }
                }
            }
        }
        PREVIEWS.remove(token);
        final int finalChanged = changed;
        ctx.getSource().sendSuccess(() -> Component.literal("[RiftRepair] applied " + finalChanged + " block updates."), true);
        return 1;
    }
}
