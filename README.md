# NIGHTFALL — Minecraft Java 26.3 Fabric Client Mod

**NIGHTFALL** (`1.0.0`) is an original Minecraft Java Edition **26.3** client mod built on **Fabric Loader 0.20.1**, **Fabric API 0.166.2+26.3**, **Java 25**, and **Mojang mappings** (native unobfuscated 26.3 runtime).

## Built Artifacts

- **Main Client Fabric JAR**: `build/libs/nightfall-1.0.0.jar` (`public/downloads/nightfall-1.0.0.jar`)
- **External Pathfinder Addon JAR**: `pathfinder/build/libs/nightfall-pathfinder-1.0.0.jar` (`public/downloads/nightfall-pathfinder-1.0.0.jar`)
- **Mod IDs**: `nightfall` + standalone `nightfall_pathfinder`
- **Target Minecraft**: `26.3`
- **Fabric Loader**: `>=0.20.1`
- **Fabric API**: `>=0.166.2+26.3`
- **Java Runtime**: `>=25`

## Key Shortcuts & Interfaces

1. **Right Shift (`RSHIFT`) — NIGHTFALL ClickGUI**
   - 7 module categories (`Combat`, `Movement`, `Render`, `Player`, `World`, `HUD`, `Misc`)
   - Live search bar, per-module descriptions, honest status indicators (`Implemented`, `Server-Dependent`, `Partial`, `Unavailable`), toggles, sliders, mode selectors, color pickers, strings, and keybind capture.
2. **Asterisk (`*`) — Lunar-Inspired Settings & HUD Layout Editor**
   - Layout-agnostic listener supporting both `KEY_MULTIPLY` (numpad `*`) and typed `*` characters (`Shift+8` on US/ISO keyboards), plus configurable shortcut key in `Controls & Keybinds`.
   - Tabs for General, **Customization** (Accent Color, Rainbow Accent, Panel Opacity, Corner Radius, Glow Intensity, ArrayList Style, Watermark Branding, Font Style), Performance (including unfocused FPS cap), Graphics, Controls, HUD & Crosshair, Interactive HUD Layout Editor, Music Settings, and Profiles & Mods.
3. **M (`M`) — In-Game Music Player (Minecraft OST + Online Search)**
   - Dark black & neon-purple player with search bar, categories (`Minecraft Original Soundtrack`, `C418`, `Minecraft Volume Alpha`, `Minecraft Volume Beta`, `Minecraft music discs`, `Lena Raine`, `Aaron Cherof`, `Minecraft background music`, `Favorites`, and **`Online Search`**), procedural album artwork, Now Playing banner, Play/Pause, Stop, Next/Prev, Shuffle, Repeat (`OFF`/`ALL`/`ONE`), Volume slider, progress bar, playlists, and favorites saved to `config/nightfall/music.json`.

### Music Playback & Licensing Transparency

NIGHTFALL **does not bundle copyrighted `.ogg` or `.mp3` audio files**:
- **Online Music Search**: The `Online Search` tab queries **Audius** (full-length creator MP3 streams) and **Deezer** (official 30-second MP3 previews) directly over HTTPS and decodes MP3 audio in-game via bundled JLayer (`javazoom:jlayer`).
- **Exact Individual Local Tracks**: All listed Minecraft music discs (`SoundEvents.MUSIC_DISC_*` including *Pigstep*, *otherside*, *Creator*, *Relic*, *Precipice*, *Cat*, *Blocks*, *Stal*, *Wait*, etc.), plus `MUSIC_DRAGON`, `MUSIC_END`, `MUSIC_CREDITS`, and `MUSIC_BIOME_DEEP_DARK` play via local `SoundEvents`.
- **SoundEvent OST Pools**: Background OST entries (*Sweden*, *Mice On Venus*, *Aria Math*, *Rubedo*, *Infinite Amethyst*, etc.) trigger their matching Minecraft game music pool (`MUSIC_GAME`, `MUSIC_CREATIVE`, `MUSIC_MENU`, or biome pool).

## External Mod: NIGHTFALL Pathfinder (`nightfall-pathfinder-1.0.0.jar`)

A standalone Baritone-style 3D A* pathfinding & automation Fabric mod (`nightfall_pathfinder`) that works **by itself** (only Fabric API required) or alongside **NIGHTFALL**:
- **`.goto <x> <y> <z>` / `.goto <x> <z>` / `.b goto ...`**: 3D A* navigation with jumping, safe drops, parkour gaps, lava avoidance, obstacle breaking, and 3D path gizmos. Supports `~` relative coordinates and saved waypoint names.
- **`.mine <block>` / `.b mine diamond_ore`**: Scans nearby loaded chunks, walks to matching ores/blocks, selects the fastest hotbar tool, and mines automatically.
- **`.follow <player|mob>`**: Follows matching players or entities dynamically.
- **`.tunnel [length]` / `.farm` / `.explore`**: Straight 1x2 mining with lava/drop safety stops, mature crop harvesting, and outward exploration.
- **`.waypoint <add|goto|remove|list> [name]`**: Persistent JSON waypoints (`config/nightfall-pathfinder/config.json`).
- **`.set <sprint|break|parkour|render|prefix> <value>`**: Live settings (`#` prefix works as an alternative to `.` as well).
- **`.pause` / `.resume` / `.stop` / `.cancel`**: Full task control + top-center HUD progress bar while running.

## Prism Launcher Installation

1. Open **Prism Launcher** and click **Add Instance**.
2. Select **Minecraft 26.3** and choose **Fabric Loader 0.20.1**.
3. Under **Edit → Settings → Java**, ensure **Java 25** is selected.
4. Under **Edit → Mods**, add **Fabric API `0.166.2+26.3`**, **`nightfall-1.0.0.jar`**, and optionally **`nightfall-pathfinder-1.0.0.jar`** (works standalone too).
5. Launch the instance and press **Right Shift**, **`*`**, **`M`**, or type `.b help` in chat.

## Chat Commands

When `Chat Commands` (in `Misc`) is enabled, messages starting with `.` run client-side without reaching the server:
- `.help` — List available commands
- `.toggle <module>` — Toggle any module
- `.bind <module> <key|none>` — Bind a key to a module
- `.friend <add|remove|list> [name]` — Manage TargetingHelper friends
- `.profile <save|load|list> [name]` — Manage JSON profiles in `config/nightfall/profiles/`
- `.music <play|pause|stop|next|search <query>>` — Control the music player
- `.panic` — Immediately disable all active combat/movement/render/world/player modules

## Building From Source

```bash
JAVA_HOME=/opt/jdk-25 ./gradlew build test :pathfinder:build :pathfinder:test --no-daemon
```

## GitHub Releases

This repository includes `.github/workflows/release.yml` to build and attach both `nightfall-1.0.0.jar` and `nightfall-pathfinder-1.0.0.jar` directly to GitHub Releases:
- **Automatic release**: Push a version tag (`git tag v1.0.0 && git push origin v1.0.0`), or trigger **Actions → Release NIGHTFALL Fabric JAR → Run workflow**.
- **Manual upload**: Attach both JARs from `public/downloads/` to a new GitHub Release.


