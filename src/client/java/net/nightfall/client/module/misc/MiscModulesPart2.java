package net.nightfall.client.module.misc;

import net.minecraft.client.Screenshot;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.command.CommandManager;
import net.nightfall.client.event.PacketEvent;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.setting.StringSetting;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;

public final class MiscModulesPart2 {
	private MiscModulesPart2() {}

	public static void registerAll(ModuleManager manager) {
		manager.register(new ChatCommands());
		manager.register(new CustomFonts());
		manager.register(new ThemeEditor());
		manager.register(new ModuleProfiles());
		manager.register(new PacketLogger());
		manager.register(new AntiSpam());
		manager.register(new ChatTranslator());
		manager.register(new ScreenshotManager());
	}

	public static final class ChatCommands extends Module {
		private final StringSetting prefix = addSetting(new StringSetting("Prefix", "Command prefix in chat", "."));

		public ChatCommands() {
			super("Chat Commands", "Enables client-side .help, .toggle, .bind, .friend, .profile, and .music chat commands.", Category.MISC);
			setDrawn(false);
			forceEnableSilent();
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c == null) return;
			c.getEventBus().subscribe(PacketEvent.class, this, e -> {
				if (e.getDirection() == PacketEvent.Direction.SEND && e.getPacket() instanceof ServerboundChatPacket pkt) {
					if (CommandManager.handleOutgoingChat(pkt.message(), prefix.get())) {
						e.cancel();
					}
				}
			});
		}
	}

	public static final class CustomFonts extends Module {
		private final ModeSetting fontStyle = addSetting(new ModeSetting("Font Style", "HUD/UI typography profile", "Modern Sans", "Modern Sans", "Compact", "Monospace"));

		public CustomFonts() {
			super("Custom Fonts", "Applies clean typography styling options across NIGHTFALL panels.", Category.MISC);
			setDrawn(false);
		}

		@Override
		public void onTick() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				c.getSettingsState().fontStyle = fontStyle.get();
			}
		}
	}

	public static final class ThemeEditor extends Module {
		private final ModeSetting preset = addSetting(new ModeSetting(
			"Theme",
			"Active NIGHTFALL color preset",
			"Nightfall Midnight",
			"Nightfall Midnight",
			"Obsidian Violet",
			"Amethyst Cyan",
			"Eclipse Violet"
		));

		public ThemeEditor() {
			super("Theme Editor", "Switches active purple/black/cyan palette across all NIGHTFALL interfaces.", Category.MISC);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			applyTheme();
		}

		@Override
		public void onTick() {
			applyTheme();
		}

		private void applyTheme() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				c.getThemeManager().setThemeById(preset.get());
				c.getSettingsState().activeThemeId = c.getThemeManager().getActiveTheme().id();
			}
		}
	}

	public static final class ModuleProfiles extends Module {
		private final ModeSetting preset = addSetting(new ModeSetting("Profile", "Target JSON module profile", "default", "default", "pvp", "crystal", "builder"));

		public ModuleProfiles() {
			super("Module Profiles", "Switches or saves named module configuration profiles.", Category.MISC);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null && c.getConfigManager() != null) {
				if (!c.getConfigManager().loadProfile(preset.get())) {
					c.getConfigManager().saveProfile(preset.get());
				}
				c.getNotifications().push("Profile", "Switched to " + preset.get(), true);
			}
			forceDisableSilent();
		}
	}

	public static final class PacketLogger extends Module {
		private final BooleanSetting logSend = addSetting(new BooleanSetting("Outgoing", "Log client-to-server packets", true));
		private final BooleanSetting logReceive = addSetting(new BooleanSetting("Incoming", "Log server-to-client packets", false));
		private int loggedCount = 0;

		public PacketLogger() {
			super("Packet Logger", "Records packet class names to config/nightfall/packet-log.txt.", Category.MISC);
		}

		@Override
		protected void onEnable() {
			loggedCount = 0;
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, e -> {
				if (e.getDirection() == PacketEvent.Direction.SEND && !logSend.get()) return;
				if (e.getDirection() == PacketEvent.Direction.RECEIVE && !logReceive.get()) return;
				loggedCount++;
				try {
					Path logFile = NightfallClient.getInstance().getConfigManager().getRootDir().resolve("packet-log.txt");
					String line = "[" + e.getDirection().name() + "] " + e.getPacket().getClass().getSimpleName() + System.lineSeparator();
					Files.writeString(logFile, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
				} catch (Exception ignored) {}
			});
		}

		@Override
		public String getHudTag() {
			return loggedCount > 0 ? String.valueOf(loggedCount) : "";
		}
	}

	public static final class AntiSpam extends Module {
		private final NumberSetting windowSec = addSetting(new NumberSetting("Window (s)", "Suppress duplicate messages within window", 10, 2, 60, 1));
		private final Map<String, Long> seenMessages = new HashMap<>();

		public AntiSpam() {
			super("Anti Spam", "Filters duplicate incoming chat messages within the configured time window.", Category.MISC);
		}

		@Override
		protected void onDisable() {
			seenMessages.clear();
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
				if (text == null || text.isBlank()) return;
				String key = text.trim().toLowerCase();
				long now = System.currentTimeMillis();
				Long prev = seenMessages.get(key);
				if (prev != null && (now - prev) < windowSec.get().longValue() * 1000L) {
					e.cancel();
				} else {
					seenMessages.put(key, now);
					if (seenMessages.size() > 150) seenMessages.clear();
				}
			});
		}
	}

	public static final class ChatTranslator extends Module {
		public ChatTranslator() {
			super(
				"Chat Translator",
				"Translates incoming multiplayer chat messages into your preferred language.",
				Category.MISC,
				ModuleStatus.UNAVAILABLE,
				"Unavailable: requires an external translation API key and endpoint not bundled in the mod."
			);
		}

		@Override
		protected void onEnable() {
			NightfallClient c = NightfallClient.getInstance();
			if (c != null) {
				c.getNotifications().push("Chat Translator", "Unavailable: external translation API required", false);
			}
			forceDisableSilent();
		}
	}

	public static final class ScreenshotManager extends Module {
		public ScreenshotManager() {
			super("Screenshot Manager", "Captures a PNG screenshot cleanly into your Minecraft screenshots directory.", Category.MISC);
			setDrawn(false);
		}

		@Override
		protected void onEnable() {
			mc.execute(() -> {
				Screenshot.grab(mc, false);
				NightfallClient c = NightfallClient.getInstance();
				if (c != null) {
					int count = 0;
					try {
						Path dir = mc.gameDirectory.toPath().resolve("screenshots");
						if (Files.exists(dir)) {
							try (var s = Files.list(dir)) {
								count = (int) s.filter(p -> p.toString().endsWith(".png")).count();
							}
						}
					} catch (Exception ignored) {}
					c.getNotifications().push("Screenshot Saved", count + " total screenshots", true);
				}
			});
			forceDisableSilent();
		}
	}
}
