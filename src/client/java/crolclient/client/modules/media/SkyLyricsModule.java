package crolclient.client.modules.media;

import crolclient.client.media.LyricsManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

public class SkyLyricsModule extends Module {
	private static SkyLyricsModule INSTANCE;
	public final ModeSetting mode = add(new ModeSetting("Mode", "Sky", "HUD", "Sky", "Flat Block", "Above Block"));
	public final BooleanSetting wordFade = add(new BooleanSetting("Word Fade", true));
	public final NumberSetting fontSize = add(new NumberSetting("Size", 16.0, 10.0, 28.0, 1.0, "px"));
	public final NumberSetting heightPct = add(new NumberSetting("Height", 0.16, 0.06, 0.40, 0.02));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.90, 0.20, 1.0, 0.05));
	public final ColorSetting color = add(new ColorSetting("Color", 0xF2F5F3));

	public SkyLyricsModule() {
		super("SkyLyrics", "Multi-mode synced lyrics with word-fade animation", Category.MEDIA);
		INSTANCE = this;
	}

	public static SkyLyricsModule instance() { return INSTANCE; }

	/**
	 * Returns normalized progress [0..1] across the current lyric line duration.
	 */
	public static float lineProgress() {
		List<LyricsManager.LyricLine> lines = LyricsManager.lines();
		if (lines.isEmpty()) return 0.5f;
		long pos = LyricsManager.positionMs();
		int idx = -1;
		for (int i = 0; i < lines.size(); i++) {
			if (lines.get(i).timeMs() <= pos) idx = i;
			else break;
		}
		if (idx < 0) return 0f;
		long start = lines.get(idx).timeMs();
		long end = (idx + 1 < lines.size()) ? lines.get(idx + 1).timeMs() : (start + 3500L);
		long span = Math.max(800L, end - start);
		return Math.max(0f, Math.min(1f, (pos - start) / (float) span));
	}

	public static void renderOverlay(GuiGraphics g, int sw, int sh) {
		if (INSTANCE == null || !INSTANCE.enabled) return;
		if (!"HUD".equals(INSTANCE.mode.get())) return;
		String line = LyricsManager.currentLine();
		if (line.isEmpty()) return;
		String next = LyricsManager.nextLine();
		float s = INSTANCE.fontSize.getFloat();
		float a = INSTANCE.opacity.getFloat();
		int rgb = INSTANCE.color.getRgb();
		String m = INSTANCE.mode.get();

		float cy = switch (m) {
			case "Sky" -> sh * Math.min(0.24f, INSTANCE.heightPct.getFloat());
			case "Flat Block" -> sh * 0.72f;
			case "Above Block" -> sh * 0.42f;
			default -> sh * 0.79f; // HUD
		};

		if ("Flat Block".equals(m)) {
			float w = Math.max(120f, MsdfText.widthBold(line, s * 0.78f) + 28f);
			SdfRenderer.rect(g, sw * 0.5f - w * 0.5f, cy - 4f, w, s * 1.15f + 6f, 6f, CrolDraw.withAlpha(0x050C08, 0.52f * a));
			SdfRenderer.outline(g, sw * 0.5f - w * 0.5f, cy - 4f, w, s * 1.15f + 6f, 6f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.35f * a));
			s *= 0.78f;
		} else if ("Above Block".equals(m)) {
			float w = Math.max(100f, MsdfText.widthBold(line, s * 0.72f) + 24f);
			CrolDraw.glassPanel(g, sw * 0.5f - w * 0.5f, cy - 5f, w, s * 1.10f + 8f, 9f, a * 0.85f);
			SdfRenderer.outline(g, sw * 0.5f - w * 0.5f, cy - 5f, w, s * 1.10f + 8f, 9f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.45f * a));
			s *= 0.72f;
		} else if ("Sky".equals(m)) {
			float w = Math.max(120f, MsdfText.widthBold(line, s) + 36f);
			SdfRenderer.shadow(g, sw * 0.5f - w * 0.5f, cy - 2f, w, s + 4f, 10f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.22f * a));
		}

		if (INSTANCE.wordFade.isEnabled()) {
			drawDisappearingWords(g, line, sw * 0.5f, cy, s, rgb, a, lineProgress());
		} else {
			MsdfText.drawBoldCentered(g, line, sw * 0.5f, cy, s, CrolDraw.withAlpha(rgb, a));
		}

		if (!next.isEmpty() && !"Above Block".equals(m)) {
			MsdfText.drawCentered(g, next, sw * 0.5f, cy + s * 1.28f, s * 0.66f, CrolDraw.withAlpha(rgb, a * 0.38f));
		}
	}

	/**
	 * Renders each word with smooth fade-in, active glow highlight, and gentle fade-out drift.
	 */
	private static void drawDisappearingWords(GuiGraphics g, String line, float centerX, float y, float size, int rgb, float baseAlpha, float p) {
		String[] words = line.split("\\s+");
		if (words.length == 0) return;
		float spaceW = MsdfText.widthBold(" ", size);
		float totalW = 0f;
		float[] widths = new float[words.length];
		for (int i = 0; i < words.length; i++) {
			widths[i] = MsdfText.widthBold(words[i], size);
			totalW += widths[i] + (i + 1 < words.length ? spaceW : 0f);
		}

		float x = centerX - totalW * 0.5f;
		float endFade = p > 0.84f ? (1f - (p - 0.84f) / 0.16f) : 1f;
		endFade = Math.max(0f, Math.min(1f, endFade));

		for (int i = 0; i < words.length; i++) {
			float start = (i / (float) words.length) * 0.72f;
			float local = (p - start) / 0.22f;
			float wordIn = Math.max(0f, Math.min(1f, local));
			float wordAlpha = (0.18f + 0.82f * wordIn) * endFade * baseAlpha;
			float dy = (1f - wordIn) * 4.5f - (1f - endFade) * 6.0f;
			boolean isCurrent = (local >= 0f && local <= 1.15f);
			int col = isCurrent
				? CrolDraw.lerpColor(0xFF000000 | rgb, 0xFF000000 | ThemeManager.accentHoverRgb(), 0.45f)
				: (0xFF000000 | rgb);
			MsdfText.drawBold(g, words[i], x, y + dy, size, CrolDraw.withAlpha(col, wordAlpha));
			x += widths[i] + spaceW;
		}
	}
}
