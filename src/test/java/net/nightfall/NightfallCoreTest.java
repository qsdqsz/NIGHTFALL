package net.nightfall;

import com.google.gson.JsonElement;
import net.nightfall.client.config.NightfallSettingsState;
import net.nightfall.client.event.EventBus;
import net.nightfall.client.event.TickEvent;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.music.MusicTrack;
import net.nightfall.client.music.OnlineMusicService;
import net.nightfall.client.setting.*;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.TargetingHelper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class NightfallCoreTest {
	@Test
	void modMetadataConstantsMatchTargetMinecraft263() {
		assertEquals("nightfall", NightfallMod.MOD_ID);
		assertEquals("NIGHTFALL", NightfallMod.MOD_NAME);
		assertEquals("1.0.0", NightfallMod.MOD_VERSION);
		assertEquals(7, Category.values().length);
		assertEquals(4, ModuleStatus.values().length);
	}

	@Test
	void themeManagerSwitchesPresetsAndBoundsSpeed() {
		ThemeManager tm = new ThemeManager();
		assertEquals("nightfall_midnight", tm.getActiveTheme().id());
		assertEquals(4, tm.getPresets().size());

		tm.setThemeById("obsidian_violet");
		assertEquals("obsidian_violet", tm.getActiveTheme().id());

		tm.setThemeById("Amethyst Cyan");
		assertEquals("amethyst_cyan", tm.getActiveTheme().id());

		tm.setAnimationSpeed(10.0f);
		assertEquals(2.5f, tm.getAnimationSpeed());
		tm.setAnimationSpeed(0.01f);
		assertEquals(0.25f, tm.getAnimationSpeed());
	}

	@Test
	void eventBusPostsAndUnsubscribesCleanly() {
		EventBus bus = new EventBus();
		Object owner = new Object();
		AtomicInteger count = new AtomicInteger(0);

		bus.subscribe(TickEvent.class, owner, e -> count.incrementAndGet());
		bus.post(new TickEvent(TickEvent.Phase.END));
		assertEquals(1, count.get());

		bus.unsubscribeOwner(owner);
		bus.post(new TickEvent(TickEvent.Phase.END));
		assertEquals(1, count.get());
	}

	@Test
	void settingsRoundTripJsonAndValidateBounds() {
		BooleanSetting b = new BooleanSetting("Auto", "Toggle", false);
		NumberSetting n = new NumberSetting("Range", "Reach", 4.2, 1.0, 6.0, 0.1);
		ModeSetting m = new ModeSetting("Mode", "Sort", "Distance", "Distance", "Angle", "Health");
		StringSetting s = new StringSetting("Prefix", "Cmd", ".");
		ColorSetting c = new ColorSetting("Color", "RGBA", 0xFF9D4EDD);

		b.set(true);
		n.set(99.0); // Clamped to max 6.0
		assertEquals(6.0, n.get());
		m.cycle();
		assertEquals("Angle", m.get());
		s.set("!");
		c.set(0xFF38BDF8);

		JsonElement nJson = n.toJson();
		n.set(2.0);
		n.fromJson(nJson);
		assertEquals(6.0, n.get());

		JsonElement mJson = m.toJson();
		m.set("Distance");
		m.fromJson(mJson);
		assertEquals("Angle", m.get());
	}

	@Test
	void nightfallSettingsStateResetsCustomizationAndFriendListNormalizes() {
		NightfallSettingsState state = new NightfallSettingsState();
		state.hudEnabled = false;
		state.customCrosshair = true;
		state.musicVolume = 0.25f;
		state.customAccentColor = 0xFF38BDF8;
		state.panelOpacity = 0.65f;
		state.cornerRadius = 12;
		state.glowIntensity = 1.75f;
		state.rainbowAccent = true;
		state.arrayListStyle = "Glow Box";
		state.watermarkText = "ECLIPSE";

		state.resetToDefaults();
		assertTrue(state.hudEnabled);
		assertFalse(state.customCrosshair);
		assertEquals(0.72f, state.musicVolume, 0.001f);
		assertEquals(0, state.customAccentColor);
		assertEquals(0.94f, state.panelOpacity, 0.001f);
		assertEquals(8, state.cornerRadius);
		assertEquals(1.0f, state.glowIntensity, 0.001f);
		assertFalse(state.rainbowAccent);
		assertEquals("Right Tick", state.arrayListStyle);
		assertEquals("NIGHTFALL", state.watermarkText);

		TargetingHelper.getFriends().clear();
		TargetingHelper.addFriend("  Notch ");
		assertTrue(TargetingHelper.getFriends().contains("notch"));
		TargetingHelper.removeFriend("NOTCH");
		assertFalse(TargetingHelper.getFriends().contains("notch"));
	}

	@Test
	void onlineMusicParsersExtractStreamsAndSkipEmptyPreviews() {
		String deezerJson = """
			{
			  "data": [
			    {
			      "id": 101,
			      "title": "Undress Rehearsal (Phonk)",
			      "preview": "https://cdns-preview-e.dzcdn.net/stream/sample.mp3",
			      "artist": { "name": "VXLTAGE" },
			      "album": { "title": "Nightfall Phonk" }
			    },
			    {
			      "id": 102,
			      "title": "No Preview Track",
			      "preview": "",
			      "artist": { "name": "Nobody" }
			    }
			  ]
			}
			""";
		List<MusicTrack> dz = OnlineMusicService.parseDeezerJson(deezerJson);
		assertEquals(1, dz.size());
		assertTrue(dz.get(0).isOnline());
		assertEquals("VXLTAGE", dz.get(0).artist());
		assertEquals("https://cdns-preview-e.dzcdn.net/stream/sample.mp3", dz.get(0).streamUrl());

		String audiusJson = """
			{
			  "data": [
			    {
			      "id": "trackXYZ",
			      "title": "Midnight Drift Phonk",
			      "genre": "Phonk",
			      "duration": 142,
			      "user": { "name": "Kaito" }
			    }
			  ]
			}
			""";
		List<MusicTrack> aud = OnlineMusicService.parseAudiusJson(audiusJson);
		assertEquals(1, aud.size());
		assertTrue(aud.get(0).isOnline());
		assertEquals(142, aud.get(0).durationSeconds());
		assertEquals("https://discoveryprovider.audius.co/v1/tracks/trackXYZ/stream?app_name=NIGHTFALL", aud.get(0).streamUrl());
	}
}
