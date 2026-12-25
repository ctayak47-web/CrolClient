package crolclient.client.theme;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Downloads real 64x64 Minecraft player skins asynchronously by username
 * using the official Mojang API + SessionServer (with Minotar fallback),
 * caches them locally, and registers them as DynamicTextures.
 */
public final class OnlineSkinDownloader {
	private static final Path CACHE_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/skins");
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Skins");
		t.setDaemon(true);
		return t;
	});
	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(6))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	private static final Map<String, Identifier> LOADED = new ConcurrentHashMap<>();
	private static volatile String status = "Idle";
	private static volatile Identifier lastTexture = null;
	private static volatile String lastName = "";

	private OnlineSkinDownloader() {
	}

	public static String status() { return status; }
	public static Identifier lastTexture() { return lastTexture; }
	public static String lastName() { return lastName; }

	public static void downloadByUsername(String rawName, Consumer<Identifier> onSuccess) {
		String name = rawName == null ? "" : rawName.trim();
		if (name.isEmpty() || name.length() > 32) {
			status = "Enter valid name";
			return;
		}
		String safe = name.toLowerCase().replaceAll("[^a-z0-9_]", "");
		if (safe.isEmpty()) {
			status = "Invalid name";
			return;
		}

		if (LOADED.containsKey(safe)) {
			Identifier tex = LOADED.get(safe);
			lastTexture = tex;
			lastName = name;
			status = "Loaded: " + name;
			if (onSuccess != null) onSuccess.accept(tex);
			return;
		}

		status = "Downloading " + name + "...";
		IO.execute(() -> {
			try {
				Files.createDirectories(CACHE_DIR);
				Path cached = CACHE_DIR.resolve(safe + ".png");
				byte[] pngBytes = null;

				if (Files.exists(cached) && Files.size(cached) > 200) {
					pngBytes = Files.readAllBytes(cached);
				} else {
					pngBytes = fetchFromMojang(name);
					if (pngBytes == null) {
						pngBytes = fetchBytes("https://minotar.net/skin/" + URLEncoder.encode(name, StandardCharsets.UTF_8));
					}
					if (pngBytes != null && pngBytes.length > 200) {
						Files.write(cached, pngBytes);
					}
				}

				if (pngBytes == null || pngBytes.length <= 200) {
					status = "Not found: " + name;
					return;
				}

				final byte[] finalBytes = pngBytes;
				Minecraft mc = Minecraft.getInstance();
				if (mc == null) {
					status = "Client unavailable";
					return;
				}
				mc.execute(() -> {
					try {
						NativeImage img = NativeImage.read(new ByteArrayInputStream(finalBytes));
						Identifier id = Identifier.fromNamespaceAndPath("crolclient", "online_skin_" + safe);
						DynamicTexture dyn = new DynamicTexture(() -> "crol_skin_" + safe, img);
						mc.getTextureManager().register(id, dyn);
						LOADED.put(safe, id);
						lastTexture = id;
						lastName = name;
						status = "Ready: " + name;
						if (onSuccess != null) onSuccess.accept(id);
					} catch (Throwable e) {
						status = "Decode error";
					}
				});
			} catch (Throwable e) {
				status = "Network error";
			}
		});
	}

	private static byte[] fetchFromMojang(String name) {
		try {
			String profileJson = fetchString("https://api.mojang.com/users/profiles/minecraft/" + URLEncoder.encode(name, StandardCharsets.UTF_8));
			if (profileJson == null || profileJson.isEmpty()) return null;
			JsonObject p = JsonParser.parseString(profileJson).getAsJsonObject();
			if (!p.has("id")) return null;
			String uuid = p.get("id").getAsString();

			String sessionJson = fetchString("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid);
			if (sessionJson == null || sessionJson.isEmpty()) return null;
			JsonObject s = JsonParser.parseString(sessionJson).getAsJsonObject();
			if (!s.has("properties")) return null;
			JsonArray props = s.getAsJsonArray("properties");
			for (JsonElement el : props) {
				JsonObject prop = el.getAsJsonObject();
				if ("textures".equals(prop.get("name").getAsString())) {
					String decoded = new String(Base64.getDecoder().decode(prop.get("value").getAsString()), StandardCharsets.UTF_8);
					JsonObject texObj = JsonParser.parseString(decoded).getAsJsonObject();
					if (texObj.has("textures")) {
						JsonObject t = texObj.getAsJsonObject("textures");
						if (t.has("SKIN")) {
							String url = t.getAsJsonObject("SKIN").get("url").getAsString();
							return fetchBytes(url);
						}
					}
				}
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	private static String fetchString(String url) {
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.header("User-Agent", "CrolClient/1.0.0")
				.GET()
				.build();
			HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			return resp.statusCode() == 200 ? resp.body() : null;
		} catch (Throwable e) {
			return null;
		}
	}

	private static byte[] fetchBytes(String url) {
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.header("User-Agent", "CrolClient/1.0.0")
				.GET()
				.build();
			HttpResponse<byte[]> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
			return resp.statusCode() == 200 ? resp.body() : null;
		} catch (Throwable e) {
			return null;
		}
	}
}
