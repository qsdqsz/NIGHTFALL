import React, { useMemo, useState } from 'react';
import {
  Crosshair,
  Eye,
  Globe,
  LayoutGrid,
  Move,
  Search,
  Settings2,
  Shield,
  User,
} from 'lucide-react';
import {
  MODULE_CATEGORIES,
  ModuleCategory,
  NightfallModule,
  filterModules,
} from '../utils/nightfallData';
import { NightfallLogo } from './NightfallLogo';

interface ClickGuiPanelProps {
  modules: NightfallModule[];
  enabledMap: Record<string, boolean>;
  rangeMap: Record<string, number>;
  modeMap: Record<string, string>;
  onToggleModule: (id: string) => void;
  onChangeRange: (id: string, value: number) => void;
  onChangeMode: (id: string, mode: string) => void;
  accentColor?: string;
  cornerRadius?: number;
  panelOpacity?: number;
  watermarkText?: string;
}

const CATEGORY_ICON: Record<ModuleCategory, React.ReactNode> = {
  Combat: <Crosshair className="w-4 h-4 shrink-0" />,
  Movement: <Move className="w-4 h-4 shrink-0" />,
  Render: <Eye className="w-4 h-4 shrink-0" />,
  Player: <User className="w-4 h-4 shrink-0" />,
  World: <Globe className="w-4 h-4 shrink-0" />,
  HUD: <LayoutGrid className="w-4 h-4 shrink-0" />,
  Misc: <Settings2 className="w-4 h-4 shrink-0" />,
};

export const ClickGuiPanel: React.FC<ClickGuiPanelProps> = ({
  modules,
  enabledMap,
  rangeMap,
  modeMap,
  onToggleModule,
  onChangeRange,
  onChangeMode,
  accentColor = '#9D4EDD',
  cornerRadius = 12,
  panelOpacity = 100,
  watermarkText = 'NIGHTFALL',
}) => {
  const [selectedCategory, setSelectedCategory] = useState<ModuleCategory>('Combat');
  const [query, setQuery] = useState('');
  const [selectedId, setSelectedId] = useState<string>('combat_killaura');

  const visibleModules = useMemo(() => {
    return filterModules(modules, {
      category: query.trim() ? 'All' : selectedCategory,
      query,
    });
  }, [modules, selectedCategory, query]);

  const activeModule = useMemo(() => {
    return (
      modules.find((m) => m.id === selectedId) ||
      visibleModules[0] ||
      modules[0]
    );
  }, [modules, selectedId, visibleModules]);

  const activeEnabledCount = useMemo(() => {
    return modules.filter((m) => enabledMap[m.id]).length;
  }, [modules, enabledMap]);

  return (
    <section
      aria-label="NIGHTFALL ClickGUI Simulator"
      style={{
        borderRadius: `${Math.max(4, cornerRadius)}px`,
        borderColor: `${accentColor}66`,
        opacity: panelOpacity / 100,
      }}
      className="border bg-[#0D0A18] overflow-hidden"
    >
      {/* Top Window Bar */}
      <div className="flex flex-wrap items-center justify-between gap-4 px-5 py-3.5 border-b border-[#2C1F48] bg-[#120E21]">
        <div className="flex items-center gap-3">
          <NightfallLogo className="w-7 h-7" />
          <div>
            <div className="font-display text-sm font-semibold tracking-wide text-[#F5F3FF]">
              {watermarkText} ClickGUI
            </div>
            <div className="text-xs text-[#9F96B8] tabular-nums">
              Right Shift Shortcut · {activeEnabledCount} of {modules.length} modules active
            </div>
          </div>
        </div>

        <div className="relative w-full sm:w-64">
          <label htmlFor="clickgui-search" className="sr-only">
            Search modules
          </label>
          <Search className="w-4 h-4 text-[#9F96B8] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            id="clickgui-search"
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search modules..."
            className="w-full pl-9 pr-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-[#F5F3FF] placeholder:text-[#786F94] focus:outline-none focus:border-[#9D4EDD]"
          />
        </div>
      </div>

      {/* 3-Column ClickGUI Body */}
      <div className="grid grid-cols-1 lg:grid-cols-12 min-h-[430px]">
        {/* Category Rail */}
        <div
          role="tablist"
          aria-label="Module Categories"
          className="lg:col-span-3 border-b lg:border-b-0 lg:border-r border-[#2C1F48] bg-[#100C1D] p-3 flex lg:flex-col gap-1 overflow-x-auto"
        >
          {MODULE_CATEGORIES.map((cat) => {
            const isSelected = selectedCategory === cat && !query.trim();
            const countInCat = modules.filter(
              (m) => m.category === cat && enabledMap[m.id]
            ).length;
            return (
              <button
                key={cat}
                type="button"
                role="tab"
                aria-selected={isSelected}
                onClick={() => {
                  setSelectedCategory(cat);
                  setQuery('');
                  const firstInCat = modules.find((m) => m.category === cat);
                  if (firstInCat) setSelectedId(firstInCat.id);
                }}
                className={`flex items-center justify-between gap-2 px-3 py-2.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                  isSelected
                    ? 'bg-[#9D4EDD]/20 text-white border border-[#9D4EDD]/60'
                    : 'text-[#A79EC2] hover:bg-[#1A1430] hover:text-white border border-transparent'
                }`}
              >
                <span className="flex items-center gap-2">
                  {CATEGORY_ICON[cat]}
                  <span>{cat}</span>
                </span>
                <span className="font-mono text-[11px] text-[#38BDF8] tabular-nums">
                  {countInCat}
                </span>
              </button>
            );
          })}
        </div>

        {/* Module List */}
        <div className="lg:col-span-5 border-b lg:border-b-0 lg:border-r border-[#2C1F48] p-3 max-h-[430px] overflow-y-auto space-y-1.5">
          {visibleModules.length === 0 ? (
            <div className="py-12 text-center space-y-3">
              <p className="text-sm text-[#9F96B8]">
                No modules matched &ldquo;{query}&rdquo;.
              </p>
              <button
                type="button"
                onClick={() => setQuery('')}
                className="px-4 py-2 text-xs font-medium rounded-lg bg-[#1A1430] text-white hover:bg-[#271E45] transition-colors"
              >
                Clear Search
              </button>
            </div>
          ) : (
            visibleModules.map((mod) => {
              const isOn = Boolean(enabledMap[mod.id]);
              const isFocused = activeModule?.id === mod.id;
              return (
                <div
                  key={mod.id}
                  className={`flex items-center justify-between gap-3 px-3 py-2 rounded-lg border transition-colors ${
                    isFocused
                      ? 'bg-[#1A1430] border-[#9D4EDD]/70'
                      : 'bg-[#120E21]/70 border-[#22183A] hover:border-[#3B2660]'
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => setSelectedId(mod.id)}
                    className="flex-1 text-left min-w-0 py-0.5"
                  >
                    <div className="flex items-center gap-2">
                      <span className="text-sm font-medium text-[#F5F3FF] truncate">
                        {mod.name}
                      </span>
                      {mod.status !== 'Implemented' && (
                        <span className="text-[11px] text-[#9F96B8] whitespace-nowrap">
                          · {mod.status}
                        </span>
                      )}
                    </div>
                  </button>
                  <button
                    type="button"
                    role="switch"
                    aria-checked={isOn}
                    aria-label={`Toggle ${mod.name}`}
                    onClick={() => {
                      setSelectedId(mod.id);
                      onToggleModule(mod.id);
                    }}
                    className={`relative w-10 h-5 rounded-full transition-colors shrink-0 ${
                      isOn ? 'bg-[#9D4EDD]' : 'bg-[#251D3B]'
                    }`}
                  >
                    <span
                      className={`block w-3.5 h-3.5 rounded-full bg-white transition-transform ${
                        isOn ? 'translate-x-5.5' : 'translate-x-1'
                      }`}
                    />
                  </button>
                </div>
              );
            })
          )}
        </div>

        {/* Settings Inspector */}
        <div className="lg:col-span-4 p-5 bg-[#100C1D]/60 flex flex-col justify-between gap-5">
          {activeModule ? (
            <div className="space-y-4">
              <div className="space-y-1.5">
                <div className="flex items-center justify-between gap-2">
                  <h3 className="font-display text-lg font-semibold text-white">
                    {activeModule.name}
                  </h3>
                  <span className="text-xs font-mono text-[#38BDF8] tabular-nums">
                    {enabledMap[activeModule.id] ? 'ON' : 'OFF'}
                  </span>
                </div>
                <p className="text-xs text-[#9F96B8]">
                  {activeModule.category} · {activeModule.status}
                </p>
                <p className="text-sm text-[#D8D2EC] leading-relaxed pt-1">
                  {activeModule.description}
                </p>
              </div>

              <div className="pt-3 border-t border-[#2C1F48] space-y-4">
                {activeModule.rangeLabel && (
                  <div className="space-y-1.5">
                    <div className="flex items-center justify-between text-xs">
                      <label
                        htmlFor={`slider-${activeModule.id}`}
                        className="text-[#C8C0DF]"
                      >
                        {activeModule.rangeLabel}
                      </label>
                      <span className="font-mono text-[#38BDF8] tabular-nums">
                        {(
                          rangeMap[activeModule.id] ??
                          activeModule.defaultRange ??
                          1
                        ).toFixed(1)}
                      </span>
                    </div>
                    <input
                      id={`slider-${activeModule.id}`}
                      type="range"
                      min={activeModule.rangeMin ?? 1}
                      max={activeModule.rangeMax ?? 10}
                      step={0.1}
                      value={
                        rangeMap[activeModule.id] ??
                        activeModule.defaultRange ??
                        1
                      }
                      onChange={(e) =>
                        onChangeRange(
                          activeModule.id,
                          parseFloat(e.target.value)
                        )
                      }
                      className="w-full accent-[#9D4EDD] cursor-pointer"
                    />
                  </div>
                )}

                {activeModule.modeOptions && (
                  <div className="space-y-1.5">
                    <label
                      htmlFor={`mode-${activeModule.id}`}
                      className="block text-xs text-[#C8C0DF]"
                    >
                      Target Mode
                    </label>
                    <select
                      id={`mode-${activeModule.id}`}
                      value={
                        modeMap[activeModule.id] ??
                        activeModule.defaultMode ??
                        activeModule.modeOptions[0]
                      }
                      onChange={(e) =>
                        onChangeMode(activeModule.id, e.target.value)
                      }
                      className="w-full px-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-white focus:outline-none focus:border-[#9D4EDD]"
                    >
                      {activeModule.modeOptions.map((opt) => (
                        <option key={opt} value={opt}>
                          {opt}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                <div className="rounded-lg border border-[#261B42] bg-[#0A0912] p-3 text-xs text-[#A79EC2] leading-relaxed">
                  <div className="flex items-center gap-1.5 text-[#C77DFF] font-medium mb-1">
                    <Shield className="w-3.5 h-3.5" />
                    <span>Implementation Note</span>
                  </div>
                  {activeModule.note}
                </div>
              </div>
            </div>
          ) : null}

          <button
            type="button"
            onClick={() => activeModule && onToggleModule(activeModule.id)}
            className={`w-full py-2.5 px-4 rounded-lg text-xs font-semibold transition-colors ${
              activeModule && enabledMap[activeModule.id]
                ? 'bg-[#251D3B] text-[#E2D9F3] hover:bg-[#31264D]'
                : 'bg-[#9D4EDD] text-white hover:bg-[#8A3CD0]'
            }`}
          >
            {activeModule && enabledMap[activeModule.id]
              ? `Disable ${activeModule.name}`
              : `Enable ${activeModule?.name ?? 'Module'}`}
          </button>
        </div>
      </div>
    </section>
  );
};
