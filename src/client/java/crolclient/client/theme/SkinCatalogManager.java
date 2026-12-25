package crolclient.client.theme;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Manages real downloaded Minecraft skins stored in config/crolclient/skins/,
 * persists the active selection to config/crolclient/skin.txt, and supplies
 * activeTexture() to AbstractClientPlayerMixin so Apply Skin works in-game.
 */
public final class SkinCatalogManager {
	public record SkinEntry(String id, String name, Identifier texture) {}

	private static final Path SKINS_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient/skins");
	private static final Path SAVE_PATH = FabricLoader.getInstance().getConfigDir().resolve("crolclient/skin.txt");

	private static final List<SkinEntry> LIBRARY = new ArrayList<>();
	private static volatile Identifier activeTexture;
	private static volatile String activeName = "";
	private static boolean loaded;

	private SkinCatalogManager() {
	}

	public static synchronized void reloadLibrary() {
		LIBRARY.clear();
		try {
			Files.createDirectories(SKINS_DIR);
			Minecraft mc = Minecraft.getInstance();
			try (Stream<Path> s = Files.list(SKINS_DIR)) {
				s.filter(Files::isRegularFile)
					.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
					.sorted()
					.forEach(p -> {
						String fname = p.getFileName().toString();
						String base = fname.substring(0, fname.length() - 4);
						String safe = base.toLowerCase().replaceAll("[^a-z0-9_]+", "_");
						Identifier id = Identifier.fromNamespaceAndPath("crolclient", "saved_skin_" + safe);
						if (mc != null) {
							mc.execute(() -> {
								try {
									byte[] bytes = Files.readAllBytes(p);
									NativeImage img = NativeImage.read(new ByteArrayInputStream(bytes));
									DynamicTexture tex = new DynamicTexture(() -> "crol_saved_skin_" + safe, img);
									mc.getTextureManager().register(id, tex);
								} catch (Throwable ignored) {
								}
							});
						}
						LIBRARY.add(new SkinEntry(safe, base, id));
					});
			}
		} catch (Throwable ignored) {
		}
		ensureLoaded();
	}

	private static void ensureLoaded() {
		if (loaded) return;
		loaded = true;
		try {
			if (Files.exists(SAVE_PATH)) {
				String raw = Files.readString(SAVE_PATH, StandardCharsets.UTF_8).trim();
				if (raw.startsWith("custom:")) {
					String name = raw.substring("custom:".length()).trim();
					String safe = name.toLowerCase().replaceAll("[^a-z0-9_]+", "_");
					Path p = SKINS_DIR.resolve(safe + ".png");
					if (!Files.exists(p)) p = SKINS_DIR.resolve(name + ".png");
					if (Files.exists(p)) {
						byte[] bytes = Files.readAllBytes(p);
						Minecraft mc = Minecraft.getInstance();
						Identifier id = Identifier.fromNamespaceAndPath("crolclient", "saved_skin_" + safe);
						if (mc != null) {
							mc.execute(() -> {
								try {
									NativeImage img = NativeImage.read(new ByteArrayInputStream(bytes));
									DynamicTexture tex = new DynamicTexture(() -> "crol_saved_skin_" + safe, img);
									mc.getTextureManager().register(id, tex);
								} catch (Throwable ignored) {
								}
							});
						}
						activeName = name;
						activeTexture = id;
					}
				}
			}
		} catch (Throwable ignored) {
		}
	}

	public static List<SkinEntry> all() {
		return LIBRARY;
	}

	public static Identifier activeTexture() {
		ensureLoaded();
		return activeTexture;
	}

	public static String activeName() {
		ensureLoaded();
		return activeName;
	}

	public static void selectCustom(String name, Identifier texture) {
		loaded = true;
		activeName = (name == null || name.isBlank()) ? "Custom" : name.trim();
		activeTexture = texture;
		try {
			Files.createDirectories(SAVE_PATH.getParent());
			Files.writeString(SAVE_PATH, "custom:" + activeName, StandardCharsets.UTF_8);
		} catch (Throwable ignored) {
		}
	}

	public static void clear() {
		loaded = true;
		activeName = "";
		activeTexture = null;
		try {
			Files.createDirectories(SAVE_PATH.getParent());
			Files.writeString(SAVE_PATH, "default", StandardCharsets.UTF_8);
		} catch (Throwable ignored) {
		}
	}

	public static void drawFullBodyPreview(GuiGraphics g, Identifier tex, int cx, int topY, int scale, boolean back) {
		if (tex == null) return;
		int s = Math.max(2, scale);
		int headW = 8 * s;
		int torsoW = 8 * s;
		int torsoH = 12 * s;
		int armW = 4 * s;
		int legW = 4 * s;
		int legH = 12 * s;

		int headX = cx - headW / 2;
		int headY = topY;
		int torsoX = cx - torsoW / 2;
		int torsoY = headY + headW;
		int legY = torsoY + torsoH;

		int hu = back ? 24 : 8;
		g.blit(RenderPipelines.GUI_TEXTURED, tex, headX, headY, hu, 8f, headW, headW, 8, 8, 64, 64);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, headX - s / 2, headY - s / 2, hu + 32, 8f, headW + s, headW + s, 8, 8, 64, 64);

		int tu = back ? 32 : 20;
		g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX, torsoY, tu, 20f, torsoW, torsoH, 8, 12, 64, 64);

		if (!back) {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX - armW, torsoY, 44f, 20f, armW, torsoH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + torsoW, torsoY, 36f, 52f, armW, torsoH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX, legY, 4f, 20f, legW, legH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + legW, legY, 20f, 52f, legW, legH, 4, 12, 64, 64);
		} else {
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX - armW, torsoY, 44f, 52f, armW, torsoH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + torsoW, torsoY, 52f, 20f, armW, torsoH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX, legY, 28f, 52f, legW, legH, 4, 12, 64, 64);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, torsoX + legW, legY, 12f, 20f, legW, legH, 4, 12, 64, 64);
		}
	}

	public static void drawHeadPreview(GuiGraphics g, Identifier tex, int x, int y, int size) {
		if (tex == null) return;
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 8f, 8f, size, size, 8, 8, 64, 64);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, x - 1, y - 1, 40f, 8f, size + 2, size + 2, 8, 8, 64, 64);
	}
}
