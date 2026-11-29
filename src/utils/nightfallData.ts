export type ModuleCategory =
  | 'Combat'
  | 'Movement'
  | 'Render'
  | 'Player'
  | 'World'
  | 'HUD'
  | 'Misc';

export type ModuleStatus =
  | 'Implemented'
  | 'Server-Dependent'
  | 'Partial'
  | 'Unavailable';

export interface NightfallModule {
  id: string;
  name: string;
  category: ModuleCategory;
  status: ModuleStatus;
  description: string;
  note: string;
  defaultEnabled?: boolean;
  defaultRange?: number;
  rangeMin?: number;
  rangeMax?: number;
  rangeLabel?: string;
  modeOptions?: string[];
  defaultMode?: string;
}

export interface MusicTrackItem {
  id: string;
  title: string;
  artist: string;
  album: string;
  categories: string[];
  durationSec: number;
  exactTrack: boolean;
  sourceNote: string;
  accentHex: string;
  streamUrl?: string;
  providerLabel?: string;
}

export const MODULE_CATEGORIES: ModuleCategory[] = [
  'Combat',
  'Movement',
  'Render',
  'Player',
  'World',
  'HUD',
  'Misc',
];

export const MUSIC_CATEGORIES: string[] = [
  'All',
  'Favorites',
  'Online Search',
  'Minecraft Original Soundtrack',
  'C418',
  'Minecraft Volume Alpha',
  'Minecraft Volume Beta',
  'Minecraft music discs',
  'Lena Raine',
  'Aaron Cherof',
  'Minecraft background music',
];

function m(
  name: string,
  category: ModuleCategory,
  status: ModuleStatus,
  description: string,
  note: string,
  extra?: Partial<NightfallModule>
): NightfallModule {
  return {
    id: `${category.toLowerCase()}_${name.toLowerCase().replace(/[^a-z0-9]+/g, '_')}`,
    name,
    category,
    status,
    description,
    note,
    ...extra,
  };
}

export const NIGHTFALL_MODULES: NightfallModule[] = [
  // COMBAT (27)
  m('KillAura', 'Combat', 'Server-Dependent', 'Automatically attacks nearby targets within reach and angle.', 'Works in singleplayer/permissive servers; high range (>3.0) is checked by servers.', {
    defaultEnabled: true, rangeLabel: 'Range', defaultRange: 4.5, rangeMin: 2.5, rangeMax: 6.0, modeOptions: ['Players', 'Hostiles', 'All'], defaultMode: 'Players',
  }),
  m('Aim Assist', 'Combat', 'Implemented', 'Smoothly guides crosshair yaw and pitch toward visible targets.', 'Client rotation assist using configurable smoothing and FOV.', {
    defaultEnabled: true, rangeLabel: 'FOV', defaultRange: 90, rangeMin: 15, rangeMax: 180,
  }),
  m('Trigger Bot', 'Combat', 'Implemented', 'Attacks the living entity currently under your crosshair.', 'Respects 1.9+ attack cooldown scaling.'),
  m('Auto Clicker', 'Combat', 'Implemented', 'Clicks automatically at configurable CPS while holding attack.', 'Client click simulation respecting cooldown option.', {
    defaultEnabled: true, rangeLabel: 'CPS', defaultRange: 12, rangeMin: 1, rangeMax: 20,
  }),
  m('Criticals', 'Combat', 'Server-Dependent', 'Forces critical hit packets or micro-hops on melee attacks.', 'Packet mode requires permissive server; Jump mode uses standard micro-hop.'),
  m('Reach', 'Combat', 'Server-Dependent', 'Extends client entity/block interaction attributes.', 'Vanilla servers validate 3.0 block hit reach server-side.', {
    rangeLabel: 'Reach', defaultRange: 4.2, rangeMin: 3.0, rangeMax: 6.0,
  }),
  m('Velocity', 'Combat', 'Server-Dependent', 'Scales incoming knockback motion packets.', 'Modifies client velocity packet handling; servers may enforce anti-KB checks.'),
  m('Anti Knockback', 'Combat', 'Server-Dependent', 'Cancels horizontal knockback velocity impulses.', 'Suppresses ClientboundSetEntityMotionPacket; server validation still applies.'),
  m('Auto Totem', 'Combat', 'Implemented', 'Maintains a Totem of Undying in your offhand automatically.', 'Standard inventory container slot swap.', { defaultEnabled: true }),
  m('Auto Armor', 'Combat', 'Implemented', 'Equips higher-tier armor pieces from your inventory.', 'Scores protection and armor material tier automatically.', { defaultEnabled: true }),
  m('Auto Weapon', 'Combat', 'Implemented', 'Selects the highest-damage weapon when attacking.', 'Scores swords, axes, maces, and tridents.'),
  m('Auto Crystal', 'Combat', 'Server-Dependent', 'Places and detonates End Crystals near targets.', 'Detonates crystals within interaction range.', { defaultEnabled: true }),
  m('Crystal Aura', 'Combat', 'Server-Dependent', 'Continuously breaks nearby End Crystals around targets.', 'Breaks nearby End Crystals when targets are present.', { defaultEnabled: true }),
  m('Bed Aura', 'Combat', 'Server-Dependent', 'Places and activates beds near targets in Nether/End.', 'Active outside Overworld where beds explode.'),
  m('Anchor Aura', 'Combat', 'Server-Dependent', 'Charges and detonates Respawn Anchors near targets.', 'Triggers Respawn Anchors outside Nether.'),
  m('Surround', 'Combat', 'Implemented', 'Places obsidian blocks around your feet for blast protection.', 'Places adjacent obsidian on valid support blocks.'),
  m('Hole Fill', 'Combat', 'Implemented', 'Fills nearby 1x1 obsidian/bedrock holes before enemies enter.', 'Places hotbar obsidian into nearby safe holes.'),
  m('Auto Trap', 'Combat', 'Implemented', 'Encloses nearby target feet and head positions with blocks.', 'Places trap blocks around nearest target.'),
  m('Offhand', 'Combat', 'Implemented', 'Switches offhand item cleanly between Totem, Gapples, and Shield.', 'Priority-driven offhand swapper.'),
  m('Shield Breaker', 'Combat', 'Implemented', 'Temporarily swaps to an axe to disable blocking shields.', 'Uses best axe from hotbar on shielded player.'),
  m('Quiver', 'Combat', 'Implemented', 'Aims upward briefly and releases tipped buff arrows cleanly.', 'Shoots positive potion arrows overhead.'),
  m('Auto Potion', 'Combat', 'Implemented', 'Throws splash healing or speed potions downward when needed.', 'Monitors HP threshold and swaps potion slot.'),
  m('Auto Shield', 'Combat', 'Implemented', 'Raises offhand shield automatically when attackers approach.', 'Holds use key when hostile threat is near.'),
  m('Target Strafe', 'Combat', 'Server-Dependent', 'Orbits around active targets at preferred combat distance.', 'Controls movement keys around target.'),
  m('Bow Aimbot', 'Combat', 'Implemented', 'Leads bow trajectories for arrow gravity and target velocity.', 'Computes ballistic pitch angle on draw.'),
  m('Projectile Aimbot', 'Combat', 'Implemented', 'Aims snowballs, eggs, and ender pearls for gravity drop.', 'Ballistic trajectory solver for throwables.'),
  m('Auto Soup', 'Combat', 'Implemented', 'Consumes mushroom stew quickly on low-health soup servers.', 'Swaps and uses stew below HP threshold.'),

  // MOVEMENT (27)
  m('Sprint', 'Movement', 'Implemented', 'Keeps sprinting active whenever moving forward.', 'Pure client sprint toggle.', { defaultEnabled: true }),
  m('Speed', 'Movement', 'Server-Dependent', 'Increases ground movement speed via configurable multiplier.', 'Works on singleplayer/permissive servers; standard servers enforce speed limits.', {
    defaultEnabled: true, rangeLabel: 'Multiplier', defaultRange: 1.4, rangeMin: 1.0, rangeMax: 3.0,
  }),
  m('Fly', 'Movement', 'Server-Dependent', 'Grants smooth creative-style flight velocity control.', 'Requires server allow-flight or singleplayer creative/permissive server.'),
  m('Elytra Fly', 'Movement', 'Server-Dependent', 'Maintains steady horizontal/vertical flight while gliding.', 'Active while gliding with Elytra.'),
  m('No Fall', 'Movement', 'Server-Dependent', 'Sends onGround motion flags to prevent fall damage.', 'Effective on singleplayer/permissive servers; vanilla servers track fall distance.'),
  m('Step', 'Movement', 'Server-Dependent', 'Increases step-up height attribute for climbing ledges.', 'Uses Attributes.STEP_HEIGHT; high step values require permissive servers.'),
  m('Long Jump', 'Movement', 'Server-Dependent', 'Boosts horizontal jump takeoff velocity.', 'Applies forward impulse at jump takeoff.'),
  m('High Jump', 'Movement', 'Server-Dependent', 'Raises jump strength attribute multiplier.', 'Uses JUMP_STRENGTH attribute; servers may validate jump height.'),
  m('Spider', 'Movement', 'Server-Dependent', 'Applies upward climb motion while touching vertical walls.', 'Lifts player vertically on wall contact.'),
  m('Jesus', 'Movement', 'Server-Dependent', 'Allows walking on water and liquid surfaces.', 'Applies upward buoyancy at water level.'),
  m('No Slow', 'Movement', 'Server-Dependent', 'Preserves movement speed while eating or blocking.', 'Maintains momentum during item use.'),
  m('Safe Walk', 'Movement', 'Implemented', 'Prevents walking off solid block ledges.', 'Checks next-step floor collision cleanly.'),
  m('Auto Walk', 'Movement', 'Implemented', 'Automatically holds forward movement key.', 'Client key input helper.'),
  m('Inventory Move', 'Movement', 'Implemented', 'Allows WASD movement while inventory or ClickGUI is open.', 'Updates key state while non-chat screens are active.'),
  m('Blink', 'Movement', 'Server-Dependent', 'Holds movement packets briefly and flushes on disable.', 'Queues ServerboundMovePlayerPacket until toggled off.'),
  m('Freecam', 'Movement', 'Partial', 'Client-side no-clip fly inspection restoring original position.', 'Client-side no-clip fly preview; restores position on disable.'),
  m('Timer', 'Movement', 'Partial', 'Scales client horizontal motion factor cleanly.', 'Applies client velocity scaling without altering server tick rate.'),
  m('Phase', 'Movement', 'Server-Dependent', 'Sets client noPhysics flag for block clipping.', 'Sets noPhysics locally; servers enforce block collision.'),
  m('Parkour', 'Movement', 'Implemented', 'Automatically jumps at the very edge of blocks.', 'Detects edge air drop and triggers jump.'),
  m('Anti Levitation', 'Movement', 'Implemented', 'Removes client levitation potion effect ticks.', 'Clears Levitation effect locally.'),
  m('Air Jump', 'Movement', 'Server-Dependent', 'Allows jumping while airborne.', 'Marks player onGround on jump press.'),
  m('Strafe', 'Movement', 'Server-Dependent', 'Maintains crisp directional control in mid-air.', 'Redirects horizontal air momentum smoothly.'),
  m('Dolphin', 'Movement', 'Server-Dependent', 'Keeps player swimming at the surface with boosted speed.', 'Applies buoyant surface propulsion.'),
  m('Fast Swim', 'Movement', 'Server-Dependent', 'Multiplies horizontal swim velocity underwater.', 'Scales horizontal velocity in water.'),
  m('Auto Jump', 'Movement', 'Implemented', 'Automatically jumps when approaching low obstacles.', 'Client movement trigger.'),
  m('Boat Fly', 'Movement', 'Server-Dependent', 'Controls vertical and horizontal flight inside boats.', 'Modifies client boat entity velocity.'),
  m('Horse Speed', 'Movement', 'Server-Dependent', 'Boosts speed of ridden mounts.', 'Modifies client mount velocity.'),

  // RENDER (26)
  m('Fullbright', 'Render', 'Implemented', 'Maximizes gamma and applies client Night Vision.', 'Full client brightness via gamma + local Night Vision.', { defaultEnabled: true }),
  m('ESP', 'Render', 'Implemented', 'Draws glowing 3D bounding boxes around entities.', 'Rendered via MC 26.3 LevelRenderEvents.BEFORE_GIZMOS.', { defaultEnabled: true }),
  m('Player ESP', 'Render', 'Implemented', 'Highlights nearby players with cyan 3D bounding boxes.', '3D Gizmos outlines for players.'),
  m('Entity ESP', 'Render', 'Implemented', 'Color-codes hostile and passive entities in 3D.', 'Distinguishes monsters vs. passive mobs.'),
  m('Storage ESP', 'Render', 'Implemented', 'Highlights chests, barrels, shulkers, and ender chests.', 'Scans nearby block entities cleanly.'),
  m('Tracers', 'Render', 'Implemented', 'Draws 3D lines from your crosshair toward nearby entities.', 'Rendered via Gizmos.line.', { defaultEnabled: true }),
  m('Nametags', 'Render', 'Implemented', 'Shows floating player names, HP, and distance tags.', 'Rendered via Gizmos.billboardText.', { defaultEnabled: true }),
  m('X-Ray', 'Render', 'Partial', 'Highlights nearby diamond, debris, emerald, and gold ores.', 'Uses 3D Gizmo ore highlighting without breaking vanilla chunk culling.'),
  m('Free Look', 'Render', 'Partial', 'Inspects surroundings while keeping movement heading.', 'Preserves movement direction; full detached 3rd-person orbit depends on camera hooks.'),
  m('Zoom', 'Render', 'Implemented', 'Smoothly narrows camera FOV for long-distance scouting.', 'Adjusts FOV cleanly and restores on disable.'),
  m('Waypoints', 'Render', 'Implemented', 'Renders 3D waypoint markers and saves coordinates.', 'Supports custom waypoints rendered with distance labels.'),
  m('Trajectories', 'Render', 'Implemented', 'Draws predicted arc for bows, pearls, and potions.', 'Simulates projectile gravity steps in 3D.'),
  m('Item ESP', 'Render', 'Implemented', 'Highlights dropped items on the ground with name labels.', 'Shows item count and bounding box.'),
  m('Block Overlay', 'Render', 'Implemented', 'Draws crisp neon purple outline on targeted blocks.', 'Uses Level hitResult block position.'),
  m('Chams', 'Render', 'Implemented', 'Applies glowing highlight pass on visible entities.', 'Hooked via MinecraftMixin.shouldEntityAppearGlowing.'),
  m('Camera Clip', 'Render', 'Implemented', 'Allows third-person camera to pass through walls.', 'Hooked via CameraMixin.'),
  m('Fog', 'Render', 'Implemented', 'Disables or tints world and underwater fog.', 'Hooked via FogRendererMixin.'),
  m('Skeleton ESP', 'Render', 'Implemented', 'Draws 3D bone/limb overlays for nearby players.', 'Rendered via Gizmos.line.'),
  m('Health ESP', 'Render', 'Implemented', 'Shows floating numeric HP readouts on living entities.', 'Color-coded by remaining health ratio.'),
  m('Armor ESP', 'Render', 'Implemented', 'Displays equipped armor piece counts over players.', 'Counts worn armor slots.'),
  m('Search', 'Render', 'Implemented', 'Scans nearby terrain for custom block IDs.', 'Highlights matching blocks with Gizmos.'),
  m('Breadcrumbs', 'Render', 'Implemented', 'Draws a glowing 3D trail behind your path.', 'Stores sampled position nodes cleanly.'),
  m('Hole ESP', 'Render', 'Implemented', 'Highlights obsidian and bedrock safe combat holes.', 'Scans 1x1 surrounded ground cavities.'),
  m('Logout Spots', 'Render', 'Implemented', 'Marks coordinates where tracked players left the world.', 'Draws marker boxes on player disconnect.'),
  m('Better Tab', 'Render', 'Partial', 'Feeds extended player ping and server counts to HUD.', 'Exposes enhanced server player info in HUD; vanilla tab width preserved.'),
  m('Better Tooltips', 'Render', 'Partial', 'Surfaces item durability and container data to HUD overlays.', 'Provides item durability & shulker summary data to HUD overlays.'),

  // PLAYER (22)
  m('Auto Eat', 'Player', 'Implemented', 'Automatically eats safe food from hotbar when hungry.', 'Switches slot cleanly and restores previous slot.'),
  m('Auto Fish', 'Player', 'Implemented', 'Detects fishing hook bites and reels/recasts automatically.', 'Uses FishingHookAccessor nibble/biting flags.'),
  m('Auto Tool', 'Player', 'Implemented', 'Selects the fastest valid tool for the targeted block.', 'Evaluates getDestroySpeed against block state.'),
  m('Auto Mine', 'Player', 'Implemented', 'Continuously mines the targeted block.', 'Holds primary attack and continues break progress.'),
  m('Fast Place', 'Player', 'Implemented', 'Reduces right-click block and item use delay.', 'Uses MinecraftAccessor.rightClickDelay.'),
  m('Fast Break', 'Player', 'Implemented', 'Removes delay between consecutive mined blocks.', 'Uses MultiPlayerGameModeAccessor.destroyDelay.'),
  m('Chest Stealer', 'Player', 'Implemented', 'Quickly transfers items from open chests and barrels.', 'Uses handleContainerInput QUICK_MOVE.'),
  m('Inventory Manager', 'Player', 'Implemented', 'Moves best weapon to target slot and drops trash.', 'Organizes inventory cleanly on configurable delay.'),
  m('Auto Respawn', 'Player', 'Implemented', 'Automatically respawns when DeathScreen opens.', 'Invokes mc.player.respawn() after configured delay.'),
  m('Anti Hunger', 'Player', 'Server-Dependent', 'Suppresses sprint-start packets to reduce hunger drain.', 'Server calculates final exhaustion; client stops sprint-packet toggles.'),
  m('Multi Task', 'Player', 'Partial', 'Allows attacking while eating or using offhand item.', 'Allows client swing requests during eating; vanilla servers may ignore off-tick packets.'),
  m('Auto Reconnect', 'Player', 'Implemented', 'Reconnects automatically to last multiplayer server.', 'Uses ConnectScreen.startConnecting after delay.'),
  m('Packet Mine', 'Player', 'Implemented', 'Sends START and STOP mining action packets immediately.', 'Uses ServerboundPlayerActionPacket.'),
  m('Auto Refill', 'Player', 'Implemented', 'Refills low hotbar stacks from main inventory.', 'Matches item & components automatically.'),
  m('Auto Craft', 'Player', 'Partial', 'Automates simple 2x2 inventory crafts from materials.', 'Supports Planks, Sticks, and Crafting Table in 2x2 grid; 3x3 recipes use crafting table.'),
  m('Auto Drop', 'Player', 'Implemented', 'Drops configured unwanted item substrings cleanly.', 'Configurable CSV item filter.'),
  m('Auto Accept', 'Player', 'Implemented', 'Accepts incoming /tpa requests from friends automatically.', 'Listens to chat packets and sends /tpaccept.'),
  m('Auto Trade', 'Player', 'Implemented', 'Selects and completes chosen villager trade offer.', 'Uses ServerboundSelectTradePacket inside MerchantScreen.'),
  m('Auto Replant', 'Player', 'Implemented', 'Harvests mature crops and replants matching seeds.', 'Detects CropBlock.isMaxAge(state).'),
  m('Auto Breed', 'Player', 'Implemented', 'Feeds nearby breedable animals with matching food.', 'Tracks cooldowns per entity ID.'),
  m('Auto Smelt', 'Player', 'Implemented', 'Feeds fuel/ores and extracts finished items in furnaces.', 'Automates AbstractFurnaceMenu slots.'),
  m('Auto Mending', 'Player', 'Implemented', 'Swaps damaged Mending gear into hand near XP orbs.', 'Detects nearby ExperienceOrb entities.'),

  // WORLD (16)
  m('Scaffold', 'World', 'Implemented', 'Places solid blocks underneath you with optional Tower.', 'Supports automatic edge sneak fallback.'),
  m('Nuker', 'World', 'Implemented', 'Mines nearby blocks in configurable Flatten/All/Above shapes.', 'Renders target block Gizmo highlight.'),
  m('Tunnel', 'World', 'Implemented', 'Mines 1x2, 2x2, or 3x3 tunnels ahead of your player.', 'Follows your cardinal facing direction.'),
  m('Highway Builder', 'World', 'Implemented', 'Clears 3-high space and builds floor highways.', 'Places solid floor beneath path and clears overhead.'),
  m('Vein Miner', 'World', 'Implemented', 'Mines connected blocks of the same ore or log vein.', 'BFS vein queue with configurable limit.'),
  m('Auto Build', 'World', 'Implemented', 'Constructs quick 3x3 platform, wall, or pillar templates.', 'Builds using hotbar blocks cleanly.'),
  m('Speed Mine', 'World', 'Implemented', 'Eliminates mining cooldown and sends completion packets.', 'Uses MultiPlayerGameModeAccessor.'),
  m('Air Place', 'World', 'Server-Dependent', 'Attempts mid-air block placement along look ray.', 'Vanilla servers reject floating placements without adjacent support blocks.'),
  m('Auto Farm', 'World', 'Implemented', 'Harvests crops, plants seeds, and applies bone meal.', 'Scans nearby Farmland & CropBlock states.'),
  m('Build Height', 'World', 'Server-Dependent', 'Rewrites UP interactions at max build Y to DOWN face.', 'Allows interacting on top-most buildable layer; servers still enforce max Y.'),
  m('Auto Bridge', 'World', 'Implemented', 'Bridges forward in your look direction with safe edge sneak.', 'Places beneath and ahead of player.'),
  m('Block Finder', 'World', 'Implemented', 'Searches terrain for any block ID query and outlines matches.', 'Renders 3D Gizmos outlines + count HUD tag.'),
  m('Stash Finder', 'World', 'Implemented', 'Detects storage clusters and logs stash coordinates.', 'Writes findings to config/nightfall/stashes.txt.'),
  m('Spawn Proofer', 'World', 'Implemented', 'Places torches on valid dark blocks (light level 0).', 'Checks LightLayer.BLOCK brightness.'),
  m('Schematic Support', 'World', 'Partial', 'Captures, previews in 3D, and builds NIGHTFALL JSON schematics.', 'Supports NIGHTFALL JSON schematics (.json); native .litematic files are not parsed.'),
  m('World Downloader', 'World', 'Partial', 'Exports loaded terrain in owned worlds to JSON snapshots.', 'Exports clean NIGHTFALL JSON snapshots; full Anvil .mca binary writing is not bundled.'),

  // HUD (22)
  m('HUD', 'HUD', 'Implemented', 'Master toggle for all NIGHTFALL on-screen HUD widgets.', 'Syncs NightfallSettingsState.hudEnabled.', { defaultEnabled: true }),
  m('Module List', 'HUD', 'Implemented', 'Shows enabled NIGHTFALL modules sorted by width.', 'Movable arraylist widget.', { defaultEnabled: true }),
  m('FPS', 'HUD', 'Implemented', 'Shows live client frame rate on the HUD.', 'Synced with Watermark telemetry strip.', { defaultEnabled: true }),
  m('CPS', 'HUD', 'Implemented', 'Shows left and right clicks per second.', 'Tracks real 1000ms mouse click timestamps.', { defaultEnabled: true }),
  m('Ping', 'HUD', 'Implemented', 'Shows current server latency in milliseconds.', 'Reads PlayerInfo.getLatency().', { defaultEnabled: true }),
  m('Coordinates', 'HUD', 'Implemented', 'Shows live XYZ coordinates on HUD.', 'Formatted to 1 decimal place.', { defaultEnabled: true }),
  m('Keystrokes', 'HUD', 'Implemented', 'Shows live WASD and Space key press states.', 'Movable widget in HUD Editor.', { defaultEnabled: true }),
  m('Armor HUD', 'HUD', 'Implemented', 'Displays equipped armor items and durability bars.', 'Uses GuiGraphicsExtractor item rendering.'),
  m('Potion HUD', 'HUD', 'Implemented', 'Displays active potion effects, levels, and timers.', 'Lists active MobEffectInstance durations.'),
  m('Target HUD', 'HUD', 'Implemented', 'Shows target entity name and health bar.', 'Triggers on aimed LivingEntity.', { defaultEnabled: true }),
  m('Radar', 'HUD', 'Implemented', 'Draws a rotated entity minimap centered on you.', 'Color-codes players, monsters, and passives.'),
  m('Watermark', 'HUD', 'Implemented', 'Shows the NIGHTFALL header bar on screen.', 'Movable and theme-aware.', { defaultEnabled: true }),
  m('Speedometer', 'HUD', 'Implemented', 'Shows horizontal movement speed in blocks/sec.', 'Computes deltaMovement * 20.'),
  m('Totem Counter', 'HUD', 'Implemented', 'Counts Totems of Undying across your inventory.', 'Displays totem icon + total count.'),
  m('Durability', 'HUD', 'Implemented', 'Displays remaining durability on held mainhand item.', 'Shows remaining / max durability.'),
  m('Combat Info', 'HUD', 'Implemented', 'Shows KillAura, CrystalAura, AutoTotem, and Surround states.', 'Live 4-flag combat readout.'),
  m('Clock', 'HUD', 'Implemented', 'Shows local OS time or Minecraft world clock ticks.', 'Supports Real Time / DayTicks toggle.'),
  m('Biome HUD', 'HUD', 'Implemented', 'Displays current biome registry name cleanly.', 'Reads Level.getBiome at player pos.'),
  m('Direction HUD', 'HUD', 'Implemented', 'Displays cardinal direction and yaw angle.', 'North/East/South/West + degrees.'),
  m('Server Info', 'HUD', 'Implemented', 'Displays server IP or Singleplayer and tick rate.', 'Reads tickRateManager().tickrate().'),
  m('Item Counter', 'HUD', 'Implemented', 'Counts any configured tracked item across inventory.', 'Default tracks obsidian; configurable string.'),
  m('Welcome Message', 'HUD', 'Implemented', 'Displays customizable player welcome banner.', 'Supports %s player name token.'),

  // MISC (16)
  m('Music Player', 'Misc', 'Implemented', 'Opens the in-game NIGHTFALL Music Player interface (M).', 'Plays local Minecraft SoundEvents cleanly.'),
  m('Notifications', 'Misc', 'Implemented', 'Shows slide-in toast notifications on module events.', 'Toggleable globally in Settings.', { defaultEnabled: true }),
  m('Config Manager', 'Misc', 'Implemented', 'Saves or reloads all JSON configs immediately.', 'Stores files in config/nightfall/.'),
  m('Panic', 'Misc', 'Implemented', 'Instantly disables all active gameplay modules.', 'Leaves HUD intact unless stop-music enabled.'),
  m('Friends', 'Misc', 'Implemented', 'Protects listed friend usernames from combat targeting.', 'Shared across KillAura, AimAssist, and AutoAccept.', { defaultEnabled: true }),
  m('Macros', 'Misc', 'Implemented', 'Runs configured chat commands on keybind press.', 'Hooked into KeyInputEvent.'),
  m('Auto GG', 'Misc', 'Implemented', 'Automatically sends GG when round victory messages appear.', 'Rate-limited chat packet listener.'),
  m('Discord RPC', 'Misc', 'Unavailable', 'Publishes NIGHTFALL client presence to Discord.', 'Unavailable: native Discord GameSDK / IPC library is not bundled in this Fabric JAR.'),
  m('Chat Commands', 'Misc', 'Implemented', 'Enables .help, .toggle, .bind, .friend, .profile, and .music commands.', 'Intercepts outgoing ServerboundChatPacket cleanly.', { defaultEnabled: true }),
  m('Custom Fonts', 'Misc', 'Implemented', 'Switches typography presentation across NIGHTFALL panels.', 'Synced with NightfallSettingsState.fontStyle.'),
  m('Theme Editor', 'Misc', 'Implemented', 'Cycles NIGHTFALL Midnight, Obsidian, Amethyst, and Eclipse themes.', 'Synced with ThemeManager.'),
  m('Module Profiles', 'Misc', 'Implemented', 'Switches or saves named module configuration profiles.', 'Stored in config/nightfall/profiles/*.json.'),
  m('Packet Logger', 'Misc', 'Implemented', 'Logs incoming/outgoing packet names to packet-log.txt.', 'Configurable send/receive filter.'),
  m('Anti Spam', 'Misc', 'Implemented', 'Suppresses duplicate incoming chat messages within window.', 'Time-window deduplication.'),
  m('Chat Translator', 'Misc', 'Unavailable', 'Translates incoming chat messages between languages.', 'Unavailable: requires an external translation API key and endpoint not bundled in the mod.'),
  m('Screenshot Manager', 'Misc', 'Implemented', 'Captures PNG screenshots to Minecraft screenshots folder.', 'Uses Screenshot.grab(mc, false).'),
];

export const MUSIC_CATALOG: MusicTrackItem[] = [
  {
    id: 'c418_sweden',
    title: 'Sweden',
    artist: 'C418',
    album: 'Minecraft Volume Alpha',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Alpha', 'Minecraft background music'],
    durationSec: 215,
    exactTrack: false,
    sourceNote: 'Plays local Survival Music Pool (SoundEvents.MUSIC_GAME)',
    accentHex: '#4ADE80',
  },
  {
    id: 'c418_mice_on_venus',
    title: 'Mice On Venus',
    artist: 'C418',
    album: 'Minecraft Volume Alpha',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Alpha', 'Minecraft background music'],
    durationSec: 281,
    exactTrack: false,
    sourceNote: 'Plays local Survival Music Pool (SoundEvents.MUSIC_GAME)',
    accentHex: '#4ADE80',
  },
  {
    id: 'c418_minecraft',
    title: 'Minecraft',
    artist: 'C418',
    album: 'Minecraft Volume Alpha',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Alpha', 'Minecraft background music'],
    durationSec: 254,
    exactTrack: false,
    sourceNote: 'Plays local Survival Music Pool (SoundEvents.MUSIC_GAME)',
    accentHex: '#4ADE80',
  },
  {
    id: 'c418_wet_hands',
    title: 'Wet Hands',
    artist: 'C418',
    album: 'Minecraft Volume Alpha',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Alpha', 'Minecraft background music'],
    durationSec: 90,
    exactTrack: false,
    sourceNote: 'Plays local Survival Music Pool (SoundEvents.MUSIC_GAME)',
    accentHex: '#4ADE80',
  },
  {
    id: 'c418_clark',
    title: 'Clark',
    artist: 'C418',
    album: 'Minecraft Volume Alpha',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Alpha', 'Minecraft background music'],
    durationSec: 191,
    exactTrack: false,
    sourceNote: 'Plays local Survival Music Pool (SoundEvents.MUSIC_GAME)',
    accentHex: '#4ADE80',
  },
  {
    id: 'c418_aria_math',
    title: 'Aria Math',
    artist: 'C418',
    album: 'Minecraft Volume Beta',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Beta', 'Minecraft background music'],
    durationSec: 310,
    exactTrack: false,
    sourceNote: 'Plays local Creative Music Pool (SoundEvents.MUSIC_CREATIVE)',
    accentHex: '#A855F7',
  },
  {
    id: 'c418_dreiton',
    title: 'Dreiton',
    artist: 'C418',
    album: 'Minecraft Volume Beta',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Beta', 'Minecraft background music'],
    durationSec: 497,
    exactTrack: false,
    sourceNote: 'Plays local Creative Music Pool (SoundEvents.MUSIC_CREATIVE)',
    accentHex: '#A855F7',
  },
  {
    id: 'c418_boss',
    title: 'Boss (Ender Dragon)',
    artist: 'C418',
    album: 'Minecraft Volume Beta',
    categories: ['Minecraft Original Soundtrack', 'C418', 'Minecraft Volume Beta', 'Minecraft background music'],
    durationSec: 344,
    exactTrack: true,
    sourceNote: 'Exact track: SoundEvents.MUSIC_DRAGON',
    accentHex: '#C026D3',
  },
  {
    id: 'disc_pigstep',
    title: 'Music Disc - Pigstep',
    artist: 'Lena Raine',
    album: 'Minecraft Music Discs',
    categories: ['Minecraft Original Soundtrack', 'Minecraft music discs', 'Lena Raine'],
    durationSec: 149,
    exactTrack: true,
    sourceNote: 'Exact disc: SoundEvents.MUSIC_DISC_PIGSTEP',
    accentHex: '#F43F5E',
  },
  {
    id: 'disc_otherside',
    title: 'Music Disc - otherside',
    artist: 'Lena Raine',
    album: 'Minecraft Music Discs',
    categories: ['Minecraft Original Soundtrack', 'Minecraft music discs', 'Lena Raine'],
    durationSec: 195,
    exactTrack: true,
    sourceNote: 'Exact disc: SoundEvents.MUSIC_DISC_OTHERSIDE',
    accentHex: '#38BDF8',
  },
  {
    id: 'lena_infinite_amethyst',
    title: 'Infinite Amethyst',
    artist: 'Lena Raine',
    album: 'Caves & Cliffs OST',
    categories: ['Minecraft Original Soundtrack', 'Lena Raine', 'Minecraft background music'],
    durationSec: 271,
    exactTrack: false,
    sourceNote: 'Plays Dripstone Caves Pool (SoundEvents.MUSIC_BIOME_DRIPSTONE_CAVES)',
    accentHex: '#C084FC',
  },
  {
    id: 'disc_creator',
    title: 'Music Disc - Creator',
    artist: 'Lena Raine',
    album: 'Minecraft Music Discs',
    categories: ['Minecraft Original Soundtrack', 'Minecraft music discs', 'Lena Raine'],
    durationSec: 176,
    exactTrack: true,
    sourceNote: 'Exact disc: SoundEvents.MUSIC_DISC_CREATOR',
    accentHex: '#22D3EE',
  },
  {
    id: 'disc_relic',
    title: 'Music Disc - Relic',
    artist: 'Aaron Cherof',
    album: 'Minecraft Music Discs',
    categories: ['Minecraft Original Soundtrack', 'Minecraft music discs', 'Aaron Cherof'],
    durationSec: 218,
    exactTrack: true,
    sourceNote: 'Exact disc: SoundEvents.MUSIC_DISC_RELIC',
    accentHex: '#F59E0B',
  },
  {
    id: 'aaron_a_familiar_room',
    title: 'A Familiar Room',
    artist: 'Aaron Cherof',
    album: 'Trails & Tales OST',
    categories: ['Minecraft Original Soundtrack', 'Aaron Cherof', 'Minecraft background music'],
    durationSec: 241,
    exactTrack: false,
    sourceNote: 'Plays Cherry Grove Pool (SoundEvents.MUSIC_BIOME_CHERRY_GROVE)',
    accentHex: '#F472B6',
  },
  {
    id: 'disc_precipice',
    title: 'Music Disc - Precipice',
    artist: 'Aaron Cherof',
    album: 'Minecraft Music Discs',
    categories: ['Minecraft Original Soundtrack', 'Minecraft music discs', 'Aaron Cherof'],
    durationSec: 299,
    exactTrack: true,
    sourceNote: 'Exact disc: SoundEvents.MUSIC_DISC_PRECIPICE',
    accentHex: '#34D399',
  },
];

export function filterModules(
  modules: NightfallModule[],
  opts: {
    category?: ModuleCategory | 'All';
    status?: ModuleStatus | 'All';
    query?: string;
  }
): NightfallModule[] {
  const q = (opts.query ?? '').trim().toLowerCase();
  return modules.filter((mod) => {
    if (opts.category && opts.category !== 'All' && mod.category !== opts.category) {
      return false;
    }
    if (opts.status && opts.status !== 'All' && mod.status !== opts.status) {
      return false;
    }
    if (q.length > 0) {
      const hay = `${mod.name} ${mod.category} ${mod.description} ${mod.note}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });
}

export function getStatusCounts(modules: NightfallModule[]): Record<ModuleStatus, number> {
  const counts: Record<ModuleStatus, number> = {
    Implemented: 0,
    'Server-Dependent': 0,
    Partial: 0,
    Unavailable: 0,
  };
  for (const mod of modules) {
    counts[mod.status]++;
  }
  return counts;
}

export function getCategoryCounts(modules: NightfallModule[]): Record<ModuleCategory, number> {
  const counts: Record<ModuleCategory, number> = {
    Combat: 0,
    Movement: 0,
    Render: 0,
    Player: 0,
    World: 0,
    HUD: 0,
    Misc: 0,
  };
  for (const mod of modules) {
    counts[mod.category]++;
  }
  return counts;
}

export function filterMusicTracks(
  tracks: MusicTrackItem[],
  opts: { category: string; query: string; favorites: Set<string> }
): MusicTrackItem[] {
  const q = opts.query.trim().toLowerCase();
  return tracks.filter((t) => {
    if (opts.category === 'Favorites') {
      if (!opts.favorites.has(t.id)) return false;
    } else if (opts.category !== 'All') {
      if (!t.categories.includes(opts.category)) return false;
    }
    if (q.length > 0) {
      const hay = `${t.title} ${t.artist} ${t.album} ${t.sourceNote}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });
}

export function formatDuration(seconds: number): string {
  const safe = Math.max(0, Math.floor(seconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${mins}:${secs.toString().padStart(2, '0')}`;
}

const ONLINE_PALETTE = ['#9D4EDD', '#38BDF8', '#F43F5E', '#C026D3', '#10B981'];

export function parseAudiusResponse(payload: unknown): MusicTrackItem[] {
  if (!payload || typeof payload !== 'object') return [];
  const data = (payload as { data?: unknown }).data;
  if (!Array.isArray(data)) return [];

  const tracks: MusicTrackItem[] = [];
  for (let i = 0; i < data.length && tracks.length < 15; i++) {
    const item = data[i] as Record<string, unknown> | null;
    if (!item || typeof item !== 'object') continue;
    const rawId = item.id;
    const trackId = typeof rawId === 'string' || typeof rawId === 'number' ? String(rawId) : '';
    if (!trackId) continue;
    const title = typeof item.title === 'string' && item.title.trim() ? item.title : 'Unknown Track';
    const userObj = item.user as Record<string, unknown> | undefined;
    const artist = typeof userObj?.name === 'string' && userObj.name.trim() ? userObj.name : 'Independent Artist';
    const genre = typeof item.genre === 'string' && item.genre.trim() ? item.genre : 'Audius';
    const rawDur = typeof item.duration === 'number' ? item.duration : 180;
    const durationSec = Math.max(15, Math.round(rawDur));
    tracks.push({
      id: `aud_${trackId}`,
      title,
      artist,
      album: genre,
      categories: ['Online Search'],
      durationSec,
      exactTrack: true,
      sourceNote: 'Streams full-length track from Audius Public Discovery API.',
      accentHex: ONLINE_PALETTE[tracks.length % ONLINE_PALETTE.length],
      streamUrl: `https://discoveryprovider.audius.co/v1/tracks/${encodeURIComponent(trackId)}/stream?app_name=NIGHTFALL`,
      providerLabel: 'Full Stream (Audius)',
    });
  }
  return tracks;
}

export function parseItunesResponse(payload: unknown): MusicTrackItem[] {
  if (!payload || typeof payload !== 'object') return [];
  const results = (payload as { results?: unknown }).results;
  if (!Array.isArray(results)) return [];

  const tracks: MusicTrackItem[] = [];
  for (let i = 0; i < results.length && tracks.length < 15; i++) {
    const item = results[i] as Record<string, unknown> | null;
    if (!item || typeof item !== 'object') continue;
    const previewUrl = typeof item.previewUrl === 'string' ? item.previewUrl : '';
    if (!previewUrl) continue;
    const rawId = item.trackId ?? i;
    const title = typeof item.trackName === 'string' && item.trackName.trim() ? item.trackName : 'Unknown Track';
    const artist = typeof item.artistName === 'string' && item.artistName.trim() ? item.artistName : 'Unknown Artist';
    const album = typeof item.collectionName === 'string' && item.collectionName.trim() ? item.collectionName : 'Single';
    tracks.push({
      id: `it_${String(rawId)}`,
      title,
      artist,
      album,
      categories: ['Online Search'],
      durationSec: 30,
      exactTrack: true,
      sourceNote: 'Streams 30s official audio preview from Apple iTunes Search API (in-game Java mod also queries Deezer).',
      accentHex: ONLINE_PALETTE[(tracks.length + 1) % ONLINE_PALETTE.length],
      streamUrl: previewUrl,
      providerLabel: '30s Preview (Online)',
    });
  }
  return tracks;
}

export async function searchOnlineTracks(query: string): Promise<MusicTrackItem[]> {
  const q = query.trim();
  if (!q) return [];
  const encoded = encodeURIComponent(q);

  const [audiusTracks, itunesTracks] = await Promise.all([
    fetch(`https://discoveryprovider.audius.co/v1/tracks/search?query=${encoded}&app_name=NIGHTFALL`)
      .then((res) => (res.ok ? res.json() : null))
      .then((json) => parseAudiusResponse(json))
      .catch(() => [] as MusicTrackItem[]),
    fetch(`https://itunes.apple.com/search?term=${encoded}&media=music&limit=12`)
      .then((res) => (res.ok ? res.json() : null))
      .then((json) => parseItunesResponse(json))
      .catch(() => [] as MusicTrackItem[]),
  ]);

  const combined: MusicTrackItem[] = [];
  const max = Math.max(audiusTracks.length, itunesTracks.length);
  for (let i = 0; i < max; i++) {
    if (i < itunesTracks.length) combined.push(itunesTracks[i]);
    if (i < audiusTracks.length) combined.push(audiusTracks[i]);
  }
  return combined;
}
