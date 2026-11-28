package net.nightfall.client.module.misc;

import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.command.CommandManager;
import net.nightfall.client.event.KeyInputEvent;
import net.nightfall.client.event.PacketEvent;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.KeybindSetting;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.setting.StringSetting;
import net.nightfall.client.util.TargetingHelper;

public final class MiscModules {
	private MiscModules() {}

	public static void registerAll(ModuleManager manager) {
		manager.register(new MusicPlayerModule());
		manager.register(new NotificationsModule());
		manager.register(new ConfigManagerModule());
		manager.register(new Panic());
		manager.register(new Friends());
		manager.register(new Macros());
		manager.register(new AutoGG());
		manager.register(new DiscordRpc());
		MiscModulesPart2.registerAll(manager);
	}

	public static final class MusicPlayerModule extends Module {
		public MusicPlayerModule() {
			super("Music Player", "Opens the in-game NIGHTFALL Music Player interface (shortcut M).", Category.MISC);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			NightfallClient client = NightfallClient.getInstance();
			if (client != null) client.openMusicPlayer();
			forceDisableSilent();
		}
	}

	public static final class NotificationsModule extends Module {
		public NotificationsModule() {
			super("Notifications", "Toggles NIGHTFALL slide-in notification alerts on module events.", Category.MISC);
			setDrawn(false);
			forceEnableSilent();
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				c.getSettingsState().notificationsEnabled = true;
				c.getNotifications().setNotificationsEnabled(true);
			}
		}

		@Override
		protected void onDisable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				c.getSettingsState().notificationsEnabled = false;
				c.getNotifications().setNotificationsEnabled(false);
			}
		}
	}

	public static final class ConfigManagerModule extends Module {
		private final ModeSetting action = addSetting(new ModeSetting("Action", "Save or reload configuration immediately", "Save All", "Save All", "Reload Active"));

		public ConfigManagerModule() {
			super("Config Manager", "Saves or reloads all NIGHTFALL module and HUD JSON configs.", Category.MISC);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null && c.getConfigManager() != null) {
				if ("Reload Active".equals(action.get())) {
					c.getConfigManager().loadAll();
				} else {
					c.getConfigManager().saveAll();
				}
			}
			forceDisableSilent();
		}
	}

	public static final class Panic extends Module {
		private final BooleanSetting stopMusic = addSetting(new BooleanSetting("Stop Music", "Stop active music playback during panic", false));

		public Panic() {
			super("Panic", "Instantly disables all active gameplay modules and restores vanilla client state.", Category.MISC);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				for (Module m : c.getModuleManager().getModules()) {
					if (m != this && m.getCategory() != Category.HUD && m.isEnabled()) {
						m.forceDisableSilent();
					}
				}
				if (stopMusic.get()) {
					c.getMusicManager().stop();
				}
				c.getNotifications().push("Panic", "All combat/world/render modules disabled", false);
			}
			forceDisableSilent();
		}
	}

	public static final class Friends extends Module {
		private final StringSetting friendsCsv = addSetting(new StringSetting("Friends CSV", "Comma-separated friend usernames", ""));

		public Friends() {
			super("Friends", "Protects listed players from KillAura, AimAssist, and Target modules.", Category.MISC);
			forceEnableSilent();
		}

		@Override
		public void onTick() {
			String raw = friendsCsv.get();
			if (raw != null && !raw.isBlank()) {
				for (String name : raw.split(",")) {
					TargetingHelper.addFriend(name);
				}
			}
		}

		@Override
		public String getHudTag() {
			return String.valueOf(TargetingHelper.getFriends().size());
		}
	}

	public static final class Macros extends Module {
		private final KeybindSetting macroKey = addSetting(new KeybindSetting("Macro Key", "Key to execute the chat macro", 0));
		private final StringSetting commandText = addSetting(new StringSetting("Command", "Message or command to send (e.g. /home)", "/spawn"));

		public Macros() {
			super("Macros", "Sends a configurable command or chat message when its macro key is pressed.", Category.MISC);
		}

		@Override
		protected void onEnable() {
			NightfallClient.getInstance().getEventBus().subscribe(KeyInputEvent.class, this, e -> {
				if (e.getAction() == 1 && macroKey.get() > 0 && e.getKeyCode() == macroKey.get()) {
					if (mc.gui.screen() == null && mc.getConnection() != null) {
						String txt = commandText.get().trim();
						if (txt.startsWith("/")) mc.getConnection().sendCommand(txt.substring(1));
						else if (!txt.isEmpty()) mc.getConnection().sendChat(txt);
					}
				}
			});
		}
	}

	public static final class AutoGG extends Module {
		private final StringSetting message = addSetting(new StringSetting("GG Text", "Message sent on round victory", "gg"));
		private final NumberSetting cooldownSec = addSetting(new NumberSetting("Cooldown (s)", "Seconds between Auto GG sends", 8, 2, 30, 1));
		private long lastSentAt = 0L;

		public AutoGG() {
			super("Auto GG", "Automatically says GG when match victory chat messages are detected.", Category.MISC);
		}

		@Override
		protected void onEnable() {
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, e -> {
				if (e.getDirection() != PacketEvent.Direction.RECEIVE) return;
				String text = null;
				if (e.getPacket() instanceof ClientboundSystemChatPacket sys) {
					text = sys.content().getString();
				} else if (e.getPacket() instanceof ClientboundPlayerChatPacket pchat) {
					text = pchat.unsignedContent().map(c -> c.getString()).orElse(pchat.body().content());
				}
				if (text == null) return;
				String low = text.toLowerCase();
				if (low.contains("victory") || low.contains("game over") || low.contains("1st place") || low.contains("you won")) {
					long now = System.currentTimeMillis();
					if (now - lastSentAt >= cooldownSec.get().longValue() * 1000L && mc.getConnection() != null) {
						lastSentAt = now;
						mc.execute(() -> {
							if (mc.getConnection() != null) mc.getConnection().sendChat(message.get());
						});
					}
				}
			});
		}
	}

	public static final class DiscordRpc extends Module {
		public DiscordRpc() {
			super(
				"Discord RPC",
				"Publishes active NIGHTFALL client status to Discord Rich Presence.",
				Category.MISC,
				ModuleStatus.UNAVAILABLE,
				"Unavailable: native Discord GameSDK / IPC library is not bundled in this Fabric JAR."
			);
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				c.getNotifications().push("Discord RPC", "Unavailable: native Discord IPC not bundled", false);
			}
			forceDisableSilent();
		}
	}
}
