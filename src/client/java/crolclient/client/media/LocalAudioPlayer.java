package crolclient.client.media;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.system.MemoryUtil;

/**
 * Streaming audio engine for CrolClient using Minecraft's native JOrbisAudioStream
 * for .ogg (pure Java Vorbis — zero STBVorbis native crashes, ~256 KB RAM instead
 * of 100+ MB per song) and chunked AudioSystem for .wav, fed into a 4-buffer
 * OpenAL streaming queue on MC's active OpenAL Soft device.
 */
public final class LocalAudioPlayer {
	private static final Path MUSIC_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/music");
	private static final int STREAM_BUFFERS = 4;
	private static final int CHUNK_BYTES = 65536; // 64 KB per buffer (~256 KB total)

	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Audio");
		t.setDaemon(true);
		return t;
	});

	private static final List<Path> PLAYLIST = new ArrayList<>();
	private static final AtomicLong GENERATION = new AtomicLong(0L);
	private static int index = -1;

	// OpenAL handles (only touched on MC main client thread where AL context is current)
	private static int alSource = 0;
	private static int[] alBuffers = new int[0];
	private static int alFormat = AL10.AL_FORMAT_STEREO16;
	private static int alSampleRate = 44100;
	private static int alFrameBytes = 4;

	// Stream state
	private static volatile JOrbisAudioStream activeOgg;
	private static volatile AudioInputStream activeWav;
	private static volatile boolean eofReached;
	private static volatile long queuedBaseMs = 0L;
	private static volatile long durationMs = 1L;
	private static volatile long pausedMs = 0L;
	private static volatile long unqueuedBytes = 0L;
	private static volatile int byteRate = 176400; // bytes/sec fallback
	private static volatile boolean pumpScheduled;

	private static volatile boolean playing;
	private static volatile boolean paused;
	private static volatile boolean loop;
	private static volatile float volume = 0.85f;
	private static volatile String trackName = "No track";
	private static volatile String status = "Idle";
	private static volatile Path currentFile;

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
						return n.endsWith(".ogg") || n.endsWith(".wav");
					})
					.sorted()
					.forEach(PLAYLIST::add);
			}
			if (!PLAYLIST.isEmpty() && index < 0) {
				index = 0;
				trackName = stripExt(PLAYLIST.get(0).getFileName().toString());
				status = "Ready (" + PLAYLIST.size() + ")";
			} else if (PLAYLIST.isEmpty()) {
				index = -1;
				status = "Empty folder";
			} else if (index >= PLAYLIST.size()) {
				index = 0;
			}
		} catch (Throwable e) {
			status = "Scan error";
		}
	}

	public static boolean isPlaying() { return playing; }
	public static boolean isLoop() { return loop; }
	public static void setLoop(boolean b) { loop = b; }

	public static float volume() { return volume; }
	public static void setVolume(float v) {
		volume = Math.max(0f, Math.min(1f, v));
		runOnAlThread(() -> {
			if (alSource != 0) {
				try {
					AL10.alSourcef(alSource, AL10.AL_GAIN, volume);
				} catch (Throwable ignored) {
				}
			}
		});
	}

	public static String trackName() { return trackName; }
	public static String status() { return status; }
	public static int trackCount() { return PLAYLIST.size(); }
	public static int currentIndex() { return index; }

	public static synchronized List<String> trackNames() {
		List<String> out = new ArrayList<>(PLAYLIST.size());
		for (Path p : PLAYLIST) {
			out.add(stripExt(p.getFileName().toString()));
		}
		return out;
	}

	public static long positionMs() {
		if (alSource != 0 && playing && !paused) {
			try {
				float sec = AL10.alGetSourcef(alSource, AL11.AL_SEC_OFFSET);
				long base = queuedBaseMs + (long) ((unqueuedBytes * 1000.0) / Math.max(1, byteRate));
				return Math.max(0L, Math.min(durationMs, base + Math.round(sec * 1000.0)));
			} catch (Throwable ignored) {
			}
		}
		return pausedMs;
	}

	public static long lengthMs() {
		return Math.max(1L, durationMs);
	}

	public static void seekTo(long ms) {
		if (currentFile == null && !PLAYLIST.isEmpty() && index >= 0) {
			currentFile = PLAYLIST.get(index);
		}
		if (currentFile == null) return;
		long clamped = Math.max(0L, Math.min(durationMs, ms));
		pausedMs = clamped;
		startStream(currentFile, clamped, false);
	}

	public static void togglePlayPause() {
		if (PLAYLIST.isEmpty()) scan();
		if (PLAYLIST.isEmpty()) {
			status = "Add .ogg/.wav in music/";
			LyricsManager.toggleTimer();
			return;
		}
		if (playing) {
			pause();
		} else if (paused && alSource != 0) {
			resume();
		} else {
			playCurrent();
		}
	}

	public static void pause() {
		pausedMs = positionMs();
		playing = false;
		paused = true;
		status = "Paused";
		runOnAlThread(() -> {
			if (alSource != 0) {
				try {
					AL10.alSourcePause(alSource);
				} catch (Throwable ignored) {
				}
			}
		});
	}

	private static void resume() {
		playing = true;
		paused = false;
		status = "Playing";
		runOnAlThread(() -> {
			if (alSource != 0) {
				try {
					AL10.alSourcef(alSource, AL10.AL_GAIN, volume);
					AL10.alSourcePlay(alSource);
				} catch (Throwable ignored) {
				}
			}
		});
	}

	public static void next() {
		if (PLAYLIST.isEmpty()) return;
		index = (index + 1) % PLAYLIST.size();
		paused = false;
		pausedMs = 0L;
		playCurrent();
	}

	public static void prev() {
		if (PLAYLIST.isEmpty()) return;
		index = (index - 1 + PLAYLIST.size()) % PLAYLIST.size();
		paused = false;
		pausedMs = 0L;
		playCurrent();
	}

	public static void playIndex(int idx) {
		if (idx < 0 || idx >= PLAYLIST.size()) return;
		index = idx;
		paused = false;
		pausedMs = 0L;
		playCurrent();
	}

	public static void tickAutoAdvance(boolean shuffle, String repeatMode) {
		if (!playing || paused || PLAYLIST.isEmpty()) return;
		pumpBuffers(shuffle, repeatMode);
	}

	private static void pumpBuffers(boolean shuffle, String repeatMode) {
		if (pumpScheduled) return;
		long gen = GENERATION.get();
		if (alSource == 0) return;

		pumpScheduled = true;
		runOnAlThread(() -> {
			try {
				if (gen != GENERATION.get() || alSource == 0 || !playing || paused) return;

				int processed = AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_PROCESSED);
				if (processed > 0) {
					int[] freed = new int[processed];
					AL10.alSourceUnqueueBuffers(alSource, freed);
					int[] sizeTmp = new int[1];
					for (int bufId : freed) {
						try {
							AL10.alGetBufferi(bufId, AL10.AL_SIZE, sizeTmp);
							unqueuedBytes += Math.max(0, sizeTmp[0]);
						} catch (Throwable ignored) {
						}
					}
					if (!eofReached) {
						IO.execute(() -> fillAndQueue(gen, freed));
					}
				}

				int state = AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE);
				int queued = AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_QUEUED);
				if (state != AL10.AL_PLAYING && !paused) {
					if (queued > 0) {
						AL10.alSourcePlay(alSource);
					} else if (eofReached) {
						onTrackEnded(shuffle, repeatMode);
					}
				}
			} catch (Throwable ignored) {
			} finally {
				pumpScheduled = false;
			}
		});
	}

	private static void onTrackEnded(boolean shuffle, String repeatMode) {
		if (loop || "One".equalsIgnoreCase(repeatMode)) {
			if (currentFile != null) startStream(currentFile, 0L, false);
			return;
		}
		if (shuffle && PLAYLIST.size() > 1) {
			int nextIdx = index;
			while (nextIdx == index) nextIdx = (int) (Math.random() * PLAYLIST.size());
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
			paused = false;
			pausedMs = 0L;
			status = "Finished";
			closeStreams();
		}
	}

	private static void playCurrent() {
		if (index < 0 || index >= PLAYLIST.size()) return;
		Path file = PLAYLIST.get(index);
		currentFile = file;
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

		startStream(file, 0L, true);
	}

	private static void startStream(Path file, long startOffsetMs, boolean resetDuration) {
		long gen = GENERATION.incrementAndGet();
		status = startOffsetMs > 0L ? "Seeking..." : "Loading...";
		playing = false;
		paused = false;
		eofReached = false;

		IO.execute(() -> {
			closeStreams();
			if (gen != GENERATION.get()) return;

			try {
				String lower = file.getFileName().toString().toLowerCase();
				boolean isOgg = lower.endsWith(".ogg");
				AudioFormat fmt;

				if (isOgg) {
					InputStream in = new BufferedInputStream(Files.newInputStream(file), 32768);
					JOrbisAudioStream ogg = new JOrbisAudioStream(in);
					fmt = ogg.getFormat();
					activeOgg = ogg;
					if (resetDuration || durationMs <= 1000L) {
						long est = readOggDurationMs(file, Math.max(8000, Math.round(fmt.getSampleRate())));
						if (est > 0L) durationMs = est;
					}
				} else {
					InputStream in = new BufferedInputStream(Files.newInputStream(file), 32768);
					AudioInputStream baseIn = AudioSystem.getAudioInputStream(in);
					AudioFormat baseFmt = baseIn.getFormat();
					int ch = Math.min(2, Math.max(1, baseFmt.getChannels()));
					int sr = Math.max(8000, Math.round(baseFmt.getSampleRate()));
					AudioFormat pcmFmt = new AudioFormat(
						AudioFormat.Encoding.PCM_SIGNED,
						sr, 16, ch, ch * 2, sr, false
					);
					AudioInputStream wav = AudioSystem.isConversionSupported(pcmFmt, baseFmt)
						? AudioSystem.getAudioInputStream(pcmFmt, baseIn)
						: baseIn;
					fmt = wav.getFormat();
					activeWav = wav;
					if (resetDuration || durationMs <= 1000L) {
						long frames = baseIn.getFrameLength();
						if (frames > 0) {
							durationMs = Math.max(1000L, Math.round(frames * 1000.0 / sr));
						}
					}
				}

				int ch = Math.min(2, Math.max(1, fmt.getChannels()));
				int sr = Math.max(8000, Math.round(fmt.getSampleRate()));
				int frameBytes = Math.max(2, ch * 2);
				alFormat = (ch == 1) ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16;
				alSampleRate = sr;
				alFrameBytes = frameBytes;
				byteRate = sr * frameBytes;

				// Fast-skip to requested seek offset if needed
				if (startOffsetMs > 0L) {
					long targetBytes = (startOffsetMs * (long) byteRate) / 1000L;
					targetBytes -= (targetBytes % frameBytes);
					long skipped = 0L;
					while (skipped < targetBytes && gen == GENERATION.get()) {
						byte[] chunk = readNextChunk(CHUNK_BYTES);
						if (chunk == null || chunk.length == 0) {
							eofReached = true;
							break;
						}
						skipped += chunk.length;
					}
				}

				queuedBaseMs = startOffsetMs;
				unqueuedBytes = 0L;

				// Pre-decode initial buffers on IO thread (never stalls render thread)
				List<byte[]> initChunks = new ArrayList<>(STREAM_BUFFERS);
				for (int i = 0; i < STREAM_BUFFERS && !eofReached; i++) {
					byte[] chunk = readNextChunk(CHUNK_BYTES);
					if (chunk == null || chunk.length == 0) {
						eofReached = true;
						break;
					}
					initChunks.add(chunk);
				}

				if (initChunks.isEmpty() || gen != GENERATION.get()) {
					if (gen == GENERATION.get()) {
						status = "Empty/bad audio";
						closeStreams();
					}
					return;
				}

				runOnAlThread(() -> {
					if (gen != GENERATION.get()) return;
					try {
						cleanupAl();
						int srcId = AL10.alGenSources();
						int[] bufs = new int[STREAM_BUFFERS];
						AL10.alGenBuffers(bufs);

						int queued = 0;
						for (int i = 0; i < initChunks.size(); i++) {
							byte[] data = initChunks.get(i);
							uploadBuffer(bufs[i], data);
							AL10.alSourceQueueBuffers(srcId, bufs[i]);
							queued++;
						}

						if (queued == 0) {
							AL10.alDeleteBuffers(bufs);
							AL10.alDeleteSources(srcId);
							status = "AL upload failed";
							return;
						}

						AL10.alSourcef(srcId, AL10.AL_GAIN, volume);
						AL10.alSourcei(srcId, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
						AL10.alSource3f(srcId, AL10.AL_POSITION, 0f, 0f, 0f);
						AL10.alSourcePlay(srcId);

						alSource = srcId;
						alBuffers = bufs;
						pausedMs = startOffsetMs;
						paused = false;
						playing = true;
						status = isOgg ? "Playing (JOrbis)" : "Playing (WAV)";
					} catch (Throwable e) {
						playing = false;
						paused = false;
						status = "AL err: " + e.getClass().getSimpleName();
					}
				});
			} catch (Throwable e) {
				if (gen == GENERATION.get()) {
					playing = false;
					paused = false;
					status = "Decode err: " + e.getClass().getSimpleName();
					closeStreams();
				}
			}
		});
	}

	private static void fillAndQueue(long gen, int[] freedBufs) {
		if (gen != GENERATION.get() || eofReached) return;
		List<int[]> ids = new ArrayList<>(freedBufs.length);
		List<byte[]> chunks = new ArrayList<>(freedBufs.length);

		for (int bufId : freedBufs) {
			if (gen != GENERATION.get()) return;
			byte[] data = readNextChunk(CHUNK_BYTES);
			if (data == null || data.length == 0) {
				eofReached = true;
				break;
			}
			ids.add(new int[]{bufId});
			chunks.add(data);
		}
		if (ids.isEmpty()) return;

		runOnAlThread(() -> {
			if (gen != GENERATION.get() || alSource == 0) return;
			try {
				for (int i = 0; i < ids.size(); i++) {
					int bufId = ids.get(i)[0];
					uploadBuffer(bufId, chunks.get(i));
					AL10.alSourceQueueBuffers(alSource, bufId);
				}
				int state = AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE);
				if (playing && !paused && state != AL10.AL_PLAYING) {
					AL10.alSourcePlay(alSource);
				}
			} catch (Throwable ignored) {
			}
		});
	}

	private static byte[] readNextChunk(int maxBytes) {
		try {
			JOrbisAudioStream ogg = activeOgg;
			if (ogg != null) {
				ByteBuffer bb = ogg.read(maxBytes);
				if (bb == null || !bb.hasRemaining()) return null;
				int len = bb.remaining();
				len -= (len % alFrameBytes);
				if (len <= 0) return null;
				byte[] out = new byte[len];
				bb.get(out, 0, len);
				return out;
			}
			AudioInputStream wav = activeWav;
			if (wav != null) {
				byte[] buf = new byte[maxBytes];
				int total = 0;
				while (total < maxBytes) {
					int n = wav.read(buf, total, maxBytes - total);
					if (n <= 0) break;
					total += n;
				}
				total -= (total % alFrameBytes);
				if (total <= 0) return null;
				if (total == buf.length) return buf;
				byte[] trimmed = new byte[total];
				System.arraycopy(buf, 0, trimmed, 0, total);
				return trimmed;
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	private static void uploadBuffer(int bufId, byte[] data) {
		ByteBuffer nativeBuf = MemoryUtil.memAlloc(data.length);
		try {
			nativeBuf.put(data).flip();
			AL10.alBufferData(bufId, alFormat, nativeBuf, alSampleRate);
		} finally {
			MemoryUtil.memFree(nativeBuf);
		}
	}

	/**
	 * Reads the last OggS page granule position in < 1ms without decoding audio.
	 */
	private static long readOggDurationMs(Path file, int sampleRate) {
		try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
			long len = raf.length();
			if (len < 32) return 0L;
			int scan = (int) Math.min(len, 65536L);
			byte[] tail = new byte[scan];
			raf.seek(len - scan);
			raf.readFully(tail);
			for (int i = scan - 14; i >= 0; i--) {
				if (tail[i] == 'O' && tail[i + 1] == 'g' && tail[i + 2] == 'g' && tail[i + 3] == 'S') {
					long granule = 0L;
					for (int b = 0; b < 8; b++) {
						granule |= ((long) (tail[i + 6 + b] & 0xFF)) << (b * 8);
					}
					if (granule > 0L) {
						return Math.max(1000L, Math.round((granule * 1000.0) / sampleRate));
					}
				}
			}
		} catch (Throwable ignored) {
		}
		return 0L;
	}

	private static void closeStreams() {
		JOrbisAudioStream ogg = activeOgg;
		activeOgg = null;
		if (ogg != null) {
			try { ogg.close(); } catch (Throwable ignored) {}
		}
		AudioInputStream wav = activeWav;
		activeWav = null;
		if (wav != null) {
			try { wav.close(); } catch (Throwable ignored) {}
		}
	}

	private static void cleanupAl() {
		if (alSource != 0) {
			try {
				AL10.alSourceStop(alSource);
				AL10.alSourcei(alSource, AL10.AL_BUFFER, 0);
				AL10.alDeleteSources(alSource);
			} catch (Throwable ignored) {
			}
			alSource = 0;
		}
		if (alBuffers.length > 0) {
			try {
				AL10.alDeleteBuffers(alBuffers);
			} catch (Throwable ignored) {
			}
			alBuffers = new int[0];
		}
	}

	private static void runOnAlThread(Runnable r) {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && !mc.isSameThread()) {
			mc.execute(r);
		} else {
			r.run();
		}
	}

	private static String stripExt(String name) {
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}
}
