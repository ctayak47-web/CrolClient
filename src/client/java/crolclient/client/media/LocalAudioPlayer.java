package crolclient.client.media;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.audio.Library;
import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.JOrbisAudioStream;

/**
 * Local music player for .ogg and .wav files in config/crolclient/music. OGG is decoded by
 * Minecraft's own JOrbis stream and both formats play through Minecraft's OpenAL sound engine
 * (works on desktop and on Android launchers like Zalith, where javax.sound clips are missing).
 */
public final class LocalAudioPlayer {
	private static final ExecutorService SEEK_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-AudioSeek");
		t.setDaemon(true);
		return t;
	});

	private final List<Path> tracks = new ArrayList<>();
	private int index = -1;
	private volatile boolean playing;
	private boolean loop = true;
	private float volume = 0.8f;
	private volatile double position;
	private volatile double duration;
	private volatile double anchorPos;
	private volatile long anchorNs = System.nanoTime();
	private volatile ChannelAccess.ChannelHandle handle;
	private volatile int generation;
	private volatile String status = "idle";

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
		ChannelAccess.ChannelHandle h = handle;
		if (h != null) {
			float vol = volume;
			h.execute(ch -> {
				if (ch != null) {
					ch.setVolume(vol);
				}
			});
		}
	}

	public double position() {
		return position;
	}

	public double duration() {
		return duration;
	}

	public String status() {
		return status;
	}

	public void playIndex(int i, boolean autoPlay) {
		if (tracks.isEmpty()) {
			refresh();
		}
		if (tracks.isEmpty()) {
			index = -1;
			playing = false;
			status = "no files in config/crolclient/music";
			return;
		}
		index = Math.floorMod(i, tracks.size());
		load(current(), autoPlay, 0.0);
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
		if (handle == null) {
			load(current(), true, position);
			return;
		}
		anchorNs = System.nanoTime();
		anchorPos = position;
		playing = true;
		ChannelAccess.ChannelHandle h = handle;
		double posSnapshot = position;
		h.execute(ch -> {
			if (ch == null) {
				return;
			}
			if (posSnapshot <= 0.001) {
				ch.play();
			} else {
				ch.unpause();
			}
		});
	}

	public void pause() {
		if (playing) {
			position = anchorPos + (System.nanoTime() - anchorNs) / 1e9;
		}
		playing = false;
		ChannelAccess.ChannelHandle h = handle;
		if (h != null) {
			h.execute(ch -> {
				if (ch != null) {
					ch.pause();
				}
			});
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
		double target = Math.max(0, duration > 0 ? Math.min(duration, seconds) : seconds);
		if (current() == null) {
			position = target;
			anchorPos = target;
			anchorNs = System.nanoTime();
			return;
		}
		load(current(), playing, target);
	}

	public void restart() {
		seek(0);
	}

	private void load(Path path, boolean autoPlay, double startPos) {
		int gen = ++generation;
		releaseHandle();
		double clampedStart = Math.max(0, startPos);
		position = clampedStart;
		anchorPos = clampedStart;
		anchorNs = System.nanoTime();
		duration = 0;
		playing = autoPlay;
		if (path == null) {
			return;
		}
		AudioStream stream;
		double fileDuration;
		try {
			stream = openStream(path);
			if (stream == null) {
				playing = false;
				status = "unsupported file: " + path.getFileName();
				return;
			}
			fileDuration = durationOf(path, stream);
		} catch (Throwable t) {
			playing = false;
			status = "cannot open " + path.getFileName() + ": " + t.getClass().getSimpleName();
			return;
		}
		duration = fileDuration > 0.1 ? fileDuration : 0;
		if (duration > 0 && clampedStart > duration) {
			clampedStart = Math.max(0, duration - 0.1);
			position = clampedStart;
			anchorPos = clampedStart;
		}
		status = (autoPlay ? "playing " : "paused ") + path.getFileName();

		if (clampedStart <= 0.05) {
			startChannel(stream, autoPlay, gen);
			return;
		}

		// True seek: WAV skips bytes directly in O(1), OGG decodes & discards PCM on a worker thread.
		final double seekTarget = clampedStart;
		if (stream instanceof WavAudioStream wav) {
			try {
				wav.skipSeconds(seekTarget);
			} catch (IOException ignored) {
			}
			startChannel(stream, autoPlay, gen);
			return;
		}

		status = "seeking " + path.getFileName();
		CompletableFuture.runAsync(() -> {
			if (gen != generation) {
				closeQuietly(stream);
				return;
			}
			try {
				skipStreamSeconds(stream, seekTarget, gen);
			} catch (Throwable ignored) {
			}
			if (gen != generation) {
				closeQuietly(stream);
				return;
			}
			anchorPos = seekTarget;
			position = seekTarget;
			anchorNs = System.nanoTime();
			status = (autoPlay ? "playing " : "paused ") + path.getFileName();
			Minecraft mc = Minecraft.getInstance();
			if (mc != null) {
				mc.execute(() -> {
					if (gen != generation) {
						closeQuietly(stream);
						return;
					}
					startChannel(stream, autoPlay, gen);
				});
			} else {
				closeQuietly(stream);
			}
		}, SEEK_EXECUTOR);
	}

	private void skipStreamSeconds(AudioStream stream, double seconds, int gen) throws IOException {
		AudioFormat fmt = stream.getFormat();
		if (fmt == null || seconds <= 0) {
			return;
		}
		double sampleRate = fmt.getFrameRate() > 0 ? fmt.getFrameRate() : fmt.getSampleRate();
		if (sampleRate <= 0) {
			sampleRate = 44100.0;
		}
		int frameSize = fmt.getFrameSize() > 0 ? fmt.getFrameSize() : Math.max(1, fmt.getChannels() * 2);
		long targetBytes = (long) Math.floor(seconds * sampleRate) * frameSize;
		long skipped = 0;
		final int chunk = 32768;
		while (skipped < targetBytes && gen == generation) {
			int want = (int) Math.min(chunk, targetBytes - skipped);
			ByteBuffer buf = stream.read(want);
			if (buf == null || !buf.hasRemaining()) {
				break;
			}
			skipped += buf.remaining();
		}
	}

	private void startChannel(AudioStream stream, boolean startPlaying, int gen) {
		ChannelAccess access = access();
		if (access == null) {
			// Sound engine not ready: close stream and keep timer running so the UI still works.
			closeQuietly(stream);
			status = "sound engine unavailable";
			return;
		}
		access.createHandle(Library.Pool.STREAMING).thenAccept(h -> {
			if (h == null) {
				closeQuietly(stream);
				return;
			}
			if (gen != generation) {
				// Never call h.release() manually; stop the channel so SoundEngine cleans it up safely.
				stopHandleSafely(h);
				closeQuietly(stream);
				return;
			}
			handle = h;
			float vol = volume;
			h.execute(ch -> {
				if (ch == null) {
					closeQuietly(stream);
					return;
				}
				ch.disableAttenuation();
				ch.setRelative(true);
				ch.setPitch(1f);
				ch.setVolume(vol);
				ch.setLooping(false);
				ch.attachBufferStream(stream);
				if (startPlaying) {
					ch.play();
				}
			});
		}).exceptionally(t -> {
			closeQuietly(stream);
			status = "audio error: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
			return null;
		});
	}

	private void replay() {
		Path path = current();
		if (path == null) {
			return;
		}
		load(path, playing, 0.0);
	}

	private static void stopHandleSafely(ChannelAccess.ChannelHandle h) {
		if (h == null) {
			return;
		}
		try {
			h.execute(ch -> {
				if (ch != null) {
					ch.play();
					ch.stop();
				}
			});
		} catch (Throwable ignored) {
		}
	}

	private void releaseHandle() {
		ChannelAccess.ChannelHandle h = handle;
		handle = null;
		stopHandleSafely(h);
	}

	public void closeClip() {
		generation++;
		releaseHandle();
	}

	public void tick(float dt) {
		if (playing) {
			position = anchorPos + (System.nanoTime() - anchorNs) / 1e9;
			if (duration > 0 && position >= duration) {
				if (loop) {
					replay();
				} else if (!tracks.isEmpty()) {
					next();
				} else {
					playing = false;
					position = 0;
				}
			}
		}
	}

	private static ChannelAccess access() {
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.getSoundManager() == null) {
				return null;
			}
			return mc.getSoundManager().soundEngine.channelAccess;
		} catch (Throwable ignored) {
			return null;
		}
	}

	private static AudioStream openStream(Path path) throws IOException {
		String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
		if (name.endsWith(".wav")) {
			return WavAudioStream.open(path);
		}
		if (name.endsWith(".ogg")) {
			return new JOrbisAudioStream(new BufferedInputStream(Files.newInputStream(path)));
		}
		return null;
	}

	private static double durationOf(Path path, AudioStream stream) {
		try {
			String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
			AudioFormat fmt = stream.getFormat();
			double rate = fmt != null && fmt.getFrameRate() > 0 ? fmt.getFrameRate() : 44100.0;
			if (name.endsWith(".ogg")) {
				long granule = oggGranule(path);
				if (granule > 0) {
					return granule / rate;
				}
			}
			if (stream instanceof WavAudioStream wav && wav.durationSeconds() > 0) {
				return wav.durationSeconds();
			}
			long bytes = Files.size(path);
			return Math.max(1.0, bytes * 8.0 / 128_000.0);
		} catch (Throwable ignored) {
			return 0;
		}
	}

	/** Last Ogg page granule position = total PCM samples. */
	private static long oggGranule(Path path) {
		try (RandomAccessFile raf = new RandomAccessFile(path.toFile(), "r")) {
			long len = raf.length();
			int tail = (int) Math.min(len, 131072);
			byte[] buf = new byte[tail];
			raf.seek(len - tail);
			raf.readFully(buf);
			for (int i = tail - 4; i >= 0; i--) {
				if (buf[i] == 'O' && buf[i + 1] == 'g' && buf[i + 2] == 'g' && buf[i + 3] == 'S' && i + 14 <= tail) {
					long granule = ByteBuffer.wrap(buf, i + 6, 8).order(ByteOrder.LITTLE_ENDIAN).getLong();
					if (granule > 0 && granule != -1L) {
						return granule;
					}
				}
			}
		} catch (Throwable ignored) {
		}
		return 0;
	}

	private static void closeQuietly(AudioStream stream) {
		if (stream == null) {
			return;
		}
		try {
			stream.close();
		} catch (Throwable ignored) {
		}
	}

	/** Minimal PCM WAV reader that feeds 16-bit (or 8/24/32-bit) PCM to the sound engine. */
	static final class WavAudioStream implements AudioStream {
		private final FileInputStream in;
		private final AudioFormat format;
		private final long dataSize;
		private final long frameSize;
		private long remaining;

		private WavAudioStream(FileInputStream in, AudioFormat format, long dataSize) {
			this.in = in;
			this.format = format;
			this.dataSize = dataSize;
			this.frameSize = Math.max(1, format.getFrameSize());
			this.remaining = dataSize;
		}

		static WavAudioStream open(Path path) throws IOException {
			RandomAccessFile raf = new RandomAccessFile(path.toFile(), "r");
			try {
				byte[] riff = new byte[12];
				raf.readFully(riff);
				if (riff[0] != 'R' || riff[1] != 'I' || riff[2] != 'F' || riff[3] != 'F') {
					throw new IOException("not a WAV file");
				}
				int fmtTag = 1;
				int channels = 2;
				int rate = 44100;
				int bits = 16;
				long dataStart = -1;
				long dataSize = -1;
				byte[] hdr = new byte[8];
				while (raf.getFilePointer() + 8 <= raf.length()) {
					raf.readFully(hdr);
					String id = new String(hdr, 0, 4, java.nio.charset.StandardCharsets.US_ASCII);
					long size = Integer.toUnsignedLong(ByteBuffer.wrap(hdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt());
					long chunkStart = raf.getFilePointer();
					if (id.equals("fmt ")) {
						int n = (int) Math.min(size, 40);
						byte[] fmt = new byte[n];
						raf.readFully(fmt);
						fmtTag = ByteBuffer.wrap(fmt, 0, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
						channels = ByteBuffer.wrap(fmt, 2, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
						rate = ByteBuffer.wrap(fmt, 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
						bits = ByteBuffer.wrap(fmt, 14, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
						if (fmtTag == 0xFFFE && n >= 26) {
							fmtTag = ByteBuffer.wrap(fmt, 24, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
						}
						raf.seek(chunkStart + size + (size & 1));
					} else if (id.equals("data")) {
						dataStart = chunkStart;
						dataSize = size > 0 && chunkStart + size <= raf.length() ? size : raf.length() - chunkStart;
						break;
					} else {
						raf.seek(chunkStart + size + (size & 1));
					}
				}
				if (dataStart < 0 || dataSize <= 0) {
					throw new IOException("WAV data chunk missing");
				}
				if (fmtTag != 1) {
					throw new IOException("WAV is not PCM (format " + fmtTag + ")");
				}
				if (channels < 1) {
					channels = 1;
				}
				if (bits != 8 && bits != 16 && bits != 24 && bits != 32) {
					bits = 16;
				}
				if (rate <= 0) {
					rate = 44100;
				}
				FileInputStream in = new FileInputStream(path.toFile());
				long skip = dataStart;
				while (skip > 0) {
					long s = in.skip(skip);
					if (s <= 0) {
						break;
					}
					skip -= s;
				}
				AudioFormat format = new AudioFormat(rate, bits, channels, bits != 8, false);
				return new WavAudioStream(in, format, dataSize);
			} finally {
				raf.close();
			}
		}

		void skipSeconds(double seconds) throws IOException {
			if (seconds <= 0) {
				return;
			}
			long targetBytes = (long) Math.floor(seconds * format.getFrameRate()) * frameSize;
			targetBytes = Math.min(targetBytes, remaining);
			long toSkip = targetBytes;
			while (toSkip > 0) {
				long skipped = in.skip(toSkip);
				if (skipped <= 0) {
					break;
				}
				toSkip -= skipped;
				remaining -= skipped;
			}
		}

		@Override
		public AudioFormat getFormat() {
			return format;
		}

		double durationSeconds() {
			return dataSize / (double) frameSize / format.getFrameRate();
		}

		@Override
		public ByteBuffer read(int byteCount) throws IOException {
			if (remaining <= 0 || byteCount <= 0) {
				return ByteBuffer.allocate(0);
			}
			int want = (int) Math.min(Math.min(byteCount, remaining), 1 << 16);
			byte[] buf = new byte[want];
			int got = 0;
			while (got < want) {
				int n = in.read(buf, got, want - got);
				if (n < 0) {
					break;
				}
				got += n;
			}
			if (got <= 0) {
				remaining = 0;
				return ByteBuffer.allocate(0);
			}
			remaining -= got;
			return ByteBuffer.wrap(buf, 0, got);
		}

		@Override
		public void close() throws IOException {
			remaining = 0;
			in.close();
		}
	}
}
