package net.nightfall.pathfinder.bot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.nightfall.pathfinder.NightfallPathfinderMod;
import net.nightfall.pathfinder.algo.GridPos;
import net.nightfall.pathfinder.algo.WorldPassability;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class PathfinderConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public String prefix = ".";
	public String altPrefix = "#";
	public boolean allowSprint = true;
	public boolean allowBreak = true;
	public boolean allowParkour = true;
	public boolean renderPath = true;
	public boolean showHud = true;
	public int maxFallDistance = 3;
	public int maxSearchNodes = 10000;

	public final Map<String, GridPos> waypoints = new LinkedHashMap<>();

	private final Path configFile;

	public PathfinderConfig() {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve("nightfall-pathfinder");
		this.configFile = dir.resolve("config.json");
		load();
	}

	public WorldPassability.PathOptions toOptions() {
		return new WorldPassability.PathOptions(
			allowSprint,
			allowBreak,
			allowParkour,
			Math.max(1, Math.min(8, maxFallDistance)),
			Math.max(500, Math.min(30000, maxSearchNodes))
		);
	}

	public String setOption(String key, String rawVal) {
		if (key == null || rawVal == null) return "Usage: .set <option> <value>";
		String k = key.toLowerCase(Locale.ROOT);
		String v = rawVal.trim();
		try {
			switch (k) {
				case "prefix" -> {
					if (v.length() > 3 || v.isEmpty()) return "Prefix must be 1-3 characters.";
					prefix = v;
				}
				case "altprefix" -> {
					if (v.length() > 3 || v.isEmpty()) return "Alt prefix must be 1-3 characters.";
					altPrefix = v;
				}
				case "sprint", "allowsprint" -> allowSprint = parseBool(v);
				case "break", "allowbreak" -> allowBreak = parseBool(v);
				case "parkour", "allowparkour" -> allowParkour = parseBool(v);
				case "render", "renderpath" -> renderPath = parseBool(v);
				case "hud", "showhud" -> showHud = parseBool(v);
				case "maxfall", "maxfalldistance" -> maxFallDistance = Math.max(1, Math.min(8, Integer.parseInt(v)));
				case "maxnodes", "maxsearchnodes" -> maxSearchNodes = Math.max(500, Math.min(30000, Integer.parseInt(v)));
				default -> {
					return "Unknown option '" + key + "'. Available: prefix, altPrefix, sprint, break, parkour, render, hud, maxFall, maxNodes";
				}
			}
			save();
			return "Set " + k + " = " + v;
		} catch (Exception ex) {
			return "Invalid value '" + rawVal + "' for " + key;
		}
	}

	private static boolean parseBool(String v) {
		String l = v.toLowerCase(Locale.ROOT);
		if ("true".equals(l) || "on".equals(l) || "1".equals(l) || "yes".equals(l)) return true;
		if ("false".equals(l) || "off".equals(l) || "0".equals(l) || "no".equals(l)) return false;
		throw new IllegalArgumentException("Not a boolean: " + v);
	}

	public void save() {
		try {
			Files.createDirectories(configFile.getParent());
			JsonObject root = new JsonObject();
			root.addProperty("prefix", prefix);
			root.addProperty("altPrefix", altPrefix);
			root.addProperty("allowSprint", allowSprint);
			root.addProperty("allowBreak", allowBreak);
			root.addProperty("allowParkour", allowParkour);
			root.addProperty("renderPath", renderPath);
			root.addProperty("showHud", showHud);
			root.addProperty("maxFallDistance", maxFallDistance);
			root.addProperty("maxSearchNodes", maxSearchNodes);

			JsonObject wpObj = new JsonObject();
			for (Map.Entry<String, GridPos> entry : waypoints.entrySet()) {
				JsonObject pos = new JsonObject();
				pos.addProperty("x", entry.getValue().x());
				pos.addProperty("y", entry.getValue().y());
				pos.addProperty("z", entry.getValue().z());
				wpObj.add(entry.getKey(), pos);
			}
			root.add("waypoints", wpObj);

			Files.writeString(configFile, GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (Exception e) {
			NightfallPathfinderMod.LOGGER.warn("Failed saving pathfinder config", e);
		}
	}

	public void load() {
		try {
			if (!Files.exists(configFile)) return;
			JsonObject root = GSON.fromJson(Files.readString(configFile, StandardCharsets.UTF_8), JsonObject.class);
			if (root == null) return;
			if (root.has("prefix")) prefix = root.get("prefix").getAsString();
			if (root.has("altPrefix")) altPrefix = root.get("altPrefix").getAsString();
			if (root.has("allowSprint")) allowSprint = root.get("allowSprint").getAsBoolean();
			if (root.has("allowBreak")) allowBreak = root.get("allowBreak").getAsBoolean();
			if (root.has("allowParkour")) allowParkour = root.get("allowParkour").getAsBoolean();
			if (root.has("renderPath")) renderPath = root.get("renderPath").getAsBoolean();
			if (root.has("showHud")) showHud = root.get("showHud").getAsBoolean();
			if (root.has("maxFallDistance")) maxFallDistance = root.get("maxFallDistance").getAsInt();
			if (root.has("maxSearchNodes")) maxSearchNodes = root.get("maxSearchNodes").getAsInt();

			waypoints.clear();
			if (root.has("waypoints") && root.get("waypoints").isJsonObject()) {
				for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("waypoints").entrySet()) {
					if (entry.getValue().isJsonObject()) {
						JsonObject pos = entry.getValue().getAsJsonObject();
						waypoints.put(
							entry.getKey(),
							new GridPos(pos.get("x").getAsInt(), pos.get("y").getAsInt(), pos.get("z").getAsInt())
						);
					}
				}
			}
		} catch (Exception e) {
			NightfallPathfinderMod.LOGGER.warn("Failed loading pathfinder config", e);
		}
	}
}
