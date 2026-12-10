package com.donutstreamhud.hud;

import com.donutstreamhud.config.HudConfig;
import com.donutstreamhud.stream.ViewerTracker;
import com.donutstreamhud.stream.ViewerTracker.Result;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Draws the viewer counts in the corner of the screen. */
public final class ViewerHud {
    private static final int TWITCH_PURPLE = 0xFF9146FF;
    private static final int YOUTUBE_RED = 0xFFFF3B3B;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFAAAAAA;
    private static final int BG = 0x90000000;

    private ViewerHud() {}

    private record Line(String label, int labelColor, String value, int valueColor) {}

    public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        HudConfig cfg = HudConfig.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.enabled || mc.gui.hud.isHidden()) return;

        List<Line> lines = new ArrayList<>();
        if (cfg.showTwitch && !cfg.twitchUsername.isEmpty()) {
            addLine(lines, "Twitch", TWITCH_PURPLE, ViewerTracker.twitch(), cfg.showWhenOffline);
        }
        if (cfg.showYoutube && !cfg.youtubeUrl.isEmpty()) {
            addLine(lines, "YouTube", YOUTUBE_RED, ViewerTracker.youtube(), cfg.showWhenOffline);
        }
        if (lines.isEmpty()) return;

        Font font = mc.font;
        int width = 0;
        for (Line l : lines) {
            width = Math.max(width, font.width(l.label + ": ") + font.width(l.value));
        }
        int lineH = font.lineHeight + 2;
        int x = cfg.hudX;
        int y = cfg.hudY;

        if (cfg.showBackground) {
            g.fill(x - 3, y - 3, x + width + 3, y + lines.size() * lineH + 1, BG);
        }
        for (Line l : lines) {
            String label = l.label + ": ";
            g.text(font, label, x, y, l.labelColor, true);
            g.text(font, l.value, x + font.width(label), y, l.valueColor, true);
            y += lineH;
        }
    }

    private static void addLine(List<Line> out, String name, int color, Result r, boolean showOffline) {
        switch (r.status()) {
            case LIVE -> out.add(new Line(name, color, "\u25CF " + format(r.viewers()) + " watching", WHITE));
            case OFFLINE -> { if (showOffline) out.add(new Line(name, color, "Offline", GRAY)); }
            case LOADING -> out.add(new Line(name, color, "...", GRAY));
            case ERROR -> { if (showOffline) out.add(new Line(name, color, "Can't reach", GRAY)); }
            case NOT_SET -> { }
        }
    }

    private static String format(long n) {
        if (n >= 1_000_000) return String.format("%.1fM", n / 1_000_000.0);
        if (n >= 10_000) return String.format("%.1fK", n / 1_000.0);
        return String.format("%,d", n);
    }
}
