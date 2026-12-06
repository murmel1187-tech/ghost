package io.github.crystalpopghost.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
    public enum RenderMode { TINTED_SKIN, SOLID_HOLOGRAM }

    public boolean enabled = true;
    public boolean showSelf = true;

    // Hologram color (0-255 each)
    public int red = 90;
    public int green = 210;
    public int blue = 255;
    public int alpha = 150;

    public float fadeSeconds = 2.0f;
    public RenderMode renderMode = RenderMode.SOLID_HOLOGRAM;

    public boolean disperse = true;
    public float driftHeight = 0.8f;   // blocks the ghost rises over its lifetime
    public float expand = 0.15f;       // +15 % size over its lifetime

    public boolean showArmor = false;       // armor, elytra, head items
    public boolean showHeldItems = false;   // items in hands
    public int matchWindowTicks = 8;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig instance = new ModConfig();

    public static ModConfig get() { return instance; }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("crystalpopghost.json");
    }

    public static void load() {
        Path p = path();
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                ModConfig loaded = GSON.fromJson(r, ModConfig.class);
                if (loaded != null) instance = loaded;
            } catch (Exception ignored) {
                instance = new ModConfig();
            }
        }
        instance.clamp();
        save();
    }

    public static void save() {
        instance.clamp();
        try (Writer w = Files.newBufferedWriter(path())) {
            GSON.toJson(instance, w);
        } catch (IOException ignored) {
        }
    }

    private void clamp() {
        red = Math.max(0, Math.min(255, red));
        green = Math.max(0, Math.min(255, green));
        blue = Math.max(0, Math.min(255, blue));
        alpha = Math.max(0, Math.min(255, alpha));
        fadeSeconds = Math.max(0.2f, Math.min(10f, fadeSeconds));
        driftHeight = Math.max(0f, Math.min(5f, driftHeight));
        expand = Math.max(0f, Math.min(1f, expand));
        matchWindowTicks = Math.max(1, Math.min(40, matchWindowTicks));
        if (renderMode == null) renderMode = RenderMode.SOLID_HOLOGRAM;
    }
}
