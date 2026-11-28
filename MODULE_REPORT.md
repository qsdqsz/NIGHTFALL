# NIGHTFALL Module & Verification Report

This report inventories all **156 modules** across the 7 NIGHTFALL categories, separating client-complete implementations, server-dependent implementations, partial implementations, and intentionally unavailable features, alongside verified build/test checks.

---

## Verification Status

| Check | Status | Notes |
| --- | --- | --- |
| Fabric 26.3 Compilation (`JAVA_HOME=/opt/jdk-25 ./gradlew build`) | **Passed** | Compiled `main`, `client`, Mixins, resources, and packaged `build/libs/nightfall-1.0.0.jar` (`388 KB`). |
| Java Unit Tests (`./gradlew test`) | **Passed** | JUnit 5 `NightfallCoreTest` verified `NightfallMod` metadata, `ThemeManager` presets & clamping, `EventBus` subscribe/post/unsubscribe, `Setting` JSON round-trips, `NightfallSettingsState` defaults, and `TargetingHelper` friend normalization. |
| Companion Portal & TS Logic Tests (`npx --yes tsx --test`, `compile_applet`, `lint_applet`, `playwright-cli`) | **Passed** | Verified companion portal logic, rendering, and interactive previews in headless Chromium. |
| Live Minecraft 3D Client Gameplay Session | **Not Run Here** | This container has no GPU/display server or Minecraft player account; full 3D in-world runtime gameplay testing requires launching `nightfall-1.0.0.jar` inside Prism Launcher on a desktop system. |

---

## Module Classification by Status

### 1. Implemented (Client-Complete — 113 Modules)

These modules run completely on the client using Minecraft 26.3 APIs, Mixins, `HudElementRegistry`, `LevelRenderEvents.BEFORE_GIZMOS`, `SoundEvents`, and local JSON config persistence:

- **Combat (17)**: `Aim Assist`, `Trigger Bot`, `Auto Clicker`, `Auto Totem`, `Auto Armor`, `Auto Weapon`, `Surround`, `Hole Fill`, `Auto Trap`, `Offhand`, `Shield Breaker`, `Quiver`, `Auto Potion`, `Auto Shield`, `Bow Aimbot`, `Projectile Aimbot`, `Auto Soup`
- **Movement (7)**: `Sprint`, `Safe Walk`, `Auto Walk`, `Inventory Move`, `Parkour`, `Anti Levitation`, `Auto Jump`
- **Render (22)**: `Fullbright`, `ESP`, `Player ESP`, `Entity ESP`, `Storage ESP`, `Tracers`, `Nametags`, `Zoom`, `Waypoints`, `Trajectories`, `Item ESP`, `Block Overlay`, `Chams`, `Camera Clip`, `Fog`, `Skeleton ESP`, `Health ESP`, `Armor ESP`, `Search`, `Breadcrumbs`, `Hole ESP`, `Logout Spots`
- **Player (19)**: `Auto Eat`, `Auto Fish`, `Auto Tool`, `Auto Mine`, `Fast Place`, `Fast Break`, `Chest Stealer`, `Inventory Manager`, `Auto Respawn`, `Auto Reconnect`, `Packet Mine`, `Auto Refill`, `Auto Drop`, `Auto Accept`, `Auto Trade`, `Auto Replant`, `Auto Breed`, `Auto Smelt`, `Auto Mending`
- **World (12)**: `Scaffold`, `Nuker`, `Tunnel`, `Highway Builder`, `Vein Miner`, `Auto Build`, `Speed Mine`, `Auto Farm`, `Auto Bridge`, `Block Finder`, `Stash Finder`, `Spawn Proofer`
- **HUD (22)**: `HUD`, `Module List`, `FPS`, `CPS`, `Ping`, `Coordinates`, `Keystrokes`, `Armor HUD`, `Potion HUD`, `Target HUD`, `Radar`, `Watermark`, `Speedometer`, `Totem Counter`, `Durability`, `Combat Info`, `Clock`, `Biome HUD`, `Direction HUD`, `Server Info`, `Item Counter`, `Welcome Message`
- **Misc (14)**: `Music Player`, `Notifications`, `Config Manager`, `Panic`, `Friends`, `Macros`, `Auto GG`, `Chat Commands`, `Custom Fonts`, `Theme Editor`, `Module Profiles`, `Packet Logger`, `Anti Spam`, `Screenshot Manager`

---

### 2. Server-Dependent (31 Modules)

These modules implement real client-side packet, input, or attribute behavior, **without any anti-cheat bypasses or evasion**. Vanilla or multiplayer servers enforce their own rules:

- **Combat (10)**: `KillAura` (range > 3.0 checked by server), `Criticals` (packet mode needs permissive server; jump mode uses hop), `Reach` (server checks hit reach), `Velocity` (client motion packet filtering), `Anti Knockback` (motion packet suppression), `Auto Crystal`, `Crystal Aura`, `Bed Aura` (dimension-dependent), `Anchor Aura` (dimension-dependent), `Target Strafe`
- **Movement (18)**: `Speed`, `Fly` (needs creative / `allow-flight`), `Elytra Fly`, `No Fall` (packet ground flag), `Step`, `Long Jump`, `High Jump`, `Spider`, `Jesus`, `No Slow`, `Blink` (queues move packets until disabled), `Phase` (`noPhysics` checked by server), `Air Jump`, `Strafe`, `Dolphin`, `Fast Swim`, `Boat Fly`, `Horse Speed`
- **Player (1)**: `Anti Hunger` (drops sprint-start packet; server computes actual hunger exhaustion)
- **World (2)**: `Air Place` (floating block placement rejected on strict vanilla servers), `Build Height` (face adjustment near world max Y)

---

### 3. Partially Implemented (10 Modules)

Real, functional client implementations with clear, documented scope boundaries:

- `Freecam` (Movement): Client-side no-clip fly preview that restores position on disable rather than spawning a detached fake camera entity.
- `Timer` (Movement): Scales client horizontal movement speed rather than altering the core render tick loop clock.
- `X-Ray` (Render): Renders 3D `Gizmos.cuboid` highlights around diamond, ancient debris, emerald, gold, and iron ores instead of overriding chunk face culling.
- `Free Look` (Render): Unlocks yaw inspection while preserving movement heading; full detached third-person camera orbit depends on additional camera hooks.
- `Better Tab` (Render): Exposes enhanced server player count & ping info via HUD widgets while leaving vanilla tab grid geometry intact.
- `Better Tooltips` (Render): Feeds item durability and container metadata to HUD summaries.
- `Multi Task` (Player): Allows client attack requests while eating; vanilla servers may drop concurrent actions.
- `Auto Craft` (Player): Automates simple 2x2 inventory crafts (e.g., logs -> planks) and quick-moves craft results; full 3x3 table crafting is not automated.
- `Schematic Support` (World): Saves, loads, previews in 3D, and auto-places NIGHTFALL `.json` schematics in `config/nightfall/schematics/`; binary `.litematic` files are not parsed.
- `World Downloader` (World): Snapshots loaded blocks around the player in owned/singleplayer worlds to `config/nightfall/world-exports/*.json`; full `.mca` Anvil binary region writing is not bundled.

---

### 4. Unavailable (2 Modules)

Explicitly marked `ModuleStatus.UNAVAILABLE` inside the mod and auto-disabled on enable with a clear explanation rather than faking functionality:

- `Discord RPC` (Misc): Requires a native Discord GameSDK / IPC bridge library not bundled inside this Fabric client JAR.
- `Chat Translator` (Misc): Requires an external translation service endpoint and API key not bundled in the mod.
