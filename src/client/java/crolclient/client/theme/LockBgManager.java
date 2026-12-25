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

public final class LockBgManager {
	public static final int COUNT = 4;
	public static final int TEX_W = 1024;
	public static final int TEX_H = 576;

	private static final Identifier[] TEXTURES = new Identifier[COUNT];
	private static final String[] NAMES = {
		"Emerald Waves",
		"Misty Pine",
		"Aurora Peak",
		"Glass Blades"
	};

	private static final Path SAVE_PATH = FabricLoader.getInstance().getConfigDir()
		.resolve("crolclient").resolve("lock_bg.txt");

	private static int selected = 0;
	private static int previous = 0;
	private static float fadeAnim = 1.0f;
	private static boolean loaded = false;

	static {
		for (int i = 0; i < COUNT; i++) {
			TEXTURES[i] = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/lock/lock_" + i + ".png");
		}
	}

	private LockBgManager() {
	}

	private static void ensureLoaded() {
		if (loaded) return;
		loaded = true;
		try {
			if (Files.exists(SAVE_PATH)) {
				int idx = Integer.parseInt(Files.readString(SAVE_PATH, StandardCharsets.UTF_8).trim());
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

	public static String name(int index) {
		return NAMES[Math.max(0, Math.min(COUNT - 1, index))];
	}

	public static void select(int index) {
		ensureLoaded();
		int clamped = Math.max(0, Math.min(COUNT - 1, index));
		if (clamped == selected) return;
		previous = selected;
		selected = clamped;
		fadeAnim = 0.0f;
		try {
			Files.createDirectories(SAVE_PATH.getParent());
			Files.writeString(SAVE_PATH, Integer.toString(selected), StandardCharsets.UTF_8);
		} catch (Exception ignored) {
		}
	}

	public static void renderBackground(GuiGraphics g, int screenW, int screenH, int offsetY, float alphaMul) {
		ensureLoaded();
		if (fadeAnim < 1.0f) {
			fadeAnim = AnimUtil.approach(fadeAnim, 1.0f, 7.0f);
			if (fadeAnim > 0.995f) fadeAnim = 1.0f;
		}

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

		int baseAlpha = Math.max(0, Math.min(255, Math.round(alphaMul * 255f)));
		int baseCol = (baseAlpha << 24) | 0x00FFFFFF;

		if (fadeAnim < 1.0f && previous != selected) {
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURES[previous], 0, offsetY, u0, v0, screenW, screenH, Math.round(regionW), Math.round(regionH), TEX_W, TEX_H, baseCol);
			int fadeA = Math.max(0, Math.min(255, Math.round(AnimUtil.easeOutCubic(fadeAnim) * alphaMul * 255f)));
			int fadeCol = (fadeA << 24) | 0x00FFFFFF;
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURES[selected], 0, offsetY, u0, v0, screenW, screenH, Math.round(regionW), Math.round(regionH), TEX_W, TEX_H, fadeCol);
		} else {
			g.blit(RenderPipelines.GUI_TEXTURED, TEXTURES[selected], 0, offsetY, u0, v0, screenW, screenH, Math.round(regionW), Math.round(regionH), TEX_W, TEX_H, baseCol);
		}

		SdfRenderer.rect(g, 0, offsetY, screenW, screenH, 0f, CrolDraw.withAlpha(0x030806, 0.28f * alphaMul));
	}
}
