package crolclient.client.media;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import net.fabricmc.loader.api.FabricLoader;

public final class LocalAudioPlayer {
	private static final Path MUSIC_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/music");
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Audio");
		t.setDaemon(true);
		return t;
	});

	private static final List<Path> PLAYLIST = new ArrayList<>();
	private static int index = -1;
	private static Clip clip;
	private static volatile boolean playing;
	private static volatile boolean paused;
	private static long pausedMicros = 0L;
	private static boolean loop;
	private static float volume = 0.75f;
	private static volatile String trackName = "No track";
	private static volatile String status = "Idle";

	private LocalAudioPlayer() {
	}

	public static void init() {
		IO.execute(LocalAudioPlayer::scan);
	}

	public static synchronized void scan() {
		PLAYLIST.clear();
		try {
			Files.createDirectories(MUSIC_DIR);
			try (Stream<Path> s = Files.list(MUSIC_DIR)) {
				s.filter(Files::isRegularFile)
					.filter(p -> {
						String n = p.getFileName().toString().toLowerCase();
						return n.endsWith(".wav") || n.endsWith(".ogg") || n.endsWith(".aiff") || n.endsWith(".au");
					})
					.sorted()
					.forEach(PLAYLIST::add);
			}
			if (!PLAYLIST.isEmpty() && index < 0) {
				index = 0;
				trackName = stripExt(PLAYLIST.get(0).getFileName().toString());
				status = "Ready (" + PLAYLIST.size() + ")";
			} else if (PLAYLIST.isEmpty()) {
				status = "Empty folder";
			}
		} catch (Throwable e) {
			status = "Scan error";
		}
	}

	public static boolean isPlaying() { return playing; }
	public static boolean isLoop() { return loop; }
	public static void setLoop(boolean b) {
		loop = b;
		if (clip != null && playing) {
			clip.loop(loop ? Clip.LOOP_CONTINUOUSLY : 0);
		}
	}
	public static float volume() { return volume; }
	public static void setVolume(float v) {
		volume = Math.max(0f, Math.min(1f, v));
		applyVolume();
	}
	public static String trackName() { return trackName; }
	public static String status() { return status; }
	public static int trackCount() { return PLAYLIST.size(); }

	public static long positionMs() {
		if (clip != null) return clip.getMicrosecondPosition() / 1000L;
		return pausedMicros / 1000L;
	}

	public static long lengthMs() {
		return clip != null ? Math.max(1L, clip.getMicrosecondLength() / 1000L) : 1L;
	}

	public static void togglePlayPause() {
		if (PLAYLIST.isEmpty()) {
			scan();
		}
		if (PLAYLIST.isEmpty()) {
			status = "Put .wav in config/crolclient/music";
			LyricsManager.toggleTimer();
			return;
		}
		if (playing) {
			pause();
		} else if (paused && clip != null) {
			resume();
		} else {
			playCurrent();
		}
	}

	public static void pause() {
		if (clip != null) {
			pausedMicros = clip.getMicrosecondPosition();
			if (clip.isRunning()) clip.stop();
		}
		playing = false;
		paused = true;
		status = "Paused";
	}

	private static void resume() {
		IO.execute(() -> {
			try {
				if (clip != null) {
					clip.setMicrosecondPosition(Math.min(pausedMicros, Math.max(0L, clip.getMicrosecondLength() - 1000L)));
					applyVolume();
					if (loop) clip.loop(Clip.LOOP_CONTINUOUSLY);
					clip.start();
					playing = true;
					paused = false;
					status = "Playing";
				}
			} catch (Throwable e) {
				status = "Resume error";
			}
		});
	}

	public static void next() {
		if (PLAYLIST.isEmpty()) return;
		index = (index + 1) % PLAYLIST.size();
		paused = false;
		pausedMicros = 0L;
		playCurrent();
	}

	public static void prev() {
		if (PLAYLIST.isEmpty()) return;
		index = (index - 1 + PLAYLIST.size()) % PLAYLIST.size();
		paused = false;
		pausedMicros = 0L;
		playCurrent();
	}

	private static void playCurrent() {
		if (index < 0 || index >= PLAYLIST.size()) return;
		Path file = PLAYLIST.get(index);
		trackName = stripExt(file.getFileName().toString());
		String[] meta = LyricsManager.parseName(trackName);
		LyricsManager.setTrackMeta(meta[0], meta[1]);
		CoverArtManager.request(meta[0], meta[1]);
		LyricsManager.resetForTrack();

		Path lrc = file.resolveSibling(trackName + ".lrc");
		Path srt = file.resolveSibling(trackName + ".srt");
		if (Files.exists(lrc)) LyricsManager.loadLocalLyrics(lrc);
		else if (Files.exists(srt)) LyricsManager.loadLocalLyrics(srt);
		else LyricsManager.autoFetch(file);

		status = "Loading...";
		IO.execute(() -> {
			try {
				if (clip != null) {
					clip.stop();
					clip.close();
					clip = null;
				}
				String lower = file.getFileName().toString().toLowerCase();
				if (lower.endsWith(".ogg")) {
					// JavaSound has no built-in OGG decoder on Android/Zalith; drive lyrics timer honestly and notify
					playing = false;
					paused = false;
					status = "Convert .ogg -> .wav for audio";
					LyricsManager.playTimer();
					return;
				}

				try (InputStream raw = new BufferedInputStream(Files.newInputStream(file));
				     AudioInputStream baseIn = AudioSystem.getAudioInputStream(raw)) {
					AudioFormat baseFmt = baseIn.getFormat();
					// Convert compressed or non-16-bit PCM WAV safely to standard 16-bit signed PCM for JavaSound/Android compatibility
					AudioFormat pcmFmt = new AudioFormat(
						AudioFormat.Encoding.PCM_SIGNED,
						baseFmt.getSampleRate(),
						16,
						Math.min(2, baseFmt.getChannels()),
						Math.min(2, baseFmt.getChannels()) * 2,
						baseFmt.getSampleRate(),
						false
					);
					AudioInputStream playStream = AudioSystem.isConversionSupported(pcmFmt, baseFmt)
						? AudioSystem.getAudioInputStream(pcmFmt, baseIn)
						: baseIn;

					Clip next = AudioSystem.getClip();
					next.open(playStream);
					if (loop) next.loop(Clip.LOOP_CONTINUOUSLY);
					clip = next;
					pausedMicros = 0L;
					paused = false;
					applyVolume();
					next.start();
					playing = true;
					status = "Playing WAV";
				}
			} catch (Throwable e) {
				playing = false;
				paused = false;
				status = "Audio err: " + e.getClass().getSimpleName();
				LyricsManager.playTimer();
			}
		});
	}

	private static void applyVolume() {
		try {
			if (clip != null && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
				FloatControl ctrl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
				float dB = volume <= 0.001f ? ctrl.getMinimum() : (float) (20.0 * Math.log10(volume));
				ctrl.setValue(Math.max(ctrl.getMinimum(), Math.min(ctrl.getMaximum(), dB)));
			}
		} catch (Throwable ignored) {
		}
	}

	private static String stripExt(String name) {
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}

	public static void tickAutoAdvance(boolean shuffle, String repeatMode) {
		if (!playing || paused || clip == null || PLAYLIST.isEmpty()) return;
		if ("One".equalsIgnoreCase(repeatMode)) return;
		long pos = clip.getMicrosecondPosition();
		long len = clip.getMicrosecondLength();
		if (len <= 0L || pos < len - 150_000L) return;
		if (shuffle && PLAYLIST.size() > 1) {
			int nextIdx = index;
			while (nextIdx == index) {
				nextIdx = (int) (Math.random() * PLAYLIST.size());
			}
			index = nextIdx;
			playCurrent();
		} else if (index + 1 < PLAYLIST.size()) {
			index++;
			playCurrent();
		} else if ("All".equalsIgnoreCase(repeatMode)) {
			index = 0;
			playCurrent();
		} else {
			playing = false;
			status = "Finished";
		}
	}

	public static int currentIndex() { return index; }

	public static List<String> trackNames() {
		List<String> out = new ArrayList<>();
		for (Path p : PLAYLIST) {
			out.add(stripExt(p.getFileName().toString()));
		}
		return out;
	}

	public static void playIndex(int idx) {
		if (idx < 0 || idx >= PLAYLIST.size()) return;
		index = idx;
		paused = false;
		pausedMicros = 0L;
		playCurrent();
	}

	public static void seekTo(long ms) {
		if (clip != null) {
			long clamped = Math.max(0L, Math.min(clip.getMicrosecondLength() - 1000L, ms * 1000L));
			pausedMicros = clamped;
			clip.setMicrosecondPosition(clamped);
		}
	}
}
