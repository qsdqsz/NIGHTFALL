package net.nightfall.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.nightfall.NightfallMod;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.module.Module;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private final Path rootDir;
	private final Path profilesDir;

	public ConfigManager() {
		Path gameConfig = FabricLoader.getInstance().getConfigDir();
		this.rootDir = gameConfig.resolve("nightfall");
		this.profilesDir = rootDir.resolve("profiles");
		ensureDirs();
	}

	private void ensureDirs() {
		try {
			Files.createDirectories(profilesDir);
		} catch (IOException e) {
			NightfallMod.LOGGER.warn("Failed to create NIGHTFALL config directories", e);
		}
	}

	public Path getRootDir() {
		return rootDir;
	}

	public List<String> listProfiles() {
		List<String> names = new ArrayList<>();
		ensureDirs();
		try (var stream = Files.list(profilesDir)) {
			stream.filter(p -> p.toString().endsWith(".json"))
				.forEach(p -> {
					String fn = p.getFileName().toString();
					names.add(fn.substring(0, fn.length() - 5));
				});
		} catch (IOException ignored) {}
		if (!names.contains("default")) {
			names.add(0, "default");
		}
		return names;
	}

	public void saveAll() {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return;
		saveProfile(client.getSettingsState().activeProfile);
		saveClientSettings();
	}

	public void loadAll() {
		loadClientSettings();
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			loadProfile(client.getSettingsState().activeProfile);
		}
	}

	public void saveProfile(String profileName) {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return;
		String clean = sanitizeProfile(profileName);
		ensureDirs();

		JsonObject root = new JsonObject();
		root.addProperty("profile", clean);
		JsonObject modulesJson = new JsonObject();
		for (Module m : client.getModuleManager().getModules()) {
			modulesJson.add(m.getName(), m.toJson());
		}
		root.add("modules", modulesJson);

		Path file = profilesDir.resolve(clean + ".json");
		try {
			Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
			client.getSettingsState().activeProfile = clean;
		} catch (IOException e) {
			NightfallMod.LOGGER.error("Failed saving profile {}", clean, e);
		}
	}

	public boolean loadProfile(String profileName) {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return false;
		String clean = sanitizeProfile(profileName);
		Path file = profilesDir.resolve(clean + ".json");
		if (!Files.exists(file)) {
			client.getSettingsState().activeProfile = clean;
			return false;
		}
		try {
			String raw = Files.readString(file, StandardCharsets.UTF_8);
			JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
			if (root.has("modules") && root.get("modules").isJsonObject()) {
				JsonObject modulesJson = root.getAsJsonObject("modules");
				for (Map.Entry<String, JsonElement> entry : modulesJson.entrySet()) {
					Module m = client.getModuleManager().getByName(entry.getKey());
					if (m != null && entry.getValue().isJsonObject()) {
						m.fromJson(entry.getValue().getAsJsonObject());
					}
				}
			}
			client.getSettingsState().activeProfile = clean;
			return true;
		} catch (Exception e) {
			NightfallMod.LOGGER.error("Failed loading profile {}", clean, e);
			return false;
		}
	}

	public void saveClientSettings() {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return;
		ensureDirs();

		JsonObject root = new JsonObject();
		root.add("settings", GSON.toJsonTree(client.getSettingsState()));
		JsonObject keys = new JsonObject();
		keys.addProperty("clickGuiKey", client.getKeybindManager().getClickGuiKey());
		keys.addProperty("settingsKey", client.getKeybindManager().getSettingsKey());
		keys.addProperty("listenAsteriskChar", client.getKeybindManager().isListenAsteriskChar());
		keys.addProperty("musicPlayerKey", client.getKeybindManager().getMusicPlayerKey());
		root.add("keybinds", keys);

		if (client.getHudManager() != null) {
			root.add("hud", client.getHudManager().toJson());
		}

		try {
			Files.writeString(rootDir.resolve("client-settings.json"), GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (IOException e) {
			NightfallMod.LOGGER.error("Failed saving NIGHTFALL client-settings.json", e);
		}
	}

	public void loadClientSettings() {
		NightfallClient client = NightfallClient.getInstance();
		if (client == null) return;
		Path file = rootDir.resolve("client-settings.json");
		if (!Files.exists(file)) return;
		try {
			String raw = Files.readString(file, StandardCharsets.UTF_8);
			JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
			if (root.has("settings") && root.get("settings").isJsonObject()) {
				NightfallSettingsState loaded = GSON.fromJson(root.get("settings"), NightfallSettingsState.class);
				if (loaded != null) {
					client.setSettingsState(loaded);
					client.getThemeManager().setThemeById(loaded.activeThemeId);
					client.getThemeManager().setGlowEnabled(loaded.purpleGlow);
					client.getThemeManager().setAnimationSpeed(loaded.animationSpeed);
					client.getNotifications().setNotificationsEnabled(loaded.notificationsEnabled);
				}
			}
			if (root.has("keybinds") && root.get("keybinds").isJsonObject()) {
				JsonObject keys = root.getAsJsonObject("keybinds");
				if (keys.has("clickGuiKey")) client.getKeybindManager().setClickGuiKey(keys.get("clickGuiKey").getAsInt());
				if (keys.has("settingsKey")) client.getKeybindManager().setSettingsKey(keys.get("settingsKey").getAsInt());
				if (keys.has("listenAsteriskChar")) client.getKeybindManager().setListenAsteriskChar(keys.get("listenAsteriskChar").getAsBoolean());
				if (keys.has("musicPlayerKey")) client.getKeybindManager().setMusicPlayerKey(keys.get("musicPlayerKey").getAsInt());
			}
			if (root.has("hud") && root.get("hud").isJsonObject() && client.getHudManager() != null) {
				client.getHudManager().fromJson(root.getAsJsonObject("hud"));
			}
		} catch (Exception e) {
			NightfallMod.LOGGER.error("Failed loading NIGHTFALL client-settings.json", e);
		}
	}

	private static String sanitizeProfile(String name) {
		if (name == null || name.isBlank()) return "default";
		return name.trim().replaceAll("[^a-zA-Z0-9_-]", "_").toLowerCase();
	}
}
