package com.donutstreamhud.stream;

import com.donutstreamhud.DonutStreamHud;
import com.donutstreamhud.config.HudConfig;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Polls Twitch and YouTube in a background thread so the game never stutters.
 * No API keys needed:
 *  - Twitch: decapi.me public endpoint (just the username)
 *  - YouTube: reads the public live page and pulls the concurrent viewer count
 */
public final class ViewerTracker {

    public enum Status { NOT_SET, LOADING, LIVE, OFFLINE, ERROR }

    public record Result(Status status, long viewers) {
        static final Result NOT_SET = new Result(Status.NOT_SET, 0);
        static final Result LOADING = new Result(Status.LOADING, 0);
        static final Result OFFLINE = new Result(Status.OFFLINE, 0);
        static final Result ERROR = new Result(Status.ERROR, 0);
        static Result live(long v) { return new Result(Status.LIVE, v); }
    }

    private static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private static final Pattern YT_LIVE_NOW = Pattern.compile("\"isLiveNow\"\\s*:\\s*true");
    private static final Pattern YT_ORIGINAL_VIEWS = Pattern.compile("\"originalViewCount\"\\s*:\\s*\"(\\d+)\"");
    private static final Pattern YT_WATCHING = Pattern.compile("\"viewCount\"\\s*:\\s*\\{\\s*\"runs\"\\s*:\\s*\\[\\s*\\{\\s*\"text\"\\s*:\\s*\"([\\d,.\\s]+)\"");

    private static volatile Result twitch = Result.NOT_SET;
    private static volatile Result youtube = Result.NOT_SET;

    private static ScheduledExecutorService executor;
    private static long lastPoll = 0;

    private ViewerTracker() {}

    public static Result twitch() { return twitch; }
    public static Result youtube() { return youtube; }

    public static synchronized void start() {
        if (executor != null) return;
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "DonutStreamHUD-Poller");
            t.setDaemon(true);
            return t;
        });
        // Tick every 5 s, but only actually poll when refreshSeconds has passed.
        executor.scheduleWithFixedDelay(ViewerTracker::tick, 1, 5, TimeUnit.SECONDS);
    }

    public static synchronized void stop() {
        if (executor != null) executor.shutdownNow();
        executor = null;
    }

    /** Call after settings change to refresh right away. */
    public static void refreshNow() {
        lastPoll = 0;
        twitch = HudConfig.INSTANCE.twitchUsername.isEmpty() ? Result.NOT_SET : Result.LOADING;
        youtube = HudConfig.INSTANCE.youtubeUrl.isEmpty() ? Result.NOT_SET : Result.LOADING;
    }

    private static void tick() {
        HudConfig cfg = HudConfig.INSTANCE;
        if (!cfg.enabled) return;
        long now = System.currentTimeMillis();
        if (now - lastPoll < cfg.refreshSeconds * 1000L) return;
        lastPoll = now;

        try {
            twitch = (cfg.showTwitch && !cfg.twitchUsername.isEmpty()) ? fetchTwitch(cfg.twitchUsername) : Result.NOT_SET;
        } catch (Exception e) {
            DonutStreamHud.LOGGER.debug("Twitch fetch failed", e);
            twitch = Result.ERROR;
        }
        try {
            youtube = (cfg.showYoutube && !cfg.youtubeUrl.isEmpty()) ? fetchYoutube(cfg.youtubeUrl) : Result.NOT_SET;
        } catch (Exception e) {
            DonutStreamHud.LOGGER.debug("YouTube fetch failed", e);
            youtube = Result.ERROR;
        }
    }

    // ---------------- Twitch ----------------

    private static Result fetchTwitch(String user) throws Exception {
        String url = "https://decapi.me/twitch/viewercount/" + URLEncoder.encode(user, StandardCharsets.UTF_8);
        String body = get(url).trim();
        // Returns a number when live, otherwise text like "<user> is offline"
        if (body.matches("\\d+")) return Result.live(Long.parseLong(body));
        if (body.toLowerCase().contains("offline")) return Result.OFFLINE;
        return Result.ERROR;
    }

    // ---------------- YouTube ----------------

    private static Result fetchYoutube(String input) throws Exception {
        String html = get(toLivePageUrl(input));
        if (!YT_LIVE_NOW.matcher(html).find()) return Result.OFFLINE;

        Matcher m = YT_ORIGINAL_VIEWS.matcher(html);
        if (m.find()) return Result.live(Long.parseLong(m.group(1)));

        m = YT_WATCHING.matcher(html);
        if (m.find()) {
            String digits = m.group(1).replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) return Result.live(Long.parseLong(digits));
        }
        return Result.live(0);
    }

    /**
     * Turns what the user typed into the page that shows the current stream:
     *  - https://www.youtube.com/watch?v=ID or youtu.be/ID  -> that video
     *  - https://www.youtube.com/@handle (or /channel/UC..., /c/name) -> .../live
     *  - just "@handle" -> https://www.youtube.com/@handle/live
     */
    static String toLivePageUrl(String input) {
        String s = input.trim();
        if (s.startsWith("@")) return "https://www.youtube.com/" + s + "/live";
        if (!s.startsWith("http")) s = "https://" + s;
        if (s.contains("watch?v=") || s.contains("youtu.be/") || (s.contains("/live/") && !s.endsWith("/live"))) {
            return s;
        }
        int q = s.indexOf('?');
        if (q >= 0) s = s.substring(0, q);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (s.endsWith("/live")) return s;
        for (String tail : new String[]{"/featured", "/videos", "/streams", "/about"}) {
            if (s.endsWith(tail)) s = s.substring(0, s.length() - tail.length());
        }
        return s + "/live";
    }

    private static String get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", UA)
                .header("Accept-Language", "en-US,en;q=0.9")
                // Skips the EU cookie-consent page so the real page is returned.
                .header("Cookie", "SOCS=CAI; CONSENT=YES+1")
                .GET()
                .build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) throw new IllegalStateException("HTTP " + res.statusCode() + " from " + url);
        return res.body();
    }
}
