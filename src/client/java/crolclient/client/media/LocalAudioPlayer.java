package crolclient.client.media;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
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
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;

/**
 * OpenAL + STBVorbis audio engine for CrolClient.
 * Decodes .ogg (Vorbis) natively via LWJGL STBVorbis and .wav via AudioSystem,
 * then plays directly through Minecraft's active OpenAL Soft device so music
 * works cleanly on Android/Zalith Launcher AND desktop PC with real seek,
 * pause/resume, volume, loop, and auto-advance.
 */
public final class LocalAudioPlayer {
	private static final Path MUSIC_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/music");
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Audio");
		t.setDaemon(true);
		return t;
	});

	private static final List<Path> PLAYLIST = new ArrayList<>();
	private static int index = -1;

	// OpenAL handles (always manipulated on main MC client thread where AL context is current)
	private static int alSource = 0;
	private static int alBuffer = 0;
	private static long durationMs = 1L;
	private static long pausedMs = 0L;

	private static volatile boolean playing;
	private static volatile boolean paused;
	private static boolean loop;
	private static float volume = 0.85f;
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
		runOnAlThread(() -> {
			if (alSource != 0) {
				AL10.alSourcei(alSource, AL10.AL_LOOPING, loop ? AL10.AL_TRUE : AL10.AL_FALSE);
			}
		});
	}

	public static float volume() { return volume; }
	public static void setVolume(float v) {
		volume = Math.max(0f, Math.min(1f, v));
		runOnAlThread(() -> {
			if (alSource != 0) {
				AL10.alSourcef(alSource, AL10.AL_GAIN, volume);
			}
		});
	}

	public static String trackName() { return trackName; }
	public static String status() { return status; }
	public static int trackCount() { return PLAYLIST.size(); }
	public static int currentIndex() { return index; }

	public static List<String> trackNames() {
		List<String> out = new ArrayList<>();
		for (Path p : PLAYLIST) {
			out.add(stripExt(p.getFileName().toString()));
		}
		return out;
	}

	public static long positionMs() {
		if (alSource != 0 && playing) {
			try {
				float sec = AL10.alGetSourcef(alSource, AL11.AL_SEC_OFFSET);
				return Math.max(0L, Math.round(sec * 1000.0));
			} catch (Throwable ignored) {
			}
		}
		return pausedMs;
	}

	public static long lengthMs() {
		return Math.max(1L, durationMs);
	}

	public static void seekTo(long ms) {
		long clamped = Math.max(0L, Math.min(durationMs, ms));
		pausedMs = clamped;
		runOnAlThread(() -> {
			if (alSource != 0) {
				AL10.alSourcef(alSource, AL11.AL_SEC_OFFSET, clamped / 1000.0f);
			}
		});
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
			if (alSource != 0) AL10.alSourcePause(alSource);
		});
	}

	private static void resume() {
		playing = true;
		paused = false;
		status = "Playing";
		runOnAlThread(() -> {
			if (alSource != 0) {
				AL10.alSourcef(alSource, AL10.AL_GAIN, volume);
				AL10.alSourcei(alSource, AL10.AL_LOOPING, loop ? AL10.AL_TRUE : AL10.AL_FALSE);
				AL10.alSourcePlay(alSource);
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
		if (!playing || paused || PLAYLIST.isEmpty() || alSource == 0) return;
		if ("One".equalsIgnoreCase(repeatMode)) return;
		try {
			int state = AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE);
			if (state == AL10.AL_PLAYING || state == AL10.AL_PAUSED) return;
			if (positionMs() < Math.max(0L, durationMs - 600L) && state == AL10.AL_INITIAL) return;
		} catch (Throwable ignored) {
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
			status = "Finished";
		}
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

		status = "Decoding...";
		IO.execute(() -> {
			try {
				byte[] rawBytes = Files.readAllBytes(file);
				String lower = file.getFileName().toString().toLowerCase();

				final short[] pcmSamples;
				final int sampleRate;
				final int channels;

				if (lower.endsWith(".ogg")) {
					ByteBuffer oggBuf = MemoryUtil.memAlloc(rawBytes.length);
					oggBuf.put(rawBytes).flip();
					try (MemoryStack stack = MemoryStack.stackPush()) {
						IntBuffer chBuf = stack.mallocInt(1);
						IntBuffer srBuf = stack.mallocInt(1);
						ShortBuffer decoded = STBVorbis.stb_vorbis_decode_memory(oggBuf, chBuf, srBuf);
						if (decoded == null) {
							status = "Bad .ogg file";
							return;
						}
						channels = Math.max(1, chBuf.get(0));
						sampleRate = Math.max(8000, srBuf.get(0));
						pcmSamples = new short[decoded.remaining()];
						decoded.get(pcmSamples);
						LibCStdlib.free(decoded);
					} finally {
						MemoryUtil.memFree(oggBuf);
					}
				} else {
					try (InputStream in = new BufferedInputStream(Files.newInputStream(file));
					     AudioInputStream baseIn = AudioSystem.getAudioInputStream(in)) {
						AudioFormat baseFmt = baseIn.getFormat();
						channels = Math.min(2, Math.max(1, baseFmt.getChannels()));
						sampleRate = Math.max(8000, Math.round(baseFmt.getSampleRate()));
						AudioFormat pcmFmt = new AudioFormat(
							AudioFormat.Encoding.PCM_SIGNED,
							sampleRate, 16, channels, channels * 2, sampleRate, false
						);
						AudioInputStream stream = AudioSystem.isConversionSupported(pcmFmt, baseFmt)
							? AudioSystem.getAudioInputStream(pcmFmt, baseIn)
							: baseIn;
						ByteArrayOutputStream baos = new ByteArrayOutputStream();
						byte[] buf = new byte[8192];
						int n;
						while ((n = stream.read(buf)) >= 0) baos.write(buf, 0, n);
						byte[] pcmBytes = baos.toByteArray();
						pcmSamples = new short[pcmBytes.length / 2];
						for (int i = 0; i < pcmSamples.length; i++) {
							int lo = pcmBytes[i * 2] & 0xFF;
							int hi = pcmBytes[i * 2 + 1];
							pcmSamples[i] = (short) ((hi << 8) | lo);
						}
					}
				}

				long dur = Math.max(1000L, Math.round((pcmSamples.length / (double) channels) * 1000.0 / sampleRate));
				int format = (channels == 1) ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16;

				runOnAlThread(() -> {
					try {
						cleanupAl();
						int bufId = AL10.alGenBuffers();
						int srcId = AL10.alGenSources();
						ShortBuffer sb = MemoryUtil.memAllocShort(pcmSamples.length);
						try {
							sb.put(pcmSamples).flip();
							AL10.alBufferData(bufId, format, sb, sampleRate);
						} finally {
							MemoryUtil.memFree(sb);
						}
						AL10.alSourcei(srcId, AL10.AL_BUFFER, bufId);
						AL10.alSourcef(srcId, AL10.AL_GAIN, volume);
						AL10.alSourcei(srcId, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
						AL10.alSource3f(srcId, AL10.AL_POSITION, 0f, 0f, 0f);
						AL10.alSourcei(srcId, AL10.AL_LOOPING, loop ? AL10.AL_TRUE : AL10.AL_FALSE);
						AL10.alSourcePlay(srcId);

						alBuffer = bufId;
						alSource = srcId;
						durationMs = dur;
						pausedMs = 0L;
						paused = false;
						playing = true;
						status = lower.endsWith(".ogg") ? "Playing OGG (AL)" : "Playing WAV (AL)";
					} catch (Throwable e) {
						playing = false;
						paused = false;
						status = "AL err: " + e.getClass().getSimpleName();
						LyricsManager.playTimer();
					}
				});
			} catch (Throwable e) {
				playing = false;
				paused = false;
				status = "Audio err: " + e.getClass().getSimpleName();
				LyricsManager.playTimer();
			}
		});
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
		if (alBuffer != 0) {
			try {
				AL10.alDeleteBuffers(alBuffer);
			} catch (Throwable ignored) {
			}
			alBuffer = 0;
		}
	}

	private static void runOnAlThread(Runnable r) {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null) mc.execute(r);
		else r.run();
	}

	private static String stripExt(String name) {
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}
}
