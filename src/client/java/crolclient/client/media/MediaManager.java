package crolclient.client.media;

import crolclient.client.hud.ToastManager;
import crolclient.client.util.Easing;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Unified media state for the Dynamic Island, Pause screen widget and Sky Lyrics.
 * Mode LOCAL plays files from config/crolclient/music with .lrc/.srt sidecars.
 * Mode SPOTIFY is a fast timer-driven subtitle mode: enter Artist + Track, fetch lyrics
 * from LRCLIB, then control the timer with Play/Pause/Restart/-1s/+1s.
 */
public final class MediaManager {
	public enum Mode {
		LOCAL("Local Files"), SPOTIFY("Spotify Quick");

		public final String label;

		Mode(String label) {
			this.label = label;
		}
	}

	public static Mode mode = Mode.LOCAL;

	private static final LocalAudioPlayer AUDIO = new LocalAudioPlayer();
	private static volatile LyricsManager.Lyrics lyrics;
	private static volatile int lyricIndex = -1;
	private static volatile String lyricNow = "";
	private static volatile String lyricNext = "";

	private static volatile String artist = "";
	private static volatile String title = "";
	private static volatile String album = "";
	private static volatile boolean quickPlaying;
	private static volatile double quickPos;
	private static volatile double quickDur = 240.0;
	private static volatile boolean lyricsPending;
	private static String lastLocalName = "";
	private static boolean initialized;

	private MediaManager() {
	}

	public static LocalAudioPlayer audio() {
		return AUDIO;
	}

	public static void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		AUDIO.refresh();
	}

	public static boolean playing() {
		return mode == Mode.LOCAL ? AUDIO.isPlaying() : quickPlaying;
	}

	public static double position() {
		return mode == Mode.LOCAL ? AUDIO.position() : quickPos;
	}

	public static double duration() {
		return mode == Mode.LOCAL ? AUDIO.duration() : quickDur;
	}

	public static String title() {
		return title == null ? "" : title;
	}

	public static String artist() {
		return artist == null ? "" : artist;
	}

	public static String album() {
		return album == null ? "" : album;
	}

	public static boolean hasTrack() {
		return !title().isBlank();
	}

	public static float progress() {
		double d = duration();
		if (d <= 0.01) {
			return 0f;
		}
		return Easing.clamp01((float) (position() / d));
	}

	public static boolean lyricsPending() {
		return lyricsPending;
	}

	public static List<LyricsManager.Line> lines() {
		LyricsManager.Lyrics l = lyrics;
		return l == null ? List.of() : l.lines();
	}

	public static String lyricNow() {
		return lyricNow;
	}

	public static String lyricNext() {
		return lyricNext;
	}

	public static int lyricIndex() {
		return lyricIndex;
	}

	public static void setMode(Mode m) {
		if (m != null) {
			mode = m;
		}
	}

	// ---- local file mode ----
	public static void refreshLocal() {
		AUDIO.refresh();
	}

	public static void playLocal(int index) {
		mode = Mode.LOCAL;
		AUDIO.playIndex(index, true);
		syncLocalTrack(true);
	}

	public static void playLocalFile(Path file) {
		if (file == null) {
			return;
		}
		mode = Mode.LOCAL;
		List<Path> tracks = AUDIO.tracks();
		int idx = tracks.indexOf(file);
		if (idx < 0) {
			AUDIO.refresh();
			tracks = AUDIO.tracks();
			idx = tracks.indexOf(file);
		}
		if (idx >= 0) {
			playLocal(idx);
		}
	}

	public static void next() {
		if (mode == Mode.LOCAL) {
			AUDIO.next();
			syncLocalTrack(true);
		} else {
			quickPos = 0;
			updateLyricIndex();
		}
	}

	public static void prev() {
		if (mode == Mode.LOCAL) {
			AUDIO.prev();
			syncLocalTrack(true);
		} else {
			quickPos = 0;
			updateLyricIndex();
		}
	}

	public static void toggle() {
		if (mode == Mode.LOCAL) {
			if (AUDIO.current() == null) {
				AUDIO.refresh();
				if (!AUDIO.tracks().isEmpty()) {
					playLocal(0);
				}
				return;
			}
			AUDIO.toggle();
		} else {
			quickPlaying = !quickPlaying;
		}
	}

	public static void seek(double seconds) {
		if (mode == Mode.LOCAL) {
			AUDIO.seek(seconds);
		} else {
			quickPos = Math.max(0, Math.min(quickDur, seconds));
		}
		updateLyricIndex();
	}

	public static void addSeconds(double delta) {
		seek(position() + delta);
	}

	public static void restart() {
		seek(0);
	}

	private static void syncLocalTrack(boolean announce) {
		Path file = AUDIO.current();
		if (file == null) {
			title = "";
			artist = "";
			album = "";
			lastLocalName = "";
			lyrics = null;
			updateLyricIndex();
			return;
		}
		String name = file.getFileName().toString();
		if (name.equals(lastLocalName)) {
			return;
		}
		lastLocalName = name;
		int dot = name.lastIndexOf('.');
		String base = dot > 0 ? name.substring(0, dot) : name;
		String a = "";
		String t = base;
		int dash = base.indexOf(" - ");
		if (dash > 0) {
			a = base.substring(0, dash).trim();
			t = base.substring(dash + 3).trim();
		}
		artist = a;
		title = t;
		album = "Local Files";
		loadLyricsForLocal(file, a, t);
		if (announce) {
			ToastManager.music("Now playing", t + (a.isBlank() ? "" : "  -  " + a));
		}
	}

	private static void loadLyricsForLocal(Path file, String a, String t) {
		lyrics = null;
		lyricIndex = -1;
		updateLyricIndex();
		LyricsManager.Lyrics side = LyricsManager.fromSidecar(file);
		if (side != null && !side.isEmpty()) {
			lyrics = side;
			updateLyricIndex();
			return;
		}
		if (a.isBlank()) {
			lyricsPending = true;
			LyricsManager.fetchAsync("", t, result -> {
				lyricsPending = false;
				if (result != null && !result.isEmpty() && title.equals(t)) {
					lyrics = result;
					updateLyricIndex();
				}
			});
			return;
		}
		lyricsPending = true;
		LyricsManager.fetchAsync(a, t, result -> {
			lyricsPending = false;
			if (result != null && !result.isEmpty() && title.equals(t)) {
				lyrics = result;
				updateLyricIndex();
			}
		});
	}

	// ---- Spotify quick mode ----
	public static void startQuick(String artistName, String trackTitle, double durationSeconds) {
		mode = Mode.SPOTIFY;
		AUDIO.pause();
		artist = artistName == null ? "" : artistName.trim();
		title = trackTitle == null ? "" : trackTitle.trim();
		album = "Spotify Quick";
		quickDur = durationSeconds > 1 ? durationSeconds : 240.0;
		quickPos = 0;
		quickPlaying = title.isBlank() ? false : true;
		lyrics = null;
		lyricIndex = -1;
		updateLyricIndex();
		if (title.isBlank()) {
			ToastManager.warn("Media", "Enter track title in the MEDIA tab");
			return;
		}
		lyricsPending = true;
		String a = artist;
		String t = title;
		LyricsManager.fetchAsync(a, t, result -> {
			lyricsPending = false;
			if (title.equals(t) && artist.equals(a)) {
				lyrics = result;
				if (result == null || result.isEmpty()) {
					ToastManager.warn("Lyrics", "No lyrics found for " + t);
				} else {
					ToastManager.info("Lyrics", "Loaded " + result.lines().size() + " lines (" + result.source() + ")");
				}
				updateLyricIndex();
			}
		});
	}

	public static void startQuick(String artistName, String trackTitle) {
		startQuick(artistName, trackTitle, 240.0);
	}

	public static void tick(float dt) {
		if (mode == Mode.LOCAL) {
			AUDIO.tick(dt);
			syncLocalTrack(false);
			if (AUDIO.isPlaying()) {
				updateLyricIndex();
			}
		} else {
			if (quickPlaying) {
				quickPos += dt;
				if (quickDur > 0 && quickPos >= quickDur) {
					quickPos = quickDur;
					quickPlaying = false;
				}
			}
			updateLyricIndex();
		}
	}

	private static void updateLyricIndex() {
		LyricsManager.Lyrics l = lyrics;
		if (l == null || l.isEmpty()) {
			lyricIndex = -1;
			lyricNow = "";
			lyricNext = "";
			return;
		}
		List<LyricsManager.Line> list = l.lines();
		int idx = l.indexAt(position());
		lyricIndex = idx;
		lyricNow = idx >= 0 && idx < list.size() ? list.get(idx).text() : "";
		lyricNext = idx + 1 >= 0 && idx + 1 < list.size() ? list.get(idx + 1).text() : "";
	}

	/** Keeps the lyrics list safely sorted for rendering. */
	public static List<LyricsManager.Line> sortedLines() {
		LyricsManager.Lyrics l = lyrics;
		if (l == null || l.isEmpty()) {
			return new ArrayList<>();
		}
		return new ArrayList<>(l.lines());
	}

	public static void setQuickDuration(double seconds) {
		quickDur = Math.max(1.0, seconds);
	}

	public static String fmt(double seconds) {
		return LyricsManager.formatTime(seconds);
	}

	public static String modeLabel() {
		return mode == Mode.LOCAL ? "LOCAL" : "SPOTIFY";
	}

	public static String fileNameOnly(String name) {
		return name == null ? "" : name.toLowerCase(Locale.ROOT);
	}
}
