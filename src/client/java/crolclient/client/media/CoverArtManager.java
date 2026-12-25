package crolclient.client.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Automatically downloads album cover artwork by song title using the public
 * iTunes Search API, converts JPEG -> PNG for NativeImage compatibility, caches
 * to config/crolclient/covers/, and registers DynamicTextures cleanly.
 */
public final class CoverArtManager {
	private static final Path CACHE_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/covers");
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Covers");
		t.setDaemon(true);
		return t;
	});
	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(6))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	private static final Map<String, Identifier> LOADED = new ConcurrentHashMap<>();
	private static final Set<String> IN_FLIGHT = ConcurrentHashMap.newKeySet();

	private static volatile Identifier currentTexture;
	private static volatile String currentKey = "";
	private static volatile String status = "Idle";

	private CoverArtManager() {
	}

	public static Identifier currentTexture() {
		return currentTexture;
	}

	public static String status() {
		return status;
	}

	public static void request(String artist, String track) {
		String q = ((artist == null ? "" : artist.trim()) + " " + (track == null ? "" : track.trim())).trim();
		if (q.isEmpty()) {
			currentTexture = null;
			currentKey = "";
			return;
		}
		String key = sanitize(q);
		if (key.isEmpty()) return;
		currentKey = key;

		Identifier cachedId = LOADED.get(key);
		if (cachedId != null) {
			currentTexture = cachedId;
			status = "Cached";
			return;
		}
		if (!IN_FLIGHT.add(key)) {
			return;
		}
		status = "Fetching cover...";

		IO.execute(() -> {
			try {
				Files.createDirectories(CACHE_DIR);
				Path diskFile = CACHE_DIR.resolve(key + ".png");
				byte[] pngBytes = null;

				if (Files.exists(diskFile)) {
					pngBytes = Files.readAllBytes(diskFile);
				} else {
					String apiUrl = "https://itunes.apple.com/search?media=music&entity=song&limit=1&term="
						+ URLEncoder.encode(q, StandardCharsets.UTF_8);
					HttpRequest req = HttpRequest.newBuilder(URI.create(apiUrl))
						.timeout(Duration.ofSeconds(8))
						.header("User-Agent", "CrolClient/1.0.0 (Minecraft Fabric)")
						.GET()
						.build();
					HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
					if (resp.statusCode() == 200) {
						JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
						JsonArray results = root.has("results") ? root.getAsJsonArray("results") : null;
						if (results != null && !results.isEmpty()) {
							JsonObject item = results.get(0).getAsJsonObject();
							if (item.has("artworkUrl100") && !item.get("artworkUrl100").isJsonNull()) {
								String artUrl = item.get("artworkUrl100").getAsString().replace("100x100bb", "300x300bb");
								HttpRequest imgReq = HttpRequest.newBuilder(URI.create(artUrl))
									.timeout(Duration.ofSeconds(8))
									.header("User-Agent", "CrolClient/1.0.0 (Minecraft Fabric)")
									.GET()
									.build();
								HttpResponse<byte[]> imgResp = HTTP.send(imgReq, HttpResponse.BodyHandlers.ofByteArray());
								if (imgResp.statusCode() == 200 && imgResp.body() != null && imgResp.body().length > 256) {
									BufferedImage bi = ImageIO.read(new ByteArrayInputStream(imgResp.body()));
									if (bi != null) {
										ByteArrayOutputStream out = new ByteArrayOutputStream();
										ImageIO.write(bi, "png", out);
										pngBytes = out.toByteArray();
										Files.write(diskFile, pngBytes);
									}
								}
							}
						}
					}
				}

				if (pngBytes == null || pngBytes.length == 0) {
					if (key.equals(currentKey)) status = "No cover";
					return;
				}
				final byte[] finalPng = pngBytes;
				Minecraft mc = Minecraft.getInstance();
				if (mc == null) return;
				mc.execute(() -> {
					try {
						NativeImage nativeImg = NativeImage.read(new ByteArrayInputStream(finalPng));
						Identifier id = Identifier.fromNamespaceAndPath("crolclient", "cover_" + key);
						DynamicTexture tex = new DynamicTexture(() -> "crol_cover_" + key, nativeImg);
						mc.getTextureManager().register(id, tex);
						LOADED.put(key, id);
						if (key.equals(currentKey)) {
							currentTexture = id;
							status = "Cover ready";
						}
					} catch (Throwable e) {
						if (key.equals(currentKey)) status = "Decode err";
					}
				});
			} catch (Throwable e) {
				if (key.equals(currentKey)) status = "Offline";
			} finally {
				IN_FLIGHT.remove(key);
			}
		});
	}

	private static String sanitize(String s) {
		String out = s.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
		if (out.length() > 40) out = out.substring(0, 40);
		return out.isEmpty() ? Integer.toHexString(s.hashCode()) : out;
	}
}
