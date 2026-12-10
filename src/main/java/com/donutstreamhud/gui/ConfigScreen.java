package com.donutstreamhud.gui;

import com.donutstreamhud.config.HudConfig;
import com.donutstreamhud.stream.ViewerTracker;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * Settings menu opened from Mod Menu:
 *  - Twitch username (username only)
 *  - YouTube channel / live URL
 *  - toggles, refresh rate and HUD position
 */
public class ConfigScreen extends Screen {
    private final Screen parent;
    private final HudConfig cfg = HudConfig.INSTANCE;

    // Working copies so "Cancel" really cancels.
    private boolean enabled, showTwitch, showYoutube, showOffline, showBg;

    private EditBox twitchBox, youtubeBox, refreshBox, xBox, yBox;

    public ConfigScreen(Screen parent) {
        super(Component.translatable("donutstreamhud.config.title"));
        this.parent = parent;
        enabled = cfg.enabled;
        showTwitch = cfg.showTwitch;
        showYoutube = cfg.showYoutube;
        showOffline = cfg.showWhenOffline;
        showBg = cfg.showBackground;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int left = cx - 155;
        int fieldW = 310;
        int y = 22;

        addRenderableWidget(new StringWidget(0, 6, this.width, 12, this.title, this.font));

        // --- Twitch username ---
        label(left, y, "donutstreamhud.config.twitch");
        y += 11;
        twitchBox = new EditBox(this.font, left, y, fieldW, 18, Component.translatable("donutstreamhud.config.twitch"));
        twitchBox.setMaxLength(25);
        twitchBox.setValue(cfg.twitchUsername);
        twitchBox.setHint(Component.literal("e.g. donutsmp"));
        addRenderableWidget(twitchBox);
        y += 24;

        // --- YouTube URL ---
        label(left, y, "donutstreamhud.config.youtube");
        y += 11;
        youtubeBox = new EditBox(this.font, left, y, fieldW, 18, Component.translatable("donutstreamhud.config.youtube"));
        youtubeBox.setMaxLength(256);
        youtubeBox.setValue(cfg.youtubeUrl);
        youtubeBox.setHint(Component.literal("https://www.youtube.com/@yourchannel"));
        addRenderableWidget(youtubeBox);
        y += 26;

        // --- Toggles (two columns) ---
        int colW = 152;
        toggle(left, y, colW, "HUD", () -> enabled, v -> enabled = v);
        toggle(left + colW + 6, y, colW, "Show background", () -> showBg, v -> showBg = v);
        y += 22;
        toggle(left, y, colW, "Show Twitch", () -> showTwitch, v -> showTwitch = v);
        toggle(left + colW + 6, y, colW, "Show YouTube", () -> showYoutube, v -> showYoutube = v);
        y += 22;
        toggle(left, y, colW, "Show when offline", () -> showOffline, v -> showOffline = v);
        y += 26;

        // --- Numbers: refresh, X, Y ---
        int smallW = 100;
        label(left, y, "donutstreamhud.config.refresh");
        label(left + 210, y, "donutstreamhud.config.x");
        label(left + 260, y, "donutstreamhud.config.y");
        y += 11;
        refreshBox = numberBox(left, y, smallW, cfg.refreshSeconds);
        xBox = numberBox(left + 210, y, 45, cfg.hudX);
        yBox = numberBox(left + 260, y, 45, cfg.hudY);
        y += 30;

        // --- Save / Cancel ---
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> saveAndClose())
                .bounds(cx - 155, y, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(cx + 5, y, 150, 20).build());
    }

    private void label(int x, int y, String key) {
        StringWidget w = new StringWidget(x, y, 200, 10, Component.translatable(key), this.font);
        addRenderableWidget(w);
    }

    private EditBox numberBox(int x, int y, int w, int value) {
        EditBox box = new EditBox(this.font, x, y, w, 18, Component.empty());
        box.setMaxLength(5);
        box.setValue(Integer.toString(value));
        box.setFilter(s -> s.isEmpty() || s.matches("\\d{0,5}"));
        addRenderableWidget(box);
        return box;
    }

    private void toggle(int x, int y, int w, String name,
                        java.util.function.BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(toggleText(name, get.getAsBoolean()), b -> {
            boolean nv = !get.getAsBoolean();
            set.accept(nv);
            b.setMessage(toggleText(name, nv));
        }).bounds(x, y, w, 20).build());
    }

    private static Component toggleText(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "§aON" : "§cOFF"));
    }

    private static int parse(EditBox box, int fallback) {
        try {
            return Integer.parseInt(box.getValue().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void saveAndClose() {
        cfg.twitchUsername = twitchBox.getValue();
        cfg.youtubeUrl = youtubeBox.getValue();
        cfg.enabled = enabled;
        cfg.showTwitch = showTwitch;
        cfg.showYoutube = showYoutube;
        cfg.showWhenOffline = showOffline;
        cfg.showBackground = showBg;
        cfg.refreshSeconds = parse(refreshBox, cfg.refreshSeconds);
        cfg.hudX = parse(xBox, cfg.hudX);
        cfg.hudY = parse(yBox, cfg.hudY);
        cfg.sanitize();
        HudConfig.save();
        ViewerTracker.refreshNow();
        onClose();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
