package crolclient.client.media;

import java.io.BufferedInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Local music player: .ogg/.wav files from config/crolclient/music. WAV is decoded with
 * javax.sound when available (desktop JVMs); OGG files are listed and played with a
 * timer-driven progress/lyrics fallback so subtitles always work on Android.
 */
public final class LocalAudioPlayer {
	private final List<Path> tracks = new ArrayList<>();
	private int index = -1;
	private boolean playing;
	private boolean loop = true;
	private float volume = 0.8f;
	private double position;
	private double duration;
	private Clip clip;
	private long lastNs = System.nanoTime();

	public static Path musicDir() {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve("crolclient").resolve("music");
		try {
			Files.createDirectories(dir);
		} catch (Exception ignored) {
		}
		return dir;
	}

	public void refresh() {
		tracks.clear();
		Path dir = musicDir();
		try (Stream<Path> s = Files.list(dir)) {
			s.filter(Files::isRegularFile)
				.filter(p -> {
					String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
					return n.endsWith(".ogg") || n.endsWith(".wav");
				})
				.sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
				.forEach(tracks::add);
		} catch (Exception ignored) {
		}
	}

	public List<Path> tracks() {
		if (tracks.isEmpty()) {
			refresh();
		}
		return tracks;
	}

	public int index() {
		return index;
	}

	public Path current() {
		return index >= 0 && index < tracks.size() ? tracks.get(index) : null;
	}

	public boolean isPlaying() {
		return playing;
	}

	public boolean isLoop() {
		return loop;
	}

	public void setLoop(boolean loop) {
		this.loop = loop;
	}

	public float volume() {
		return volume;
	}

	public void setVolume(float v) {
		volume = Math.max(0f, Math.min(1f, v));
		applyVolume();
	}

	public double position() {
		return position;
	}

	public double duration() {
		return duration;
	}

	public void playIndex(int i, boolean autoPlay) {
		if (tracks.isEmpty()) {
			refresh();
		}
		if (tracks.isEmpty()) {
			index = -1;
			playing = false;
			return;
		}
		index = Math.floorMod(i, tracks.size());
		load(current(), autoPlay);
	}

	public void next() {
		if (tracks.isEmpty()) {
			refresh();
		}
		playIndex(index + 1, true);
	}

	public void prev() {
		if (tracks.isEmpty()) {
			refresh();
		}
		playIndex(index <= 0 ? tracks.size() - 1 : index - 1, true);
	}

	public void play() {
		if (current() == null) {
			refresh();
			if (!tracks.isEmpty()) {
				playIndex(0, true);
				return;
			}
		}
		playing = true;
		if (clip != null) {
			try {
				clip.start();
			} catch (Throwable ignored) {
			}
		}
	}

	public void pause() {
		playing = false;
		if (clip != null) {
			try {
				clip.stop();
			} catch (Throwable ignored) {
			}
		}
	}

	public void toggle() {
		if (playing) {
			pause();
		} else {
			play();
		}
	}

	public void seek(double seconds) {
		position = Math.max(0, duration > 0 ? Math.min(duration, seconds) : seconds);
		if (clip != null) {
			try {
				clip.setMicrosecondPosition((long) (position * 1_000_000.0));
			} catch (Throwable ignored) {
			}
		}
	}

	public void restart() {
		seek(0);
	}

	private void load(Path path, boolean autoPlay) {
		closeClip();
		position = 0;
		duration = 0;
		playing = autoPlay;
		if (path == null) {
			return;
		}
		String name = path.getFileName().toString();
		if (name.toLowerCase(Locale.ROOT).endsWith(".wav")) {
			try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
				float rate = in.getFormat().getFrameRate();
				long frames = in.getFrameLength();
				if (rate > 0 && frames > 0) {
					duration = frames / rate;
				}
				clip = AudioSystem.getClip();
				clip.open(in);
				applyVolume();
				if (autoPlay) {
					clip.start();
				}
			} catch (Throwable ignored) {
				closeClip();
			}
		}
		if (duration <= 0) {
			try {
				long bytes = Files.size(path);
				// rough estimate for Vorbis ~128 kbit/s so progress bars still move
				duration = Math.max(20.0, bytes * 8.0 / 128_000.0);
			} catch (Exception ignored) {
				duration = 0;
			}
		}
		lastNs = System.nanoTime();
	}

	private void applyVolume() {
		if (clip != null) {
			try {
				var ctrl = clip.getControl(javax.sound.sampled.FloatControl.Type.MASTER_GAIN);
				if (ctrl instanceof javax.sound.sampled.FloatControl fc) {
					float db = volume <= 0.001f ? fc.getMinimum() : (float) (20.0 * Math.log10(volume));
					fc.setValue(Math.max(fc.getMinimum(), Math.min(fc.getMaximum(), db)));
				}
			} catch (Throwable ignored) {
			}
		}
	}

	public void closeClip() {
		if (clip != null) {
			try {
				clip.stop();
				clip.close();
			} catch (Throwable ignored) {
			}
			clip = null;
		}
	}

	public void tick(float dt) {
		long now = System.nanoTime();
		if (playing) {
			if (clip != null && clip.isRunning()) {
				position = clip.getMicrosecondPosition() / 1_000_000.0;
			} else if (clip == null) {
				position += dt;
			}
			if (duration > 0 && position >= duration) {
				if (loop) {
					restart();
					if (clip != null) {
						try {
							clip.start();
						} catch (Throwable ignored) {
						}
					}
				} else if (!tracks.isEmpty()) {
					next();
				} else {
					playing = false;
					position = 0;
				}
			}
		}
		lastNs = now;
	}
}
