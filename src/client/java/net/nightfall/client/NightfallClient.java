package net.nightfall.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.nightfall.NightfallMod;
import net.nightfall.client.config.ConfigManager;
import net.nightfall.client.config.NightfallSettingsState;
import net.nightfall.client.event.EventBus;
import net.nightfall.client.event.HudRenderEvent;
import net.nightfall.client.event.TickEvent;
import net.nightfall.client.gui.NightfallClickGuiScreen;
import net.nightfall.client.hud.HudManager;
import net.nightfall.client.keybind.KeybindManager;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.notify.NotificationManager;
import net.nightfall.client.theme.ThemeManager;

import java.util.concurrent.ConcurrentLinkedDeque;

public class NightfallClient implements ClientModInitializer {
	private static NightfallClient instance;

	private final EventBus eventBus = new EventBus();
	private final ThemeManager themeManager = new ThemeManager();
	private final NotificationManager notifications = new NotificationManager();
	private final KeybindManager keybindManager = new KeybindManager();
	private final ModuleManager moduleManager = new ModuleManager();
	private final HudManager hudManager = new HudManager();
	private final net.nightfall.client.music.MusicManager musicManager = new net.nightfall.client.music.MusicManager();
	private NightfallSettingsState settingsState = new NightfallSettingsState();
	private ConfigManager configManager;

	private final ConcurrentLinkedDeque<Long> leftClicks = new ConcurrentLinkedDeque<>();
	private final ConcurrentLinkedDeque<Long> rightClicks = new ConcurrentLinkedDeque<>();

	@Override
	public void onInitializeClient() {
		instance = this;
		this.configManager = new ConfigManager();
		net.nightfall.client.module.combat.CombatModules.registerAll(moduleManager);
		net.nightfall.client.module.movement.MovementModules.registerAll(moduleManager);
		net.nightfall.client.module.render.RenderModules.registerAll(moduleManager);
		net.nightfall.client.module.player.PlayerModules.registerAll(moduleManager);
		net.nightfall.client.module.world.WorldModules.registerAll(moduleManager);
		net.nightfall.client.module.hud.HudModules.registerAll(moduleManager);
		net.nightfall.client.module.misc.MiscModules.registerAll(moduleManager);
		this.configManager.loadAll();

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			eventBus.post(new TickEvent(TickEvent.Phase.END));
			moduleManager.onTick();
			musicManager.tick();
		});

		HudElementRegistry.addLast(NightfallMod.id("hud_overlay"), (graphics, deltaTracker) -> {
			eventBus.post(new HudRenderEvent(graphics, deltaTracker));
			hudManager.render(graphics);
		});

		NightfallMod.LOGGER.info("NIGHTFALL Client {} initialized on Minecraft 26.3 (RightShift=ClickGUI, *=Settings, M=Music)", NightfallMod.MOD_VERSION);
	}

	public static NightfallClient getInstance() {
		return instance;
	}

	public EventBus getEventBus() {
		return eventBus;
	}

	public ThemeManager getThemeManager() {
		return themeManager;
	}

	public NotificationManager getNotifications() {
		return notifications;
	}

	public KeybindManager getKeybindManager() {
		return keybindManager;
	}

	public ModuleManager getModuleManager() {
		return moduleManager;
	}

	public HudManager getHudManager() {
		return hudManager;
	}

	public NightfallSettingsState getSettingsState() {
		return settingsState;
	}

	public void setSettingsState(NightfallSettingsState settingsState) {
		this.settingsState = settingsState;
	}

	public ConfigManager getConfigManager() {
		return configManager;
	}

	public net.nightfall.client.music.MusicManager getMusicManager() {
		return musicManager;
	}

	public void openClickGui() {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> mc.setScreenAndShow(new NightfallClickGuiScreen()));
	}

	public void openSettingsScreen() {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> mc.setScreenAndShow(new net.nightfall.client.gui.NightfallSettingsScreen()));
	}

	public void openMusicPlayer() {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> mc.setScreenAndShow(new net.nightfall.client.gui.NightfallMusicScreen()));
	}

	public void recordClick(int button) {
		long now = System.currentTimeMillis();
		if (button == 0) leftClicks.addLast(now);
		else if (button == 1) rightClicks.addLast(now);
	}

	public int getLeftCps() {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!leftClicks.isEmpty() && leftClicks.peekFirst() < cutoff) leftClicks.pollFirst();
		return leftClicks.size();
	}

	public int getRightCps() {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!rightClicks.isEmpty() && rightClicks.peekFirst() < cutoff) rightClicks.pollFirst();
		return rightClicks.size();
	}

	public static void logError(String msg, Throwable t) {
		NightfallMod.LOGGER.error(msg, t);
	}
}
