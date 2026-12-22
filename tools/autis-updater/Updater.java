import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.instrument.Instrumentation;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Autisnautics pack sync.
 *
 * {@code java -jar} runs as the Prism/Modrinth pre-launch command or standalone
 * when launched manually without arguments (discovering the game directory from
 * the jar location, working directory, parent folder, or child
 * {@code minecraft}/{@code .minecraft} folder). Loaded as {@code -javaagent},
 * {@link #premain} runs that same sync on the calling thread and returns, so
 * NeoForge scans mods only after the files are in place. The agent never throws
 * out of {@code premain}, and only calls {@code System.exit(1)} if the user
 * cancels launch after an error.
 */
public class Updater {
    static final String REPO = "InvalidArgument3/Autisnautics-1.21";
    static final String RELEASES_LATEST = "https://github.com/InvalidArgument3/Autisnautics-1.21/releases/latest";
    static final String DEFAULT_ASSET = "Autisnautics-1.21-{version}-client.zip";
    /** Delta patch asset from an exact installed base version. */
    static final String PATCH_ASSET = "Autisnautics-1.21-{version}-patch-{base}.zip";
    /**
     * Embedded updater generation. Must match {@code Updater-Version} in the
     * manifest and {@code updater-version.txt} in the jar. A release copy
     * older than this, or with no readable version, is never installed.
     */
    static final int UPDATER_VERSION = 9;
    /**
     * Whole agent sync, including applying the zip after the download.
     * A dead connect still fails at the 20s connect timeout. The download
     * request itself is capped separately so a stalled transfer cannot sit
     * until this budget.
     */
    static final Duration AGENT_BUDGET = Duration.ofMinutes(20);
    static final Duration AGENT_DOWNLOAD_CAP = Duration.ofMinutes(15);
    static boolean verbose = false;
    static volatile boolean agentMode = false;
    static volatile boolean agentAbort = false;
    static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(20))
            .build();
    /** Prism instance files that sit beside the game directory and must not be copied into it. */
    static final Set<String> ROOT_SKIP = Set.of("instance.cfg", "mmc-pack.json", "icon.png", "a2.png");
    /**
     * These names are never taken from the pack zip. {@code autis/} stays so an
     * installer can leave README.txt, updater.log, and java-hook.json beside the
     * updater. The only file under {@code autis/} the sync may replace is
     * {@code autis/updater.jar}, and only when that copy is an acceptable agent.
     * The sync removes extra {@code mods/*.jar} files, deletes {@link #RETIRED_FILES}
     * left behind by older packs, and trims {@code .autis/backups} to two
     * directories. It does not delete other folders.
     */
    static final Set<String> PROTECTED_TOP = Set.of(
            ".autis", "autis", "saves", "logs", "screenshots", "crash-reports",
            "options.txt", "servers.dat", "servers.dat_old", "usercache.json",
            "usernamecache.json", "realms_persistence.json");
    /** Files older packs shipped that are gone from the pack now; existing installs delete them. */
    static final List<String> RETIRED_FILES = List.of(
            "config/cristellib/cobgyms/structure_placement_config.json5",
            "config/cristellib/cobgyms/structure_toggle_config.json5",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/neoforge/biome_modifier/ore/ancient_relic_1.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/neoforge/biome_modifier/ore/ancient_relic_2.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/neoforge/biome_modifier/ore/ancient_relic_3.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/neoforge/biome_modifier/ore/ancient_relic_4.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/neoforge/biome_modifier/ore/ancient_relic_5.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/configured_feature/ore/ancient_relic_1.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/configured_feature/ore/ancient_relic_2.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/configured_feature/ore/ancient_relic_3.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/configured_feature/ore/ancient_relic_4.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/configured_feature/ore/ancient_relic_5.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/placed_feature/ore/ancient_relic_1.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/placed_feature/ore/ancient_relic_2.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/placed_feature/ore/ancient_relic_3.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/placed_feature/ore/ancient_relic_4.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/autisnautics/worldgen/placed_feature/ore/ancient_relic_5.json",
            "config/paxi/datapacks/Autisnautics Density Ores/data/cobgyms/worldgen/configured_feature/ancient_relic.json");
    static final CountDownLatch guiExit = new CountDownLatch(1);
    static volatile boolean outcomeLogged = false;
    static volatile boolean updateApplied = false;
    static volatile boolean abortLaunch = false;
    static String seenInstalled = "unknown";
    static String seenLatest = "unknown";
    static Path activeGameDir;
    static String activeMode = "prelaunch";
    static boolean manualMode = false;

    public static void premain(String agentArgs, Instrumentation instrumentation) {
        agentMode = true;
        activeMode = "agent";
        try {
            runAgent(agentArgs);
        } catch (Throwable t) {
            log("agent error: " + t);
            try {
                note(activeGameDir, "error: " + t.getMessage());
            } catch (Throwable ignored) {
                // the game still starts
            }
        }
    }

    public static void main(String[] args) {
        String mode = "gui";
        boolean auto = false;
        boolean allowDev = false;
        boolean force = false;
        boolean explicitPrelaunch = false;
        boolean explicitGameDir = false;
        boolean explicitTimeout = false;
        Path gameDir = null;
        int timeout = 90;
        String asset = DEFAULT_ASSET;
        try {
            for (int i = 0; i < args.length; i++) {
                String opt = args[i];
                switch (opt) {
                    case "--prelaunch":
                        mode = "gui";
                        explicitPrelaunch = true;
                        break;
                    case "--gui":
                        mode = "gui";
                        break;
                    case "--prompt":
                        auto = false;
                        break;
                    case "--auto":
                        auto = true;
                        break;
                    case "--check":
                        mode = "check";
                        break;
                    case "--apply":
                        mode = "apply";
                        break;
                    case "--force":
                        force = true;
                        break;
                    case "--allow-dev":
                        allowDev = true;
                        break;
                    case "--verbose":
                    case "-v":
                        verbose = true;
                        break;
                    case "--game-dir":
                        gameDir = Paths.get(args[++i]);
                        explicitGameDir = true;
                        break;
                    case "--timeout":
                        timeout = Integer.parseInt(args[++i]);
                        explicitTimeout = true;
                        break;
                    case "--asset":
                        asset = args[++i];
                        break;
                    case "--help":
                    case "-h":
                        usage();
                        System.exit(0);
                        return;
                    default:
                        if (opt.startsWith("-")) {
                            log("unknown option " + opt);
                        }
                        break;
                }
            }
        } catch (Exception e) {
            usage();
            System.exit(2);
            return;
        }
        manualMode = mode.equals("gui") && !isPrismEnv() && !explicitPrelaunch && !explicitGameDir;
        activeMode = manualMode ? "manual" : "prelaunch";
        if (manualMode && !explicitTimeout) {
            timeout = 0;
        }
        gameDir = resolveGameDir(gameDir);
        activeGameDir = gameDir;
        if (gameDir == null) {
            String msg = "Cannot locate the Minecraft/instance directory.\n\n"
                    + "Place updater.jar in your instance folder, minecraft folder, or minecraft/autis folder "
                    + "and run it again, or pass --game-dir <path>.";
            log("ERROR: " + msg.replaceAll("\\s+", " "));
            if (manualMode) {
                swingInfo(msg, JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
            }
            exitFor(mode, 1);
            return;
        }
        if (verbose || manualMode) {
            log("using game directory: " + gameDir);
        }
        if (!allowDev && isPackSource(gameDir)) {
            String installedSource = readTrimmed(gameDir.resolve(".autis/version.txt"));
            if (installedSource != null) {
                seenInstalled = installedSource;
            }
            log("pack source detected in " + gameDir + " — not syncing (pass --allow-dev to override)");
            note(gameDir, "skipped-pack-source");
            if (manualMode) {
                swingInfo("Pack source detected in:\n" + gameDir + "\n\nNot syncing (pass --allow-dev to override).",
                        JOptionPane.INFORMATION_MESSAGE);
            }
            exitFor(mode, 0);
            return;
        }
        finishPendingSwap(gameDir);
        Path dot = gameDir.resolve(".autis");
        try {
            Files.createDirectories(dot);
        } catch (IOException e) {
            log("WARN: cannot create " + dot + ": " + e.getMessage());
            dot = gameDir;
        }
        String installed = readTrimmed(dot.resolve("version.txt"));
        seenInstalled = nz(installed);
        if (noInstalledVersion(installed) && !force && !manualMode) {
            // A missing file used to look like "update available" on every launch,
            // including a fresh import that simply never received the stamp.
            log("no .autis/version.txt — skipping the update");
            note(gameDir, "skipped-no-version");
            if (mode.equals("check")) {
                System.out.println("no .autis/version.txt, skipped");
            }
            exitFor(mode, 0);
            return;
        }
        String latest;
        try {
            latest = latestTag();
        } catch (Exception e) {
            log("ERROR: cannot reach GitHub: " + e.getMessage());
            note(gameDir, "error: " + e.getMessage());
            if (mode.equals("gui")) {
                boolean cancel = swingError("Could not reach GitHub.\n\n" + e.getMessage()
                        + "\n\nInstalled pack: " + nz(installed) + ".", timeout);
                System.exit(cancel ? 1 : 0);
            }
            System.exit(1);
            return;
        }
        if (latest == null) {
            log("ERROR: no release found");
            note(gameDir, "error: no release found");
            if (mode.equals("gui")) {
                boolean cancel = swingError("No release found on GitHub.\n\nInstalled pack: " + nz(installed) + ".", timeout);
                System.exit(cancel ? 1 : 0);
            }
            System.exit(1);
            return;
        }
        seenLatest = latest;
        boolean current = installed != null && compareVersions(latest, installed) <= 0;
        if (current && !force) {
            try {
                Path cleanupBackup = dot.resolve("backups").resolve(installed + "-cleanup-" + System.currentTimeMillis() / 1000L);
                int cleaned = removeRetiredFiles(gameDir, null, cleanupBackup);
                if (cleaned > 0) {
                    pruneBackups(dot.resolve("backups"), 2);
                    log("removed " + cleaned + " retired pack file(s)");
                }
            } catch (IOException e) {
                log("WARN: cannot remove retired pack files: " + e.getMessage());
            }
            if (mode.equals("check") || manualMode) {
                System.out.println("up to date (" + installed + ")");
            }
            note(gameDir, "up-to-date");
            if (manualMode) {
                swingInfo("Autisnautics 1.21 is already up to date (" + installed + ").\n\nFolder:\n" + gameDir,
                        JOptionPane.INFORMATION_MESSAGE);
            }
            System.exit(0);
            return;
        }
        Asset chosen = resolveAsset(latest, asset);
        if (chosen == null) {
            log("release " + latest + " is incomplete (no downloadable pack zip yet) — skipping update");
            note(gameDir, "skipped-incomplete-release");
            if (mode.equals("check") || manualMode) {
                System.out.println("release " + latest + " incomplete, skipped");
            }
            if (manualMode) {
                swingInfo("Release " + latest + " is still uploading (no downloadable pack zip yet).\nTry again in a few minutes.",
                        JOptionPane.INFORMATION_MESSAGE);
            }
            System.exit(0);
            return;
        }
        Asset patch = resolvePatchAsset(latest, installed);
        long size = patch != null ? patch.size : chosen.size;
        if (mode.equals("check")) {
            System.out.println("update available: " + nz(installed) + " -> " + latest
                    + " (" + (size > 0 ? human(size) : "size unknown")
                    + (patch != null ? ", patch" : "") + ")");
            note(gameDir, "update-available");
            System.exit(3);
            return;
        }
        if (mode.equals("apply")) {
            try {
                downloadAndApply(gameDir, dot, latest, installed, chosen, patch, (a, b) -> { }, t -> { });
                System.out.println("updated to " + latest);
                note(gameDir, "updated");
                System.exit(0);
            } catch (Exception e) {
                System.out.println("ERROR: " + e.getMessage());
                note(gameDir, "error: " + e.getMessage());
                System.exit(1);
            }
            return;
        }
        if (GraphicsEnvironment.isHeadless()) {
            if (manualMode) {
                String hint = noInstalledVersion(installed) ? "--apply --force" : "--apply";
                System.out.println("update available: " + nz(installed) + " -> " + latest
                        + " in " + gameDir + " (headless; run with " + hint + " to install)");
            }
            note(gameDir, "skipped-headless");
            System.exit(0);
            return;
        }
        if (auto) {
            swingAuto(gameDir, dot, latest, installed, chosen, patch);
        } else {
            swingPrompt(gameDir, dot, latest, installed, chosen, patch, timeout, fetchChangelog(latest));
        }
        try {
            guiExit.await();
        } catch (InterruptedException ignored) {
            // the window closed
        }
        if (!outcomeLogged) {
            note(gameDir, updateApplied ? "updated" : "dismissed");
        }
        System.exit(abortLaunch ? 1 : 0);
    }

    /**
     * Agent entry. Resolves the game directory, then blocks until the sync
     * finishes, fails, or the budget runs out. Always returns normally.
     */
    static void runAgent(String agentArgs) {
        Path gameDir;
        try {
            gameDir = resolveAgentGameDir(agentArgs);
        } catch (Throwable t) {
            log("agent: cannot resolve game dir: " + t.getMessage());
            return;
        }
        activeGameDir = gameDir;
        if (gameDir == null || !Files.isDirectory(gameDir)) {
            log("agent: game dir is not a directory (" + gameDir + ")");
            return;
        }
        log("agent: syncing " + gameDir);
        AgentWindow window = AgentWindow.tryOpen();
        ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "autis-updater-agent");
            t.setDaemon(true);
            return t;
        });
        Future<String> task = pool.submit(() -> syncBlocking(gameDir, window));
        String result;
        try {
            result = task.get(AGENT_BUDGET.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            agentAbort = true;
            task.cancel(true);
            result = "timed-out";
            log("agent: timed out after " + AGENT_BUDGET.toMinutes() + " min; starting the game anyway");
        } catch (Throwable t) {
            agentAbort = true;
            task.cancel(true);
            Throwable cause = t.getCause() == null ? t : t.getCause();
            result = "error: " + cause.getMessage();
            log("agent: " + result);
        } finally {
            pool.shutdownNow();
            if (window != null) {
                window.close();
            }
        }
        note(gameDir, result);
        if ((result.startsWith("error:") || result.equals("timed-out"))
                && swingError("Pack update failed.\n\n" + result
                        + "\n\nInstalled pack: " + seenInstalled + ".", 0)) {
            log("agent: launch cancelled after update failure");
            System.exit(1);
        }
    }

    static String syncBlocking(Path gameDir, AgentWindow window) throws Exception {
        if (isPackSource(gameDir)) {
            String installedSource = readTrimmed(gameDir.resolve(".autis/version.txt"));
            if (installedSource != null) {
                seenInstalled = installedSource;
            }
            log("pack source detected in " + gameDir + " — not syncing (pass --allow-dev to override)");
            return "skipped-pack-source";
        }
        finishPendingSwap(gameDir);
        Path dot = gameDir.resolve(".autis");
        Files.createDirectories(dot);
        String installed = readTrimmed(dot.resolve("version.txt"));
        seenInstalled = nz(installed);
        if (noInstalledVersion(installed)) {
            log("no .autis/version.txt — skipping the update");
            return "skipped-no-version";
        }
        if (window != null) {
            window.status("Checking for a pack update…");
        }
        String latest = latestTag();
        if (latest == null) {
            return "error: no release found";
        }
        seenLatest = latest;
        if (installed != null && compareVersions(latest, installed) <= 0) {
            Path cleanupBackup = dot.resolve("backups").resolve(installed + "-cleanup-" + System.currentTimeMillis() / 1000L);
            int cleaned = removeRetiredFiles(gameDir, null, cleanupBackup);
            if (cleaned > 0) {
                pruneBackups(dot.resolve("backups"), 2);
                log("removed " + cleaned + " retired pack file(s)");
            }
            log("up to date (" + installed + ")");
            return "up-to-date";
        }
        Asset chosen = resolveAsset(latest, DEFAULT_ASSET);
        if (chosen == null) {
            log("release " + latest + " is incomplete (no downloadable pack zip yet) — skipping update");
            return "skipped-incomplete-release";
        }
        Asset patch = resolvePatchAsset(latest, installed);
        long size = patch != null ? patch.size : chosen.size;
        if (agentAbort || Thread.currentThread().isInterrupted()) {
            return "timed-out";
        }
        if (window != null) {
            window.status((patch != null ? "Downloading patch " : "Downloading ") + latest
                    + (size > 0 ? " (" + human(size) + ")" : "") + "…");
        }
        downloadAndApply(gameDir, dot, latest, installed, chosen, patch, (done, total) -> {
            if (window != null) {
                window.progress(done, total, "download");
            }
        }, text -> {
            if (window != null) {
                window.status(text);
            }
        });
        if (agentAbort || Thread.currentThread().isInterrupted()) {
            return "timed-out";
        }
        log("agent: updated to " + latest);
        return "updated";
    }

    static Path resolveAgentGameDir(String agentArgs) {
        String fromArgs = agentPath(agentArgs);
        if (fromArgs != null) {
            return Paths.get(fromArgs).toAbsolutePath().normalize();
        }
        String fromCommand = gameDirFromJavaCommand(System.getProperty("sun.java.command", ""));
        if (fromCommand != null) {
            return Paths.get(fromCommand).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
    }

    /** {@code gameDir=...} or a bare path. Spaces are part of the path. */
    static String agentPath(String agentArgs) {
        if (agentArgs == null) {
            return null;
        }
        String s = stripQuotes(agentArgs.trim());
        if (s.isEmpty()) {
            return null;
        }
        if (s.startsWith("gameDir=")) {
            s = stripQuotes(s.substring("gameDir=".length()).trim());
        }
        return s.isEmpty() ? null : s;
    }

    static String stripQuotes(String s) {
        if (s.length() >= 2) {
            char a = s.charAt(0);
            char b = s.charAt(s.length() - 1);
            if ((a == '"' && b == '"') || (a == '\'' && b == '\'')) {
                return s.substring(1, s.length() - 1);
            }
        }
        return s;
    }

    /**
     * Pull {@code --gameDir} (or {@code --game-dir}) out of {@code sun.java.command}.
     * Quoted paths keep their spaces. An unquoted value runs until the next
     * {@code --} option.
     */
    static String gameDirFromJavaCommand(String command) {
        if (command == null || command.isBlank()) {
            return null;
        }
        List<String> tokens = tokenize(command);
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.equals("--gameDir") || token.equals("--game-dir")) {
                if (i + 1 < tokens.size()) {
                    return tokens.get(i + 1);
                }
                return null;
            }
            if (token.startsWith("--gameDir=") || token.startsWith("--game-dir=")) {
                return token.substring(token.indexOf('=') + 1);
            }
        }
        return null;
    }

    static List<String> tokenize(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') {
                quoted = !quoted;
                continue;
            }
            if (!quoted && Character.isWhitespace(c)) {
                if (cur.length() > 0) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0) {
            out.add(cur.toString());
        }
        return out;
    }

    static boolean isPackSource(Path gameDir) {
        return Files.exists(gameDir.resolve("pakku.json")) || Files.exists(gameDir.resolve("pakku-lock.json"));
    }

    static void note(Path gameDir, String result) {
        if (outcomeLogged || gameDir == null) {
            return;
        }
        outcomeLogged = true;
        String line = Instant.now().truncatedTo(ChronoUnit.SECONDS)
                + " mode=" + activeMode
                + " installed=" + oneLine(seenInstalled)
                + " latest=" + oneLine(seenLatest)
                + " result=" + oneLine(result);
        log(line);
        try {
            Path dir = gameDir.resolve("autis");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("updater.log"), line + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) {
            log("WARN: cannot write updater.log: " + e.getMessage());
        }
    }

    static String oneLine(String s) {
        if (s == null || s.isBlank()) {
            return "unknown";
        }
        return s.replace('\r', ' ').replace('\n', ' ').trim();
    }

    static void exitFor(String mode, int code) {
        System.exit(mode.equals("gui") ? 0 : code);
    }

    static void usage() {
        System.out.println("autis-updater - Autisnautics pack sync\n"
                + "  (no args)             locate instance/minecraft root and prompt to update\n"
                + "  --auto                same, without asking\n"
                + "  --check               exit 0 up to date, 3 update available, 1 error\n"
                + "  --apply               download and apply, no window\n"
                + "  --game-dir <path>     instance or minecraft/ dir (default: auto-detected from\n"
                + "                        $INST_MC_DIR, $INST_DIR, jar folder, cwd, or parent)\n"
                + "  --timeout <sec>       prompt auto-dismiss, 0 = wait (default 90 in prelaunch, 0 manual)\n"
                + "  --asset <name>        release asset to use (default: Autisnautics-1.21-{version}-client.zip)\n"
                + "  --force               apply even when versions match\n"
                + "  --allow-dev           operate on a directory that holds the pack source\n"
                + "  --verbose             more logging\n");
    }

    static boolean isPrismEnv() {
        return hasEnv("INST_MC_DIR") || hasEnv("INST_DIR")
                || hasEnv("INST_ID") || hasEnv("INST_NAME");
    }

    static boolean hasEnv(String name) {
        String value = System.getenv(name);
        return value != null && !value.isBlank();
    }

    static Path resolveGameDir(Path path) {
        return resolveGameDir(
                path,
                System.getenv("INST_MC_DIR"),
                System.getenv("INST_DIR"),
                Paths.get("").toAbsolutePath(),
                runningJarDir());
    }

    static Path resolveGameDir(Path explicitPath, String instMcDir, String instDir, Path cwd, Path jarDir) {
        if (explicitPath != null) {
            Path abs = explicitPath.toAbsolutePath().normalize();
            if (!Files.isDirectory(abs)) {
                return null;
            }
            List<Path> explicitCandidates = new ArrayList<>();
            addUnique(explicitCandidates, abs);
            addChildMinecraftDirs(explicitCandidates, abs);
            Path found = pickBestGameDir(explicitCandidates);
            return found != null ? found : abs;
        }
        if (instMcDir != null && !instMcDir.isBlank()) {
            Path mc = Paths.get(instMcDir).toAbsolutePath().normalize();
            if (Files.isDirectory(mc)) {
                return mc;
            }
        }
        if (instDir != null && !instDir.isBlank()) {
            Path inst = Paths.get(instDir).toAbsolutePath().normalize();
            if (Files.isDirectory(inst)) {
                List<Path> instCandidates = new ArrayList<>();
                addChildMinecraftDirs(instCandidates, inst);
                addUnique(instCandidates, inst);
                Path found = pickBestGameDir(instCandidates);
                if (found != null) {
                    return found;
                }
                for (String sub : new String[] {"minecraft", ".minecraft"}) {
                    Path child = inst.resolve(sub);
                    if (Files.isDirectory(child)) {
                        return child;
                    }
                }
                return inst;
            }
        }
        List<Path> candidates = new ArrayList<>();
        addAnchorCandidates(candidates, jarDir);
        addAnchorCandidates(candidates, cwd);
        return pickBestGameDir(candidates);
    }

    static void addAnchorCandidates(List<Path> out, Path anchor) {
        if (anchor == null) {
            return;
        }
        Path abs = anchor.toAbsolutePath().normalize();
        if (!Files.isDirectory(abs)) {
            return;
        }
        addUnique(out, abs);
        addChildMinecraftDirs(out, abs);
        Path parent = abs.getParent();
        if (parent != null && Files.isDirectory(parent)) {
            addUnique(out, parent);
            if (isPrismInstanceRoot(parent)) {
                addChildMinecraftDirs(out, parent);
            }
        }
    }

    static void addChildMinecraftDirs(List<Path> out, Path dir) {
        boolean prismRoot = isPrismInstanceRoot(dir);
        Path home = userHome();
        boolean isHome = home != null && dir.equals(home);
        for (String sub : new String[] {"minecraft", ".minecraft"}) {
            Path child = dir.resolve(sub);
            if (!Files.isDirectory(child)) {
                continue;
            }
            if (prismRoot) {
                addUnique(out, child);
            } else if (sub.equals("minecraft") && !isHome) {
                if (hasVersionStamp(child) || isModsGameDir(child) || Files.isDirectory(child.resolve(".autis"))) {
                    addUnique(out, child);
                }
            } else if (sub.equals(".minecraft")) {
                if (Files.isDirectory(child.resolve(".autis"))
                        || (!isHome && Files.isDirectory(child.resolve("mods")))) {
                    addUnique(out, child);
                }
            }
        }
    }

    static Path pickBestGameDir(List<Path> candidates) {
        for (Path dir : candidates) {
            if (hasVersionStamp(dir)) {
                return dir;
            }
        }
        for (Path dir : candidates) {
            if (isModsGameDir(dir)) {
                return dir;
            }
        }
        for (Path dir : candidates) {
            if (isWeakGameDir(dir)) {
                return dir;
            }
        }
        return null;
    }

    static boolean hasVersionStamp(Path dir) {
        return dir != null && Files.isDirectory(dir)
                && !isInsidePakkuDir(dir)
                && Files.isRegularFile(dir.resolve(".autis/version.txt"));
    }

    static boolean isModsGameDir(Path dir) {
        return dir != null && Files.isDirectory(dir)
                && !isInsidePakkuDir(dir)
                && Files.isDirectory(dir.resolve("mods"));
    }

    static boolean isWeakGameDir(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
            return false;
        }
        if (isPackSource(dir)) {
            return true;
        }
        if (isInsidePakkuDir(dir)) {
            return false;
        }
        if (Files.isDirectory(dir.resolve(".autis"))
                || Files.isDirectory(dir.resolve("config"))
                || Files.isDirectory(dir.resolve("kubejs"))
                || Files.isDirectory(dir.resolve("saves"))
                || Files.isRegularFile(dir.resolve("options.txt"))
                || Files.isRegularFile(dir.resolve("minecraftinstance.json"))
                || Files.isRegularFile(dir.resolve("profile.json"))) {
            return true;
        }
        Path name = dir.getFileName();
        return name != null
                && (name.toString().equals("minecraft") || name.toString().equals(".minecraft"))
                && isPrismInstanceRoot(dir.getParent());
    }

    static boolean isPrismInstanceRoot(Path dir) {
        return dir != null && Files.isDirectory(dir)
                && (Files.isRegularFile(dir.resolve("instance.cfg"))
                    || Files.isRegularFile(dir.resolve("mmc-pack.json")));
    }

    static boolean isInsidePakkuDir(Path dir) {
        Path cur = dir;
        for (int i = 0; i < 4 && cur != null; i++) {
            Path name = cur.getFileName();
            if (name != null && name.toString().equals(".pakku")) {
                return true;
            }
            cur = cur.getParent();
        }
        return false;
    }

    static void addUnique(List<Path> out, Path path) {
        if (path != null && !out.contains(path)) {
            out.add(path);
        }
    }

    static Path userHome() {
        String home = System.getProperty("user.home");
        if (home == null || home.isBlank()) {
            return null;
        }
        try {
            return Paths.get(home).toAbsolutePath().normalize();
        } catch (Exception e) {
            return null;
        }
    }

    static Path runningJarDir() {
        try {
            var source = Updater.class.getProtectionDomain().getCodeSource();
            if (source == null || source.getLocation() == null) {
                return null;
            }
            Path loaded = Paths.get(source.getLocation().toURI()).toAbsolutePath().normalize();
            return Files.isRegularFile(loaded) ? loaded.getParent() : null;
        } catch (Exception e) {
            return null;
        }
    }

    static String latestTag() throws Exception {
        HttpResponse<Void> response = HTTP.send(HttpRequest.newBuilder(URI.create(RELEASES_LATEST))
                .timeout(requestTimeout(Duration.ofSeconds(20)))
                .header("User-Agent", "autis-updater/2.0")
                .build(), HttpResponse.BodyHandlers.discarding());
        String path = response.uri().getPath();
        int n = path.indexOf("/tag/");
        return n < 0 ? null : path.substring(n + 5);
    }

    static Duration requestTimeout(Duration normal) {
        if (!agentMode || normal.compareTo(AGENT_DOWNLOAD_CAP) <= 0) {
            return normal;
        }
        return AGENT_DOWNLOAD_CAP;
    }

    static String fetchChangelog(String version) {
        try {
            HttpResponse<byte[]> response = HTTP.send(HttpRequest.newBuilder(
                    URI.create("https://api.github.com/repos/" + REPO + "/releases/latest"))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "autis-updater/2.0")
                    .header("Accept", "application/vnd.github+json")
                    .build(), HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() / 100 != 2) {
                return "";
            }
            String body = jsonField(new String(response.body(), StandardCharsets.UTF_8), "body");
            return body == null ? "" : body.trim();
        } catch (Exception e) {
            if (verbose) {
                log("changelog fetch failed: " + e.getMessage());
            }
            return "";
        }
    }

    static String jsonField(String json, String field) {
        String key = "\"" + field + "\":";
        int n = json.indexOf(key);
        if (n < 0) {
            return null;
        }
        n += key.length();
        while (n < json.length() && Character.isWhitespace(json.charAt(n))) {
            n++;
        }
        if (n >= json.length() || json.charAt(n) != '"') {
            return null;
        }
        n++;
        StringBuilder out = new StringBuilder();
        while (n < json.length()) {
            char c = json.charAt(n++);
            if (c == '"') {
                break;
            }
            if (c != '\\') {
                out.append(c);
                continue;
            }
            char e = json.charAt(n++);
            switch (e) {
                case 'n': out.append('\n'); break;
                case 't': out.append('\t'); break;
                case 'r': out.append('\r'); break;
                case 'b': out.append('\b'); break;
                case 'f': out.append('\f'); break;
                case 'u':
                    out.append((char) Integer.parseInt(json.substring(n, n + 4), 16));
                    n += 4;
                    break;
                default:
                    out.append(e);
                    break;
            }
        }
        return out.toString();
    }

    /**
     * The client zip is the pack the game runs. A release that only published
     * the Prism instance falls back to that zip, which stores the game under
     * {@code .minecraft/}. Returns {@code null} when neither asset is uploaded
     * yet so partial / in-progress GitHub releases are never applied.
     */
    static Asset resolveAsset(String version, String template) {
        String name = template.replace("{version}", version);
        String url = "https://github.com/" + REPO + "/releases/download/" + version + "/" + name;
        long size = headReadyLength(url);
        if (size > 0) {
            return new Asset(name, url, size);
        }
        if (template.equals(DEFAULT_ASSET)) {
            String prismName = "Autisnautics-1.21-" + version + "-prism.zip";
            String prismUrl = "https://github.com/" + REPO + "/releases/download/" + version + "/" + prismName;
            long prismSize = headReadyLength(prismUrl);
            if (prismSize > 0) {
                if (verbose) {
                    log("asset " + name + " missing, using " + prismName);
                }
                return new Asset(prismName, prismUrl, prismSize);
            }
        }
        return null;
    }

    /** Returns Content-Length (> 0) if HEAD gets 2xx, else -1. */
    static long headReadyLength(String url) {
        try {
            HttpResponse<Void> response = HTTP.send(HttpRequest.newBuilder(URI.create(url))
                    .timeout(requestTimeout(Duration.ofSeconds(20)))
                    .header("User-Agent", "autis-updater/2.0")
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .build(), HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() / 100 != 2) {
                return -1L;
            }
            return response.headers().firstValueAsLong("content-length").orElse(-1L);
        } catch (Exception e) {
            if (verbose) {
                log("HEAD failed: " + e.getMessage());
            }
            return -1L;
        }
    }

    /**
     * Pick a delta patch for the exact installed version, when one was
     * published with the release. Any failure to find it is ignored and the
     * caller falls back to the full client zip.
     */
    static Asset resolvePatchAsset(String version, String installed) {
        if (version == null || installed == null) {
            return null;
        }
        String target = version.trim();
        String base = installed.trim();
        if (!safeVersionPart(target) || !safeVersionPart(base) || target.equals(base)) {
            return null;
        }
        String name = PATCH_ASSET.replace("{version}", target).replace("{base}", base);
        String url = "https://github.com/" + REPO + "/releases/download/" + target + "/" + name;
        long size = headReadyLength(url);
        if (size > 0) {
            return new Asset(name, url, size);
        }
        return null;
    }

    static boolean safeVersionPart(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '+' || c == '-';
            if (!ok) {
                return false;
            }
        }
        return !value.equals(".") && !value.equals("..");
    }

    static interface AssetFetcher {
        void fetch(Asset asset, Path dest) throws Exception;
    }

    /**
     * Try the delta patch first when one was offered, then fall back to the
     * full pack on any failure (missing/corrupt patch, wrong base, etc.).
     * Returns true when the patch was applied.
     */
    static boolean applyWithFallback(Path gameDir, Path dot, String latest, String installed,
                                     Asset patch, Asset full, Path patchZip, Path fullZip,
                                     AssetFetcher fetcher, Progress progress, Status status) throws Exception {
        if (patch != null) {
            try {
                Files.deleteIfExists(patchZip);
                fetcher.fetch(patch, patchZip);
                status.set("Applying patch " + nz(installed) + " -> " + latest + "…");
                applyPatch(patchZip, gameDir, dot, latest, installed, progress, status);
                log("applied delta patch " + patch.name);
                return true;
            } catch (InterruptedException e) {
                throw e;
            } catch (Exception e) {
                log("delta patch failed (" + e.getMessage() + "); falling back to full pack");
                try {
                    Files.deleteIfExists(patchZip);
                } catch (IOException ignored) {
                    // best effort
                }
            }
        }
        Files.deleteIfExists(fullZip);
        fetcher.fetch(full, fullZip);
        status.set("Applying " + latest + "…");
        applyZip(fullZip, gameDir, dot, latest, progress, status);
        return false;
    }

    static void downloadAndApply(Path gameDir, Path dot, String latest, String installed,
                                 Asset full, Asset patch, Progress progress, Status status) throws Exception {
        Path tmp = dot.resolve("tmp");
        Files.createDirectories(tmp);
        AssetFetcher fetcher = new AssetFetcher() {
            @Override
            public void fetch(Asset asset, Path dest) throws Exception {
                downloadTo(asset.url, dest, asset.size, progress, status);
            }
        };
        applyWithFallback(gameDir, dot, latest, installed, patch, full,
                tmp.resolve("patch.zip"), tmp.resolve("full.zip"), fetcher, progress, status);
    }

    static void downloadTo(String url, Path zip, long expected, Progress progress, Status status) throws Exception {
        Path tmp = zip.getParent();
        if (tmp != null) {
            Files.createDirectories(tmp);
        }
        Files.deleteIfExists(zip);
        status.set("Connecting to the download server…");
        progress.tick(0, 0);
        HttpResponse<InputStream> response = HTTP.send(HttpRequest.newBuilder(URI.create(url))
                .timeout(requestTimeout(Duration.ofMinutes(30)))
                .header("User-Agent", "autis-updater/2.0")
                .build(), HttpResponse.BodyHandlers.ofInputStream());
        long got = 0;
        try (InputStream in = response.body()) {
            if (response.statusCode() / 100 != 2) {
                throw new IOException("HTTP " + response.statusCode() + " for " + url);
            }
            long total = expected > 0 ? expected : response.headers().firstValueAsLong("Content-Length").orElse(0L);
            long start = System.nanoTime();
            long deadline = start + requestTimeout(Duration.ofMinutes(30)).toNanos();
            long lastTick = 0;
            byte[] buf = new byte[64 * 1024];
            try (OutputStream out = Files.newOutputStream(zip)) {
                int n;
                while ((n = in.read(buf)) >= 0) {
                    if (agentAbort || Thread.currentThread().isInterrupted()) {
                        throw new InterruptedException("timed-out");
                    }
                    long now = System.nanoTime();
                    if (now > deadline) {
                        throw new IOException("download timed out after " + human(got));
                    }
                    out.write(buf, 0, n);
                    got += n;
                    if (now - lastTick > 200_000_000L) {
                        lastTick = now;
                        double secs = Math.max(0.001, (now - start) / 1e9);
                        long rate = (long) (got / secs);
                        status.set("Downloading: " + human(got) + (total > 0 ? " / " + human(total) : "")
                                + " (" + human(rate) + "/s"
                                + (total > got && rate > 0 ? ", " + eta((total - got) / rate) + " left" : "") + ")");
                        progress.tick(got, total);
                    }
                }
            }
        } catch (Exception e) {
            Files.deleteIfExists(zip);
            throw e;
        }
        if (expected > 0 && got != expected) {
            throw new IOException("short download: " + got + " of " + expected + " bytes");
        }
        progress.tick(got, Math.max(got, 1L));
    }

    static String eta(long seconds) {
        return seconds >= 60 ? (seconds / 60) + "m " + (seconds % 60) + "s" : seconds + "s";
    }

    static void showBar(JProgressBar bar, long done, long total) {
        SwingUtilities.invokeLater(() -> {
            if (total <= 0) {
                bar.setIndeterminate(true);
                bar.setString(human(done));
                return;
            }
            int pct = (int) Math.min(100L, done * 100L / total);
            bar.setIndeterminate(false);
            bar.setValue(pct * 10);
            bar.setString(pct + "%");
        });
    }

    /** Map a zip entry to its instance-relative path, or null when the sync must skip it. */
    static String packEntryPath(String rawName) {
        String name = rawName.replace('\\', '/');
        if (name.startsWith("overrides/")) {
            name = name.substring("overrides/".length());
        } else if (name.startsWith(".minecraft/")) {
            name = name.substring(".minecraft/".length());
        } else if (ROOT_SKIP.contains(name)) {
            return null;
        }
        if (name.isEmpty()) {
            return null;
        }
        String top = name.contains("/") ? name.substring(0, name.indexOf('/')) : name;
        boolean updaterJar = name.equals("autis/updater.jar");
        if ((PROTECTED_TOP.contains(top) && !updaterJar)
                || name.equals("manifest.json")
                || name.equals("modlist.html")
                || name.endsWith(".jar.disabled")) {
            return null;
        }
        return name;
    }

    /** Validate a manifest/zip path and normalize it to forward slashes. */
    static String safePatchPath(String raw) throws IOException {
        if (raw == null || raw.isEmpty()) {
            throw new IOException("patch path is empty");
        }
        String name = raw.replace('\\', '/');
        if (name.startsWith("/") || name.indexOf('\0') >= 0 || name.indexOf(':') >= 0) {
            throw new IOException("unsafe patch path: " + raw);
        }
        for (String part : name.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                throw new IOException("unsafe patch path: " + raw);
            }
        }
        return name;
    }

    static final class PatchFile {
        final String path;
        final String sha1;
        final long size;

        PatchFile(String path, String sha1, long size) {
            this.path = path;
            this.sha1 = sha1;
            this.size = size;
        }
    }

    static final class PatchManifest {
        String kind;
        String baseVersion;
        String targetVersion;
        final Map<String, PatchFile> files = new HashMap<>();
        final List<String> deletions = new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    static PatchManifest parsePatchManifest(String json) throws IOException {
        Object root;
        try {
            root = new MiniJson(json).parseValue();
        } catch (RuntimeException e) {
            throw new IOException("bad patch manifest: " + e.getMessage());
        }
        if (!(root instanceof Map)) {
            throw new IOException("bad patch manifest: not an object");
        }
        Map<String, Object> obj = (Map<String, Object>) root;
        Object format = obj.get("format");
        if (!(format instanceof Number) || ((Number) format).intValue() != 1) {
            throw new IOException("unsupported patch format");
        }
        PatchManifest manifest = new PatchManifest();
        manifest.kind = requireString(obj, "kind");
        manifest.baseVersion = requireString(obj, "baseVersion");
        manifest.targetVersion = requireString(obj, "targetVersion");
        Object filesObj = obj.get("files");
        if (!(filesObj instanceof List)) {
            throw new IOException("bad patch manifest: files is not a list");
        }
        for (Object item : (List<Object>) filesObj) {
            if (!(item instanceof Map)) {
                throw new IOException("bad patch manifest: file entry is not an object");
            }
            Map<String, Object> entry = (Map<String, Object>) item;
            String path = safePatchPath(requireString(entry, "path"));
            String sha1 = requireString(entry, "sha1").toLowerCase();
            Object sizeObj = entry.get("size");
            if (!(sizeObj instanceof Number) || ((Number) sizeObj).longValue() < 0) {
                throw new IOException("bad patch manifest: bad size for " + path);
            }
            if (manifest.files.containsKey(path)) {
                throw new IOException("duplicate patch file: " + path);
            }
            manifest.files.put(path, new PatchFile(path, sha1, ((Number) sizeObj).longValue()));
        }
        Object deletionsObj = obj.get("deletions");
        if (!(deletionsObj instanceof List)) {
            throw new IOException("bad patch manifest: deletions is not a list");
        }
        Set<String> seenDeletions = new HashSet<>();
        for (Object item : (List<Object>) deletionsObj) {
            if (!(item instanceof String)) {
                throw new IOException("bad patch manifest: deletion is not a string");
            }
            String path = safePatchPath((String) item);
            if (!seenDeletions.add(path)) {
                throw new IOException("duplicate patch deletion: " + path);
            }
            manifest.deletions.add(path);
        }
        return manifest;
    }

    static String requireString(Map<String, Object> obj, String key) throws IOException {
        Object value = obj.get(key);
        if (!(value instanceof String) || ((String) value).isEmpty()) {
            throw new IOException("bad patch manifest: missing " + key);
        }
        return (String) value;
    }

    /** Verify the patch structure, extract payload to stage, and check every hash before touching gameDir. */
    static PatchManifest stagePatch(Path patchZip, Path stage) throws IOException {
        PatchManifest manifest = null;
        String stamp = null;
        Map<String, Boolean> seenPayload = new HashMap<>();
        try (ZipFile archive = new ZipFile(patchZip.toFile())) {
            var it = archive.entries();
            while (it.hasMoreElements()) {
                ZipEntry entry = it.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String raw = entry.getName().replace('\\', '/');
                if (raw.equals("patch-manifest.json")) {
                    if (manifest != null) {
                        throw new IOException("duplicate patch-manifest.json");
                    }
                    try (InputStream in = archive.getInputStream(entry)) {
                        manifest = parsePatchManifest(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                    }
                } else if (raw.equals(".autis/version.txt")) {
                    try (InputStream in = archive.getInputStream(entry)) {
                        stamp = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    }
                } else if (raw.startsWith("files/")) {
                    String rel = safePatchPath(raw.substring("files/".length()));
                    if (seenPayload.put(rel, Boolean.TRUE) != null) {
                        throw new IOException("duplicate patch payload: " + rel);
                    }
                    Path dest = stage.resolve(rel).normalize();
                    if (!dest.startsWith(stage) || dest.equals(stage)) {
                        throw new IOException("patch entry escapes the stage: " + raw);
                    }
                    Files.createDirectories(dest.getParent());
                    try (InputStream in = archive.getInputStream(entry);
                         OutputStream out = Files.newOutputStream(dest)) {
                        in.transferTo(out);
                    }
                } else {
                    throw new IOException("unexpected patch entry: " + raw);
                }
            }
        }
        if (manifest == null) {
            throw new IOException("patch has no patch-manifest.json");
        }
        if (!"client".equals(manifest.kind)) {
            throw new IOException("patch kind is not client: " + manifest.kind);
        }
        if (stamp == null || !stamp.trim().equals(manifest.targetVersion)) {
            throw new IOException("patch .autis/version.txt does not match target " + manifest.targetVersion);
        }
        for (PatchFile file : manifest.files.values()) {
            if (!seenPayload.containsKey(file.path)) {
                throw new IOException("patch is missing payload for " + file.path);
            }
            Path staged = stage.resolve(file.path);
            if (!Files.isRegularFile(staged)) {
                throw new IOException("patch payload was not staged: " + file.path);
            }
            long size = Files.size(staged);
            if (size != file.size) {
                throw new IOException("patch size mismatch for " + file.path);
            }
            if (!sha1Hex(staged).equalsIgnoreCase(file.sha1)) {
                throw new IOException("patch hash mismatch for " + file.path);
            }
        }
        if (seenPayload.size() != manifest.files.size()) {
            throw new IOException("patch has payload entries not listed in its manifest");
        }
        return manifest;
    }

    static void applyPatch(Path patchZip, Path gameDir, Path dot, String version, String expectedBase,
                           Progress progress, Status status) throws Exception {
        Path stage = dot.resolve("tmp").resolve("patch-stage");
        deleteTree(stage);
        Files.createDirectories(stage);
        PatchManifest manifest;
        try {
            status.set("Verifying patch…");
            progress.tick(0, 0);
            manifest = stagePatch(patchZip, stage);
        } catch (Exception e) {
            deleteTree(stage);
            throw e;
        }
        if (!manifest.baseVersion.equals(expectedBase == null ? "" : expectedBase.trim())) {
            deleteTree(stage);
            throw new IOException("patch base " + manifest.baseVersion + " does not match installed " + nz(expectedBase));
        }
        if (!manifest.targetVersion.equals(version)) {
            deleteTree(stage);
            throw new IOException("patch target " + manifest.targetVersion + " does not match release " + version);
        }
        try {
            for (String rel : manifest.files.keySet()) {
                String safe = safePatchPath(rel);
                String mapped = packEntryPath(safe);
                if (mapped != null && !mapped.equals(safe)) {
                    deleteTree(stage);
                    throw new IOException("patch path not normalized: " + rel);
                }
            }
            stageUpdaterJar(stage.resolve("autis/updater.jar"), gameDir.resolve("autis/updater.jar"));
            Path backup = dot.resolve("backups").resolve(version + "-" + System.currentTimeMillis() / 1000L);
            Path conflicts = backup.resolve("conflicts");
            Files.createDirectories(backup);
            Map<String, String> applied = loadApplied(dot);
            Map<String, String> next = new HashMap<>(applied);
            boolean first = applied.isEmpty();
            int written = 0;
            int kept = 0;
            long tick = 0;
            long total;
            try (var count = Files.walk(stage)) {
                total = Math.max(1, count.filter(Files::isRegularFile).count());
            }
            List<Path> staged = new ArrayList<>();
            try (var walk = Files.walk(stage)) {
                walk.filter(Files::isRegularFile).forEach(staged::add);
            }
            staged.sort(Comparator.comparing(p -> stage.relativize(p).toString().replace('\\', '/')));
            status.set("Installing patch files…");
            progress.tick(0, total);
            for (Path file : staged) {
                String rel = stage.relativize(file).toString().replace('\\', '/');
                if (rel.equals("autis/updater.jar")) {
                    continue;
                }
                String mapped = packEntryPath(rel);
                if (mapped == null) {
                    tick++;
                    continue;
                }
                if (!mapped.equals(rel)) {
                    throw new IOException("patch path not normalized: " + rel);
                }
                Path dest = gameDir.resolve(rel).normalize();
                if (!dest.startsWith(gameDir.toAbsolutePath().normalize())) {
                    throw new IOException("patch path escapes the instance: " + rel);
                }
                Files.createDirectories(dest.getParent());
                String incoming = sha1Hex(file);
                if (Files.isRegularFile(dest)) {
                    String have = sha1Hex(dest);
                    if (have.equalsIgnoreCase(incoming)) {
                        next.put(rel, incoming);
                        tick++;
                        continue;
                    }
                    String recorded = applied.get(rel);
                    boolean localEdit = !first && (recorded == null || !have.equalsIgnoreCase(recorded));
                    if (localEdit) {
                        Path conflict = conflicts.resolve(rel);
                        Files.createDirectories(conflict.getParent());
                        Files.copy(file, conflict, StandardCopyOption.REPLACE_EXISTING);
                        kept++;
                        if (verbose) {
                            log("kept local " + rel);
                        }
                        tick++;
                        continue;
                    }
                    backup(backup, gameDir, dest);
                }
                Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                next.put(rel, incoming);
                written++;
                tick++;
                progress.tick(Math.min(tick, total), total);
            }
            for (String rel : manifest.deletions) {
                String mapped = packEntryPath(rel);
                if (mapped == null || !mapped.equals(rel) || rel.equals("autis/updater.jar")) {
                    continue;
                }
                Path dest = gameDir.resolve(rel).normalize();
                if (!dest.startsWith(gameDir.toAbsolutePath().normalize()) || !Files.isRegularFile(dest)) {
                    continue;
                }
                backup(backup, gameDir, dest);
                Files.deleteIfExists(dest);
                next.remove(rel);
                if (verbose) {
                    log("removed " + rel);
                }
            }
            int retired = removeRetiredFiles(gameDir, stage, backup);
            Files.writeString(dot.resolve("version.txt"), version + "\n", StandardCharsets.UTF_8);
            saveApplied(dot, next);
            deleteTree(stage);
            Files.deleteIfExists(patchZip);
            deleteTree(dot.resolve("tmp"));
            pruneBackups(dot.resolve("backups"), 2);
            updateApplied = true;
            log("applied patch " + version + " — " + written + " files written, "
                    + kept + " local edits kept, " + manifest.deletions.size() + " deletions checked, "
                    + retired + " retired files removed");
        } catch (Exception e) {
            deleteTree(stage);
            throw e;
        }
    }

    static void applyZip(Path zip, Path gameDir, Path dot, String version, Progress progress, Status status) throws Exception {
        Path stage = dot.resolve("tmp").resolve("stage");
        deleteTree(stage);
        Files.createDirectories(stage);
        long scanned = 0;
        long lastUi = 0;
        try (ZipFile archive = new ZipFile(zip.toFile())) {
            long archiveTotal = Math.max(1, archive.size());
            status.set("Extracting the pack…");
            progress.tick(0, archiveTotal);
            var it = archive.entries();
            while (it.hasMoreElements()) {
                ZipEntry entry = it.nextElement();
                scanned++;
                long now = System.nanoTime();
                if (now - lastUi > 150_000_000L) {
                    lastUi = now;
                    status.set("Extracting the pack: " + scanned + " / " + archiveTotal + " entries");
                    progress.tick(scanned, archiveTotal);
                }
                if (entry.isDirectory()) {
                    continue;
                }
                String name = packEntryPath(entry.getName());
                if (name == null) {
                    continue;
                }
                Path dest = stage.resolve(name).normalize();
                if (!dest.startsWith(stage)) {
                    throw new IOException("zip entry escapes the instance: " + name);
                }
                Files.createDirectories(dest.getParent());
                try (InputStream in = archive.getInputStream(entry)) {
                    Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        Path stagedMods = stage.resolve("mods");
        if (!Files.isDirectory(stagedMods)) {
            deleteTree(stage);
            throw new IOException("release asset has no mods/ — it is not a self-contained client pack");
        }
        stageUpdaterJar(stage.resolve("autis/updater.jar"), gameDir.resolve("autis/updater.jar"));
        Path backup = dot.resolve("backups").resolve(version + "-" + System.currentTimeMillis() / 1000L);
        Path conflicts = backup.resolve("conflicts");
        Files.createDirectories(backup);
        Map<String, String> applied = loadApplied(dot);
        Map<String, String> next = new HashMap<>();
        boolean first = applied.isEmpty();
        Set<String> keepJars = new HashSet<>();
        int written = 0;
        int kept = 0;
        long tick = 0;
        long total;
        try (var count = Files.walk(stage)) {
            total = Math.max(1, count.filter(Files::isRegularFile).count());
        }
        long lastInstallUi = 0;
        status.set("Installing mods…");
        progress.tick(0, total);
        try (DirectoryStream<Path> mods = Files.newDirectoryStream(stagedMods)) {
            for (Path mod : mods) {
                if (!Files.isRegularFile(mod)) {
                    continue;
                }
                String fileName = mod.getFileName().toString();
                keepJars.add(fileName);
                Path dest = gameDir.resolve("mods").resolve(fileName);
                Files.createDirectories(dest.getParent());
                if (!sameContent(mod, dest)) {
                    if (Files.exists(dest)) {
                        backup(backup, gameDir, dest);
                    }
                    Files.copy(mod, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                }
                next.put("mods/" + fileName, sha1Hex(mod));
                tick++;
                long nowMod = System.nanoTime();
                if (nowMod - lastInstallUi > 150_000_000L) {
                    lastInstallUi = nowMod;
                    status.set("Installing mods: " + tick + " / " + total + " files (" + fileName + ")");
                    progress.tick(tick, total);
                }
            }
        }
        Path liveMods = gameDir.resolve("mods");
        if (Files.isDirectory(liveMods)) {
            try (DirectoryStream<Path> jars = Files.newDirectoryStream(liveMods, "*.jar")) {
                for (Path jar : jars) {
                    String fileName = jar.getFileName().toString();
                    if (keepJars.contains(fileName)) {
                        continue;
                    }
                    backup(backup, gameDir, jar);
                    Files.deleteIfExists(jar);
                    if (verbose) {
                        log("removed " + fileName);
                    }
                }
            }
        }
        List<Path> files = new ArrayList<>();
        try (var walk = Files.walk(stage)) {
            walk.filter(Files::isRegularFile).forEach(files::add);
        }
        for (Path file : files) {
            String rel = stage.relativize(file).toString().replace('\\', '/');
            if (rel.startsWith("mods/")) {
                continue;
            }
            tick++;
            long nowFile = System.nanoTime();
            if (nowFile - lastInstallUi > 150_000_000L) {
                lastInstallUi = nowFile;
                status.set("Comparing and installing files: " + Math.min(tick, total) + " / " + total + " (" + rel + ")");
                progress.tick(Math.min(tick, total), total);
            }
            Path dest = gameDir.resolve(rel);
            // The updater jar is installed only by stageUpdaterJar, which refuses
            // a copy with no Premain-Class or an older embedded version.
            if (rel.equals("autis/updater.jar")) {
                continue;
            }
            Files.createDirectories(dest.getParent());
            String incoming = sha1Hex(file);
            if (Files.isRegularFile(dest)) {
                String have = sha1Hex(dest);
                if (have.equalsIgnoreCase(incoming)) {
                    next.put(rel, incoming);
                    continue;
                }
                String recorded = applied.get(rel);
                boolean localEdit = !first && (recorded == null || !have.equalsIgnoreCase(recorded));
                if (localEdit) {
                    Path conflict = conflicts.resolve(rel);
                    Files.createDirectories(conflict.getParent());
                    Files.copy(file, conflict, StandardCopyOption.REPLACE_EXISTING);
                    kept++;
                    if (verbose) {
                        log("kept local " + rel);
                    }
                    continue;
                }
                backup(backup, gameDir, dest);
            }
            Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            next.put(rel, incoming);
            written++;
        }
        status.set("Finishing up…");
        progress.tick(total, total);
        int retired = removeRetiredFiles(gameDir, stage, backup);
        Files.writeString(dot.resolve("version.txt"), version + "\n", StandardCharsets.UTF_8);
        saveApplied(dot, next);
        deleteTree(stage);
        Files.deleteIfExists(dot.resolve("tmp").resolve("pack.zip"));
        deleteTree(dot.resolve("tmp"));
        pruneBackups(dot.resolve("backups"), 2);
        updateApplied = true;
        log("applied " + version + " �?" + keepJars.size() + " mods, " + written + " files written, "
                + kept + " local edits kept, " + retired + " retired files removed");
    }

    /** Delete files from RETIRED_FILES that this install still has and the pack no longer ships. */
    static int removeRetiredFiles(Path gameDir, Path stage, Path backup) throws IOException {
        int removed = 0;
        for (String rel : RETIRED_FILES) {
            if (stage != null && Files.isRegularFile(stage.resolve(rel))) {
                continue;
            }
            Path file = gameDir.resolve(rel);
            if (!Files.isRegularFile(file)) {
                continue;
            }
            backup(backup, gameDir, file);
            Files.deleteIfExists(file);
            removed++;
            if (verbose) {
                log("removed retired " + rel);
            }
        }
        return removed;
    }

    static void stageUpdaterJar(Path staged, Path installed) throws IOException {
        if (!Files.isRegularFile(staged) || (Files.isRegularFile(installed) && sameContent(staged, installed))) {
            return;
        }
        if (!acceptIncomingUpdater(staged, installed)) {
            Files.deleteIfExists(staged);
            return;
        }
        Files.createDirectories(installed.getParent());
        Path pending = installed.resolveSibling("updater.pending.jar");
        Files.copy(staged, pending, StandardCopyOption.REPLACE_EXISTING);
        if (agentMode && isLoadedJar(installed)) {
            scheduleSwapWhenFree(pending, installed);
            return;
        }
        replaceSelf(pending, installed);
    }

    static void replaceSelf(Path pending, Path installed) {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win") || !isLoadedJar(installed)) {
            try {
                Files.move(pending, installed, StandardCopyOption.REPLACE_EXISTING);
                log("updater jar replaced");
                return;
            } catch (IOException e) {
                if (!os.contains("win")) {
                    log("WARN: cannot replace updater jar yet: " + e.getMessage());
                    return;
                }
            }
        }
        try {
            String script = "ping -n 3 127.0.0.1 >nul & move /y \"" + pending + "\" \"" + installed + "\"";
            new ProcessBuilder("cmd", "/c", script)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            log("updater jar queued for replacement after exit");
        } catch (IOException e) {
            log("WARN: cannot queue updater replacement: " + e.getMessage());
        }
    }

    /**
     * The loaded agent jar stays where it is until this process exits. A
     * detached helper then moves the pending file into place, which is the
     * swap the next launch picks up. Windows cannot replace the file while
     * this JVM has it open.
     */
    static void scheduleSwapWhenFree(Path pending, Path installed) {
        try {
            String p = pending.toAbsolutePath().toString();
            String d = installed.toAbsolutePath().toString();
            long pid = ProcessHandle.current().pid();
            ProcessBuilder pb;
            if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
                String script = "for /L %i in (1,1,1440) do @(if not exist \"" + p + "\" exit /b 0"
                        + " & move /Y \"" + p + "\" \"" + d + "\" >nul 2>&1 && exit /b 0"
                        + " & ping -n 31 127.0.0.1 >nul)";
                pb = new ProcessBuilder("cmd", "/c", script);
            } else {
                String script = "while kill -0 \"$3\" 2>/dev/null; do sleep 5; done; "
                        + "[ -f \"$1\" ] || exit 0; mv -f \"$1\" \"$2\"";
                pb = new ProcessBuilder("sh", "-c", script, "sh", p, d, Long.toString(pid));
            }
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            pb.start();
            log("updater jar staged; it replaces autis/updater.jar after this process releases the file");
        } catch (Exception e) {
            log("WARN: cannot stage updater swap: " + e.getMessage());
        }
    }

    static void finishPendingSwap(Path gameDir) {
        Path pending = gameDir.resolve("autis/updater.pending.jar");
        if (!Files.isRegularFile(pending)) {
            return;
        }
        Path installed = gameDir.resolve("autis/updater.jar");
        if (!acceptIncomingUpdater(pending, installed)) {
            try {
                Files.deleteIfExists(pending);
            } catch (IOException e) {
                log("WARN: cannot discard updater.pending.jar: " + e.getMessage());
            }
            log("discarded updater.pending.jar; keeping the current updater jar");
            return;
        }
        try {
            if (Files.isRegularFile(installed) && sameContent(pending, installed)) {
                Files.deleteIfExists(pending);
                return;
            }
            if (agentMode && isLoadedJar(installed)) {
                scheduleSwapWhenFree(pending, installed);
                return;
            }
            Files.move(pending, installed, StandardCopyOption.REPLACE_EXISTING);
            log("updater jar replaced (pending swap)");
        } catch (IOException e) {
            if (agentMode && isLoadedJar(installed)) {
                scheduleSwapWhenFree(pending, installed);
            } else if (verbose) {
                log("pending swap still blocked: " + e.getMessage());
            }
        }
    }

    /**
     * A candidate replaces the running updater only when it is a Java agent and
     * its embedded version is at least the running one. Anything unreadable,
     * versionless, or older is refused and the current jar stays.
     */
    static boolean acceptIncomingUpdater(Path candidate, Path installed) {
        try {
            if (candidate == null || !Files.isRegularFile(candidate)) {
                return false;
            }
            String premain = manifestMain(candidate, "Premain-Class");
            if (premain == null || premain.isBlank()) {
                log("keeping the current updater jar: release copy has no Premain-Class");
                return false;
            }
            Integer incoming = embeddedVersion(candidate);
            if (incoming == null) {
                log("keeping the current updater jar: release copy has no usable Updater-Version");
                return false;
            }
            int bar = UPDATER_VERSION;
            if (installed != null && Files.isRegularFile(installed)) {
                Integer have = embeddedVersion(installed);
                if (have != null) {
                    bar = Math.max(bar, have);
                }
            }
            if (incoming < bar) {
                log("keeping the current updater jar: release copy is version " + incoming + ", running is " + bar);
                return false;
            }
            return true;
        } catch (Exception e) {
            log("keeping the current updater jar: " + e.getMessage());
            return false;
        }
    }

    static String manifestMain(Path jar, String name) throws IOException {
        try (java.util.jar.JarFile file = new java.util.jar.JarFile(jar.toFile())) {
            if (file.getManifest() == null) {
                return null;
            }
            return file.getManifest().getMainAttributes().getValue(name);
        }
    }

    /** Manifest {@code Updater-Version} and {@code updater-version.txt} must agree. */
    static Integer embeddedVersion(Path jar) throws IOException {
        Integer manifest = parseVersion(manifestMain(jar, "Updater-Version"));
        Integer resource = null;
        try (java.util.jar.JarFile file = new java.util.jar.JarFile(jar.toFile())) {
            ZipEntry entry = file.getEntry("updater-version.txt");
            if (entry != null) {
                try (InputStream in = file.getInputStream(entry)) {
                    resource = parseVersion(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        }
        if (manifest == null || resource == null || !manifest.equals(resource)) {
            return null;
        }
        return manifest;
    }

    static Integer parseVersion(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            int value = Integer.parseInt(text);
            return value < 0 ? null : value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static boolean isLoadedJar(Path path) {
        try {
            var source = Updater.class.getProtectionDomain().getCodeSource();
            if (source == null || source.getLocation() == null) {
                return false;
            }
            Path loaded = Paths.get(source.getLocation().toURI()).toAbsolutePath().normalize();
            return loaded.equals(path.toAbsolutePath().normalize());
        } catch (Exception e) {
            return false;
        }
    }

    static Map<String, String> loadApplied(Path dot) {
        Map<String, String> map = new HashMap<>();
        Path file = dot.resolve("applied.txt");
        if (!Files.isRegularFile(file)) {
            return map;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                int tab = line.indexOf('\t');
                if (tab > 0) {
                    map.put(line.substring(0, tab), line.substring(tab + 1).trim());
                }
            }
        } catch (IOException e) {
            log("WARN: unreadable applied.txt: " + e.getMessage());
        }
        return map;
    }

    static void saveApplied(Path dot, Map<String, String> map) {
        StringBuilder out = new StringBuilder();
        map.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(e -> out.append(e.getKey()).append('\t').append(e.getValue()).append('\n'));
        try {
            Files.writeString(dot.resolve("applied.txt"), out.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log("WARN: cannot write applied.txt: " + e.getMessage());
        }
    }

    static void pruneBackups(Path backups, int keep) {
        if (!Files.isDirectory(backups)) {
            return;
        }
        try (DirectoryStream<Path> kids = Files.newDirectoryStream(backups)) {
            List<Path> list = new ArrayList<>();
            for (Path kid : kids) {
                list.add(kid);
            }
            list.sort(Comparator.comparing(p -> p.getFileName().toString()));
            while (list.size() > keep) {
                deleteTree(list.remove(0));
            }
        } catch (IOException ignored) {
            // a leftover backup is harmless
        }
    }

    static int compareVersions(String a, String b) {
        String[] left = a.replaceAll("[^0-9.]", "").split("[.]");
        String[] right = b.replaceAll("[^0-9.]", "").split("[.]");
        int n = Math.max(left.length, right.length);
        for (int i = 0; i < n; i++) {
            int x = i < left.length && !left[i].isEmpty() ? Integer.parseInt(left[i]) : 0;
            int y = i < right.length && !right[i].isEmpty() ? Integer.parseInt(right[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    static boolean sameContent(Path a, Path b) throws IOException {
        if (!Files.isRegularFile(b)) {
            return false;
        }
        if (Files.size(a) != Files.size(b)) {
            return false;
        }
        return sha1Hex(a).equalsIgnoreCase(sha1Hex(b));
    }

    static void backup(Path backupRoot, Path gameDir, Path file) throws IOException {
        Path rel = gameDir.toAbsolutePath().normalize().relativize(file.toAbsolutePath().normalize());
        Path dest = backupRoot.resolve(rel.toString());
        Files.createDirectories(dest.getParent());
        Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
    }

    static void deleteTree(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // best effort
                }
            });
        } catch (IOException ignored) {
            // best effort
        }
    }

    static String sha1Hex(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                digest.update(buf, 0, n);
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    static boolean noInstalledVersion(String installed) {
        return installed == null || installed.isBlank();
    }

    static String readTrimmed(Path file) {
        try {
            return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8).trim() : null;
        } catch (IOException e) {
            return null;
        }
    }

    static String nz(String s) {
        return s == null || s.isBlank() ? "unknown" : s;
    }

    static String human(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format("%.0f KB", kb);
        }
        return String.format("%.0f MB", kb / 1024.0);
    }

    static void log(String message) {
        System.err.println("[autis-updater] " + message);
    }

    static void swingAuto(Path gameDir, Path dot, String latest, String installed, Asset full, Asset patch) {
        SwingUtilities.invokeLater(() -> {
            long size = patch != null ? patch.size : full.size;
            JFrame frame = new JFrame("Autisnautics 1.21 — pack update");
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(new EmptyBorder(16, 18, 14, 18));
            panel.add(new JLabel("Downloading " + latest + (size > 0 ? " (" + human(size) + ")" : "") + "…"), BorderLayout.NORTH);
            frame.setContentPane(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    guiExit.countDown();
                }
            });
            frame.setVisible(true);
            runUpdate(frame, gameDir, dot, latest, installed, full, patch);
        });
    }

    static void swingPrompt(Path gameDir, Path dot, String latest, String installed, Asset full, Asset patch, int timeout, String changelog) {
        long size = patch != null ? patch.size : full.size;
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Autisnautics 1.21 — pack update");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setResizable(false);
            JPanel root = new JPanel(new BorderLayout(0, 10));
            root.setBorder(new EmptyBorder(16, 18, 14, 18));
            JLabel title = new JLabel("Pack update available");
            title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 4f));
            JLabel versions = new JLabel("Installed " + nz(installed) + "  →  " + latest
                    + (size > 0 ? "     (one download, " + human(size) + ")" : ""));
            String notes = changelog == null || changelog.isBlank()
                    ? "No release notes for " + latest + "."
                    : changelog.replace("**", "").replace("`", "").trim();
            JTextArea area = new JTextArea(notes);
            area.setEditable(false);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            area.setCaretPosition(0);
            JScrollPane scroll = new JScrollPane(area);
            scroll.setPreferredSize(new Dimension(620, 300));
            JLabel hint = new JLabel("<html>mods/ is replaced and configs are merged &mdash; your edited configs are kept, the pack's version goes to .autis/backups/conflicts. saves, options.txt and servers.dat are never touched.</html>");
            hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 11f));
            JButton update = new JButton("Update now");
            JButton later = new JButton("Not now");
            JLabel countdown = new JLabel(" ");
            countdown.setFont(countdown.getFont().deriveFont(Font.PLAIN, 11f));
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.add(countdown);
            buttons.add(later);
            buttons.add(update);
            JPanel heading = new JPanel();
            heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            versions.setAlignmentX(Component.LEFT_ALIGNMENT);
            heading.add(title);
            heading.add(Box.createVerticalStrut(4));
            heading.add(versions);
            if (manualMode) {
                JLabel folder = new JLabel("Folder: " + gameDir);
                folder.setFont(folder.getFont().deriveFont(Font.PLAIN, 11f));
                folder.setAlignmentX(Component.LEFT_ALIGNMENT);
                heading.add(Box.createVerticalStrut(2));
                heading.add(folder);
            }
            JPanel middle = new JPanel(new BorderLayout(0, 6));
            middle.add(scroll, BorderLayout.CENTER);
            middle.add(hint, BorderLayout.SOUTH);
            root.add(heading, BorderLayout.NORTH);
            root.add(middle, BorderLayout.CENTER);
            root.add(buttons, BorderLayout.SOUTH);
            frame.setContentPane(root);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    if (!outcomeLogged) {
                        note(gameDir, updateApplied ? "updated" : "dismissed");
                    }
                    guiExit.countDown();
                }
            });
            Timer[] ticker = new Timer[1];
            if (timeout > 0) {
                int[] left = new int[] {timeout};
                ticker[0] = new Timer(1000, ev -> {
                    left[0]--;
                    countdown.setText("starting in " + left[0] + "s   ");
                    if (left[0] <= 0) {
                        ((Timer) ev.getSource()).stop();
                        frame.dispose();
                    }
                });
                countdown.setText("starting in " + left[0] + "s   ");
                ticker[0].start();
            }
            update.addActionListener(ev -> {
                if (ticker[0] != null) {
                    ticker[0].stop();
                }
                runUpdate(frame, gameDir, dot, latest, installed, full, patch);
            });
            later.addActionListener(ev -> {
                if (ticker[0] != null) {
                    ticker[0].stop();
                }
                frame.dispose();
            });
            frame.setVisible(true);
            update.requestFocusInWindow();
            String autotest = System.getenv("AUTIS_UPDATER_AUTOTEST");
            if (autotest != null && !autotest.isBlank()) {
                Timer click = new Timer(1200, ev -> {
                    if (autotest.equals("update")) {
                        update.doClick();
                    } else {
                        later.doClick();
                    }
                });
                click.setRepeats(false);
                click.start();
            }
        });
    }

    static void runUpdate(JFrame frame, Path gameDir, Path dot, String latest, String installed, Asset full, Asset patch) {
        long size = patch != null ? patch.size : full.size;
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(new EmptyBorder(16, 18, 14, 18));
        JLabel title = new JLabel("Downloading " + latest + "…");
        title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 3f));
        JProgressBar bar = new JProgressBar(0, 1000);
        bar.setStringPainted(true);
        bar.setIndeterminate(true);
        bar.setString("connecting…");
        JLabel detail = new JLabel(size > 0 ? human(size) : "");
        panel.add(title, BorderLayout.NORTH);
        panel.add(bar, BorderLayout.CENTER);
        panel.add(detail, BorderLayout.SOUTH);
        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.revalidate();
        frame.repaint();
        new Thread(() -> {
            try {
                SwingUtilities.invokeLater(() -> {
                    title.setText((patch != null ? "Applying patch " : "Downloading ") + latest + "…");
                    bar.setIndeterminate(true);
                    bar.setString("preparing…");
                    detail.setText("opening the pack");
                });
                downloadAndApply(gameDir, dot, latest, installed, full, patch,
                        (done, total) -> showBar(bar, done, total),
                        text -> SwingUtilities.invokeLater(() -> detail.setText(text)));
                SwingUtilities.invokeLater(() -> {
                    bar.setIndeterminate(false);
                    bar.setValue(1000);
                    bar.setString("100%");
                    title.setText(manualMode
                            ? "Updated to " + latest + "."
                            : "Updated to " + latest + ". Starting Minecraft…");
                    detail.setText("replaced files are in .autis/backups");
                    note(gameDir, "updated");
                    String autotest = System.getenv("AUTIS_UPDATER_AUTOTEST");
                    if (manualMode && (autotest == null || autotest.isBlank())) {
                        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                        JButton closeBtn = new JButton("Close");
                        closeBtn.addActionListener(ev -> frame.dispose());
                        JPanel south = new JPanel(new BorderLayout(0, 8));
                        south.add(detail, BorderLayout.CENTER);
                        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                        east.add(closeBtn);
                        south.add(east, BorderLayout.SOUTH);
                        panel.add(south, BorderLayout.SOUTH);
                        frame.pack();
                        frame.setLocationRelativeTo(null);
                        closeBtn.requestFocusInWindow();
                    } else {
                        Timer close = new Timer(1200, ev -> frame.dispose());
                        close.setRepeats(false);
                        close.start();
                    }
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    abortLaunch = true;
                    frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                    bar.setString("failed");
                    title.setText("Update failed");
                    detail.setText("<html><body style='width:400px'>" + escape(e.getMessage())
                            + "<br><br>Installed pack: " + nz(installed) + ".</body></html>");
                    JPanel south = new JPanel(new BorderLayout(0, 8));
                    south.add(detail, BorderLayout.CENTER);
                    JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                    JButton primary;
                    if (manualMode) {
                        JButton closeBtn = new JButton("Close");
                        closeBtn.addActionListener(ev -> {
                            abortLaunch = true;
                            frame.dispose();
                        });
                        east.add(closeBtn);
                        primary = closeBtn;
                    } else {
                        JButton cancel = new JButton("Cancel");
                        cancel.addActionListener(ev -> {
                            abortLaunch = true;
                            frame.dispose();
                        });
                        JButton cont = new JButton("Launch anyway");
                        cont.addActionListener(ev -> {
                            abortLaunch = false;
                            frame.dispose();
                        });
                        east.add(cont);
                        east.add(cancel);
                        primary = cancel;
                    }
                    south.add(east, BorderLayout.SOUTH);
                    panel.add(south, BorderLayout.SOUTH);
                    frame.pack();
                    frame.setLocationRelativeTo(null);
                    primary.requestFocusInWindow();
                    note(gameDir, "error: " + e.getMessage());
                });
            }
        }, "autis-updater-sync").start();
    }

    static String escape(String s) {
        if (s == null) {
            return "unknown error";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static void swingInfo(String message, int messageType) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        try {
            SwingUtilities.invokeAndWait(() -> {
                JOptionPane pane = new JOptionPane(message, messageType, JOptionPane.DEFAULT_OPTION);
                JDialog dialog = pane.createDialog("Autisnautics 1.21 — updater");
                String autotest = System.getenv("AUTIS_UPDATER_AUTOTEST");
                if (autotest != null && !autotest.isBlank()) {
                    Timer timer = new Timer(400, ev -> dialog.dispose());
                    timer.setRepeats(false);
                    timer.start();
                }
                dialog.setVisible(true);
                dialog.dispose();
            });
        } catch (Exception ignored) {
            // headless or a display that is not ready yet
        }
    }

    /** Shows an error dialog with Cancel and Launch anyway (or Close in manual mode). Returns true if cancelled. */
    static boolean swingError(String message, int timeout) {
        if (GraphicsEnvironment.isHeadless()) {
            return false;
        }
        AtomicBoolean cancelled = new AtomicBoolean(false);
        try {
            SwingUtilities.invokeAndWait(() -> {
                Object[] options = manualMode ? new Object[] {"Close"} : new Object[] {"Cancel", "Launch anyway"};
                int optionType = manualMode ? JOptionPane.DEFAULT_OPTION : JOptionPane.YES_NO_OPTION;
                JOptionPane pane = new JOptionPane(message, JOptionPane.WARNING_MESSAGE,
                        optionType, null, options, options[0]);
                JDialog dialog = pane.createDialog("Autisnautics 1.21 — updater");
                AtomicBoolean timedOut = new AtomicBoolean(false);
                String autotest = System.getenv("AUTIS_UPDATER_AUTOTEST");
                if (autotest != null && !autotest.isBlank()) {
                    Timer timer = new Timer(400, ev -> dialog.dispose());
                    timer.setRepeats(false);
                    timer.start();
                } else if (timeout > 0) {
                    Timer timer = new Timer(timeout * 1000, ev -> {
                        timedOut.set(true);
                        dialog.dispose();
                    });
                    timer.setRepeats(false);
                    timer.start();
                }
                dialog.setVisible(true);
                Object choice = pane.getValue();
                dialog.dispose();
                if (manualMode || (!timedOut.get() && !"Launch anyway".equals(choice))) {
                    cancelled.set(true);
                }
            });
        } catch (Exception ignored) {
            // headless or a display that is not ready yet
        }
        return cancelled.get();
    }

    /** Minimal JSON reader for patch-manifest.json (objects, arrays, strings, numbers, booleans, null). */
    static final class MiniJson {
        final String s;
        int i;

        MiniJson(String s) {
            this.s = s;
        }

        Object parseValue() {
            skip();
            if (i >= s.length()) {
                throw error("unexpected end");
            }
            char c = s.charAt(i);
            if (c == '{') {
                return parseObject();
            }
            if (c == '[') {
                return parseArray();
            }
            if (c == '"') {
                return parseString();
            }
            if (c == 't' && s.startsWith("true", i)) {
                i += 4;
                return Boolean.TRUE;
            }
            if (c == 'f' && s.startsWith("false", i)) {
                i += 5;
                return Boolean.FALSE;
            }
            if (c == 'n' && s.startsWith("null", i)) {
                i += 4;
                return null;
            }
            if (c == '-' || (c >= '0' && c <= '9')) {
                return parseNumber();
            }
            throw error("unexpected character '" + c + "'");
        }

        Map<String, Object> parseObject() {
            Map<String, Object> map = new HashMap<>();
            i++;
            skip();
            if (peek('}')) {
                i++;
                return map;
            }
            while (true) {
                skip();
                if (i >= s.length() || s.charAt(i) != '"') {
                    throw error("expected object key");
                }
                String key = parseString();
                skip();
                if (i >= s.length() || s.charAt(i) != ':') {
                    throw error("expected ':'");
                }
                i++;
                map.put(key, parseValue());
                skip();
                if (i >= s.length()) {
                    throw error("unexpected end");
                }
                char c = s.charAt(i++);
                if (c == '}') {
                    return map;
                }
                if (c != ',') {
                    throw error("expected ',' or '}'");
                }
            }
        }

        List<Object> parseArray() {
            List<Object> list = new ArrayList<>();
            i++;
            skip();
            if (peek(']')) {
                i++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skip();
                if (i >= s.length()) {
                    throw error("unexpected end");
                }
                char c = s.charAt(i++);
                if (c == ']') {
                    return list;
                }
                if (c != ',') {
                    throw error("expected ',' or ']'");
                }
            }
        }

        String parseString() {
            i++;
            StringBuilder out = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') {
                    return out.toString();
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (i >= s.length()) {
                    throw error("unexpected end in string");
                }
                char e = s.charAt(i++);
                switch (e) {
                    case '"': out.append('"'); break;
                    case '\\': out.append('\\'); break;
                    case '/': out.append('/'); break;
                    case 'b': out.append('\b'); break;
                    case 'f': out.append('\f'); break;
                    case 'n': out.append('\n'); break;
                    case 'r': out.append('\r'); break;
                    case 't': out.append('\t'); break;
                    case 'u':
                        if (i + 4 > s.length()) {
                            throw error("bad unicode escape");
                        }
                        out.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                        break;
                    default:
                        throw error("bad escape");
                }
            }
            throw error("unterminated string");
        }

        Number parseNumber() {
            int start = i;
            if (s.charAt(i) == '-') {
                i++;
            }
            while (i < s.length() && Character.isDigit(s.charAt(i))) {
                i++;
            }
            boolean floating = false;
            if (i < s.length() && s.charAt(i) == '.') {
                floating = true;
                i++;
                while (i < s.length() && Character.isDigit(s.charAt(i))) {
                    i++;
                }
            }
            if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                floating = true;
                i++;
                if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                    i++;
                }
                while (i < s.length() && Character.isDigit(s.charAt(i))) {
                    i++;
                }
            }
            String text = s.substring(start, i);
            if (text.isEmpty() || text.equals("-")) {
                throw error("bad number");
            }
            try {
                return floating ? (Number) Double.parseDouble(text) : (Number) Long.parseLong(text);
            } catch (NumberFormatException e) {
                throw error("bad number " + text);
            }
        }

        void skip() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        boolean peek(char c) {
            return i < s.length() && s.charAt(i) == c;
        }

        IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at " + i);
        }
    }

    static interface Progress {
        /** {@code total <= 0} means the size is unknown (indeterminate). */
        void tick(long done, long total) throws Exception;
    }

    static interface Status {
        void set(String text);
    }

    static final class Asset {
        final String name;
        final String url;
        final long size;

        Asset(String name, String url, long size) {
            this.name = name;
            this.url = url;
            this.size = size;
        }
    }

    /** Non-modal progress. Never blocks the sync, and a failure here is ignored. */
    static final class AgentWindow {
        final AtomicBoolean open = new AtomicBoolean();
        JFrame frame;
        JLabel label;
        JProgressBar bar;

        static AgentWindow tryOpen() {
            if (GraphicsEnvironment.isHeadless()) {
                return null;
            }
            try {
                AgentWindow window = new AgentWindow();
                SwingUtilities.invokeLater(window::build);
                return window;
            } catch (Throwable t) {
                log("progress window skipped: " + t.getMessage());
                return null;
            }
        }

        void build() {
            try {
                frame = new JFrame("Autisnautics 1.21 — pack update");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                JPanel panel = new JPanel(new BorderLayout(0, 8));
                panel.setBorder(new EmptyBorder(16, 18, 14, 18));
                label = new JLabel("Checking for a pack update…");
                bar = new JProgressBar(0, 1000);
                bar.setStringPainted(true);
                bar.setIndeterminate(true);
                bar.setString("working…");
                panel.add(label, BorderLayout.NORTH);
                panel.add(bar, BorderLayout.CENTER);
                frame.setContentPane(panel);
                frame.setSize(460, 120);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                open.set(true);
            } catch (Throwable t) {
                log("progress window skipped: " + t.getMessage());
            }
        }

        void status(String text) {
            SwingUtilities.invokeLater(() -> {
                if (label != null) {
                    label.setText(text);
                }
            });
        }

        void progress(long done, long total, String kind) {
            int pct = (int) Math.min(100L, done * 100L / Math.max(1L, total));
            SwingUtilities.invokeLater(() -> {
                if (bar != null) {
                    if (total <= 0) {
                        bar.setIndeterminate(true);
                        bar.setString(human(done) + " " + kind);
                        return;
                    }
                    bar.setIndeterminate(false);
                    bar.setValue(pct * 10);
                    bar.setString(pct + "% " + kind);
                }
            });
        }

        void close() {
            SwingUtilities.invokeLater(() -> {
                if (frame != null) {
                    frame.dispose();
                }
            });
        }
    }
}
