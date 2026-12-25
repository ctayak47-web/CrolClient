package crolclient.client.media;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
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
	private static boolean loop;
	private static float volume = 0.7f;
	private static volatile String trackName = "No track";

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
						return n.endsWith(".wav") || n.endsWith(".ogg");
					})
					.sorted()
					.forEach(PLAYLIST::add);
			}
			if (!PLAYLIST.isEmpty() && index < 0) {
				index = 0;
				trackName = stripExt(PLAYLIST.get(0).getFileName().toString());
			}
		} catch (Throwable ignored) {
		}
	}

	public static boolean isPlaying() { return playing; }
	public static boolean isLoop() { return loop; }
	public static void setLoop(boolean b) { loop = b; }
	public static float volume() { return volume; }
	public static void setVolume(float v) {
		volume = Math.max(0f, Math.min(1f, v));
		applyVolume();
	}
	public static String trackName() { return trackName; }
	public static int trackCount() { return PLAYLIST.size(); }

	public static long positionMs() {
		return clip != null ? clip.getMicrosecondPosition() / 1000L : 0L;
	}

	public static long lengthMs() {
		return clip != null ? Math.max(1L, clip.getMicrosecondLength() / 1000L) : 1L;
	}

	public static void togglePlayPause() {
		if (PLAYLIST.isEmpty()) {
			LyricsManager.toggleTimer();
			return;
		}
		if (playing) pause();
		else playCurrent();
	}

	public static void pause() {
		if (clip != null && clip.isRunning()) {
			clip.stop();
		}
		playing = false;
	}

	public static void next() {
		if (PLAYLIST.isEmpty()) return;
		index = (index + 1) % PLAYLIST.size();
		playCurrent();
	}

	public static void prev() {
		if (PLAYLIST.isEmpty()) return;
		index = (index - 1 + PLAYLIST.size()) % PLAYLIST.size();
		playCurrent();
	}

	private static void playCurrent() {
		if (index < 0 || index >= PLAYLIST.size()) return;
		Path file = PLAYLIST.get(index);
		trackName = stripExt(file.getFileName().toString());
		String[] meta = LyricsManager.parseName(trackName);
		LyricsManager.setTrackMeta(meta[0], meta[1]);
		LyricsManager.resetForTrack();

		// Look for sidecar .lrc or .srt
		Path lrc = file.resolveSibling(trackName + ".lrc");
		Path srt = file.resolveSibling(trackName + ".srt");
		if (Files.exists(lrc)) LyricsManager.loadLocalLyrics(lrc);
		else if (Files.exists(srt)) LyricsManager.loadLocalLyrics(srt);
		else LyricsManager.autoFetch(file);

		IO.execute(() -> {
			try {
				if (clip != null) {
					clip.close();
					clip = null;
				}
				if (file.getFileName().toString().toLowerCase().endsWith(".wav")) {
					try (AudioInputStream ais = AudioSystem.getAudioInputStream(file.toFile())) {
						Clip next = AudioSystem.getClip();
						next.open(ais);
						if (loop) {
							next.loop(Clip.LOOP_CONTINUOUSLY);
						}
						clip = next;
						applyVolume();
						next.start();
						playing = true;
					}
				} else {
					// Android/JavaSound fallback: drive lyrics timer cleanly for .ogg if no SPI decoder is installed
					playing = false;
					LyricsManager.playTimer();
				}
			} catch (Throwable ignored) {
				playing = false;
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
}
