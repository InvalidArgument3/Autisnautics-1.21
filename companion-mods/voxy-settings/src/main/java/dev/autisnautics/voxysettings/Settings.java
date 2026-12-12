package dev.autisnautics.voxysettings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Client preferences. Zero geometry MiB delegates to Voxy's automatic sizing. */
public final class Settings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("voxy-settings.json");
    public static final int[] BUDGETS = {0, 512, 1024, 1536, 2048, 3072, 4096};
    private static Settings instance;
    public int geometryMiB = 0;
    public boolean crossDimensionalPortals = false;

    public static synchronized Settings get() {
        if (instance == null) {
            try { instance = Files.exists(PATH) ? GSON.fromJson(Files.readString(PATH), Settings.class) : null; }
            catch (IOException | RuntimeException e) { instance = null; }
            if (instance == null) {
                instance = new Settings();
                // Preserve an explicit legacy opt-in; the old pack default was false.
                instance.crossDimensionalPortals = Boolean.parseBoolean(System.getProperty("voxy.portalCrossDim", "false"));
            }
            boolean valid = false;
            for (int budget : BUDGETS) valid |= instance.geometryMiB == budget;
            if (!valid) instance.geometryMiB = 0;
        }
        return instance;
    }
    public synchronized void save() throws IOException {
        Files.createDirectories(PATH.getParent());
        Files.writeString(PATH, GSON.toJson(this));
    }
}
