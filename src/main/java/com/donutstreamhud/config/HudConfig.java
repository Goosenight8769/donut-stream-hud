package com.donutstreamhud.config;

import com.donutstreamhud.DonutStreamHud;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved to .minecraft/config/donutstreamhud.json */
public class HudConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donutstreamhud.json");

    public static HudConfig INSTANCE = new HudConfig();

    public boolean enabled = true;
    public boolean showTwitch = true;
    public boolean showYoutube = true;
    public boolean showWhenOffline = true;
    public boolean showBackground = true;

    /** Only the Twitch username, e.g. "donutsmp" */
    public String twitchUsername = "";
    /** A YouTube channel URL (https://www.youtube.com/@name) or a live video URL */
    public String youtubeUrl = "";

    public int refreshSeconds = 30;
    public int hudX = 5;
    public int hudY = 5;

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                try (Reader r = Files.newBufferedReader(FILE)) {
                    HudConfig loaded = GSON.fromJson(r, HudConfig.class);
                    if (loaded != null) INSTANCE = loaded;
                }
            }
        } catch (Exception e) {
            DonutStreamHud.LOGGER.warn("Could not read config, using defaults", e);
        }
        INSTANCE.sanitize();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (Exception e) {
            DonutStreamHud.LOGGER.warn("Could not save config", e);
        }
    }

    public void sanitize() {
        if (twitchUsername == null) twitchUsername = "";
        if (youtubeUrl == null) youtubeUrl = "";
        // Accept "twitch.tv/name" or "@name" too, but keep only the username.
        String t = twitchUsername.trim();
        int slash = t.lastIndexOf('/');
        if (slash >= 0) t = t.substring(slash + 1);
        if (t.startsWith("@")) t = t.substring(1);
        twitchUsername = t.replaceAll("[^A-Za-z0-9_]", "");
        youtubeUrl = youtubeUrl.trim();
        if (refreshSeconds < 15) refreshSeconds = 15;
        if (refreshSeconds > 600) refreshSeconds = 600;
        if (hudX < 0) hudX = 0;
        if (hudY < 0) hudY = 0;
    }
}
