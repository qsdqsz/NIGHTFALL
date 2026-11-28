import test from 'node:test';
import assert from 'node:assert/strict';
import {
  NIGHTFALL_MODULES,
  MUSIC_CATALOG,
  filterModules,
  getStatusCounts,
  getCategoryCounts,
  filterMusicTracks,
  formatDuration,
} from './nightfallData';

test('NIGHTFALL_MODULES contains all 156 modules with exact category counts', () => {
  assert.equal(NIGHTFALL_MODULES.length, 156);
  const cats = getCategoryCounts(NIGHTFALL_MODULES);
  assert.equal(cats.Combat, 27);
  assert.equal(cats.Movement, 27);
  assert.equal(cats.Render, 26);
  assert.equal(cats.Player, 22);
  assert.equal(cats.World, 16);
  assert.equal(cats.HUD, 22);
  assert.equal(cats.Misc, 16);
});

test('status breakdown sums accurately to 156', () => {
  const statuses = getStatusCounts(NIGHTFALL_MODULES);
  assert.equal(statuses.Implemented, 113);
  assert.equal(statuses['Server-Dependent'], 31);
  assert.equal(statuses.Partial, 10);
  assert.equal(statuses.Unavailable, 2);
});

test('filterModules filters by category, status, and search query', () => {
  const unavailable = filterModules(NIGHTFALL_MODULES, { status: 'Unavailable' });
  assert.deepEqual(
    unavailable.map((m) => m.name),
    ['Discord RPC', 'Chat Translator']
  );

  const worldAuto = filterModules(NIGHTFALL_MODULES, { category: 'World', query: 'auto' });
  assert.equal(worldAuto.length, 4);
  assert.ok(worldAuto.some((m) => m.name === 'Auto Build'));
  assert.ok(worldAuto.some((m) => m.name === 'Auto Farm'));
  assert.ok(worldAuto.some((m) => m.name === 'Auto Bridge'));
});

test('filterMusicTracks filters Minecraft OST categories, favorites, and search', () => {
  const favs = new Set(['c418_mice_on_venus', 'disc_pigstep']);
  const favResults = filterMusicTracks(MUSIC_CATALOG, {
    category: 'Favorites',
    query: '',
    favorites: favs,
  });
  assert.equal(favResults.length, 2);

  const discSearch = filterMusicTracks(MUSIC_CATALOG, {
    category: 'Minecraft music discs',
    query: 'Lena',
    favorites: favs,
  });
  assert.equal(discSearch.length, 3);
  assert.ok(discSearch.every((t) => t.exactTrack));
});

test('formatDuration pads seconds properly', () => {
  assert.equal(formatDuration(188), '3:08');
  assert.equal(formatDuration(5), '0:05');
  assert.equal(formatDuration(-3), '0:00');
});
