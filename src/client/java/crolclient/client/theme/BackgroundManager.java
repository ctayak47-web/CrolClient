package crolclient.client.theme;

import crolclient.client.anim.AnimUtil;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.sdf.SdfRenderer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BackgroundManager {
	public static final int COUNT = 8;
	public static final int TEX_W = 1024;
	public static final int TEX_H = 576;

	private static final Identifier[] TEXTURES = new Identifier[COUNT];
	private static final String[] NAMES = {
		"Neon Waves",
		"Emerald Arcs",
		"Glass Lines",
		"Fluid Glow",
		"Moonlit River",
		"Mountain Peak",
		"Misty Valley",
		"Sunset River"
	};

	private static final Path SAVE_PATH = FabricLoader.getInstance().getConfigDir()
		.resolve("crolclient").resolve("background.txt");

	private static int selected = 0;
	private static int previous = 0;
	private static float fadeAnim = 1.0f;
	private static boolean loaded = false;

	static {
		for (int i = 0; i < COUNT; i++) {
			TEXTURES[i] = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/bg/bg_" + i + ".png");
		}
	}

	private BackgroundManager() {
	}

	private static void ensureLoaded() {
		if (loaded) return;
		loaded = true;
		try {
			if (Files.exists(SAVE_PATH)) {
				String s = Files.readString(SAVE_PATH, StandardCharsets.UTF_8).trim();
				int idx = Integer.parseInt(s);
				if (idx >= 0 && idx < COUNT) {
					selected = idx;
					previous = idx;
				}
			}
		} catch (Exception ignored) {
			selected = 0;
			previous = 0;
		}
	}

	public static int selected() {
		ensureLoaded();
		return selected;
	}

	public static void select(int index) {
		ensureLoaded();
		int clamped = Math.max(0, Math.min(COUNT - 1, index));
		if (clamped == selected) return;
		previous = selected;
		selected = clamped;
		fadeAnim = 0.0f;
		save();
	}

	private static void save() {
		try {
			Files.createDirectories(SAVE_PATH.getParent());
			Files.writeString(SAVE_PATH, Integer.toString(selected), StandardCharsets.UTF_8);
		} catch (Exception ignored) {
		}
	}

	public static Identifier texture(int index) {
		return TEXTURES[Math.max(0, Math.min(COUNT - 1, index))];
	}

	public static String name(int index) {
		return NAMES[Math.max(0, Math.min(COUNT - 1, index))];
	}

	/**
	 * Draws the selected wallpaper covering the full screen with smooth crossfade
	 * and a subtle dark emerald tint so glass cards and MSDF text always pop.
	 */
	public static void renderBackground(GuiGraphics g, int screenW, int screenH) {
		ensureLoaded();
		if (fadeAnim < 1.0f) {
			fadeAnim = AnimUtil.approach(fadeAnim, 1.0f, 6.5f);
			if (fadeAnim > 0.995f) fadeAnim = 1.0f;
		}

		// Compute cover-scaled UV region so the 16:9 wallpaper never stretches
		float targetAspect = (float) screenW / Math.max(1, screenH);
		float texAspect = (float) TEX_W / TEX_H;
		float u0 = 0f, v0 = 0f, regionW = TEX_W, regionH = TEX_H;
		if (targetAspect > texAspect) {
			regionH = TEX_W / targetAspect;
			v0 = (TEX_H - regionH) * 0.5f;
		} else {
			regionW = TEX_H * targetAspect;
			u0 = (TEX_W - regionW) * 0.5f;
		}

		if (fadeAnim < 1.0f && previous != selected) {
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURES[previous], 0, 0, u0, v0, screenW, screenH, Math.round(regionW), Math.round(regionH), TEX_W, TEX_H);
			int alpha = Math.round(AnimUtil.easeOutCubic(fadeAnim) * 255f);
			int color = (alpha << 24) | 0x00FFFFFF;
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURES[selected], 0, 0, u0, v0, screenW, screenH, Math.round(regionW), Math.round(regionH), TEX_W, TEX_H, color);
		} else {
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURES[selected], 0, 0, u0, v0, screenW, screenH, Math.round(regionW), Math.round(regionH), TEX_W, TEX_H);
		}

		// Subtle dark emerald scrim for crisp readability across both neon & landscape sets
		SdfRenderer.rect(g, 0, 0, screenW, screenH, 0f, CrolDraw.withAlpha(0x040907, 0.34f));
		SdfRenderer.gradient(g, 0, 0, screenW, screenH, 0f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.08f));
	}

	/**
	 * Draws a wallpaper thumbnail cleanly inside a rounded preview slot.
	 */
	public static void drawThumbnail(GuiGraphics g, int index, int x, int y, int w, int h) {
		g.blit(RenderPipelines.GUI_TEXTURED, texture(index), x, y, 0f, 0f, w, h, TEX_W, TEX_H, TEX_W, TEX_H);
	}
}
