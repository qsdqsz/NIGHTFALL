import React, { useMemo, useState } from 'react';
import {
  Heart,
  Music,
  Pause,
  Play,
  Repeat,
  Search,
  Shuffle,
  SkipBack,
  SkipForward,
  Square,
  Volume2,
} from 'lucide-react';
import {
  MUSIC_CATEGORIES,
  MUSIC_CATALOG,
  MusicTrackItem,
  filterMusicTracks,
  formatDuration,
} from '../utils/nightfallData';

interface MusicPlayerPanelProps {
  currentTrack: MusicTrackItem;
  isPlaying: boolean;
  shuffle: boolean;
  repeatMode: 'OFF' | 'ALL' | 'ONE';
  volume: number;
  elapsedSec: number;
  favorites: Set<string>;
  onlineResults: MusicTrackItem[];
  isSearchingOnline: boolean;
  onlineStatus: string;
  onSearchOnline: (query: string) => void;
  onSelectTrack: (track: MusicTrackItem) => void;
  onTogglePlay: () => void;
  onStop: () => void;
  onNext: () => void;
  onPrev: () => void;
  onToggleShuffle: () => void;
  onCycleRepeat: () => void;
  onVolumeChange: (v: number) => void;
  onSeek: (sec: number) => void;
  onToggleFavorite: (id: string) => void;
}

export const MusicPlayerPanel: React.FC<MusicPlayerPanelProps> = ({
  currentTrack,
  isPlaying,
  shuffle,
  repeatMode,
  volume,
  elapsedSec,
  favorites,
  onlineResults,
  isSearchingOnline,
  onlineStatus,
  onSearchOnline,
  onSelectTrack,
  onTogglePlay,
  onStop,
  onNext,
  onPrev,
  onToggleShuffle,
  onCycleRepeat,
  onVolumeChange,
  onSeek,
  onToggleFavorite,
}) => {
  const [category, setCategory] = useState<string>('All');
  const [query, setQuery] = useState<string>('');
  const [playlists, setPlaylists] = useState<Record<string, string[]>>({
    'Chill Building': ['c418_sweden', 'c418_mice_on_venus', 'lena_infinite_amethyst'],
    'Music Discs': ['disc_pigstep', 'disc_otherside', 'disc_creator', 'disc_relic'],
  });
  const [selectedPlaylist, setSelectedPlaylist] = useState<string>('Chill Building');

  const filtered = useMemo(() => {
    if (category === 'Online Search') {
      return onlineResults;
    }
    if (category === 'Favorites') {
      const combined = [...MUSIC_CATALOG, ...onlineResults];
      const seen = new Set<string>();
      const unique = combined.filter((t) => {
        if (seen.has(t.id)) return false;
        seen.add(t.id);
        return true;
      });
      return filterMusicTracks(unique, { category, query, favorites });
    }
    return filterMusicTracks(MUSIC_CATALOG, { category, query, favorites });
  }, [category, query, favorites, onlineResults]);

  const triggerOnlineSearch = (overrideQuery?: string) => {
    const target = (overrideQuery ?? query).trim();
    if (overrideQuery !== undefined) {
      setQuery(overrideQuery);
    }
    setCategory('Online Search');
    onSearchOnline(target);
  };

  const addToSelectedPlaylist = (trackId: string) => {
    setPlaylists((prev) => {
      const list = prev[selectedPlaylist] ?? [];
      if (list.includes(trackId)) return prev;
      return { ...prev, [selectedPlaylist]: [...list, trackId] };
    });
  };

  return (
    <section
      aria-label="NIGHTFALL Music Player Simulator"
      className="rounded-xl border border-[#2C1F48] bg-[#0D0A18] overflow-hidden"
    >
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-4 px-5 py-3.5 border-b border-[#2C1F48] bg-[#120E21]">
        <div className="flex items-center gap-2.5">
          <Music className="w-5 h-5 text-[#C77DFF]" />
          <div>
            <div className="font-display text-sm font-semibold text-white">
              NIGHTFALL Music Player
            </div>
            <div className="text-xs text-[#9F96B8]">
              Shortcut M · Search Minecraft OST locally OR search any online song (Audius + Preview APIs)
            </div>
          </div>
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            triggerOnlineSearch();
          }}
          className="flex items-center gap-2 w-full sm:w-auto"
        >
          <div className="relative flex-1 sm:w-64">
            <label htmlFor="music-search-input" className="sr-only">
              Search Minecraft or online music
            </label>
            <Search className="w-4 h-4 text-[#9F96B8] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              id="music-search-input"
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder={
                category === 'Online Search'
                  ? 'Search any song (e.g. undress rehearsal phonk)...'
                  : 'Search Minecraft or Online Music...'
              }
              className="w-full pl-9 pr-3 py-2 text-xs rounded-lg bg-[#0A0912] border border-[#2C1F48] text-[#F5F3FF] placeholder:text-[#786F94] focus:outline-none focus:border-[#9D4EDD]"
            />
          </div>
          <button
            type="submit"
            disabled={isSearchingOnline}
            className="px-3 py-2 rounded-lg bg-[#9D4EDD] text-white text-xs font-medium hover:bg-[#8A3CD0] disabled:opacity-60 transition-colors whitespace-nowrap shrink-0"
          >
            {isSearchingOnline ? 'Searching...' : 'Search Online'}
          </button>
        </form>
      </div>

      {/* Category Filter Bar */}
      <div className="px-4 py-2.5 border-b border-[#2C1F48] bg-[#100C1D] flex flex-wrap items-center gap-1.5">
        {MUSIC_CATEGORIES.map((cat) => {
          const active = category === cat;
          const label =
            cat === 'Favorites'
              ? `Favorites (${favorites.size})`
              : cat === 'Online Search' && onlineResults.length > 0
              ? `Online Search (${onlineResults.length})`
              : cat;
          return (
            <button
              key={cat}
              type="button"
              onClick={() => setCategory(cat)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                active
                  ? 'bg-[#9D4EDD] text-white'
                  : 'bg-[#17112B] text-[#B8AFD1] hover:bg-[#221A3D] hover:text-white'
              }`}
            >
              {label}
            </button>
          );
        })}
      </div>

      {/* Main Split: Track List + Now Playing */}
      <div className="grid grid-cols-1 lg:grid-cols-12 min-h-[380px]">
        {/* Track List */}
        <div className="lg:col-span-6 border-b lg:border-b-0 lg:border-r border-[#2C1F48] p-3 max-h-[380px] overflow-y-auto space-y-1.5">
          {category === 'Online Search' && onlineStatus && (
            <div className="px-2 py-1 text-[11px] font-mono text-[#38BDF8]">
              {onlineStatus}
            </div>
          )}

          {filtered.length === 0 ? (
            <div className="py-10 text-center space-y-3 px-4">
              {category === 'Online Search' ? (
                <>
                  <p className="text-sm text-[#C8C0DF]">
                    {isSearchingOnline
                      ? 'Searching online music catalogs...'
                      : 'Search for any song, phonk edit, or artist above and press Search Online.'}
                  </p>
                  <div className="flex flex-wrap items-center justify-center gap-2 pt-1">
                    <button
                      type="button"
                      onClick={() => triggerOnlineSearch('undress rehearsal phonk')}
                      className="px-3 py-1.5 text-xs font-medium rounded-lg border border-[#3B2660] bg-[#1A1430] text-[#E9D5FF] hover:bg-[#271E45]"
                    >
                      Try: undress rehearsal phonk
                    </button>
                    <button
                      type="button"
                      onClick={() => triggerOnlineSearch('dark phonk')}
                      className="px-3 py-1.5 text-xs font-medium rounded-lg border border-[#3B2660] bg-[#1A1430] text-[#E9D5FF] hover:bg-[#271E45]"
                    >
                      Try: dark phonk
                    </button>
                  </div>
                </>
              ) : (
                <>
                  <p className="text-sm text-[#9F96B8]">
                    No Minecraft tracks match this category or query.
                  </p>
                  <div className="flex flex-wrap items-center justify-center gap-2">
                    <button
                      type="button"
                      onClick={() => triggerOnlineSearch()}
                      className="px-4 py-2 text-xs font-medium rounded-lg bg-[#9D4EDD] text-white hover:bg-[#8A3CD0]"
                    >
                      Search Online for &ldquo;{query || 'music'}&rdquo;
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setCategory('All');
                        setQuery('');
                      }}
                      className="px-4 py-2 text-xs font-medium rounded-lg bg-[#1A1430] text-white hover:bg-[#271E45]"
                    >
                      Show All Tracks
                    </button>
                  </div>
                </>
              )}
            </div>
          ) : (
            filtered.map((track) => {
              const active = track.id === currentTrack.id;
              const isFav = favorites.has(track.id);
              const isOnline = Boolean(track.streamUrl);
              return (
                <div
                  key={track.id}
                  className={`flex items-center justify-between gap-3 px-3 py-2 rounded-lg border transition-colors ${
                    active
                      ? 'bg-[#1D1536] border-[#9D4EDD]/70'
                      : 'bg-[#120E21]/60 border-[#211838] hover:border-[#3B2660]'
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => onSelectTrack(track)}
                    className="flex-1 text-left min-w-0"
                  >
                    <div className="text-sm font-medium text-white truncate">
                      {isOnline ? '[WEB] ' : ''}
                      {track.artist} - {track.title}
                    </div>
                    <div className="text-xs text-[#9F96B8] truncate tabular-nums">
                      {track.album} · {formatDuration(track.durationSec)} ·{' '}
                      {track.providerLabel ??
                        (track.exactTrack ? 'Exact SoundEvent' : 'OST Pool')}
                    </div>
                  </button>

                  <button
                    type="button"
                    aria-label={
                      isFav
                        ? `Remove ${track.title} from favorites`
                        : `Favorite ${track.title}`
                    }
                    onClick={() => onToggleFavorite(track.id)}
                    className={`p-2 rounded-lg transition-colors shrink-0 ${
                      isFav
                        ? 'text-[#C77DFF] bg-[#9D4EDD]/20'
                        : 'text-[#847BA1] hover:text-white'
                    }`}
                  >
                    <Heart
                      className={`w-4 h-4 ${isFav ? 'fill-current' : ''}`}
                    />
                  </button>
                </div>
              );
            })
          )}
        </div>

        {/* Now Playing Deck */}
        <div className="lg:col-span-6 p-6 bg-[#100C1D]/70 flex flex-col justify-between gap-6">
          <div className="flex flex-col sm:flex-row items-center sm:items-start gap-5">
            {/* Procedural Pixel-Art Inspired Album Artwork */}
            <div
              className="w-28 h-28 rounded-xl border border-[#3B2660] shrink-0 overflow-hidden grid grid-cols-4 grid-rows-4"
              aria-hidden="true"
            >
              {Array.from({ length: 16 }).map((_, idx) => {
                const isGrassTop = idx < 4;
                return (
                  <div
                    key={idx}
                    style={{
                      backgroundColor: isGrassTop
                        ? currentTrack.accentHex
                        : idx % 3 === 0
                        ? '#2A1D48'
                        : '#1A132F',
                    }}
                  />
                );
              })}
            </div>

            <div className="flex-1 text-center sm:text-left space-y-1.5 min-w-0">
              <div className="text-xs text-[#38BDF8] font-medium">
                {isPlaying
                  ? currentTrack.streamUrl
                    ? `Streaming Online (${currentTrack.providerLabel ?? 'Web Audio'})`
                    : 'Playing Local Asset Preview'
                  : 'Ready'}
              </div>
              <h3 className="font-display text-xl font-semibold text-white truncate">
                {currentTrack.title}
              </h3>
              <p className="text-sm text-[#D8D2EC]">
                {currentTrack.artist} · {currentTrack.album}
              </p>
              <p className="text-xs text-[#9F96B8] leading-relaxed pt-1">
                {currentTrack.sourceNote}
              </p>
            </div>
          </div>

          {/* Progress Bar */}
          <div className="space-y-2">
            <div className="flex justify-between text-xs font-mono text-[#A79EC2] tabular-nums">
              <span>{formatDuration(elapsedSec)}</span>
              <span>{formatDuration(currentTrack.durationSec)}</span>
            </div>
            <input
              type="range"
              aria-label="Track progress"
              min={0}
              max={currentTrack.durationSec}
              value={elapsedSec}
              onChange={(e) => onSeek(Number(e.target.value))}
              className="w-full accent-[#9D4EDD] cursor-pointer"
            />
          </div>

          {/* Playback Controls & Volume */}
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-2">
              <button
                type="button"
                aria-label="Toggle Shuffle"
                aria-pressed={shuffle}
                onClick={onToggleShuffle}
                className={`p-2 rounded-lg border transition-colors ${
                  shuffle
                    ? 'border-[#38BDF8] text-[#38BDF8] bg-[#38BDF8]/15'
                    : 'border-[#2C1F48] text-[#9F96B8] hover:text-white'
                }`}
              >
                <Shuffle className="w-4 h-4" />
              </button>
              <button
                type="button"
                aria-label="Previous track"
                onClick={onPrev}
                className="p-2 rounded-lg border border-[#2C1F48] text-[#E9D5FF] hover:bg-[#1A1430]"
              >
                <SkipBack className="w-4 h-4" />
              </button>
              <button
                type="button"
                aria-label={isPlaying ? 'Pause music' : 'Play music'}
                onClick={onTogglePlay}
                className="p-2.5 rounded-lg bg-[#9D4EDD] text-white hover:bg-[#8A3CD0] transition-colors"
              >
                {isPlaying ? (
                  <Pause className="w-4 h-4" />
                ) : (
                  <Play className="w-4 h-4" />
                )}
              </button>
              <button
                type="button"
                aria-label="Stop music"
                onClick={onStop}
                className="p-2 rounded-lg border border-[#2C1F48] text-[#E9D5FF] hover:bg-[#1A1430]"
              >
                <Square className="w-4 h-4" />
              </button>
              <button
                type="button"
                aria-label="Next track"
                onClick={onNext}
                className="p-2 rounded-lg border border-[#2C1F48] text-[#E9D5FF] hover:bg-[#1A1430]"
              >
                <SkipForward className="w-4 h-4" />
              </button>
              <button
                type="button"
                aria-label={`Cycle repeat mode (current ${repeatMode})`}
                onClick={onCycleRepeat}
                className="inline-flex items-center gap-1 px-2.5 py-2 rounded-lg border border-[#2C1F48] text-xs font-mono text-[#38BDF8] hover:bg-[#1A1430]"
              >
                <Repeat className="w-3.5 h-3.5" />
                <span>{repeatMode}</span>
              </button>
            </div>

            <div className="flex items-center gap-2">
              <Volume2 className="w-4 h-4 text-[#9F96B8]" />
              <label htmlFor="music-volume" className="sr-only">
                Volume
              </label>
              <input
                id="music-volume"
                type="range"
                min={0}
                max={100}
                value={volume}
                onChange={(e) => onVolumeChange(Number(e.target.value))}
                className="w-24 accent-[#9D4EDD]"
              />
              <span className="text-xs font-mono text-[#A79EC2] w-8 tabular-nums">
                {volume}%
              </span>
            </div>
          </div>

          {/* Playlist Management Footer */}
          <div className="pt-3 border-t border-[#2C1F48] flex flex-wrap items-center justify-between gap-2 text-xs">
            <div className="flex items-center gap-2">
              <label htmlFor="playlist-select" className="text-[#9F96B8]">
                Playlist:
              </label>
              <select
                id="playlist-select"
                value={selectedPlaylist}
                onChange={(e) => setSelectedPlaylist(e.target.value)}
                className="px-2.5 py-1 rounded bg-[#0A0912] border border-[#2C1F48] text-white"
              >
                {Object.keys(playlists).map((pl) => (
                  <option key={pl} value={pl}>
                    {pl} ({playlists[pl].length})
                  </option>
                ))}
              </select>
            </div>

            <button
              type="button"
              onClick={() => addToSelectedPlaylist(currentTrack.id)}
              className="px-3 py-1.5 rounded-lg bg-[#1A1430] text-[#E9D5FF] hover:bg-[#271E45] transition-colors"
            >
              Add to {selectedPlaylist}
            </button>
          </div>
        </div>
      </div>
    </section>
  );
};
