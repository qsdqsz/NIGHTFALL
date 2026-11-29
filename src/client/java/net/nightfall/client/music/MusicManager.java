package net.nightfall.client.music;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.nightfall.NightfallMod;
import net.nightfall.client.NightfallClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class MusicManager {
	public enum RepeatMode { OFF, ALL, ONE }

	public static final List<String> CATEGORIES = List.of(
		"All",
		"Online Search",
		"Favorites",
		"Minecraft Original Soundtrack",
		"C418",
		"Minecraft Volume Alpha",
		"Minecraft Volume Beta",
		"Minecraft music discs",
		"Lena Raine",
		"Aaron Cherof",
		"Minecraft background music"
	);

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final List<MusicTrack> catalog = new ArrayList<>();
	private final List<MusicTrack> onlineResults = new ArrayList<>();
	private final Map<String, MusicTrack> savedOnlineTracks = new LinkedHashMap<>();
	private final Set<String> favorites = new LinkedHashSet<>();
	private final Map<String, List<String>> playlists = new LinkedHashMap<>();
	private final OnlineAudioPlayer onlineAudioPlayer = new OnlineAudioPlayer();

	private MusicTrack currentTrack;
	private SoundInstance activeSoundInstance;
	private boolean playing = false;
	private boolean paused = false;
	private boolean shuffle = false;
	private RepeatMode repeatMode = RepeatMode.ALL;
	private long playStartedMs = 0L;
	private long elapsedBeforePauseMs = 0L;
	private final Random random = new Random();

	private volatile boolean onlineSearching = false;
	private volatile String onlineStatus = "Type a song (e.g. 'undress rehearsal phonk') and press Enter";
	private volatile String lastOnlineQuery = "";

	public MusicManager() {
		buildCatalog();
		playlists.put("Chill Building", new ArrayList<>(List.of("c418_sweden", "c418_mice_on_venus", "c418_wet_hands", "lena_infinite_amethyst")));
		playlists.put("Nether & Boss", new ArrayList<>(List.of("disc_pigstep", "lena_rubedo", "c418_boss")));
		playlists.put("Discs Collection", new ArrayList<>(List.of("disc_cat", "disc_blocks", "disc_stal", "disc_wait", "disc_otherside", "disc_creator")));
		if (!catalog.isEmpty()) {
			currentTrack = catalog.get(0);
		}
		loadMusicState();
	}

	private void buildCatalog() {
		// Minecraft Volume Alpha (C418) - Plays via vanilla MUSIC_GAME / MUSIC_CREATIVE / MUSIC_MENU pools
		addOst("c418_minecraft", "Minecraft", "C418", "Minecraft Volume Alpha", 254, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_sweden", "Sweden", "C418", "Minecraft Volume Alpha", 215, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_subwoofer_lullaby", "Subwoofer Lullaby", "C418", "Minecraft Volume Alpha", 208, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_mice_on_venus", "Mice On Venus", "C418", "Minecraft Volume Alpha", 281, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_wet_hands", "Wet Hands", "C418", "Minecraft Volume Alpha", 90, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_clark", "Clark", "C418", "Minecraft Volume Alpha", 191, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_living_mice", "Living Mice", "C418", "Minecraft Volume Alpha", 177, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_haggstrom", "Haggstrom", "C418", "Minecraft Volume Alpha", 204, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_danny", "Danny", "C418", "Minecraft Volume Alpha", 254, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);
		addOst("c418_dry_hands", "Dry Hands", "C418", "Minecraft Volume Alpha", 68, SoundEvents.MUSIC_GAME,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Alpha", "Minecraft background music"),
			false, "Plays Minecraft Survival Music Pool (SoundEvents.MUSIC_GAME) via local game assets.", 0xFF4ADE80, 0xFF78350F);

		// Minecraft Volume Beta (C418)
		addOst("c418_aria_math", "Aria Math", "C418", "Minecraft Volume Beta", 310, SoundEvents.MUSIC_CREATIVE,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Creative Music Pool (SoundEvents.MUSIC_CREATIVE) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_biome_fest", "Biome Fest", "C418", "Minecraft Volume Beta", 378, SoundEvents.MUSIC_CREATIVE,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Creative Music Pool (SoundEvents.MUSIC_CREATIVE) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_blind_spots", "Blind Spots", "C418", "Minecraft Volume Beta", 332, SoundEvents.MUSIC_CREATIVE,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Creative Music Pool (SoundEvents.MUSIC_CREATIVE) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_dreiton", "Dreiton", "C418", "Minecraft Volume Beta", 497, SoundEvents.MUSIC_CREATIVE,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Creative Music Pool (SoundEvents.MUSIC_CREATIVE) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_haunt_muskie", "Haunt Muskie", "C418", "Minecraft Volume Beta", 361, SoundEvents.MUSIC_CREATIVE,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Creative Music Pool (SoundEvents.MUSIC_CREATIVE) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_taswell", "Taswell", "C418", "Minecraft Volume Beta", 515, SoundEvents.MUSIC_CREATIVE,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Creative Music Pool (SoundEvents.MUSIC_CREATIVE) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_mutation", "Mutation", "C418", "Minecraft Volume Beta", 185, SoundEvents.MUSIC_MENU,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Menu Music Pool (SoundEvents.MUSIC_MENU) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_moog_city_2", "Moog City 2", "C418", "Minecraft Volume Beta", 180, SoundEvents.MUSIC_MENU,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			false, "Plays Minecraft Menu Music Pool (SoundEvents.MUSIC_MENU) via local game assets.", 0xFFA855F7, 0xFF312E81);
		addOst("c418_boss", "Boss (Ender Dragon)", "C418", "Minecraft Volume Beta", 344, SoundEvents.MUSIC_DRAGON,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			true, "Plays exact local SoundEvents.MUSIC_DRAGON track.", 0xFFC026D3, 0xFF1E1B4B);
		addOst("c418_the_end", "The End", "C418", "Minecraft Volume Beta", 904, SoundEvents.MUSIC_END,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			true, "Plays exact local SoundEvents.MUSIC_END track.", 0xFF6366F1, 0xFF0F172A);
		addOst("c418_alpha", "Alpha (Credits)", "C418", "Minecraft Volume Beta", 603, SoundEvents.MUSIC_CREDITS,
			List.of("Minecraft Original Soundtrack", "C418", "Minecraft Volume Beta", "Minecraft background music"),
			true, "Plays exact local SoundEvents.MUSIC_CREDITS track.", 0xFF38BDF8, 0xFF1E1B4B);

		// Lena Raine
		addOst("lena_rubedo", "Rubedo", "Lena Raine", "Nether Update OST", 312, SoundEvents.MUSIC_BIOME_NETHER_WASTES,
			List.of("Minecraft Original Soundtrack", "Lena Raine", "Minecraft background music"),
			false, "Plays Nether Wastes Music Pool (SoundEvents.MUSIC_BIOME_NETHER_WASTES).", 0xFFEF4444, 0xFF450A0A);
		addOst("lena_chrysopoeia", "Chrysopoeia", "Lena Raine", "Nether Update OST", 303, SoundEvents.MUSIC_BIOME_CRIMSON_FOREST,
			List.of("Minecraft Original Soundtrack", "Lena Raine", "Minecraft background music"),
			false, "Plays Crimson Forest Music Pool (SoundEvents.MUSIC_BIOME_CRIMSON_FOREST).", 0xFFDC2626, 0xFF3B0764);
		addOst("lena_so_below", "So Below", "Lena Raine", "Nether Update OST", 319, SoundEvents.MUSIC_BIOME_SOUL_SAND_VALLEY,
			List.of("Minecraft Original Soundtrack", "Lena Raine", "Minecraft background music"),
			false, "Plays Soul Sand Valley / Basalt Deltas Pool (SoundEvents.MUSIC_BIOME_SOUL_SAND_VALLEY).", 0xFF06B6D4, 0xFF1E293B);
		addOst("lena_infinite_amethyst", "Infinite Amethyst", "Lena Raine", "Caves & Cliffs OST", 271, SoundEvents.MUSIC_BIOME_DRIPSTONE_CAVES,
			List.of("Minecraft Original Soundtrack", "Lena Raine", "Minecraft background music"),
			false, "Plays Caves & Cliffs Biome Pool (SoundEvents.MUSIC_BIOME_DRIPSTONE_CAVES).", 0xFFC084FC, 0xFF3B0764);
		addOst("lena_stand_tall", "Stand Tall", "Lena Raine", "Caves & Cliffs OST", 308, SoundEvents.MUSIC_BIOME_JAGGED_PEAKS,
			List.of("Minecraft Original Soundtrack", "Lena Raine", "Minecraft background music"),
			false, "Plays Mountain Peaks Biome Pool (SoundEvents.MUSIC_BIOME_JAGGED_PEAKS).", 0xFF38BDF8, 0xFF1E3A8A);
		addOst("lena_left_to_bloom", "Left to Bloom", "Lena Raine", "Caves & Cliffs OST", 342, SoundEvents.MUSIC_BIOME_MEADOW,
			List.of("Minecraft Original Soundtrack", "Lena Raine", "Minecraft background music"),
			false, "Plays Meadow / Lush Caves Pool (SoundEvents.MUSIC_BIOME_MEADOW).", 0xFF34D399, 0xFF064E3B);
		addOst("lena_ancestry", "Ancestry", "Lena Raine", "The Wild Update OST", 343, SoundEvents.MUSIC_BIOME_DEEP_DARK,
			List.of("Minecraft Original Soundtrack", "Lena Raine", "Minecraft background music"),
			true, "Plays Deep Dark SoundEvent (SoundEvents.MUSIC_BIOME_DEEP_DARK).", 0xFF0EA5E9, 0xFF082F49);

		// Aaron Cherof
		addOst("aaron_a_familiar_room", "A Familiar Room", "Aaron Cherof", "Trails & Tales OST", 241, SoundEvents.MUSIC_BIOME_CHERRY_GROVE,
			List.of("Minecraft Original Soundtrack", "Aaron Cherof", "Minecraft background music"),
			false, "Plays Cherry Grove / Overworld Pool (SoundEvents.MUSIC_BIOME_CHERRY_GROVE).", 0xFFF472B6, 0xFF500724);
		addOst("aaron_bromeliad", "Bromeliad", "Aaron Cherof", "Trails & Tales OST", 312, SoundEvents.MUSIC_BIOME_JUNGLE,
			List.of("Minecraft Original Soundtrack", "Aaron Cherof", "Minecraft background music"),
			false, "Plays Jungle / Forest Pool (SoundEvents.MUSIC_BIOME_JUNGLE).", 0xFF10B981, 0xFF064E3B);
		addOst("aaron_crescent_dunes", "Crescent Dunes", "Aaron Cherof", "Trails & Tales OST", 248, SoundEvents.MUSIC_BIOME_DESERT,
			List.of("Minecraft Original Soundtrack", "Aaron Cherof", "Minecraft background music"),
			false, "Plays Desert / Badlands Pool (SoundEvents.MUSIC_BIOME_DESERT).", 0xFFFBBF24, 0xFF78350F);
		addOst("aaron_echo_in_the_wind", "Echo in the Wind", "Aaron Cherof", "Trails & Tales OST", 296, SoundEvents.MUSIC_BIOME_FLOWER_FOREST,
			List.of("Minecraft Original Soundtrack", "Aaron Cherof", "Minecraft background music"),
			false, "Plays Flower Forest / Blossom Pool (SoundEvents.MUSIC_BIOME_FLOWER_FOREST).", 0xFFE879F9, 0xFF4C1D95);
		addOst("aaron_featherfall", "Featherfall", "Aaron Cherof", "Tricky Trials OST", 344, SoundEvents.MUSIC_BIOME_GROVE,
			List.of("Minecraft Original Soundtrack", "Aaron Cherof", "Minecraft background music"),
			false, "Plays Tricky Trials / Grove Overworld Pool (SoundEvents.MUSIC_BIOME_GROVE).", 0xFF38BDF8, 0xFF1E293B);

		// All Minecraft Music Discs (100% deterministic exact individual tracks!)
		addDisc("disc_13", "13", "C418", 178, SoundEvents.MUSIC_DISC_13, 0xFFFACC15, 0xFF422006);
		addDisc("disc_cat", "cat", "C418", 185, SoundEvents.MUSIC_DISC_CAT, 0xFF4ADE80, 0xFF14532D);
		addDisc("disc_blocks", "blocks", "C418", 345, SoundEvents.MUSIC_DISC_BLOCKS, 0xFFFB923C, 0xFF7C2D12);
		addDisc("disc_chirp", "chirp", "C418", 185, SoundEvents.MUSIC_DISC_CHIRP, 0xFFEF4444, 0xFF7F1D1D);
		addDisc("disc_far", "far", "C418", 174, SoundEvents.MUSIC_DISC_FAR, 0xFF86EFAC, 0xFF14532D);
		addDisc("disc_mall", "mall", "C418", 197, SoundEvents.MUSIC_DISC_MALL, 0xFFA855F7, 0xFF3B0764);
		addDisc("disc_mellohi", "mellohi", "C418", 96, SoundEvents.MUSIC_DISC_MELLOHI, 0xFFC084FC, 0xFF581C87);
		addDisc("disc_stal", "stal", "C418", 150, SoundEvents.MUSIC_DISC_STAL, 0xFF334155, 0xFF0F172A);
		addDisc("disc_strad", "strad", "C418", 188, SoundEvents.MUSIC_DISC_STRAD, 0xFFE2E8F0, 0xFF475569);
		addDisc("disc_ward", "ward", "C418", 251, SoundEvents.MUSIC_DISC_WARD, 0xFF10B981, 0xFF064E3B);
		addDisc("disc_11", "11", "C418", 71, SoundEvents.MUSIC_DISC_11, 0xFF1E293B, 0xFF020617);
		addDisc("disc_wait", "wait", "C418", 238, SoundEvents.MUSIC_DISC_WAIT, 0xFF60A5FA, 0xFF1E3A8A);
		addDisc("disc_pigstep", "Pigstep", "Lena Raine", 148, SoundEvents.MUSIC_DISC_PIGSTEP, 0xFFF43F5E, 0xFF4C0519);
		addDisc("disc_otherside", "otherside", "Lena Raine", 195, SoundEvents.MUSIC_DISC_OTHERSIDE, 0xFF2DD4BF, 0xFF134E4A);
		addDisc("disc_5", "5", "Samuel Aberg", 178, SoundEvents.MUSIC_DISC_5, 0xFF0891B2, 0xFF083344);
		addDisc("disc_relic", "Relic", "Aaron Cherof", 218, SoundEvents.MUSIC_DISC_RELIC, 0xFFD97706, 0xFF451A03);
		addDisc("disc_creator", "Creator", "Lena Raine", 176, SoundEvents.MUSIC_DISC_CREATOR, 0xFF22D3EE, 0xFF7C2D12);
		addDisc("disc_creator_box", "Creator (Music Box)", "Lena Raine", 73, SoundEvents.MUSIC_DISC_CREATOR_MUSIC_BOX, 0xFF38BDF8, 0xFF78350F);
		addDisc("disc_precipice", "Precipice", "Aaron Cherof", 299, SoundEvents.MUSIC_DISC_PRECIPICE, 0xFFFB923C, 0xFF1E293B);
		addDisc("disc_tears", "Tears", "Amos Roddy", 175, SoundEvents.MUSIC_DISC_TEARS, 0xFFF8FAFC, 0xFF64748B);
		addDisc("disc_lava_chicken", "Lava Chicken", "Hyper Potions", 134, SoundEvents.MUSIC_DISC_LAVA_CHICKEN, 0xFFF97316, 0xFF7F1D1D);
		addDisc("disc_bounce", "Bounce", "Minecraft", 160, SoundEvents.MUSIC_DISC_BOUNCE, 0xFFC084FC, 0xFF1E1B4B);
	}

	private void addOst(String id, String title, String artist, String album, int dur, Holder<SoundEvent> sound,
	                    List<String> cats, boolean exact, String note, int c1, int c2) {
		catalog.add(new MusicTrack(id, title, artist, album, cats, dur, sound, exact, note, c1, c2));
	}

	private void addDisc(String id, String title, String artist, int dur, Holder<SoundEvent> sound, int c1, int c2) {
		List<String> cats = new ArrayList<>(List.of("Minecraft Original Soundtrack", "Minecraft music discs"));
		if ("C418".equals(artist)) cats.add("C418");
		if ("Lena Raine".equals(artist)) cats.add("Lena Raine");
		if ("Aaron Cherof".equals(artist)) cats.add("Aaron Cherof");
		catalog.add(new MusicTrack(id, title, artist, "Minecraft Music Discs", cats, dur, sound, true,
			"Exact individual music disc playback via local Minecraft SoundEvents.", c1, c2));
	}

	public void searchOnlineAsync(String query) {
		String trimmed = query == null ? "" : query.trim();
		if (trimmed.isEmpty()) {
			onlineStatus = "Type a song name (e.g. 'undress rehearsal phonk') and press Enter";
			return;
		}
		lastOnlineQuery = trimmed;
		onlineSearching = true;
		onlineStatus = "Searching Audius & Deezer for \"" + trimmed + "\"...";
		OnlineMusicService.searchAsync(trimmed).whenComplete((results, err) -> {
			onlineSearching = false;
			if (err != null) {
				onlineStatus = "Online search failed: " + err.getMessage();
				return;
			}
			synchronized (onlineResults) {
				onlineResults.clear();
				onlineResults.addAll(results);
			}
			onlineStatus = results.isEmpty()
				? "No playable streams found for \"" + trimmed + "\""
				: "Found " + results.size() + " tracks (Full Audius streams + 30s Deezer previews)";
		});
	}

	public List<MusicTrack> getOnlineResults() {
		synchronized (onlineResults) {
			return List.copyOf(onlineResults);
		}
	}

	public boolean isOnlineSearching() { return onlineSearching; }
	public String getOnlineStatus() { return onlineStatus; }
	public String getLastOnlineQuery() { return lastOnlineQuery; }

	public List<MusicTrack> getCatalog() {
		return Collections.unmodifiableList(catalog);
	}

	public List<MusicTrack> search(String query, String category) {
		if ("Online Search".equals(category)) {
			return getOnlineResults();
		}
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		List<MusicTrack> allSources = new ArrayList<>(catalog);
		for (MusicTrack saved : savedOnlineTracks.values()) {
			allSources.add(saved);
		}
		List<MusicTrack> out = new ArrayList<>();
		for (MusicTrack t : allSources) {
			if ("Favorites".equals(category)) {
				if (!favorites.contains(t.id())) continue;
			} else if (category != null && !"All".equals(category)) {
				if (!t.categories().contains(category)) continue;
			} else if (t.isOnline() && !favorites.contains(t.id())) {
				continue; // Keep 'All' focused on Minecraft catalog unless online track was favorited
			}
			if (q.isEmpty()
				|| t.title().toLowerCase(Locale.ROOT).contains(q)
				|| t.artist().toLowerCase(Locale.ROOT).contains(q)
				|| t.album().toLowerCase(Locale.ROOT).contains(q)) {
				out.add(t);
			}
		}
		return out;
	}

	public void play(MusicTrack track) {
		if (track == null) return;
		Minecraft mc = Minecraft.getInstance();
		stopInternal(mc);

		if (NightfallClient.getInstance() != null && NightfallClient.getInstance().getSettingsState().musicPauseGameMusic) {
			mc.getMusicManager().stopPlaying();
		}

		this.currentTrack = track;
		this.elapsedBeforePauseMs = 0L;
		this.playStartedMs = System.currentTimeMillis();
		this.playing = true;
		this.paused = false;

		float vol = NightfallClient.getInstance() != null ? NightfallClient.getInstance().getSettingsState().musicVolume : 0.72f;

		if (track.isOnline()) {
			savedOnlineTracks.put(track.id(), track);
			onlineAudioPlayer.playAsync(track.streamUrl(), vol, () -> mc.execute(() -> handleTrackCompleted(mc)));
		} else if (track.soundEvent() != null) {
			SoundEvent event = track.soundEvent().value();
			mc.getSoundManager().updateCategoryVolume(SoundSource.MUSIC, vol);
			this.activeSoundInstance = SimpleSoundInstance.forMusic(event);
			mc.getSoundManager().play(this.activeSoundInstance);
		}

		if (NightfallClient.getInstance() != null && NightfallClient.getInstance().getSettingsState().musicShowOverlayToast) {
			NightfallClient.getInstance().getNotifications().push("Now Playing", track.artist() + " - " + track.title(), true);
		}
	}

	private void handleTrackCompleted(Minecraft mc) {
		if (!playing || currentTrack == null) return;
		List<MusicTrack> context = currentTrack.isOnline() ? getOnlineResults() : catalog;
		if (context.isEmpty()) context = catalog;
		if (repeatMode == RepeatMode.ONE) {
			play(currentTrack);
		} else if (repeatMode == RepeatMode.ALL || shuffle) {
			next(context);
		} else {
			stop();
		}
	}

	public void togglePlayPause() {
		Minecraft mc = Minecraft.getInstance();
		if (!playing && !paused) {
			if (currentTrack == null && !catalog.isEmpty()) currentTrack = catalog.get(0);
			play(currentTrack);
			return;
		}
		if (currentTrack != null && currentTrack.isOnline()) {
			if (playing) {
				onlineAudioPlayer.pause();
				elapsedBeforePauseMs = onlineAudioPlayer.getElapsedMs();
				playing = false;
				paused = true;
			} else {
				if (onlineAudioPlayer.isPaused()) {
					onlineAudioPlayer.resume();
					playing = true;
					paused = false;
				} else {
					play(currentTrack);
				}
			}
			return;
		}
		if (playing) {
			elapsedBeforePauseMs = getElapsedSeconds() * 1000L;
			stopInternal(mc);
			playing = false;
			paused = true;
		} else {
			play(currentTrack);
		}
	}

	public void stop() {
		stopInternal(Minecraft.getInstance());
		playing = false;
		paused = false;
		elapsedBeforePauseMs = 0L;
	}

	private void stopInternal(Minecraft mc) {
		onlineAudioPlayer.stop();
		if (activeSoundInstance != null) {
			mc.getSoundManager().stop(activeSoundInstance);
			activeSoundInstance = null;
		}
	}

	public void next(List<MusicTrack> contextList) {
		List<MusicTrack> pool = (contextList == null || contextList.isEmpty())
			? (currentTrack != null && currentTrack.isOnline() && !getOnlineResults().isEmpty() ? getOnlineResults() : catalog)
			: contextList;
		if (pool.isEmpty()) return;
		if (shuffle) {
			play(pool.get(random.nextInt(pool.size())));
			return;
		}
		int idx = pool.indexOf(currentTrack);
		int nextIdx = (idx + 1) % pool.size();
		play(pool.get(nextIdx));
	}

	public void previous(List<MusicTrack> contextList) {
		List<MusicTrack> pool = (contextList == null || contextList.isEmpty())
			? (currentTrack != null && currentTrack.isOnline() && !getOnlineResults().isEmpty() ? getOnlineResults() : catalog)
			: contextList;
		if (pool.isEmpty()) return;
		int idx = pool.indexOf(currentTrack);
		int prevIdx = idx <= 0 ? pool.size() - 1 : idx - 1;
		play(pool.get(prevIdx));
	}

	public void tick() {
		if (!playing || currentTrack == null) return;
		if (currentTrack.isOnline()) {
			String err = onlineAudioPlayer.getLastError();
			if (err != null && !onlineAudioPlayer.isPlaying()) {
				onlineStatus = "Playback note: " + err;
			}
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (activeSoundInstance != null && !mc.getSoundManager().isActive(activeSoundInstance) && getElapsedSeconds() >= 2) {
			handleTrackCompleted(mc);
		}
	}

	public int getElapsedSeconds() {
		if (currentTrack == null) return 0;
		if (currentTrack.isOnline()) {
			long ms = playing || paused ? onlineAudioPlayer.getElapsedMs() : 0L;
			return (int) Math.min(currentTrack.durationSeconds(), Math.max(0L, ms / 1000L));
		}
		long ms = playing ? (elapsedBeforePauseMs + (System.currentTimeMillis() - playStartedMs)) : elapsedBeforePauseMs;
		return (int) Math.min(currentTrack.durationSeconds(), Math.max(0L, ms / 1000L));
	}

	public void setVolume(float vol) {
		float clamped = Math.max(0f, Math.min(1f, vol));
		if (NightfallClient.getInstance() != null) {
			NightfallClient.getInstance().getSettingsState().musicVolume = clamped;
		}
		onlineAudioPlayer.setVolume(clamped);
		Minecraft.getInstance().getSoundManager().updateCategoryVolume(SoundSource.MUSIC, clamped);
	}

	public float getVolume() {
		return NightfallClient.getInstance() != null ? NightfallClient.getInstance().getSettingsState().musicVolume : 0.72f;
	}

	public MusicTrack getCurrentTrack() { return currentTrack; }
	public boolean isPlaying() { return playing; }
	public boolean isPaused() { return paused; }
	public boolean isShuffle() { return shuffle; }
	public void toggleShuffle() { shuffle = !shuffle; }
	public RepeatMode getRepeatMode() { return repeatMode; }
	public void cycleRepeatMode() {
		repeatMode = switch (repeatMode) {
			case OFF -> RepeatMode.ALL;
			case ALL -> RepeatMode.ONE;
			case ONE -> RepeatMode.OFF;
		};
	}

	public boolean isFavorite(String id) { return favorites.contains(id); }
	public void toggleFavorite(String id) {
		if (!favorites.add(id)) {
			favorites.remove(id);
		} else if (currentTrack != null && currentTrack.id().equals(id) && currentTrack.isOnline()) {
			savedOnlineTracks.put(id, currentTrack);
		}
		saveMusicState();
	}

	public Map<String, List<String>> getPlaylists() { return playlists; }

	public void addToPlaylist(String playlistName, String trackId) {
		playlists.computeIfAbsent(playlistName, k -> new ArrayList<>());
		List<String> list = playlists.get(playlistName);
		if (!list.contains(trackId)) {
			list.add(trackId);
			saveMusicState();
		}
	}

	public void createPlaylist(String name) {
		if (name != null && !name.isBlank()) {
			playlists.putIfAbsent(name.trim(), new ArrayList<>());
			saveMusicState();
		}
	}

	public List<MusicTrack> getPlaylistTracks(String name) {
		List<String> ids = playlists.getOrDefault(name, List.of());
		List<MusicTrack> out = new ArrayList<>();
		for (String id : ids) {
			MusicTrack found = savedOnlineTracks.get(id);
			if (found == null) {
				for (MusicTrack t : catalog) {
					if (t.id().equals(id)) { found = t; break; }
				}
			}
			if (found != null) out.add(found);
		}
		return out;
	}

	public void saveMusicState() {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null || client.getConfigManager() == null) return;
		Path file = client.getConfigManager().getRootDir().resolve("music.json");
		JsonObject root = new JsonObject();
		JsonArray favArr = new JsonArray();
		favorites.forEach(favArr::add);
		root.add("favorites", favArr);
		JsonObject plObj = new JsonObject();
		for (var entry : playlists.entrySet()) {
			JsonArray arr = new JsonArray();
			entry.getValue().forEach(arr::add);
			plObj.add(entry.getKey(), arr);
		}
		root.add("playlists", plObj);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (IOException e) {
			NightfallMod.LOGGER.warn("Failed saving music.json", e);
		}
	}

	public void loadMusicState() {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null || client.getConfigManager() == null) return;
		Path file = client.getConfigManager().getRootDir().resolve("music.json");
		if (!Files.exists(file)) return;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			if (root.has("favorites") && root.get("favorites").isJsonArray()) {
				favorites.clear();
				for (JsonElement el : root.getAsJsonArray("favorites")) favorites.add(el.getAsString());
			}
			if (root.has("playlists") && root.get("playlists").isJsonObject()) {
				playlists.clear();
				for (var e : root.getAsJsonObject("playlists").entrySet()) {
					List<String> list = new ArrayList<>();
					for (JsonElement el : e.getValue().getAsJsonArray()) list.add(el.getAsString());
					playlists.put(e.getKey(), list);
				}
			}
		} catch (Exception ignored) {}
	}
}
