import test from 'node:test';
import assert from 'node:assert/strict';
import {
  NIGHTFALL_MODULES,
  MUSIC_CATEGORIES,
  MUSIC_CATALOG,
  filterModules,
  getStatusCounts,
  getCategoryCounts,
  filterMusicTracks,
  formatDuration,
  parseAudiusResponse,
  parseItunesResponse,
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
  assert.ok(MUSIC_CATEGORIES.includes('Online Search'));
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

test('online track parsers extract stream URLs cleanly and skip invalid rows', () => {
  const audius = parseAudiusResponse({
    data: [
      { id: 'abc123', title: 'Undress Rehearsal Phonk', genre: 'Phonk', duration: 155, user: { name: 'Kaito' } },
      { title: 'Missing ID Row' },
    ],
  });
  assert.equal(audius.length, 1);
  assert.equal(audius[0].artist, 'Kaito');
  assert.equal(
    audius[0].streamUrl,
    'https://discoveryprovider.audius.co/v1/tracks/abc123/stream?app_name=NIGHTFALL'
  );

  const itunes = parseItunesResponse({
    results: [
      {
        trackId: 777,
        trackName: 'Undress Rehearsal (Hardtekk)',
        artistName: 'VXLTAGE',
        collectionName: 'Phonk EP',
        previewUrl: 'https://audio-ssl.itunes.apple.com/sample.m4a',
      },
      { trackId: 888, trackName: 'No Preview' },
    ],
  });
  assert.equal(itunes.length, 1);
  assert.equal(itunes[0].durationSec, 30);
  assert.equal(itunes[0].streamUrl, 'https://audio-ssl.itunes.apple.com/sample.m4a');
});

test('formatDuration pads seconds properly', () => {
  assert.equal(formatDuration(188), '3:08');
  assert.equal(formatDuration(5), '0:05');
  assert.equal(formatDuration(-3), '0:00');
});
