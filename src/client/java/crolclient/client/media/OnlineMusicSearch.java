package crolclient.client.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Live music search using the free, legal iTunes Search API (no API key required).
 * Returns official track metadata + 30s preview URLs and automatically triggers
 * synchronized lyrics downloading via LyricsManager (lrclib.net).
 */
public final class OnlineMusicSearch {
	public record TrackResult(String artist, String title, String album, long durationMs, String previewUrl) {}

	private static final Path PREVIEW_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/music/previews");
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-MusicSearch");
		t.setDaemon(true);
		return t;
	});
	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(6))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	private static volatile List<TrackResult> results = List.of();
	private static volatile String status = "Idle";

	private OnlineMusicSearch() {
	}

	public static List<TrackResult> results() { return results; }
	public static String status() { return status; }

	public static void search(String query) {
		String q = query == null ? "" : query.trim();
		if (q.isEmpty()) {
			status = "Enter song";
			return;
		}
		status = "Searching...";
		IO.execute(() -> {
			try {
				String url = "https://itunes.apple.com/search?media=music&limit=6&term="
					+ URLEncoder.encode(q, StandardCharsets.UTF_8);
				HttpRequest req = HttpRequest.newBuilder(URI.create(url))
					.timeout(Duration.ofSeconds(8))
					.header("User-Agent", "CrolClient/1.0.0")
					.GET()
					.build();
				HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
				if (resp.statusCode() != 200) {
					status = "HTTP " + resp.statusCode();
					return;
				}
				JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
				JsonArray arr = root.has("results") ? root.getAsJsonArray("results") : new JsonArray();
				List<TrackResult> out = new ArrayList<>();
				for (JsonElement el : arr) {
					JsonObject obj = el.getAsJsonObject();
					String artist = obj.has("artistName") ? obj.get("artistName").getAsString() : "Unknown";
					String title = obj.has("trackName") ? obj.get("trackName").getAsString() : "Unknown";
					String album = obj.has("collectionName") ? obj.get("collectionName").getAsString() : "";
					long dur = obj.has("trackTimeMillis") ? obj.get("trackTimeMillis").getAsLong() : 180_000L;
					String preview = obj.has("previewUrl") ? obj.get("previewUrl").getAsString() : "";
					out.add(new TrackResult(artist, title, album, dur, preview));
				}
				results = out;
				status = out.isEmpty() ? "No results" : "Found " + out.size();
				if (!out.isEmpty()) {
					TrackResult first = out.get(0);
					LyricsManager.fetchFromLrclib(first.artist(), first.title());
				}
			} catch (Throwable e) {
				status = "Offline / error";
			}
		});
	}

	/**
	 * Saves the official track preview audio and automatically downloads synced lyrics.
	 */
	public static void selectAndDownload(TrackResult track) {
		if (track == null) return;
		LyricsManager.fetchFromLrclib(track.artist(), track.title());
		if (track.previewUrl() == null || track.previewUrl().isEmpty()) {
			status = "Lyrics fetched (no preview)";
			return;
		}
		status = "Downloading preview...";
		IO.execute(() -> {
			try {
				Files.createDirectories(PREVIEW_DIR);
				String safe = (track.artist() + "_" + track.title()).toLowerCase().replaceAll("[^a-z0-9_-]+", "_");
				Path out = PREVIEW_DIR.resolve(safe + ".m4a");
				if (!Files.exists(out)) {
					HttpRequest req = HttpRequest.newBuilder(URI.create(track.previewUrl()))
						.timeout(Duration.ofSeconds(10))
						.header("User-Agent", "CrolClient/1.0.0")
						.GET()
						.build();
					HttpResponse<byte[]> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
					if (resp.statusCode() == 200) {
						Files.write(out, resp.body());
					} else {
						status = "Preview HTTP " + resp.statusCode();
						return;
					}
				}
				status = "Saved + Lyrics: " + track.title();
			} catch (Throwable e) {
				status = "Preview error";
			}
		});
	}
}
