package crolclient.client.media;

import com.google.gson.JsonArray;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Parses .lrc/.srt lyrics and fetches synced lyrics from LRCLIB asynchronously.
 * Lookup order: sidecar .lrc/.srt -> disk cache -> LRCLIB /api/get -> /api/search?q=.
 * Only synced lyrics are accepted (plain text is never stretched by 4s/line).
 * Cache: config/crolclient/lyrics_cache/<artist - title>.json
 */
public final class LyricsManager {
	public record Line(double time, String text) {
	}

	public record ParsedTrack(List<String> artists, String title) {
		public String primaryArtist() {
			return artists.isEmpty() ? "" : artists.get(0);
		}

		public String joinedArtists() {
			return String.join(", ", artists);
		}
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
	private static final Pattern LEADING_NUM = Pattern.compile("^\\s*\\d{1,3}\\s*[.\\-)]\\s*");
	private static final Pattern JUNK_BRACKETS = Pattern.compile("(?i)\\s*[\\[(][^\\])]*(official|video|audio|lyrics?|hq|hd|flac|mp3|ogg|wav|remaster|visualizer|clip|320|kbps)[^\\])]*[\\])]");

	private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Lyrics");
		t.setDaemon(true);
		return t;
	});
	private static final AtomicInteger REQUEST_GEN = new AtomicInteger();
	private static volatile String status = "idle";

	private LyricsManager() {
	}

	public static String status() {
		return status;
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

	/** Clean junk tags like (Official Video), [HQ], leading track numbers. */
	public static String cleanTitle(String raw) {
		if (raw == null) {
			return "";
		}
		String s = raw.replace('_', ' ');
		s = JUNK_BRACKETS.matcher(s).replaceAll("");
		s = LEADING_NUM.matcher(s).replaceFirst("");
		s = s.replaceAll("\\s{2,}", " ").trim();
		return s;
	}

	/**
	 * Parses both "Artist - Title" and compound filenames like "VILLIAN_-madk1d-ДИНАСТИЯ"
	 * (artists: ["VILLIAN", "madk1d"], title: "ДИНАСТИЯ").
	 */
	public static ParsedTrack parseFilename(String fileNameOrBase) {
		if (fileNameOrBase == null || fileNameOrBase.isBlank()) {
			return new ParsedTrack(List.of(), "");
		}
		String base = fileNameOrBase;
		int dot = base.lastIndexOf('.');
		if (dot > 0 && dot >= base.length() - 5) {
			base = base.substring(0, dot);
		}
		base = JUNK_BRACKETS.matcher(base).replaceAll("");
		base = LEADING_NUM.matcher(base).replaceFirst("");
		base = base.trim();

		// Normalize " _-" / "_-" / "- " separators found in downloaded tracks.
		String norm = base.replace("_-", " - ").replace("-_", " - ").replace("_", " ");
		norm = norm.replaceAll("\\s{2,}", " ").trim();

		if (norm.contains(" - ")) {
			String[] parts = norm.split("\\s+-\\s+");
			if (parts.length >= 2) {
				String title = cleanTitle(parts[parts.length - 1]);
				List<String> artists = new ArrayList<>();
				for (int i = 0; i < parts.length - 1; i++) {
					addSplitArtists(parts[i], artists);
				}
				return new ParsedTrack(artists, title);
			}
		}

		// Handle "VILLIAN-madk1d-ДИНАСТИЯ" (hyphen-separated without spaces).
		String[] hParts = norm.split("-");
		if (hParts.length >= 3) {
			String title = cleanTitle(hParts[hParts.length - 1]);
			List<String> artists = new ArrayList<>();
			for (int i = 0; i < hParts.length - 1; i++) {
				addSplitArtists(hParts[i], artists);
			}
			return new ParsedTrack(artists, title);
		}
		if (hParts.length == 2) {
			List<String> artists = new ArrayList<>();
			addSplitArtists(hParts[0], artists);
			return new ParsedTrack(artists, cleanTitle(hParts[1]));
		}
		return new ParsedTrack(List.of(), cleanTitle(norm));
	}

	private static void addSplitArtists(String raw, List<String> out) {
		if (raw == null || raw.isBlank()) {
			return;
		}
		for (String part : raw.split("(?i)\\s*(?:,|&|\\s+feat\\.?\\s+|\\s+ft\\.?\\s+|\\s+x\\s+)\\s*")) {
			String t = part.replace('_', ' ').trim();
			if (!t.isEmpty() && !out.contains(t)) {
				out.add(t);
			}
		}
	}

	private static String normalizeMatch(String s) {
		if (s == null) {
			return "";
		}
		return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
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
				Lyrics parsed = parseLrc(Files.readString(lrc));
				if (!parsed.isEmpty()) {
					status = "найдено (LRC)";
					return parsed;
				}
			}
			if (Files.exists(srt)) {
				Lyrics parsed = parseSrt(Files.readString(srt));
				if (!parsed.isEmpty()) {
					status = "найдено (SRT)";
					return parsed;
				}
			}
		} catch (Exception ignored) {
		}
		return null;
	}

	public static void fetchAsync(String artist, String track, Consumer<Lyrics> callback) {
		fetchAsync(artist, track, 0.0, callback);
	}

	public static void fetchAsync(String artist, String track, double durationSeconds, Consumer<Lyrics> callback) {
		int gen = REQUEST_GEN.incrementAndGet();
		if (track == null || track.isBlank()) {
			status = "не найдено";
			if (callback != null) {
				callback.accept(null);
			}
			return;
		}
		status = "ищу...";
		EXECUTOR.submit(() -> {
			if (gen != REQUEST_GEN.get()) {
				return;
			}
			Lyrics result = null;
			try {
				result = fetchBlocking(artist, track, durationSeconds);
			} catch (Throwable ignored) {
			}
			if (gen != REQUEST_GEN.get()) {
				// Track changed while request was in flight; discard stale response.
				return;
			}
			status = result != null && !result.isEmpty() ? "найдено (" + result.source() + ")" : "не найдено";
			if (callback != null) {
				callback.accept(result);
			}
		});
	}

	public static Lyrics fetchBlocking(String artist, String track) {
		return fetchBlocking(artist, track, 0.0);
	}

	public static Lyrics fetchBlocking(String artist, String track, double durationSeconds) {
		String cleanedTrack = cleanTitle(track);
		if (cleanedTrack.isEmpty()) {
			return null;
		}
		Path cache = cacheFile(artist, cleanedTrack);
		try {
			if (Files.exists(cache)) {
				JsonObject obj = JsonParser.parseString(Files.readString(cache)).getAsJsonObject();
				Lyrics cached = fromJsonSyncedOnly(obj, "cache");
				if (cached != null) {
					return cached;
				}
			}
		} catch (Exception ignored) {
		}

		// Build ordered candidate artist list (full string, then individual split artists, then empty).
		Set<String> artistCandidates = new LinkedHashSet<>();
		if (artist != null && !artist.isBlank()) {
			artistCandidates.add(artist.trim());
			List<String> split = new ArrayList<>();
			addSplitArtists(artist, split);
			artistCandidates.addAll(split);
		}
		ParsedTrack parsed = parseFilename(cleanedTrack);
		if (!parsed.title().isEmpty() && !parsed.artists().isEmpty()) {
			cleanedTrack = parsed.title();
			artistCandidates.addAll(parsed.artists());
		}

		// 1) Try exact LRCLIB /api/get for each artist candidate.
		for (String a : artistCandidates) {
			Lyrics got = tryGetEndpoint(a, cleanedTrack, cache);
			if (got != null) {
				return got;
			}
		}

		// 2) Fallback: LRCLIB /api/search?q= (synced only, matching title and duration ±3s).
		Set<String> queries = new LinkedHashSet<>();
		for (String a : artistCandidates) {
			queries.add(a + " " + cleanedTrack);
		}
		queries.add(cleanedTrack);
		for (String q : queries) {
			Lyrics found = trySearchEndpoint(q, cleanedTrack, durationSeconds, cache);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private static Lyrics tryGetEndpoint(String artist, String track, Path cache) {
		try {
			String url = "https://lrclib.net/api/get?artist_name=" + URLEncoder.encode(artist == null ? "" : artist, StandardCharsets.UTF_8)
				+ "&track_name=" + URLEncoder.encode(track, StandardCharsets.UTF_8);
			String body = httpGet(url);
			if (body == null) {
				return null;
			}
			JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
			Lyrics lyrics = fromJsonSyncedOnly(obj, "lrclib");
			if (lyrics != null) {
				saveCache(cache, body);
			}
			return lyrics;
		} catch (Throwable ignored) {
			return null;
		}
	}

	private static Lyrics trySearchEndpoint(String query, String expectedTitle, double durationSeconds, Path cache) {
		try {
			String url = "https://lrclib.net/api/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
			String body = httpGet(url);
			if (body == null) {
				return null;
			}
			JsonArray arr = JsonParser.parseString(body).getAsJsonArray();
			String wantTitle = normalizeMatch(expectedTitle);
			for (JsonElement el : arr) {
				if (!el.isJsonObject()) {
					continue;
				}
				JsonObject obj = el.getAsJsonObject();
				JsonElement synced = obj.get("syncedLyrics");
				if (synced == null || !synced.isJsonPrimitive() || synced.getAsString().isBlank()) {
					continue;
				}
				String foundTitle = obj.has("trackName") && obj.get("trackName").isJsonPrimitive()
					? normalizeMatch(obj.get("trackName").getAsString())
					: "";
				if (!wantTitle.isEmpty() && !foundTitle.equals(wantTitle)) {
					continue;
				}
				if (durationSeconds > 1.0 && obj.has("duration") && obj.get("duration").isJsonPrimitive()) {
					double d = obj.get("duration").getAsDouble();
					if (Math.abs(d - durationSeconds) > 3.0) {
						continue;
					}
				}
				Lyrics lyrics = fromJsonSyncedOnly(obj, "lrclib-search");
				if (lyrics != null) {
					saveCache(cache, obj.toString());
					return lyrics;
				}
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	private static String httpGet(String url) {
		try {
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
			try (InputStream in = conn.getInputStream()) {
				return new String(in.readAllBytes(), StandardCharsets.UTF_8);
			} finally {
				conn.disconnect();
			}
		} catch (Throwable ignored) {
			return null;
		}
	}

	private static void saveCache(Path cache, String body) {
		try {
			Files.createDirectories(cacheDir());
			try (OutputStream out = Files.newOutputStream(cache)) {
				out.write(body.getBytes(StandardCharsets.UTF_8));
			}
		} catch (Exception ignored) {
		}
	}

	/** Only returns synced lyrics (with timestamps). Plain lyrics are never artificially timed. */
	private static Lyrics fromJsonSyncedOnly(JsonObject obj, String source) {
		if (obj == null) {
			return null;
		}
		JsonElement synced = obj.get("syncedLyrics");
		if (synced != null && synced.isJsonPrimitive() && synced.getAsJsonPrimitive().isString() && !synced.getAsString().isBlank()) {
			Lyrics l = parseLrc(synced.getAsString());
			if (!l.isEmpty()) {
				l.source = source;
				return l;
			}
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
