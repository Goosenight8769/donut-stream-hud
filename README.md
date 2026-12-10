# Donut Stream HUD (Fabric, Minecraft 26.3)

Client-side mod that shows your live **Twitch** and **YouTube** viewer counts on screen while you play on DonutSMP (or any server).

## What you need to play
- Fabric Loader 0.19.5+ for Minecraft 26.3
- Fabric API (26.3 build)
- Mod Menu 21.x (to open the settings screen)
- Java 25 (the official launcher bundles it)

Put `donut-stream-hud-1.0.0.jar`, Fabric API and Mod Menu in `.minecraft/mods`.

## Setup in game
Mods (Mod Menu) -> Donut Stream HUD -> Config button:
- **Twitch username**: just the name, e.g. `donutsmp` (pasting a twitch.tv link also works; it keeps only the name)
- **YouTube URL**: your channel (`https://www.youtube.com/@yourchannel`) or a specific live video link
- Toggles: HUD on/off, Twitch, YouTube, background, show when offline
- Refresh rate (15-600 s) and HUD X/Y position
- Save

Settings are stored in `.minecraft/config/donutstreamhud.json`.

## How the counts are fetched (no API keys)
- Twitch: `https://decapi.me/twitch/viewercount/<username>`
- YouTube: reads your public `/live` page and pulls the concurrent viewer number. If YouTube changes their page, this part may need updating.

## Building the jar
**Easiest (no installs):** push this folder to a GitHub repo -> Actions tab -> "Build mod" -> download the `donut-stream-hud` artifact.

**On your PC:** install JDK 25 and Gradle 9.6, then in this folder run:
```
gradle build
```
The jar appears in `build/libs/`. (Optional: run `gradle wrapper` once to get `gradlew`.)
