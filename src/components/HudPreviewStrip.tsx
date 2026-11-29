import React from 'react';
import { MusicTrackItem, NightfallModule } from '../utils/nightfallData';
import { PreviewSettings } from './SettingsPanel';

interface HudPreviewStripProps {
  modules: NightfallModule[];
  enabledMap: Record<string, boolean>;
  settings: PreviewSettings;
  currentTrack: MusicTrackItem;
}

export const HudPreviewStrip: React.FC<HudPreviewStripProps> = ({
  modules,
  enabledMap,
  settings,
  currentTrack,
}) => {
  const activeNames = modules
    .filter((m) => enabledMap[m.id] && m.category !== 'HUD')
    .map((m) => m.name)
    .sort((a, b) => b.length - a.length)
    .slice(0, 8);

  const accent = settings.accentColor || '#9D4EDD';
  const radiusStyle = { borderRadius: `${Math.max(0, Math.min(12, settings.cornerRadius))}px` };
  const panelStyle = {
    ...radiusStyle,
    borderColor: `${accent}99`,
    opacity: settings.panelOpacity / 100,
  };

  return (
    <div className="rounded-xl border border-[#2C1F48] bg-[#0B0914] p-4 space-y-3">
      <div className="flex items-center justify-between text-xs text-[#9F96B8]">
        <span>Live In-Game HUD Overlay Preview</span>
        <span>Updates automatically when you toggle modules or customize client looks</span>
      </div>

      <div className="relative rounded-lg border border-[#251B3E] bg-gradient-to-br from-[#12192A] via-[#131129] to-[#0D0A18] p-4 min-h-[210px] overflow-hidden flex flex-col justify-between">
        {/* Top Row: Watermark + Now Playing */}
        <div className="flex flex-wrap items-start justify-between gap-4">
          {settings.showHudWatermark ? (
            <div style={panelStyle} className="border bg-[#120E21]/90 px-3 py-2 text-xs">
              <div className="font-mono font-semibold text-white tabular-nums">
                {settings.watermarkText} · 248 FPS · 19ms · CPS 0/0
              </div>
              <div className="font-mono text-[#38BDF8] mt-0.5 tabular-nums">
                XYZ: 120.5 / 64.0 / -287.3
              </div>
            </div>
          ) : (
            <div />
          )}

          <div style={panelStyle} className="border bg-[#120E21]/90 px-3 py-2 text-xs text-[#E9D5FF]">
            Now Playing: <span className="text-white font-medium">{currentTrack.artist} - {currentTrack.title}</span>
          </div>
        </div>

        {/* Center Crosshair */}
        {settings.customCrosshair && (
          <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
            <svg viewBox="0 0 32 32" className="w-7 h-7">
              {settings.crosshairShape === 'Dot' ? (
                <circle cx="16" cy="16" r="2.2" fill={settings.crosshairColor} />
              ) : (
                <g fill={settings.crosshairColor}>
                  <rect x="6" y="15" width="7" height="2" />
                  <rect x="19" y="15" width="7" height="2" />
                  {settings.crosshairShape === 'Cross' && <rect x="15" y="6" width="2" height="7" />}
                  <rect x="15" y="19" width="2" height="7" />
                </g>
              )}
            </svg>
          </div>
        )}

        {/* Bottom Row: Keystrokes + Target HUD + Enabled Module ArrayList */}
        <div className="flex flex-wrap items-end justify-between gap-4 pt-4">
          <div className="flex flex-wrap items-end gap-3">
            {settings.showHudKeystrokes && (
              <div className="grid grid-cols-3 gap-1 text-[10px] font-mono text-center">
                <div />
                <div
                  style={{ backgroundColor: `${accent}CC` }}
                  className="w-6 h-6 rounded text-white flex items-center justify-center border border-[#38BDF8]/60"
                >
                  W
                </div>
                <div />
                <div className="w-6 h-6 rounded bg-[#1A1430] text-[#D8D2EC] flex items-center justify-center border border-[#2C1F48]">A</div>
                <div className="w-6 h-6 rounded bg-[#1A1430] text-[#D8D2EC] flex items-center justify-center border border-[#2C1F48]">S</div>
                <div className="w-6 h-6 rounded bg-[#1A1430] text-[#D8D2EC] flex items-center justify-center border border-[#2C1F48]">D</div>
              </div>
            )}

            <div style={panelStyle} className="border bg-[#120E21]/90 px-3 py-2 w-40">
              <div className="flex items-center justify-between text-xs">
                <span className="font-medium text-white">Target HUD</span>
                <span className="font-mono text-[#38BDF8] tabular-nums">18.5 HP</span>
              </div>
              <div className="h-1.5 rounded bg-[#1F1633] mt-1.5 overflow-hidden">
                <div className="h-full w-4/5" style={{ backgroundColor: accent }} />
              </div>
            </div>
          </div>

          {settings.showHudModules && (
            <div className="text-right space-y-0.5 font-mono text-xs">
              {activeNames.length === 0 ? (
                <div className="text-[#9F96B8]">No gameplay modules active</div>
              ) : (
                activeNames.map((name) => (
                  <div
                    key={name}
                    style={{
                      borderRight:
                        settings.arrayListStyle === 'Right Tick' || settings.arrayListStyle === 'Glow Box'
                          ? `2px solid ${accent}`
                          : undefined,
                      borderLeft:
                        settings.arrayListStyle === 'Left Tick'
                          ? `2px solid ${accent}`
                          : undefined,
                      borderTop:
                        settings.arrayListStyle === 'Glow Box'
                          ? `1px solid ${accent}66`
                          : undefined,
                      borderBottom:
                        settings.arrayListStyle === 'Glow Box'
                          ? `1px solid ${accent}66`
                          : undefined,
                    }}
                    className="px-2 py-0.5 bg-[#0A0912]/80 text-[#F5F3FF]"
                  >
                    {name}
                  </div>
                ))
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
