package net.nightfall.client.command;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.module.Module;
import net.nightfall.client.music.MusicTrack;
import net.nightfall.client.util.TargetingHelper;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class CommandManager {
	private CommandManager() {}

	public static boolean handleOutgoingChat(String rawMessage, String prefix) {
		if (rawMessage == null || prefix == null || prefix.isEmpty()) return false;
		if (!rawMessage.startsWith(prefix)) return false;

		String body = rawMessage.substring(prefix.length()).trim();
		if (body.isEmpty()) return false;

		String[] parts = body.split("\\s+");
		String cmd = parts[0].toLowerCase(Locale.ROOT);
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return false;

		switch (cmd) {
			case "help" -> {
				printChat("NIGHTFALL Commands: .help, .toggle <mod>, .bind <mod> <key>, .friend <add|remove|list> <name>, .profile <save|load|list> <name>, .music <play|pause|stop|next|search> [q], .panic");
				if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("nightfall_pathfinder")) {
					printChat("Pathfinder Addon: .goto <x y z|x z>, .mine <block>, .follow <target>, .tunnel [len], .farm, .explore, .waypoint, .b help, .stop");
				}
			}
			case "toggle", "t" -> {
				if (parts.length < 2) {
					printChat("Usage: .toggle <module name>");
					return true;
				}
				String query = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
				Module m = findModule(client, query);
				if (m == null) {
					printChat("Module not found: " + query);
				} else {
					m.toggle();
					printChat(m.getName() + " -> " + (m.isEnabled() ? "ON" : "OFF"));
				}
			}
			case "bind" -> {
				if (parts.length < 3) {
					printChat("Usage: .bind <module name> <key|none>");
					return true;
				}
				String keyStr = parts[parts.length - 1].toUpperCase(Locale.ROOT);
				String modName = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length - 1));
				Module m = findModule(client, modName);
				if (m == null) {
					printChat("Module not found: " + modName);
					return true;
				}
				int code = parseKey(keyStr);
				m.setKeyCode(code);
				client.getConfigManager().saveAll();
				printChat("Bound " + m.getName() + " to " + (code == 0 ? "NONE" : keyStr));
			}
			case "friend" -> {
				if (parts.length < 2) {
					printChat("Usage: .friend <add|remove|list> [player]");
					return true;
				}
				String sub = parts[1].toLowerCase(Locale.ROOT);
				if ("list".equals(sub)) {
					printChat("Friends (" + TargetingHelper.getFriends().size() + "): " + String.join(", ", TargetingHelper.getFriends()));
				} else if ("add".equals(sub) && parts.length >= 3) {
					TargetingHelper.addFriend(parts[2]);
					printChat("Added friend: " + parts[2]);
				} else if ("remove".equals(sub) && parts.length >= 3) {
					TargetingHelper.removeFriend(parts[2]);
					printChat("Removed friend: " + parts[2]);
				}
			}
			case "profile" -> {
				if (parts.length < 2) {
					printChat("Usage: .profile <save|load|list> [name]");
					return true;
				}
				String sub = parts[1].toLowerCase(Locale.ROOT);
				if ("list".equals(sub)) {
					printChat("Profiles: " + String.join(", ", client.getConfigManager().listProfiles()));
				} else if ("save".equals(sub) && parts.length >= 3) {
					client.getConfigManager().saveProfile(parts[2]);
					printChat("Saved profile: " + parts[2]);
				} else if ("load".equals(sub) && parts.length >= 3) {
					boolean ok = client.getConfigManager().loadProfile(parts[2]);
					printChat(ok ? "Loaded profile: " + parts[2] : "Profile not found: " + parts[2]);
				}
			}
			case "music" -> {
				if (parts.length < 2) {
					client.openMusicPlayer();
					return true;
				}
				String sub = parts[1].toLowerCase(Locale.ROOT);
				switch (sub) {
					case "play" -> { client.getMusicManager().togglePlayPause(); printChat("Music toggled"); }
					case "pause" -> { client.getMusicManager().togglePlayPause(); printChat("Music paused/resumed"); }
					case "stop" -> { client.getMusicManager().stop(); printChat("Music stopped"); }
					case "next" -> { client.getMusicManager().next(null); printChat("Skipped to next track"); }
					case "search" -> {
						String q = String.join(" ", Arrays.copyOfRange(parts, 2, parts.length));
						List<MusicTrack> hits = client.getMusicManager().search(q, "All");
						if (hits.isEmpty()) {
							printChat("No tracks matching: " + q);
						} else {
							client.getMusicManager().play(hits.get(0));
							printChat("Playing: " + hits.get(0).artist() + " - " + hits.get(0).title());
						}
					}
					default -> client.openMusicPlayer();
				}
			}
			case "panic" -> {
				Module panic = client.getModuleManager().getByName("Panic");
				if (panic != null) panic.toggle();
			}
			default -> printChat("Unknown command '" + cmd + "'. Type .help for commands.");
		}
		return true;
	}

	private static Module findModule(NightfallClient client, String query) {
		Module exact = client.getModuleManager().getByName(query);
		if (exact != null) return exact;
		String clean = query.replace(" ", "").toLowerCase(Locale.ROOT);
		for (Module m : client.getModuleManager().getModules()) {
			if (m.getName().replace(" ", "").toLowerCase(Locale.ROOT).equals(clean)) {
				return m;
			}
		}
		return null;
	}

	private static int parseKey(String name) {
		if ("NONE".equals(name) || "CLEAR".equals(name)) return 0;
		if ("RSHIFT".equals(name)) return InputConstants.KEY_RSHIFT;
		if (name.length() == 1 && name.charAt(0) >= 'A' && name.charAt(0) <= 'Z') {
			return InputConstants.KEY_A + (name.charAt(0) - 'A');
		}
		return 0;
	}

	public static void printChat(String msg) {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> {
			if (mc.player != null) {
				mc.player.sendSystemMessage(Component.literal("[NIGHTFALL] " + msg));
			}
		});
	}
}
