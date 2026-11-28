package net.nightfall;

import com.google.gson.JsonElement;
import net.nightfall.client.config.NightfallSettingsState;
import net.nightfall.client.event.EventBus;
import net.nightfall.client.event.TickEvent;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.*;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.TargetingHelper;
import org.junit.jupiter.api.Test;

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
	void nightfallSettingsStateResetsAndFriendListNormalizes() {
		NightfallSettingsState state = new NightfallSettingsState();
		state.hudEnabled = false;
		state.customCrosshair = true;
		state.musicVolume = 0.25f;
		state.resetToDefaults();
		assertTrue(state.hudEnabled);
		assertFalse(state.customCrosshair);
		assertEquals(0.72f, state.musicVolume, 0.001f);

		TargetingHelper.getFriends().clear();
		TargetingHelper.addFriend("  Notch ");
		assertTrue(TargetingHelper.getFriends().contains("notch"));
		TargetingHelper.removeFriend("NOTCH");
		assertFalse(TargetingHelper.getFriends().contains("notch"));
	}
}
