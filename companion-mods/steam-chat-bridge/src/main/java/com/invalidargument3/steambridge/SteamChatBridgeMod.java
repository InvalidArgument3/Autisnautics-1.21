package com.invalidargument3.steambridge;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Server-side loopback HTTP bridge between Minecraft chat/events and the local Steam chat daemon.
 * Dormant when STEAMBRIDGE_TOKEN is unset; clients install nothing and secrets never live in config/.
 */
@Mod(SteamChatBridgeMod.MODID)
public final class SteamChatBridgeMod {

    public static final String MODID = "steamchatbridge";
    public static final Logger LOGGER = LoggerFactory.getLogger("SteamChatBridge");

    static final int MAX_BODY_BYTES = 4096;

    private static final Gson GSON = new Gson();

    private static volatile SteamChatBridgeMod instance;

    private volatile MinecraftServer server;
    private volatile HttpServer httpServer;
    private volatile ExecutorService outbound;
    private volatile HttpClient httpClient;
    private volatile String token = "";
    private volatile URI daemonUri;
    private volatile int listenPort = 25580;

    public SteamChatBridgeMod(IEventBus modEventBus, ModContainer container) {
        instance = this;
        NeoForge.EVENT_BUS.register(this);
    }

    /** Called by the optional ChatReworked mixin, which cannot reach the mod instance. */
    public static void onChatReworkedMessage(ServerPlayer player, String content) {
        SteamChatBridgeMod mod = instance;
        if (mod == null || !mod.isActive()) return;
        mod.sendEvent("chat", player.getScoreboardName(), content);
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        server = event.getServer();
        String envToken = env("STEAMBRIDGE_TOKEN", "");
        if (envToken.isEmpty()) {
            LOGGER.info("SteamChatBridge dormant (STEAMBRIDGE_TOKEN unset).");
            return;
        }

        token = envToken;
        listenPort = parsePort(env("STEAMBRIDGE_MC_PORT", "25580"), 25580);
        String url = env("STEAMBRIDGE_DAEMON_URL", "http://127.0.0.1:25581/mc");
        try {
            daemonUri = URI.create(url);
        } catch (IllegalArgumentException e) {
            LOGGER.error("SteamChatBridge invalid STEAMBRIDGE_DAEMON_URL '{}': {}", url, e.getMessage());
            token = "";
            return;
        }

        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();

        outbound = new ThreadPoolExecutor(
                1, 1, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(64),
                r -> {
                    Thread t = new Thread(r, "steambridge-out");
                    t.setDaemon(true);
                    return t;
                },
                new ThreadPoolExecutor.DiscardOldestPolicy()
        );

        try {
            HttpServer srv = HttpServer.create(
                    new InetSocketAddress(InetAddress.getLoopbackAddress(), listenPort), 16);
            srv.createContext("/steam", this::handleSteamPost);
            srv.createContext("/health", this::handleHealth);
            srv.setExecutor(outbound);
            srv.start();
            httpServer = srv;
            LOGGER.info("SteamChatBridge listening on 127.0.0.1:{} -> {} (token {})",
                    listenPort, daemonUri, BridgeUtil.maskToken(token));
            sendEvent("status", null, "Server started");
        } catch (IOException e) {
            LOGGER.error("SteamChatBridge failed to bind 127.0.0.1:{}: {}", listenPort, e.getMessage());
            shutdown();
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        if (isActive()) {
            postSync(BridgeUtil.buildPayload("status", null, "Server stopping"));
        }
        shutdown();
        server = null;
    }

    @SubscribeEvent
    public void onServerChat(ServerChatEvent event) {
        if (!isActive()) return;
        sendEvent("chat", event.getPlayer().getScoreboardName(), event.getRawText());
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!isActive() || !(event.getEntity() instanceof ServerPlayer player)) return;
        sendEvent("join", player.getScoreboardName(), null);
    }

    @SubscribeEvent
    public void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!isActive() || !(event.getEntity() instanceof ServerPlayer player)) return;
        sendEvent("leave", player.getScoreboardName(), null);
    }

    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        if (!isActive() || !(event.getEntity() instanceof ServerPlayer player)) return;
        String msg = player.getCombatTracker().getDeathMessage().getString();
        sendEvent("death", player.getScoreboardName(), msg);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("steambridge")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("status").executes(ctx -> {
                            String msg = isActive()
                                    ? "SteamChatBridge: active on 127.0.0.1:" + listenPort
                                    + " -> " + daemonUri + " (token " + BridgeUtil.maskToken(token) + ")"
                                    : "SteamChatBridge: inactive (STEAMBRIDGE_TOKEN unset)";
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        }))
        );
    }

    private boolean isActive() {
        return httpServer != null && !token.isEmpty();
    }

    private void shutdown() {
        HttpServer srv = httpServer;
        httpServer = null;
        if (srv != null) srv.stop(0);

        ExecutorService exec = outbound;
        outbound = null;
        if (exec != null) exec.shutdownNow();

        token = "";
        httpClient = null;
    }

    private void sendEvent(String type, String player, String message) {
        ExecutorService exec = outbound;
        if (exec == null || exec.isShutdown()) return;
        String json = BridgeUtil.buildPayload(type, player, message);
        exec.execute(() -> postSync(json));
    }

    private void postSync(String json) {
        HttpClient client = httpClient;
        URI uri = daemonUri;
        String tok = token;
        if (client == null || uri == null || tok.isEmpty()) return;
        try {
            HttpRequest req = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(2))
                    .header("Content-Type", "application/json")
                    .header("X-Bridge-Token", tok)
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<Void> res = client.send(req, HttpResponse.BodyHandlers.discarding());
            if (res.statusCode() >= 400) {
                LOGGER.warn("SteamChatBridge daemon returned HTTP {}", res.statusCode());
            }
        } catch (Exception e) {
            LOGGER.debug("SteamChatBridge outbound post failed: {}", e.getMessage());
        }
    }

    private void handleSteamPost(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                reply(ex, 405, "{\"error\":\"method_not_allowed\"}");
                return;
            }
            if (!BridgeUtil.validToken(token, ex.getRequestHeaders().getFirst("X-Bridge-Token"))) {
                reply(ex, 401, "{\"error\":\"unauthorized\"}");
                return;
            }

            byte[] raw = ex.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
            if (raw.length > MAX_BODY_BYTES) {
                reply(ex, 413, "{\"error\":\"payload_too_large\"}");
                return;
            }

            JsonObject obj;
            try {
                obj = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception e) {
                reply(ex, 400, "{\"error\":\"invalid_json\"}");
                return;
            }

            String sender = BridgeUtil.sanitizeSender(obj.has("sender") && !obj.get("sender").isJsonNull()
                    ? obj.get("sender").getAsString() : "Steam");
            String message = obj.has("message") && !obj.get("message").isJsonNull()
                    ? obj.get("message").getAsString() : "";

            List<String> lines = BridgeUtil.sanitizeLines(message);
            if (lines.isEmpty()) {
                reply(ex, 200, "{\"ok\":true,\"dropped\":true}");
                return;
            }

            MinecraftServer srv = server;
            if (srv == null) {
                reply(ex, 503, "{\"error\":\"server_not_ready\"}");
                return;
            }

            srv.execute(() -> {
                for (int i = 0; i < lines.size(); i++) {
                    MutableComponent line = i == 0
                            ? Component.literal("[Steam] ").withStyle(ChatFormatting.AQUA)
                                    .append(Component.literal(sender).withStyle(ChatFormatting.GRAY))
                                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                                    .append(Component.literal(lines.get(i)).withStyle(ChatFormatting.WHITE))
                            : Component.literal("[Steam] ").withStyle(ChatFormatting.AQUA)
                                    .append(Component.literal("... ").withStyle(ChatFormatting.DARK_GRAY))
                                    .append(Component.literal(lines.get(i)).withStyle(ChatFormatting.WHITE));
                    srv.getPlayerList().broadcastSystemMessage(line, false);
                }
            });

            reply(ex, 200, "{\"ok\":true}");
        } finally {
            ex.close();
        }
    }

    private void handleHealth(HttpExchange ex) throws IOException {
        try {
            if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
                reply(ex, 405, "{\"error\":\"method_not_allowed\"}");
                return;
            }
            if (!BridgeUtil.validToken(token, ex.getRequestHeaders().getFirst("X-Bridge-Token"))) {
                reply(ex, 401, "{\"error\":\"unauthorized\"}");
                return;
            }

            MinecraftServer srv = server;
            if (srv == null) {
                reply(ex, 503, "{\"ok\":false}");
                return;
            }

            CompletableFuture<JsonObject> fut = new CompletableFuture<>();
            srv.execute(() -> {
                JsonObject res = new JsonObject();
                res.addProperty("ok", true);
                var list = srv.getPlayerList();
                res.addProperty("online", list.getPlayerCount());
                res.addProperty("max", list.getMaxPlayers());
                JsonArray names = new JsonArray();
                for (ServerPlayer p : list.getPlayers()) {
                    names.add(p.getScoreboardName());
                }
                res.add("players", names);
                fut.complete(res);
            });

            try {
                JsonObject res = fut.get(1, TimeUnit.SECONDS);
                reply(ex, 200, GSON.toJson(res));
            } catch (Exception e) {
                reply(ex, 504, "{\"ok\":false,\"error\":\"timeout\"}");
            }
        } finally {
            ex.close();
        }
    }

    private static void reply(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? fallback : v.trim();
    }

    private static int parsePort(String raw, int fallback) {
        try {
            int p = Integer.parseInt(raw);
            return (p > 0 && p <= 65535) ? p : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
