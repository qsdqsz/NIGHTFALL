import React, { useState } from 'react';
import { Crosshair, Gauge, Keyboard, Layout, Palette, RotateCcw } from 'lucide-react';
import { NightfallLogo } from './NightfallLogo';

export interface PreviewSettings {
  smoothFps: boolean;
  betterClouds: boolean;
  dynamicLights: boolean;
  unfocusedFps: number;
  particles: 'All' | 'Decreased' | 'Minimal';
  guiScale: number;
  animations: boolean;
  themeName: 'Nightfall Midnight' | 'Obsidian Violet' | 'Amethyst Cyan' | 'Eclipse Violet';
  customCrosshair: boolean;
  crosshairShape: 'Cross' | 'Dot' | 'T-Shape';
  crosshairSize: number;
  crosshairGap: number;
  crosshairColor: string;
  settingsShortcut: string;
  showHudWatermark: boolean;
  showHudModules: boolean;
  showHudKeystrokes: boolean;
}

interface SettingsPanelProps {
  settings: PreviewSettings;
  onUpdate: (patch: Partial<PreviewSettings>) => void;
  onReset: () => void;
}

type SettingsTab =
  | 'General'
  | 'Performance'
  | 'Graphics'
  | 'Controls'
  | 'Crosshair'
  | 'Themes';

const TABS: { id: SettingsTab; label: string; icon: React.ReactNode }[] = [
  { id: 'General', label: 'General', icon: <Layout className="w-4 h-4" /> },
  { id: 'Performance', label: 'Performance', icon: <Gauge className="w-4 h-4" /> },
  { id: 'Graphics', label: 'Graphics & HUD', icon: <Palette className="w-4 h-4" /> },
  { id: 'Controls', label: 'Keybinds', icon: <Keyboard className="w-4 h-4" /> },
  { id: 'Crosshair', label: 'Crosshair Editor', icon: <Crosshair className="w-4 h-4" /> },
];

export const SettingsPanel: React.FC<SettingsPanelProps> = ({
  settings,
  onUpdate,
  onReset,
}) => {
  const [activeTab, setActiveTab] = useState<SettingsTab>('General');

  return (
    <section
      aria-label="NIGHTFALL Lunar-Inspired Settings Simulator"
      className="rounded-xl border border-[#2C1F48] bg-[#0D0A18] overflow-hidden"
    >
      <div className="flex flex-wrap items-center justify-between gap-4 px-5 py-3.5 border-b border-[#2C1F48] bg-[#120E21]">
        <div className="flex items-center gap-3">
          <NightfallLogo className="w-7 h-7" />
          <div>
            <div className="font-display text-sm font-semibold text-white">
              NIGHTFALL Settings
            </div>
            <div className="text-xs text-[#9F96B8]">
              Lunar-Inspired Configuration · Press * ({settings.settingsShortcut}) to open in-game
            </div>
          </div>
        </div>

        <button
          type="button"
          onClick={onReset}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg border border-[#3B2660] bg-[#1A1430] text-[#E9D5FF] hover:bg-[#271E45] transition-colors whitespace-nowrap shrink-0"
        >
          <RotateCcw className="w-3.5 h-3.5" />
          <span>Reset to Default</span>
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 min-h-[410px]">
        {/* Left Navigation */}
        <div
          role="tablist"
          aria-label="Settings Categories"
          className="lg:col-span-3 border-b lg:border-b-0 lg:border-r border-[#2C1F48] bg-[#100C1D] p-3 flex lg:flex-col gap-1 overflow-x-auto"
        >
          {TABS.map((t) => {
            const active = activeTab === t.id;
            return (
              <button
                key={t.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => setActiveTab(t.id)}
                className={`flex items-center gap-2.5 px-3 py-2.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                  active
                    ? 'bg-[#9D4EDD]/25 text-white border border-[#9D4EDD]/60'
                    : 'text-[#A79EC2] hover:bg-[#1A1430] hover:text-white border border-transparent'
                }`}
              >
                {t.icon}
                <span>{t.label}</span>
              </button>
            );
          })}
        </div>

        {/* Settings Controls */}
        <div className="lg:col-span-5 border-b lg:border-b-0 lg:border-r border-[#2C1F48] p-5 space-y-4">
          {activeTab === 'General' && (
            <>
              <h3 className="font-display text-base font-semibold text-white">
                General & Appearance
              </h3>
              <ToggleRow
                label="Smooth FPS"
                hint="Reduces frame pacing jitter on client ticks"
                checked={settings.smoothFps}
                onChange={(v) => onUpdate({ smoothFps: v })}
              />
              <ToggleRow
                label="Better Clouds"
                hint="Clean sky depth and ambient cloud rendering"
                checked={settings.betterClouds}
                onChange={(v) => onUpdate({ betterClouds: v })}
              />
              <ToggleRow
                label="Dynamic Lights Hint"
                hint="Client illumination toggle for handheld torches"
                checked={settings.dynamicLights}
                onChange={(v) => onUpdate({ dynamicLights: v })}
              />
              <div className="space-y-1.5 pt-2">
                <label htmlFor="settings-theme" className="block text-xs text-[#C8C0DF]">
                  Theme Preset
                </label>
                <select
                  id="settings-theme"
                  value={settings.themeName}
                  onChange={(e) =>
                    onUpdate({
                      themeName: e.target.value as PreviewSettings['themeName'],
                    })
                  }
                  className="w-full px-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-white"
                >
                  <option value="Nightfall Midnight">Nightfall Midnight</option>
                  <option value="Obsidian Violet">Obsidian Violet</option>
                  <option value="Amethyst Cyan">Amethyst Cyan</option>
                  <option value="Eclipse Violet">Eclipse Violet</option>
                </select>
              </div>
            </>
          )}

          {activeTab === 'Performance' && (
            <>
              <h3 className="font-display text-base font-semibold text-white">
                FPS Optimization
              </h3>
              <div className="space-y-1.5">
                <div className="flex justify-between text-xs">
                  <label htmlFor="unfocused-fps" className="text-[#C8C0DF]">
                    Unfocused FPS Limit
                  </label>
                  <span className="font-mono text-[#38BDF8] tabular-nums">
                    {settings.unfocusedFps} FPS
                  </span>
                </div>
                <input
                  id="unfocused-fps"
                  type="range"
                  min={10}
                  max={120}
                  step={5}
                  value={settings.unfocusedFps}
                  onChange={(e) =>
                    onUpdate({ unfocusedFps: Number(e.target.value) })
                  }
                  className="w-full accent-[#9D4EDD]"
                />
              </div>
              <div className="space-y-1.5">
                <label htmlFor="particles-mode" className="block text-xs text-[#C8C0DF]">
                  Particles Density
                </label>
                <select
                  id="particles-mode"
                  value={settings.particles}
                  onChange={(e) =>
                    onUpdate({
                      particles: e.target.value as PreviewSettings['particles'],
                    })
                  }
                  className="w-full px-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-white"
                >
                  <option value="All">All</option>
                  <option value="Decreased">Decreased</option>
                  <option value="Minimal">Minimal</option>
                </select>
              </div>
              <ToggleRow
                label="UI Animations"
                hint="Smooth slide and glow transitions across panels"
                checked={settings.animations}
                onChange={(v) => onUpdate({ animations: v })}
              />
            </>
          )}

          {activeTab === 'Graphics' && (
            <>
              <h3 className="font-display text-base font-semibold text-white">
                HUD Customization & Scale
              </h3>
              <div className="space-y-1.5">
                <div className="flex justify-between text-xs">
                  <label htmlFor="gui-scale" className="text-[#C8C0DF]">
                    Custom GUI Scale
                  </label>
                  <span className="font-mono text-[#38BDF8] tabular-nums">
                    {settings.guiScale.toFixed(1)}x
                  </span>
                </div>
                <input
                  id="gui-scale"
                  type="range"
                  min={0.7}
                  max={1.5}
                  step={0.1}
                  value={settings.guiScale}
                  onChange={(e) =>
                    onUpdate({ guiScale: parseFloat(e.target.value) })
                  }
                  className="w-full accent-[#9D4EDD]"
                />
              </div>
              <ToggleRow
                label="Show Watermark & Coords"
                hint="Displays NIGHTFALL, FPS, Ping, CPS, and XYZ bar"
                checked={settings.showHudWatermark}
                onChange={(v) => onUpdate({ showHudWatermark: v })}
              />
              <ToggleRow
                label="Show Enabled Module List"
                hint="Displays active modules along the right edge"
                checked={settings.showHudModules}
                onChange={(v) => onUpdate({ showHudModules: v })}
              />
              <ToggleRow
                label="Show Keystrokes"
                hint="Displays live WASD and Space key widgets"
                checked={settings.showHudKeystrokes}
                onChange={(v) => onUpdate({ showHudKeystrokes: v })}
              />
            </>
          )}

          {activeTab === 'Controls' && (
            <>
              <h3 className="font-display text-base font-semibold text-white">
                Configurable Shortcuts
              </h3>
              <div className="space-y-3 text-xs">
                <div className="flex items-center justify-between p-3 rounded-lg bg-[#120E21] border border-[#2C1F48]">
                  <span className="text-[#D8D2EC]">ClickGUI</span>
                  <span className="font-mono text-[#38BDF8]">Right Shift</span>
                </div>
                <div className="flex items-center justify-between p-3 rounded-lg bg-[#120E21] border border-[#2C1F48]">
                  <label htmlFor="settings-shortcut-select" className="text-[#D8D2EC]">
                    NIGHTFALL Settings Key
                  </label>
                  <select
                    id="settings-shortcut-select"
                    value={settings.settingsShortcut}
                    onChange={(e) =>
                      onUpdate({ settingsShortcut: e.target.value })
                    }
                    className="px-2.5 py-1 rounded bg-[#0A0912] border border-[#3B2660] text-[#38BDF8] font-mono"
                  >
                    <option value="Asterisk (*)">Asterisk (*)</option>
                    <option value="F8">F8</option>
                    <option value="Right Bracket (])">Right Bracket (])</option>
                    <option value="Backslash (\)">Backslash (\)</option>
                  </select>
                </div>
                <div className="flex items-center justify-between p-3 rounded-lg bg-[#120E21] border border-[#2C1F48]">
                  <span className="text-[#D8D2EC]">Music Player</span>
                  <span className="font-mono text-[#38BDF8]">M</span>
                </div>
              </div>
              <p className="text-xs text-[#9F96B8] leading-relaxed">
                KeybindManager binds both physical numpad multiply and typed * characters (Shift+8) so keyboard layouts work consistently.
              </p>
            </>
          )}

          {activeTab === 'Crosshair' && (
            <>
              <h3 className="font-display text-base font-semibold text-white">
                Crosshair Editor
              </h3>
              <ToggleRow
                label="Enable Custom Crosshair"
                hint="Renders crisp NIGHTFALL vector crosshair over center"
                checked={settings.customCrosshair}
                onChange={(v) => onUpdate({ customCrosshair: v })}
              />
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1.5">
                  <label htmlFor="crosshair-shape" className="block text-xs text-[#C8C0DF]">
                    Shape
                  </label>
                  <select
                    id="crosshair-shape"
                    value={settings.crosshairShape}
                    onChange={(e) =>
                      onUpdate({
                        crosshairShape: e.target.value as PreviewSettings['crosshairShape'],
                      })
                    }
                    className="w-full px-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-white"
                  >
                    <option value="Cross">Cross</option>
                    <option value="Dot">Dot</option>
                    <option value="T-Shape">T-Shape</option>
                  </select>
                </div>
                <div className="space-y-1.5">
                  <label htmlFor="crosshair-color" className="block text-xs text-[#C8C0DF]">
                    Color
                  </label>
                  <select
                    id="crosshair-color"
                    value={settings.crosshairColor}
                    onChange={(e) => onUpdate({ crosshairColor: e.target.value })}
                    className="w-full px-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-white"
                  >
                    <option value="#C77DFF">Neon Purple</option>
                    <option value="#38BDF8">Cyan Accent</option>
                    <option value="#FFFFFF">Pure White</option>
                    <option value="#4ADE80">Emerald</option>
                  </select>
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1">
                  <div className="flex justify-between text-xs">
                    <label htmlFor="crosshair-size" className="text-[#C8C0DF]">Size</label>
                    <span className="font-mono text-[#38BDF8] tabular-nums">{settings.crosshairSize}px</span>
                  </div>
                  <input
                    id="crosshair-size"
                    type="range"
                    min={2}
                    max={12}
                    value={settings.crosshairSize}
                    onChange={(e) => onUpdate({ crosshairSize: Number(e.target.value) })}
                    className="w-full accent-[#9D4EDD]"
                  />
                </div>
                <div className="space-y-1">
                  <div className="flex justify-between text-xs">
                    <label htmlFor="crosshair-gap" className="text-[#C8C0DF]">Gap</label>
                    <span className="font-mono text-[#38BDF8] tabular-nums">{settings.crosshairGap}px</span>
                  </div>
                  <input
                    id="crosshair-gap"
                    type="range"
                    min={0}
                    max={8}
                    value={settings.crosshairGap}
                    onChange={(e) => onUpdate({ crosshairGap: Number(e.target.value) })}
                    className="w-full accent-[#9D4EDD]"
                  />
                </div>
              </div>
            </>
          )}
        </div>

        {/* Right Identity & Live Crosshair Preview */}
        <div className="lg:col-span-4 p-6 bg-[#110D20] flex flex-col items-center justify-center text-center gap-4">
          <NightfallLogo className="w-16 h-16" />
          <div>
            <div className="font-display text-lg font-bold tracking-wider text-white">
              NIGHTFALL
            </div>
            <div className="text-xs text-[#9F96B8] mt-0.5">
              {settings.themeName} · Scale {settings.guiScale.toFixed(1)}x
            </div>
          </div>

          {/* Live Vector Crosshair Reticle Preview */}
          <div
            data-testid="crosshair-preview"
            className="w-24 h-24 rounded-lg border border-[#2C1F48] bg-[#0A0912] flex items-center justify-center relative"
            aria-label={`Crosshair preview ${settings.crosshairShape}`}
          >
            <svg viewBox="0 0 64 64" className="w-14 h-14">
              {settings.crosshairShape === 'Dot' ? (
                <circle
                  cx="32"
                  cy="32"
                  r={Math.max(2, settings.crosshairSize * 0.6)}
                  fill={settings.crosshairColor}
                />
              ) : (
                <g fill={settings.crosshairColor}>
                  <rect
                    x={32 - settings.crosshairGap - settings.crosshairSize * 1.4}
                    y={31}
                    width={settings.crosshairSize * 1.4}
                    height={2}
                  />
                  <rect
                    x={32 + settings.crosshairGap}
                    y={31}
                    width={settings.crosshairSize * 1.4}
                    height={2}
                  />
                  {settings.crosshairShape === 'Cross' && (
                    <rect
                      x={31}
                      y={32 - settings.crosshairGap - settings.crosshairSize * 1.4}
                      width={2}
                      height={settings.crosshairSize * 1.4}
                    />
                  )}
                  <rect
                    x={31}
                    y={32 + settings.crosshairGap}
                    width={2}
                    height={settings.crosshairSize * 1.4}
                  />
                </g>
              )}
            </svg>
          </div>
          <div className="text-[11px] font-mono text-[#9F96B8]">
            {settings.customCrosshair
              ? `${settings.crosshairShape} · ${settings.crosshairSize}px`
              : 'Vanilla Crosshair'}
          </div>
        </div>
      </div>
    </section>
  );
};

interface ToggleRowProps {
  label: string;
  hint: string;
  checked: boolean;
  onChange: (next: boolean) => void;
}

const ToggleRow: React.FC<ToggleRowProps> = ({ label, hint, checked, onChange }) => (
  <div className="flex items-center justify-between gap-4 py-2 border-b border-[#211838]">
    <div>
      <div className="text-sm font-medium text-[#F5F3FF]">{label}</div>
      <div className="text-xs text-[#9F96B8]">{hint}</div>
    </div>
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={label}
      onClick={() => onChange(!checked)}
      className={`relative w-10 h-5 rounded-full transition-colors shrink-0 ${
        checked ? 'bg-[#9D4EDD]' : 'bg-[#251D3B]'
      }`}
    >
      <span
        className={`block w-3.5 h-3.5 rounded-full bg-white transition-transform ${
          checked ? 'translate-x-5.5' : 'translate-x-1'
        }`}
      />
    </button>
  </div>
);
