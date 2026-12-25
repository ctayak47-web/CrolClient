package crolclient.client.media;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Parses .lrc/.srt lyrics and fetches synced lyrics from LRCLIB asynchronously.
 * Cache: config/crolclient/lyrics_cache/<artist - title>.json
 */
public final class LyricsManager {
	public record Line(double time, String text) {
	}

	public static final class Lyrics {
		private final List<Line> lines = new ArrayList<>();
		private String source = "";
		private String raw = "";

		public List<Line> lines() {
			return lines;
		}

		public String source() {
			return source;
		}

		public boolean isEmpty() {
			return lines.isEmpty();
		}

		public int indexAt(double seconds) {
			int idx = -1;
			for (int i = 0; i < lines.size(); i++) {
				if (lines.get(i).time <= seconds + 0.15) {
					idx = i;
				} else {
					break;
				}
			}
			return idx;
		}
	}

	private static final Pattern LRC_TIME = Pattern.compile("\\[(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?]");
	private static final Pattern LRC_META = Pattern.compile("^\\[[a-zA-Z#]+:[^]]*]$");
	private static final Pattern SRT_TIME = Pattern.compile("(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})\\s*-->");
	private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Lyrics");
		t.setDaemon(true);
		return t;
	});

	private LyricsManager() {
	}

	public static Path cacheDir() {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve("crolclient").resolve("lyrics_cache");
		try {
			Files.createDirectories(dir);
		} catch (Exception ignored) {
		}
		return dir;
	}

	public static Path cacheFile(String artist, String track) {
		String key = sanitize(artist) + " - " + sanitize(track) + ".json";
		return cacheDir().resolve(key);
	}

	private static String sanitize(String s) {
		String out = (s == null ? "" : s).trim().replaceAll("[\\\\/:*?\"<>|]", "_");
		if (out.length() > 48) {
			out = out.substring(0, 48);
		}
		return out.isEmpty() ? "unknown" : out;
	}

	public static Lyrics parseLrc(String content) {
		Lyrics lyrics = new Lyrics();
		lyrics.raw = content == null ? "" : content;
		lyrics.source = "LRC";
		if (content == null) {
			return lyrics;
		}
		for (String rawLine : content.split("\\r?\\n")) {
			String line = rawLine.trim();
			if (line.isEmpty()) {
				continue;
			}
			Matcher m = LRC_TIME.matcher(line);
			List<Double> times = new ArrayList<>();
			int textStart = 0;
			while (m.find()) {
				double min = Double.parseDouble(m.group(1));
				double sec = Double.parseDouble(m.group(2));
				double frac = 0;
				if (m.group(3) != null) {
					String f = m.group(3);
					frac = Double.parseDouble(f) / Math.pow(10, f.length());
				}
				times.add(min * 60.0 + sec + frac);
				textStart = m.end();
			}
			String text = textStart > 0 ? line.substring(textStart).trim() : "";
			if (LRC_META.matcher(line).matches() || text.isEmpty()) {
				continue;
			}
			for (double t : times) {
				lyrics.lines.add(new Line(t, text));
			}
		}
		lyrics.lines.sort(Comparator.comparingDouble(Line::time));
		return lyrics;
	}

	public static Lyrics parseSrt(String content) {
		Lyrics lyrics = new Lyrics();
		lyrics.raw = content == null ? "" : content;
		lyrics.source = "SRT";
		if (content == null) {
			return lyrics;
		}
		String[] blocks = content.split("\\r?\\n\\s*\\r?\\n");
		for (String block : blocks) {
			String[] lines = block.split("\\r?\\n");
			double time = -1;
			StringBuilder text = new StringBuilder();
			for (String l : lines) {
				String t = l.trim();
				if (t.isEmpty()) {
					continue;
				}
				Matcher m = SRT_TIME.matcher(t);
				if (m.find()) {
					time = Integer.parseInt(m.group(1)) * 3600.0 + Integer.parseInt(m.group(2)) * 60.0 + Integer.parseInt(m.group(3));
					String frac = m.group(4);
					time += Double.parseDouble(frac) / Math.pow(10, frac.length());
					continue;
				}
				if (time >= 0) {
					if (text.length() > 0) {
						text.append(' ');
					}
					text.append(t.replaceAll("<[^>]+>", ""));
				}
			}
			if (time >= 0 && text.length() > 0) {
				lyrics.lines.add(new Line(time, text.toString().trim()));
			}
		}
		lyrics.lines.sort(Comparator.comparingDouble(Line::time));
		return lyrics;
	}

	/** Load sibling .lrc/.srt next to the audio file. */
	public static Lyrics fromSidecar(Path audio) {
		if (audio == null) {
			return null;
		}
		String name = audio.getFileName().toString();
		int dot = name.lastIndexOf('.');
		String base = dot > 0 ? name.substring(0, dot) : name;
		Path dir = audio.getParent();
		if (dir == null) {
			return null;
		}
		Path lrc = dir.resolve(base + ".lrc");
		Path srt = dir.resolve(base + ".srt");
		try {
			if (Files.exists(lrc)) {
				return parseLrc(Files.readString(lrc));
			}
			if (Files.exists(srt)) {
				return parseSrt(Files.readString(srt));
			}
		} catch (Exception ignored) {
		}
		return null;
	}

	public static void fetchAsync(String artist, String track, Consumer<Lyrics> callback) {
		if (track == null || track.isBlank()) {
			if (callback != null) {
				callback.accept(null);
			}
			return;
		}
		EXECUTOR.submit(() -> {
			Lyrics result = null;
			try {
				result = fetchBlocking(artist, track);
			} catch (Throwable ignored) {
			}
			Lyrics finalResult = result;
			if (callback != null) {
				callback.accept(finalResult);
			}
		});
	}

	public static Lyrics fetchBlocking(String artist, String track) {
		Path cache = cacheFile(artist, track);
		try {
			if (Files.exists(cache)) {
				JsonObject obj = JsonParser.parseString(Files.readString(cache)).getAsJsonObject();
				Lyrics cached = fromJson(obj, "cache");
				if (cached != null) {
					return cached;
				}
			}
		} catch (Exception ignored) {
		}
		try {
			String url = "https://lrclib.net/api/get?artist_name=" + URLEncoder.encode(artist == null ? "" : artist, StandardCharsets.UTF_8)
				+ "&track_name=" + URLEncoder.encode(track, StandardCharsets.UTF_8);
			HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
			conn.setConnectTimeout(6000);
			conn.setReadTimeout(8000);
			conn.setRequestProperty("User-Agent", "CrolClient/1.0.0 (Minecraft visual client)");
			conn.setRequestProperty("Accept", "application/json");
			int code = conn.getResponseCode();
			if (code != 200) {
				conn.disconnect();
				return null;
			}
			String body;
			try (InputStream in = conn.getInputStream()) {
				body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			}
			conn.disconnect();
			JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
			Lyrics lyrics = fromJson(obj, "lrclib");
			if (lyrics != null) {
				try {
					Files.createDirectories(cacheDir());
					try (OutputStream out = Files.newOutputStream(cache)) {
						out.write(body.getBytes(StandardCharsets.UTF_8));
					}
				} catch (Exception ignored) {
				}
			}
			return lyrics;
		} catch (Throwable ignored) {
			return null;
		}
	}

	private static Lyrics fromJson(JsonObject obj, String source) {
		if (obj == null) {
			return null;
		}
		JsonElement synced = obj.get("syncedLyrics");
		if (synced != null && synced.isJsonPrimitive() && synced.getAsJsonPrimitive().isString() && !synced.getAsString().isBlank()) {
			Lyrics l = parseLrc(synced.getAsString());
			if (!l.isEmpty()) {
				return l;
			}
		}
		JsonElement plain = obj.get("plainLyrics");
		if (plain != null && plain.isJsonPrimitive() && plain.getAsJsonPrimitive().isString() && !plain.getAsString().isBlank()) {
			Lyrics l = new Lyrics();
			l.source = "plain:" + source;
			String[] lines = plain.getAsString().split("\\r?\\n");
			for (int i = 0; i < lines.length; i++) {
				if (!lines[i].isBlank()) {
					l.lines.add(new Line(i * 4.0, lines[i].trim()));
				}
			}
			return l;
		}
		return null;
	}

	public static String formatTime(double seconds) {
		if (seconds < 0 || Double.isNaN(seconds)) {
			seconds = 0;
		}
		int s = (int) Math.floor(seconds);
		return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}
}
