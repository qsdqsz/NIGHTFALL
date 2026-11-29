package net.nightfall.client.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class OnlineMusicService {
	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(6))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	private static final int[][] PALETTES = {
		{ 0xFF9D4EDD, 0xFF23113A },
		{ 0xFF38BDF8, 0xFF0F2942 },
		{ 0xFFF43F5E, 0xFF3F0D1D },
		{ 0xFFC026D3, 0xFF2D0F42 },
		{ 0xFF10B981, 0xFF063A2C }
	};

	private OnlineMusicService() {}

	public static CompletableFuture<List<MusicTrack>> searchAsync(String query) {
		return CompletableFuture.supplyAsync(() -> search(query));
	}

	public static List<MusicTrack> search(String query) {
		if (query == null || query.isBlank()) return List.of();
		String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);

		CompletableFuture<List<MusicTrack>> deezerFuture = CompletableFuture.supplyAsync(() -> {
			try {
				HttpRequest req = HttpRequest.newBuilder()
					.uri(URI.create("https://api.deezer.com/search?q=" + encoded + "&limit=15"))
					.timeout(Duration.ofSeconds(7))
					.header("User-Agent", "NIGHTFALL-Client/1.0")
					.GET()
					.build();
				HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
				if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
					return parseDeezerJson(resp.body());
				}
			} catch (Exception ignored) {}
			return List.<MusicTrack>of();
		});

		CompletableFuture<List<MusicTrack>> audiusFuture = CompletableFuture.supplyAsync(() -> {
			try {
				HttpRequest req = HttpRequest.newBuilder()
					.uri(URI.create("https://discoveryprovider.audius.co/v1/tracks/search?query=" + encoded + "&app_name=NIGHTFALL"))
					.timeout(Duration.ofSeconds(7))
					.header("User-Agent", "NIGHTFALL-Client/1.0")
					.GET()
					.build();
				HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
				if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
					return parseAudiusJson(resp.body());
				}
			} catch (Exception ignored) {}
			return List.<MusicTrack>of();
		});

		List<MusicTrack> deezer = deezerFuture.join();
		List<MusicTrack> audius = audiusFuture.join();

		List<MusicTrack> combined = new ArrayList<>();
		int max = Math.max(deezer.size(), audius.size());
		for (int i = 0; i < max; i++) {
			if (i < deezer.size()) combined.add(deezer.get(i));
			if (i < audius.size()) combined.add(audius.get(i));
		}
		return combined;
	}

	public static List<MusicTrack> parseDeezerJson(String json) {
		List<MusicTrack> out = new ArrayList<>();
		if (json == null || json.isBlank()) return out;
		try {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			if (!root.has("data") || !root.get("data").isJsonArray()) return out;
			JsonArray arr = root.getAsJsonArray("data");
			int i = 0;
			for (JsonElement el : arr) {
				if (!el.isJsonObject()) continue;
				JsonObject item = el.getAsJsonObject();
				String preview = item.has("preview") && !item.get("preview").isJsonNull() ? item.get("preview").getAsString() : "";
				if (preview.isBlank()) continue;
				String id = "dz_" + (item.has("id") ? item.get("id").getAsString() : String.valueOf(i));
				String title = item.has("title") ? item.get("title").getAsString() : "Unknown Track";
				String artist = "Unknown Artist";
				if (item.has("artist") && item.get("artist").isJsonObject()) {
					JsonObject aObj = item.getAsJsonObject("artist");
					if (aObj.has("name")) artist = aObj.get("name").getAsString();
				}
				String album = "Single";
				if (item.has("album") && item.get("album").isJsonObject()) {
					JsonObject alObj = item.getAsJsonObject("album");
					if (alObj.has("title")) album = alObj.get("title").getAsString();
				}
				int[] pal = PALETTES[i % PALETTES.length];
				out.add(new MusicTrack(
					id,
					title,
					artist,
					album,
					List.of("Online Search"),
					30,
					null,
					true,
					"Streams 30s official MP3 preview directly from Deezer CDN.",
					pal[0],
					pal[1],
					preview,
					"Online Preview (Deezer)"
				));
				i++;
			}
		} catch (Exception ignored) {}
		return out;
	}

	public static List<MusicTrack> parseAudiusJson(String json) {
		List<MusicTrack> out = new ArrayList<>();
		if (json == null || json.isBlank()) return out;
		try {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			if (!root.has("data") || !root.get("data").isJsonArray()) return out;
			JsonArray arr = root.getAsJsonArray("data");
			int i = 0;
			for (JsonElement el : arr) {
				if (!el.isJsonObject()) continue;
				JsonObject item = el.getAsJsonObject();
				String trackId = item.has("id") && !item.get("id").isJsonNull() ? item.get("id").getAsString() : "";
				if (trackId.isBlank()) continue;
				String title = item.has("title") ? item.get("title").getAsString() : "Unknown Track";
				String artist = "Independent Artist";
				if (item.has("user") && item.get("user").isJsonObject()) {
					JsonObject uObj = item.getAsJsonObject("user");
					if (uObj.has("name")) artist = uObj.get("name").getAsString();
				}
				String genre = item.has("genre") && !item.get("genre").isJsonNull() ? item.get("genre").getAsString() : "Audius";
				int dur = item.has("duration") && !item.get("duration").isJsonNull() ? Math.max(15, item.get("duration").getAsInt()) : 180;
				String streamUrl = "https://discoveryprovider.audius.co/v1/tracks/" + trackId + "/stream?app_name=NIGHTFALL";
				int[] pal = PALETTES[(i + 1) % PALETTES.length];
				out.add(new MusicTrack(
					"aud_" + trackId,
					title,
					artist,
					genre,
					List.of("Online Search"),
					dur,
					null,
					true,
					"Streams full-length MP3 track from Audius Public Discovery API.",
					pal[0],
					pal[1],
					streamUrl,
					"Full Stream (Audius)"
				));
				i++;
				if (i >= 15) break;
			}
		} catch (Exception ignored) {}
		return out;
	}
}
