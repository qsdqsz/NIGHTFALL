import React, { useMemo, useState } from 'react';
import { Search } from 'lucide-react';
import {
  MODULE_CATEGORIES,
  ModuleCategory,
  ModuleStatus,
  NIGHTFALL_MODULES,
  filterModules,
  getStatusCounts,
} from '../utils/nightfallData';

const STATUS_STYLE: Record<ModuleStatus, string> = {
  Implemented: 'text-[#4ADE80]',
  'Server-Dependent': 'text-[#FBBF24]',
  Partial: 'text-[#38BDF8]',
  Unavailable: 'text-[#F87171]',
};

export const ModuleReportSection: React.FC = () => {
  const [category, setCategory] = useState<ModuleCategory | 'All'>('All');
  const [status, setStatus] = useState<ModuleStatus | 'All'>('All');
  const [query, setQuery] = useState('');

  const counts = useMemo(() => getStatusCounts(NIGHTFALL_MODULES), []);

  const rows = useMemo(() => {
    return filterModules(NIGHTFALL_MODULES, { category, status, query });
  }, [category, status, query]);

  const resetFilters = () => {
    setCategory('All');
    setStatus('All');
    setQuery('');
  };

  return (
    <section id="report" className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
        <div className="space-y-2 max-w-2xl">
          <h2 className="font-display text-2xl sm:text-3xl font-semibold text-white">
            Module Implementation Report
          </h2>
          <p className="text-sm text-[#A79EC2] leading-relaxed">
            Every implemented feature across all 7 categories, separating complete client modules from server-dependent mechanics, partial handlers, and unavailable native integrations.
          </p>
        </div>

        {/* Summary Counts Table */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
          <div className="rounded-lg border border-[#2C1F48] bg-[#120E21] px-3.5 py-2.5">
            <div className="text-[#9F96B8]">Implemented</div>
            <div className="font-mono text-lg font-semibold text-[#4ADE80] tabular-nums">
              {counts.Implemented}
            </div>
          </div>
          <div className="rounded-lg border border-[#2C1F48] bg-[#120E21] px-3.5 py-2.5">
            <div className="text-[#9F96B8]">Server-Dependent</div>
            <div className="font-mono text-lg font-semibold text-[#FBBF24] tabular-nums">
              {counts['Server-Dependent']}
            </div>
          </div>
          <div className="rounded-lg border border-[#2C1F48] bg-[#120E21] px-3.5 py-2.5">
            <div className="text-[#9F96B8]">Partial</div>
            <div className="font-mono text-lg font-semibold text-[#38BDF8] tabular-nums">
              {counts.Partial}
            </div>
          </div>
          <div className="rounded-lg border border-[#2C1F48] bg-[#120E21] px-3.5 py-2.5">
            <div className="text-[#9F96B8]">Unavailable</div>
            <div className="font-mono text-lg font-semibold text-[#F87171] tabular-nums">
              {counts.Unavailable}
            </div>
          </div>
        </div>
      </div>

      {/* Filters */}
      <div className="rounded-xl border border-[#2C1F48] bg-[#120E21] p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-1.5">
          {(['All', ...MODULE_CATEGORIES] as const).map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setCategory(cat)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                category === cat
                  ? 'bg-[#9D4EDD] text-white'
                  : 'bg-[#0A0912] text-[#B8AFD1] hover:text-white border border-[#2C1F48]'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="flex items-center gap-2">
            <label htmlFor="report-status-filter" className="text-xs text-[#9F96B8]">
              Status
            </label>
            <select
              id="report-status-filter"
              value={status}
              onChange={(e) =>
                setStatus(e.target.value as ModuleStatus | 'All')
              }
              className="px-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-white"
            >
              <option value="All">All Statuses</option>
              <option value="Implemented">Implemented</option>
              <option value="Server-Dependent">Server-Dependent</option>
              <option value="Partial">Partial</option>
              <option value="Unavailable">Unavailable</option>
            </select>
          </div>

          <div className="relative w-full sm:w-64">
            <label htmlFor="report-search" className="sr-only">
              Filter modules in report
            </label>
            <Search className="w-4 h-4 text-[#9F96B8] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              id="report-search"
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Filter by module or note..."
              className="w-full pl-9 pr-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-white placeholder:text-[#786F94] focus:outline-none focus:border-[#9D4EDD]"
            />
          </div>
        </div>
      </div>

      {/* Data Table */}
      <div className="rounded-xl border border-[#2C1F48] bg-[#0D0A18] overflow-hidden">
        {rows.length === 0 ? (
          <div className="py-12 px-4 text-center space-y-3">
            <p className="text-sm text-[#9F96B8]">
              No modules match the active filters.
            </p>
            <button
              type="button"
              onClick={resetFilters}
              className="px-4 py-2 text-xs font-medium rounded-lg bg-[#9D4EDD] text-white hover:bg-[#8A3CD0]"
            >
              Reset Filters
            </button>
          </div>
        ) : (
          <div className="overflow-x-auto max-h-[520px] overflow-y-auto">
            <table className="w-full text-left border-collapse">
              <thead className="sticky top-0 bg-[#120E21] border-b border-[#2C1F48] text-xs text-[#9F96B8]">
                <tr>
                  <th className="py-3 px-4 font-medium">Module</th>
                  <th className="py-3 px-4 font-medium">Category</th>
                  <th className="py-3 px-4 font-medium">Status</th>
                  <th className="py-3 px-4 font-medium">Behavior & Scope</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1D1533] text-xs">
                {rows.map((mod) => (
                  <tr
                    key={mod.id}
                    className="hover:bg-[#151029] transition-colors"
                  >
                    <td className="py-2.5 px-4 font-medium text-white whitespace-nowrap">
                      {mod.name}
                    </td>
                    <td className="py-2.5 px-4 text-[#B8AFD1] whitespace-nowrap">
                      {mod.category}
                    </td>
                    <td
                      className={`py-2.5 px-4 font-medium whitespace-nowrap ${
                        STATUS_STYLE[mod.status]
                      }`}
                    >
                      {mod.status}
                    </td>
                    <td className="py-2.5 px-4 text-[#A79EC2]">
                      <span className="text-[#E2D9F3]">{mod.description}</span>{' '}
                      <span className="text-[#8E84AD]">— {mod.note}</span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <div className="px-4 py-2.5 border-t border-[#2C1F48] bg-[#120E21] text-xs text-[#9F96B8] flex items-center justify-between tabular-nums">
          <span>
            Showing {rows.length} of {NIGHTFALL_MODULES.length} modules
          </span>
          <span>Target: Minecraft 26.3 · Fabric Loader 0.20.1 · Java 25</span>
        </div>
      </div>
    </section>
  );
};
