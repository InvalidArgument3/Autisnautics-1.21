package dev.autis.shipcost;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** {@code /shipcost} takes a sample; {@code /shipcost page <n>} pages through the last one. */
final class ShipCostCommand {
    private static final Consumer<ServerTickEvent.Post> ON_TICK = event -> tick();

    private static ShipSampler sampler;
    private static CommandSourceStack requester;
    private static ShipSampler.Result last;
    private static List<Ranking.Entry> ranked = List.of();

    private ShipCostCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shipcost")
                .requires(source -> source.hasPermission(2))
                .executes(context -> start(context.getSource()))
                .then(Commands.literal("page")
                        .then(Commands.argument("number", IntegerArgumentType.integer(1))
                                .executes(context -> showPage(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "number"))))));
    }

    private static int start(CommandSourceStack source) {
        if (sampler != null) {
            source.sendFailure(Component.literal("A ship cost sample is already running."));
            return 0;
        }
        ShipSampler next = new ShipSampler(source.getServer(), ShipCostCommand::finish);
        if (next.shipCount() == 0) {
            say(source, "No ships are loaded.");
            return 0;
        }
        sampler = next;
        requester = source;
        PhysicsTimer.start();
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, ON_TICK);
        say(source, "Watching " + next.shipCount() + " loaded ships for about "
                + ShipSampler.MIN_TICKS / 20 + " seconds...");
        return next.shipCount();
    }

    private static void tick() {
        try {
            if (sampler.tick()) stopSampling();
        } catch (RuntimeException e) {
            // A diagnostic must not take the server down with it.
            LogUtils.getLogger().error("Ship cost sample failed", e);
            requester.sendFailure(Component.literal("Ship cost sample failed; see the server log."));
            stopSampling();
        }
    }

    private static void finish(ShipSampler.Result result) {
        last = result;
        ranked = Ranking.rank(result.ships());
        showPage(requester, 1);
    }

    private static void stopSampling() {
        NeoForge.EVENT_BUS.unregister(ON_TICK);
        PhysicsTimer.stop();
        sampler = null;
        requester = null;
    }

    static void reset() {
        if (sampler != null) stopSampling();
        last = null;
        ranked = List.of();
    }

    private static int showPage(CommandSourceStack source, int page) {
        if (last == null) {
            source.sendFailure(Component.literal("No sample yet. Run /shipcost first."));
            return 0;
        }
        int pages = Ranking.pages(ranked.size());
        if (page > pages) {
            source.sendFailure(Component.literal("There are only " + pages + " pages."));
            return 0;
        }
        for (String line : Report.lines(last, ranked, page)) say(source, line);
        return 1;
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
