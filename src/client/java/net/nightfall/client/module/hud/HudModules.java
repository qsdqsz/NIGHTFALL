package net.nightfall.client.module.hud;

import net.nightfall.client.NightfallClient;
import net.nightfall.client.config.NightfallSettingsState;
import net.nightfall.client.hud.HudManager;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.StringSetting;

public final class HudModules {
	private HudModules() {}

	public static void registerAll(ModuleManager manager) {
		manager.register(new MasterHud());
		manager.register(new ToggleFlagModule("Module List", "Shows enabled NIGHTFALL modules sorted by width.", true,
			(s, v) -> s.showModuleList = v, "arraylist"));
		manager.register(new ToggleFlagModule("FPS", "Shows live client frame rate on the HUD.", true,
			(s, v) -> s.showFps = v, null));
		manager.register(new ToggleFlagModule("CPS", "Shows left/right clicks per second.", true,
			(s, v) -> s.showCps = v, null));
		manager.register(new ToggleFlagModule("Ping", "Shows current server connection latency.", true,
			(s, v) -> s.showPing = v, null));
		manager.register(new ToggleFlagModule("Coordinates", "Shows current XYZ world coordinates.", true,
			(s, v) -> s.showCoords = v, null));
		manager.register(new ToggleFlagModule("Keystrokes", "Shows WASD + Space live key presses.", true,
			(s, v) -> s.showKeystrokes = v, "keystrokes"));
		manager.register(new WidgetToggleModule("Armor HUD", "Displays equipped armor slots and durability.", "armor", false));
		manager.register(new WidgetToggleModule("Potion HUD", "Displays active potion effects and timers.", "potions", false));
		manager.register(new ToggleFlagModule("Target HUD", "Shows health and name for targeted entities.", true,
			(s, v) -> s.showTargetHud = v, "targethud"));
		manager.register(new WidgetToggleModule("Radar", "Displays a rotated minimap radar of nearby entities.", "radar", false));
		manager.register(new ToggleFlagModule("Watermark", "Shows the NIGHTFALL HUD header.", true,
			(s, v) -> s.showWatermark = v, "watermark"));
		manager.register(new WidgetToggleModule("Speedometer", "Displays horizontal movement speed in blocks/sec.", "speedometer", false));
		manager.register(new WidgetToggleModule("Totem Counter", "Counts Totems of Undying across your inventory.", "totems", false));
		manager.register(new WidgetToggleModule("Durability", "Displays held item durability remaining.", "durability", false));
		manager.register(new WidgetToggleModule("Combat Info", "Shows KillAura, CrystalAura, AutoTotem, and Surround states.", "combatinfo", false));
		manager.register(new ClockHud());
		manager.register(new WidgetToggleModule("Biome HUD", "Displays the current world biome name.", "biome", false));
		manager.register(new WidgetToggleModule("Direction HUD", "Displays cardinal direction and yaw angle.", "direction", false));
		manager.register(new WidgetToggleModule("Server Info", "Displays server host and tick rate.", "serverinfo", false));
		manager.register(new ItemCounterHud());
		manager.register(new WelcomeMessageHud());
	}

	@FunctionalInterface
	private interface FlagSetter {
		void set(NightfallSettingsState state, boolean value);
	}

	public static final class MasterHud extends Module {
		public MasterHud() {
			super("HUD", "Master toggle for all NIGHTFALL on-screen HUD widgets.", Category.HUD);
			setDrawn(false);
			forceEnableSilent();
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) c.getSettingsState().hudEnabled = true;
		}

		@Override
		protected void onDisable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) c.getSettingsState().hudEnabled = false;
		}
	}

	private static final class ToggleFlagModule extends Module {
		private final FlagSetter setter;
		private final String widgetId;

		ToggleFlagModule(String name, String desc, boolean defaultOn, FlagSetter setter, String widgetId) {
			super(name, desc, Category.HUD);
			this.setter = setter;
			this.widgetId = widgetId;
			setDrawn(false);
			if (defaultOn) {
				forceEnableSilent();
			}
		}

		@Override
		protected void onEnable() {
			apply(true);
		}

		@Override
		protected void onDisable() {
			apply(false);
		}

		private void apply(boolean on) {
			NightfallClient c = NightfallClient.getInstance();
			if (c == null) return;
			setter.set(c.getSettingsState(), on);
			if (widgetId != null) {
				HudManager.HudWidget w = c.getHudManager().getWidget(widgetId);
				if (w != null) w.visible = on;
			}
		}
	}

	private static final class WidgetToggleModule extends Module {
		private final String widgetId;

		WidgetToggleModule(String name, String desc, String widgetId, boolean defaultOn) {
			super(name, desc, Category.HUD);
			this.widgetId = widgetId;
			setDrawn(false);
			if (defaultOn) apply(true);
		}

		@Override
		protected void onEnable() {
			apply(true);
		}

		@Override
		protected void onDisable() {
			apply(false);
		}

		private void apply(boolean on) {
			NightfallClient c = NightfallClient.getInstance();
			if (c == null) return;
			HudManager.HudWidget w = c.getHudManager().getWidget(widgetId);
			if (w != null) w.visible = on;
		}
	}

	public static final class ClockHud extends Module {
		private final BooleanSetting realWorld = addSetting(new BooleanSetting("Real Time", "Use local OS time instead of in-game ticks", true));

		public ClockHud() {
			super("Clock", "Displays real-world time or Minecraft day-time ticks.", Category.HUD);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			sync();
		}

		@Override
		protected void onDisable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				HudManager.HudWidget w = c.getHudManager().getWidget("clock");
				if (w != null) w.visible = false;
			}
		}

		@Override
		public void onTick() {
			sync();
		}

		private void sync() {
			NightfallClient c = NightfallClient.getInstance();
			if (c == null) return;
			c.getHudManager().setUseRealClock(realWorld.get());
			HudManager.HudWidget w = c.getHudManager().getWidget("clock");
			if (w != null) w.visible = true;
		}
	}

	public static final class ItemCounterHud extends Module {
		private final StringSetting itemQuery = addSetting(new StringSetting("Item ID", "Item substring to count in inventory", "obsidian"));

		public ItemCounterHud() {
			super("Item Counter", "Displays total count of a tracked item across your inventory.", Category.HUD);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			sync();
		}

		@Override
		protected void onDisable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				HudManager.HudWidget w = c.getHudManager().getWidget("itemcounter");
				if (w != null) w.visible = false;
			}
		}

		@Override
		public void onTick() {
			sync();
		}

		private void sync() {
			NightfallClient c = NightfallClient.getInstance();
			if (c == null) return;
			c.getHudManager().setItemCounterQuery(itemQuery.get());
			HudManager.HudWidget w = c.getHudManager().getWidget("itemcounter");
			if (w != null) w.visible = true;
		}
	}

	public static final class WelcomeMessageHud extends Module {
		private final StringSetting message = addSetting(new StringSetting("Message", "Use %s for player name", "Welcome to NIGHTFALL, %s"));

		public WelcomeMessageHud() {
			super("Welcome Message", "Displays a customizable greeting banner on your HUD.", Category.HUD);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			sync();
		}

		@Override
		protected void onDisable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				HudManager.HudWidget w = c.getHudManager().getWidget("welcome");
				if (w != null) w.visible = false;
			}
		}

		@Override
		public void onTick() {
			sync();
		}

		private void sync() {
			NightfallClient c = NightfallClient.getInstance();
			if (c == null) return;
			c.getHudManager().setWelcomeTemplate(message.get());
			HudManager.HudWidget w = c.getHudManager().getWidget("welcome");
			if (w != null) w.visible = true;
		}
	}
}
