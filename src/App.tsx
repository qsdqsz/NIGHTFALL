import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Download, Music, Settings, Sliders } from 'lucide-react';
import { ClickGuiPanel } from './components/ClickGuiPanel';
import { HudPreviewStrip } from './components/HudPreviewStrip';
import { ModuleReportSection } from './components/ModuleReportSection';
import { MusicPlayerPanel } from './components/MusicPlayerPanel';
import { NightfallLogo } from './components/NightfallLogo';
import { PreviewSettings, SettingsPanel } from './components/SettingsPanel';
import {
  MUSIC_CATALOG,
  MusicTrackItem,
  NIGHTFALL_MODULES,
  searchOnlineTracks,
} from './utils/nightfallData';

type WorkspaceSurface = 'clickgui' | 'settings' | 'music';

const DEFAULT_SETTINGS: PreviewSettings = {
  smoothFps: true,
  betterClouds: true,
  dynamicLights: false,
  unfocusedFps: 30,
  particles: 'All',
  guiScale: 1.0,
  animations: true,
  themeName: 'Nightfall Midnight',
  accentColor: '#9D4EDD',
  rainbowAccent: false,
  panelOpacity: 92,
  cornerRadius: 10,
  glowIntensity: 100,
  arrayListStyle: 'Right Tick',
  watermarkText: 'NIGHTFALL',
  customCrosshair: true,
  crosshairShape: 'Cross',
  crosshairSize: 5,
  crosshairGap: 2,
  crosshairColor: '#C77DFF',
  settingsShortcut: 'Asterisk (*)',
  showHudWatermark: true,
  showHudModules: true,
  showHudKeystrokes: true,
};

export default function App() {
  const [activeSurface, setActiveSurface] = useState<WorkspaceSurface>('clickgui');

  // ClickGUI interactive state initialized with defaults
  const [enabledMap, setEnabledMap] = useState<Record<string, boolean>>(() => {
    const initial: Record<string, boolean> = {};
    for (const mod of NIGHTFALL_MODULES) {
      initial[mod.id] = Boolean(mod.defaultEnabled);
    }
    return initial;
  });
  const [rangeMap, setRangeMap] = useState<Record<string, number>>({});
  const [modeMap, setModeMap] = useState<Record<string, string>>({});

  // Lunar-style Settings state
  const [settings, setSettings] = useState<PreviewSettings>(DEFAULT_SETTINGS);

  // Music Player state
  const [currentTrack, setCurrentTrack] = useState<MusicTrackItem>(MUSIC_CATALOG[1]); // Mice On Venus
  const [isPlaying, setIsPlaying] = useState(false);
  const [shuffle, setShuffle] = useState(false);
  const [repeatMode, setRepeatMode] = useState<'OFF' | 'ALL' | 'ONE'>('ALL');
  const [volume, setVolume] = useState(72);
  const [elapsedSec, setElapsedSec] = useState(35);
  const [favorites, setFavorites] = useState<Set<string>>(
    () => new Set(['c418_sweden', 'c418_mice_on_venus', 'disc_pigstep'])
  );
  const [onlineResults, setOnlineResults] = useState<MusicTrackItem[]>([]);
  const [isSearchingOnline, setIsSearchingOnline] = useState(false);
  const [onlineStatus, setOnlineStatus] = useState('');

  const audioCtxRef = useRef<AudioContext | null>(null);
  const onlineAudioRef = useRef<HTMLAudioElement | null>(null);

  const playSoftPreviewTone = (freq = 440) => {
    try {
      const Ctx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!Ctx) return;
      if (!audioCtxRef.current) audioCtxRef.current = new Ctx();
      const ctx = audioCtxRef.current;
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(Math.max(0.001, (volume / 100) * 0.05), ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + 0.25);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start();
      osc.stop(ctx.currentTime + 0.26);
    } catch {
      // Ignore blocked audio contexts before gesture
    }
  };

  // Global keyboard shortcuts matching Minecraft bindings (Right Shift, *, M)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return;

      if (e.code === 'ShiftRight') {
        setActiveSurface('clickgui');
      } else if (e.key === '*' || e.code === 'NumpadMultiply') {
        setActiveSurface('settings');
      } else if (e.key.toLowerCase() === 'm' && !e.ctrlKey && !e.metaKey) {
        setActiveSurface('music');
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  // Sync volume with HTML5 Audio element for online streams
  useEffect(() => {
    if (onlineAudioRef.current) {
      onlineAudioRef.current.volume = Math.max(0, Math.min(1, volume / 100));
    }
  }, [volume]);

  // Advance playback scrubber smoothly when playing in simulator (offline tracks use timer; online tracks sync to HTMLAudioElement)
  useEffect(() => {
    if (!isPlaying) return;
    const timer = window.setInterval(() => {
      if (currentTrack.streamUrl && onlineAudioRef.current && !onlineAudioRef.current.paused) {
        setElapsedSec(Math.floor(onlineAudioRef.current.currentTime));
        return;
      }
      setElapsedSec((prev) => {
        if (prev + 1 >= currentTrack.durationSec) {
          return 0;
        }
        return prev + 1;
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [isPlaying, currentTrack]);

  const activeCount = useMemo(
    () => Object.values(enabledMap).filter(Boolean).length,
    [enabledMap]
  );

  const selectTrack = (track: MusicTrackItem) => {
    if (onlineAudioRef.current) {
      onlineAudioRef.current.pause();
      onlineAudioRef.current.src = '';
      onlineAudioRef.current = null;
    }

    setCurrentTrack(track);
    setElapsedSec(0);
    setIsPlaying(true);

    if (track.streamUrl) {
      const audio = new Audio(track.streamUrl);
      audio.volume = Math.max(0, Math.min(1, volume / 100));
      audio.onended = () => {
        if (repeatMode === 'ONE') {
          audio.currentTime = 0;
          void audio.play().catch(() => {});
        } else {
          setIsPlaying(false);
        }
      };
      audio.onerror = () => {
        setOnlineStatus(`Stream failed for "${track.title}". Try another result.`);
        setIsPlaying(false);
      };
      onlineAudioRef.current = audio;
      void audio.play().catch(() => {
        setIsPlaying(false);
      });
    } else {
      playSoftPreviewTone(track.exactTrack ? 523.25 : 440);
    }
  };

  const handleSearchOnline = async (query: string) => {
    const trimmed = query.trim();
    if (!trimmed) {
      setOnlineStatus('Type a song name first (e.g. undress rehearsal phonk).');
      return;
    }
    setIsSearchingOnline(true);
    setOnlineStatus(`Searching online for "${trimmed}"...`);
    try {
      const results = await searchOnlineTracks(trimmed);
      setOnlineResults(results);
      setOnlineStatus(
        results.length === 0
          ? `No online streams found for "${trimmed}".`
          : `Found ${results.length} online ${results.length === 1 ? 'track' : 'tracks'} for "${trimmed}". Click any track to play.`
      );
    } finally {
      setIsSearchingOnline(false);
    }
  };

  const activeQueue = currentTrack.streamUrl && onlineResults.length > 0 ? onlineResults : MUSIC_CATALOG;

  const nextTrack = () => {
    const idx = activeQueue.findIndex((t) => t.id === currentTrack.id);
    const nextIdx = shuffle
      ? Math.floor(Math.random() * activeQueue.length)
      : (idx + 1) % activeQueue.length;
    selectTrack(activeQueue[nextIdx]);
  };

  const prevTrack = () => {
    const idx = activeQueue.findIndex((t) => t.id === currentTrack.id);
    const prevIdx = idx <= 0 ? activeQueue.length - 1 : idx - 1;
    selectTrack(activeQueue[prevIdx]);
  };

  return (
    <div className="min-h-screen bg-[#0A0912] text-[#F5F3FF]">
      {/* Strict 3-Zone Top Navigation Bar */}
      <header className="sticky top-0 z-30 border-b border-[#241A3B] bg-[#0A0912]/95 backdrop-blur-sm">
        <div className="max-w-6xl mx-auto px-6 py-4 flex items-center justify-between gap-8">
          <a
            href="#top"
            className="font-display text-lg font-bold tracking-wider text-white whitespace-nowrap shrink-0"
          >
            NIGHTFALL
          </a>

          <nav
            aria-label="Primary Navigation"
            className="hidden md:flex items-center gap-6 text-sm font-medium text-[#B8AFD1]"
          >
            <a
              href="#preview"
              className="hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              Preview
            </a>
            <a
              href="#interfaces"
              className="hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              Modules
            </a>
            <a
              href="#install"
              className="hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              Install
            </a>
            <a
              href="#report"
              className="hover:text-white transition-colors whitespace-nowrap shrink-0"
            >
              Report
            </a>
          </nav>

          <a
            href="/downloads/nightfall-1.0.0.jar"
            download="nightfall-1.0.0.jar"
            className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-lg bg-[#9D4EDD] text-white hover:bg-[#8A3CD0] transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Download JAR</span>
          </a>
        </div>
      </header>

      <main id="top" className="max-w-6xl mx-auto px-6 py-10 space-y-16">
        {/* Hero Overview + 3-Interface Switcher */}
        <section id="preview" className="space-y-8">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-stretch">
            <div className="lg:col-span-7 flex flex-col justify-center space-y-5">
              <div className="flex items-center gap-3">
                <NightfallLogo className="w-11 h-11 shrink-0" />
                <div className="text-xs text-[#A79EC2] tabular-nums">
                  Minecraft 26.3 · Fabric Loader 0.20.1 · Fabric API 0.166.2+26.3 · Java 25
                </div>
              </div>

              <h1 className="font-display text-3xl sm:text-5xl font-bold tracking-tight text-white text-balance leading-[1.12]">
                NIGHTFALL Fabric Client Mod
              </h1>

              <p className="text-base text-[#C8C0DF] leading-relaxed max-w-2xl">
                Built natively on Mojang mappings for Minecraft 26.3 with Prism Launcher compatibility. Features a full 156-module ClickGUI, Lunar-inspired Settings with a movable HUD editor, and an in-game Minecraft OST & Music Disc player.
              </p>

              <div className="flex flex-wrap items-center gap-2.5 pt-1">
                <a
                  href="/downloads/nightfall-1.0.0.jar"
                  download="nightfall-1.0.0.jar"
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg bg-[#9D4EDD] text-white text-sm font-semibold hover:bg-[#8A3CD0] transition-colors whitespace-nowrap shrink-0"
                >
                  <Download className="w-4 h-4" />
                  <span>nightfall-1.0.0.jar</span>
                </a>
                <a
                  href="/downloads/nightfall-pathfinder-1.0.0.jar"
                  download="nightfall-pathfinder-1.0.0.jar"
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg border border-[#38BDF8]/40 bg-[#120E21] text-[#38BDF8] text-sm font-semibold hover:bg-[#191430] transition-colors whitespace-nowrap shrink-0"
                >
                  <Download className="w-4 h-4" />
                  <span>Pathfinder JAR</span>
                </a>
                <a
                  href="#install"
                  className="inline-flex items-center gap-2 px-3.5 py-2.5 rounded-lg border border-[#3B2660] bg-[#120E21] text-[#E9D5FF] text-sm font-medium hover:bg-[#1A1430] transition-colors whitespace-nowrap shrink-0"
                >
                  Setup Guide
                </a>
              </div>
            </div>

            {/* Keybind & Architecture Summary Panel */}
            <div className="lg:col-span-5 rounded-xl border border-[#2C1F48] bg-[#120E21] p-6 flex flex-col justify-between gap-5">
              <div>
                <h2 className="font-display text-base font-semibold text-white mb-3">
                  Three Dedicated In-Game Interfaces
                </h2>
                <div className="space-y-3 text-xs">
                  <div className="flex items-center justify-between py-2 border-b border-[#22193A]">
                    <span className="text-[#E2D9F3] font-medium">
                      ClickGUI (7 Categories)
                    </span>
                    <span className="font-mono text-[#38BDF8]">Right Shift</span>
                  </div>
                  <div className="flex items-center justify-between py-2 border-b border-[#22193A]">
                    <span className="text-[#E2D9F3] font-medium">
                      Lunar-Inspired Settings & HUD Editor
                    </span>
                    <span className="font-mono text-[#38BDF8]">* (Configurable)</span>
                  </div>
                  <div className="flex items-center justify-between py-2 border-b border-[#22193A]">
                    <span className="text-[#E2D9F3] font-medium">
                      Music Player (Minecraft OST &amp; Online Search)
                    </span>
                    <span className="font-mono text-[#38BDF8]">M</span>
                  </div>
                  <div className="flex items-center justify-between py-2">
                    <span className="text-[#E2D9F3] font-medium">
                      Client &amp; Pathfinder CLI
                    </span>
                    <span className="font-mono text-[#C77DFF]">.help · .goto · .mine · .b</span>
                  </div>
                </div>
              </div>

              <div className="text-xs text-[#9F96B8] leading-relaxed tabular-nums">
                Active preview state: {activeCount} modules enabled · Main JAR 537 KB · Pathfinder JAR 46 KB
              </div>
            </div>
          </div>

          {/* Interactive Simulator Switcher */}
          <div id="interfaces" className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div
                role="tablist"
                aria-label="NIGHTFALL Interfaces"
                className="inline-flex flex-wrap items-center gap-1.5 p-1 rounded-xl border border-[#2C1F48] bg-[#120E21]"
              >
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeSurface === 'clickgui'}
                  onClick={() => setActiveSurface('clickgui')}
                  className={`inline-flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                    activeSurface === 'clickgui'
                      ? 'bg-[#9D4EDD] text-white'
                      : 'text-[#B8AFD1] hover:text-white'
                  }`}
                >
                  <Sliders className="w-3.5 h-3.5" />
                  <span>ClickGUI (Right Shift)</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeSurface === 'settings'}
                  onClick={() => setActiveSurface('settings')}
                  className={`inline-flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                    activeSurface === 'settings'
                      ? 'bg-[#9D4EDD] text-white'
                      : 'text-[#B8AFD1] hover:text-white'
                  }`}
                >
                  <Settings className="w-3.5 h-3.5" />
                  <span>Settings & Crosshair (*)</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeSurface === 'music'}
                  onClick={() => setActiveSurface('music')}
                  className={`inline-flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                    activeSurface === 'music'
                      ? 'bg-[#9D4EDD] text-white'
                      : 'text-[#B8AFD1] hover:text-white'
                  }`}
                >
                  <Music className="w-3.5 h-3.5" />
                  <span>Music Player (M)</span>
                </button>
              </div>

              <p className="text-xs text-[#9F96B8]">
                Press Right Shift, *, or M on your keyboard to switch panels directly.
              </p>
            </div>

            {activeSurface === 'clickgui' && (
              <ClickGuiPanel
                modules={NIGHTFALL_MODULES}
                enabledMap={enabledMap}
                rangeMap={rangeMap}
                modeMap={modeMap}
                accentColor={settings.accentColor}
                cornerRadius={settings.cornerRadius}
                panelOpacity={settings.panelOpacity}
                watermarkText={settings.watermarkText}
                onToggleModule={(id) =>
                  setEnabledMap((prev) => ({ ...prev, [id]: !prev[id] }))
                }
                onChangeRange={(id, val) =>
                  setRangeMap((prev) => ({ ...prev, [id]: val }))
                }
                onChangeMode={(id, mode) =>
                  setModeMap((prev) => ({ ...prev, [id]: mode }))
                }
              />
            )}

            {activeSurface === 'settings' && (
              <SettingsPanel
                settings={settings}
                onUpdate={(patch) =>
                  setSettings((prev) => ({ ...prev, ...patch }))
                }
                onReset={() => setSettings(DEFAULT_SETTINGS)}
              />
            )}

            {activeSurface === 'music' && (
              <MusicPlayerPanel
                currentTrack={currentTrack}
                isPlaying={isPlaying}
                shuffle={shuffle}
                repeatMode={repeatMode}
                volume={volume}
                elapsedSec={elapsedSec}
                favorites={favorites}
                onlineResults={onlineResults}
                isSearchingOnline={isSearchingOnline}
                onlineStatus={onlineStatus}
                onSearchOnline={handleSearchOnline}
                onSelectTrack={selectTrack}
                onTogglePlay={() => {
                  const next = !isPlaying;
                  setIsPlaying(next);
                  if (currentTrack.streamUrl && onlineAudioRef.current) {
                    if (next) {
                      void onlineAudioRef.current.play().catch(() => {});
                    } else {
                      onlineAudioRef.current.pause();
                    }
                  } else if (next) {
                    playSoftPreviewTone(440);
                  }
                }}
                onStop={() => {
                  setIsPlaying(false);
                  setElapsedSec(0);
                  if (onlineAudioRef.current) {
                    onlineAudioRef.current.pause();
                    onlineAudioRef.current.currentTime = 0;
                  }
                }}
                onNext={nextTrack}
                onPrev={prevTrack}
                onToggleShuffle={() => setShuffle((s) => !s)}
                onCycleRepeat={() =>
                  setRepeatMode((m) =>
                    m === 'OFF' ? 'ALL' : m === 'ALL' ? 'ONE' : 'OFF'
                  )
                }
                onVolumeChange={setVolume}
                onSeek={(sec) => {
                  setElapsedSec(sec);
                  if (onlineAudioRef.current && Number.isFinite(onlineAudioRef.current.duration)) {
                    onlineAudioRef.current.currentTime = sec;
                  }
                }}
                onToggleFavorite={(id) =>
                  setFavorites((prev) => {
                    const next = new Set(prev);
                    if (next.has(id)) next.delete(id);
                    else next.add(id);
                    return next;
                  })
                }
              />
            )}

            <HudPreviewStrip
              modules={NIGHTFALL_MODULES}
              enabledMap={enabledMap}
              settings={settings}
              currentTrack={currentTrack}
            />
          </div>
        </section>

        {/* Prism Launcher Installation & Music Source Transparency */}
        <section
          id="install"
          className="grid grid-cols-1 lg:grid-cols-12 gap-6"
        >
          <div className="lg:col-span-7 rounded-xl border border-[#2C1F48] bg-[#120E21] p-6 space-y-4">
            <h2 className="font-display text-xl font-semibold text-white">
              Prism Launcher Installation (Minecraft 26.3)
            </h2>
            <ol className="space-y-3 text-sm text-[#C8C0DF] list-decimal list-inside leading-relaxed">
              <li>
                Create a new instance in <strong className="text-white">Prism Launcher</strong> targeting <span className="font-mono text-[#38BDF8]">Minecraft 26.3</span> with <span className="font-mono text-[#38BDF8]">Fabric Loader 0.20.1</span>.
              </li>
              <li>
                Set the instance runtime to <strong className="text-white">Java 25</strong> (Eclipse Temurin 25 or equivalent JDK 25).
              </li>
              <li>
                Drop <span className="font-mono text-[#E9D5FF]">Fabric API 0.166.2+26.3</span>, <a href="/downloads/nightfall-1.0.0.jar" download="nightfall-1.0.0.jar" className="underline text-[#C77DFF] hover:text-white">nightfall-1.0.0.jar</a>, and optionally the standalone <a href="/downloads/nightfall-pathfinder-1.0.0.jar" download="nightfall-pathfinder-1.0.0.jar" className="underline text-[#38BDF8] hover:text-white">nightfall-pathfinder-1.0.0.jar</a> into <span className="font-mono">mods/</span>.
              </li>
              <li>
                Launch Minecraft and press <span className="font-mono text-[#38BDF8]">Right Shift</span> (ClickGUI), <span className="font-mono text-[#38BDF8]">*</span> (Settings &amp; HUD), <span className="font-mono text-[#38BDF8]">M</span> (Music), or type <span className="font-mono text-[#38BDF8]">.b help</span> in chat.
              </li>
            </ol>

            <div className="pt-3 border-t border-[#241A3B] space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="font-display text-sm font-semibold text-white">
                  External Pathfinder Mod (<span className="font-mono text-[#38BDF8]">nightfall-pathfinder-1.0.0.jar</span>)
                </h3>
                <a
                  href="/downloads/nightfall-pathfinder-1.0.0.jar"
                  download="nightfall-pathfinder-1.0.0.jar"
                  className="text-xs font-mono text-[#38BDF8] hover:underline"
                >
                  Download standalone JAR →
                </a>
              </div>
              <p className="text-xs text-[#A79EC2] leading-relaxed">
                Runs standalone with only Fabric API or alongside NIGHTFALL. Uses 3D A* pathfinding, 3D Gizmo path previews, and <span className="font-mono text-[#E9D5FF]">.</span> / <span className="font-mono text-[#E9D5FF]">#</span> chat commands: <span className="font-mono text-[#C77DFF]">.goto x y z</span>, <span className="font-mono text-[#C77DFF]">.mine diamond_ore</span>, <span className="font-mono text-[#C77DFF]">.follow player</span>, <span className="font-mono text-[#C77DFF]">.tunnel</span>, <span className="font-mono text-[#C77DFF]">.farm</span>, <span className="font-mono text-[#C77DFF]">.explore</span>, <span className="font-mono text-[#C77DFF]">.waypoint add home</span>, <span className="font-mono text-[#C77DFF]">.pause</span>, and <span className="font-mono text-[#C77DFF]">.stop</span>.
              </p>
            </div>
          </div>

          <div className="lg:col-span-5 rounded-xl border border-[#2C1F48] bg-[#120E21] p-6 space-y-3">
            <h2 className="font-display text-xl font-semibold text-white">
              Music Playback &amp; Online Streaming
            </h2>
            <p className="text-sm text-[#C8C0DF] leading-relaxed">
              NIGHTFALL never bundles copyrighted audio files inside the JAR. You get both local Minecraft audio and live online song search inside Minecraft:
            </p>
            <ul className="space-y-2 text-xs text-[#A79EC2] leading-relaxed">
              <li>
                <strong className="text-white">Online Search Tab:</strong> Queries Audius public full-length MP3 creator streams and official 30s song previews (decoded directly in Java via bundled JLayer).
              </li>
              <li>
                <strong className="text-white">Local Minecraft OST &amp; Discs:</strong> Discs (<span className="font-mono">MUSIC_DISC_*</span>), Dragon, End, and OST pools invoke your local game&apos;s built-in <span className="font-mono">SoundEvents</span>.
              </li>
            </ul>
          </div>
        </section>

        {/* Full 156-Module Report */}
        <ModuleReportSection />
      </main>

      <footer className="border-t border-[#241A3B] mt-12">
        <div className="max-w-6xl mx-auto px-6 py-6 flex flex-wrap items-center justify-between gap-4 text-xs text-[#9F96B8]">
          <span>NIGHTFALL Client Mod · Minecraft Java 26.3 · Fabric Loader 0.20.1</span>
          <div className="flex items-center gap-6">
            <a href="#preview" className="hover:text-white transition-colors">
              Preview
            </a>
            <a href="#install" className="hover:text-white transition-colors">
              Install
            </a>
            <a href="#report" className="hover:text-white transition-colors">
              Module Report
            </a>
          </div>
        </div>
      </footer>
    </div>
  );
}
