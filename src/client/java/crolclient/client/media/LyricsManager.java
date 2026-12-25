package crolclient.client.media;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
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
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

public final class LyricsManager {
	public record LyricLine(long timeMs, String text) {
	}

	private static final Pattern LRC_TAG = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]");
	private static final Pattern SRT_TIME = Pattern.compile("(\\d{2}):(\\d{2}):(\\d{2})[,.](\\d{3})\\s*-->");

	private static final Path CACHE_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/lyrics_cache");
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Lyrics");
		t.setDaemon(true);
		return t;
	});
	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(6))
		.build();

	private static volatile List<LyricLine> lines = List.of();
	private static volatile String status = "Idle";
	private static volatile String currentArtist = "";
	private static volatile String currentTrack = "";
	private static volatile long durationMs = 180_000L;

	// Manual sync timer for Spotify-on-phone mode
	private static boolean timerRunning;
	private static long timerBaseMs;
	private static long timerStartWallMs;
	private static long offsetMs;

	private LyricsManager() {
	}

	public static String status() { return status; }
	public static String currentArtist() { return currentArtist; }
	public static String currentTrack() { return currentTrack; }
	public static boolean isTimerRunning() { return timerRunning; }
	public static long durationMs() { return Math.max(1L, durationMs); }
	public static List<LyricLine> lines() { return lines; }

	public static void setTrackMeta(String artist, String track) {
		currentArtist = artist == null ? "" : artist.trim();
		currentTrack = track == null ? "" : track.trim();
	}

	public static void playTimer() {
		if (!timerRunning) {
			timerRunning = true;
			timerStartWallMs = System.currentTimeMillis();
		}
	}

	public static void pauseTimer() {
		if (timerRunning) {
			timerBaseMs = positionMs();
			timerRunning = false;
		}
	}

	public static void toggleTimer() {
		if (timerRunning) pauseTimer();
		else playTimer();
	}

	public static void restartTimer() {
		timerBaseMs = 0L;
		offsetMs = 0L;
		timerStartWallMs = System.currentTimeMillis();
		timerRunning = true;
	}

	public static void nudgeOffset(long deltaMs) {
		offsetMs += deltaMs;
	}

	public static long positionMs() {
		long local = LocalAudioPlayer.isPlaying() ? LocalAudioPlayer.positionMs() : (timerRunning ? timerBaseMs + (System.currentTimeMillis() - timerStartWallMs) : timerBaseMs);
		return Math.max(0L, local + offsetMs);
	}

	public static float progress() {
		return Math.max(0f, Math.min(1f, positionMs() / (float) durationMs()));
	}

	public static String currentLine() {
		List<LyricLine> snapshot = lines;
		if (snapshot.isEmpty()) {
			return "";
		}
		long pos = positionMs();
		String found = "";
		for (LyricLine line : snapshot) {
			if (line.timeMs() <= pos) {
				found = line.text();
			} else {
				break;
			}
		}
		return found;
	}

	public static String nextLine() {
		List<LyricLine> snapshot = lines;
		if (snapshot.isEmpty()) {
			return "";
		}
		long pos = positionMs();
		for (LyricLine line : snapshot) {
			if (line.timeMs() > pos) {
				return line.text();
			}
		}
		return "";
	}

	public static void loadLocalLyrics(Path file) {
		IO.execute(() -> {
			try {
				if (file == null || !Files.exists(file)) {
					return;
				}
				String raw = Files.readString(file, StandardCharsets.UTF_8);
				String name = file.getFileName().toString().toLowerCase();
				List<LyricLine> parsed = name.endsWith(".srt") ? parseSrt(raw) : parseLrc(raw);
				lines = parsed;
				status = parsed.isEmpty() ? "Empty lyrics" : "Local (" + parsed.size() + ")";
				if (!parsed.isEmpty()) {
					durationMs = Math.max(durationMs, parsed.get(parsed.size() - 1).timeMs() + 5000L);
				}
			} catch (IOException e) {
				status = "Read error";
			}
		});
	}

	public static void fetchFromLrclib(String artist, String track) {
		setTrackMeta(artist, track);
		if (currentTrack.isEmpty()) {
			status = "Enter track";
			return;
		}
		status = "Searching...";
		String a = currentArtist;
		String t = currentTrack;
		IO.execute(() -> {
			try {
				Files.createDirectories(CACHE_DIR);
				String key = sanitize(a + "_" + t) + ".lrc";
				Path cached = CACHE_DIR.resolve(key);
				if (Files.exists(cached)) {
					List<LyricLine> parsed = parseLrc(Files.readString(cached, StandardCharsets.UTF_8));
					if (!parsed.isEmpty()) {
						lines = parsed;
						durationMs = Math.max(60_000L, parsed.get(parsed.size() - 1).timeMs() + 5000L);
						status = "Cached (" + parsed.size() + ")";
						return;
					}
				}
				String url = "https://lrclib.net/api/get?artist_name="
					+ URLEncoder.encode(a, StandardCharsets.UTF_8)
					+ "&track_name=" + URLEncoder.encode(t, StandardCharsets.UTF_8);
				HttpRequest req = HttpRequest.newBuilder(URI.create(url))
					.timeout(Duration.ofSeconds(8))
					.header("User-Agent", "CrolClient/1.0.0 (Minecraft Fabric)")
					.GET()
					.build();
				HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
				if (resp.statusCode() != 200) {
					status = "Not found (" + resp.statusCode() + ")";
					lines = List.of();
					return;
				}
				JsonObject obj = JsonParser.parseString(resp.body()).getAsJsonObject();
				String synced = obj.has("syncedLyrics") && !obj.get("syncedLyrics").isJsonNull() ? obj.get("syncedLyrics").getAsString() : "";
				if (obj.has("duration") && !obj.get("duration").isJsonNull()) {
					durationMs = Math.max(10_000L, Math.round(obj.get("duration").getAsDouble() * 1000.0));
				}
				if (synced.isEmpty()) {
					status = "No synced lyrics";
					lines = List.of();
					return;
				}
				Files.writeString(cached, synced, StandardCharsets.UTF_8);
				List<LyricLine> parsed = parseLrc(synced);
				lines = parsed;
				status = "LRCLIB (" + parsed.size() + ")";
			} catch (Throwable e) {
				status = "Offline / error";
			}
		});
	}

	public static List<LyricLine> parseLrc(String raw) {
		List<LyricLine> out = new ArrayList<>();
		if (raw == null || raw.isEmpty()) {
			return out;
		}
		for (String line : raw.split("\\R")) {
			Matcher m = LRC_TAG.matcher(line);
			List<Long> stamps = new ArrayList<>();
			int end = 0;
			while (m.find()) {
				long min = Long.parseLong(m.group(1));
				long sec = Long.parseLong(m.group(2));
				String frac = m.group(3);
				long ms = 0L;
				if (frac != null) {
					if (frac.length() == 1) ms = Long.parseLong(frac) * 100L;
					else if (frac.length() == 2) ms = Long.parseLong(frac) * 10L;
					else ms = Long.parseLong(frac.substring(0, 3));
				}
				stamps.add(min * 60_000L + sec * 1000L + ms);
				end = m.end();
			}
			if (!stamps.isEmpty()) {
				String text = line.substring(end).trim();
				if (!text.isEmpty()) {
					for (long ts : stamps) {
						out.add(new LyricLine(ts, text));
					}
				}
			}
		}
		out.sort(Comparator.comparingLong(LyricLine::timeMs));
		return out;
	}

	public static List<LyricLine> parseSrt(String raw) {
		List<LyricLine> out = new ArrayList<>();
		if (raw == null || raw.isEmpty()) {
			return out;
		}
		String[] blocks = raw.split("\\R\\R+");
		for (String block : blocks) {
			String[] parts = block.trim().split("\\R");
			if (parts.length < 2) continue;
			int timeIdx = SRT_TIME.matcher(parts[0]).find() ? 0 : 1;
			if (timeIdx >= parts.length) continue;
			Matcher m = SRT_TIME.matcher(parts[timeIdx]);
			if (!m.find()) continue;
			long ts = Long.parseLong(m.group(1)) * 3_600_000L
				+ Long.parseLong(m.group(2)) * 60_000L
				+ Long.parseLong(m.group(3)) * 1000L
				+ Long.parseLong(m.group(4));
			StringBuilder sb = new StringBuilder();
			for (int i = timeIdx + 1; i < parts.length; i++) {
				if (!sb.isEmpty()) sb.append(' ');
				sb.append(parts[i].trim());
			}
			if (!sb.isEmpty()) {
				out.add(new LyricLine(ts, sb.toString()));
			}
		}
		out.sort(Comparator.comparingLong(LyricLine::timeMs));
		return out;
	}

	private static String sanitize(String s) {
		return s.toLowerCase().replaceAll("[^a-z0-9а-яё_-]+", "_").replaceAll("^_+|_+$", "");
	}
}
