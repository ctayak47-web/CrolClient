package crolclient.client.media;

import crolclient.client.modules.impl.media.MediaModule;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Theme;
import crolclient.client.util.Anim;
import crolclient.client.util.Easing;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Sky Lyrics: big semi-transparent lyric lines on an arc in the upper sky, fade-in/out,
 * size / height / distance / glow / color settings. Independent from the Dynamic Island mode.
 */
public final class SkyLyrics {
	private static final Anim LINE_ANIM = new Anim(0f, 5f);
	private static String lastLine = "";

	private SkyLyrics() {
	}

	public static void render(GuiGraphics g, float dt) {
		MediaModule m = MediaModule.instance();
		if (m == null || !m.enabled || !m.skyLyrics.get() || g == null) {
			return;
		}
		if (!MediaManager.hasTrack()) {
			LINE_ANIM.snap(0f);
			lastLine = "";
			return;
		}
		List<LyricsManager.Line> lines = MediaManager.lines();
		int idx = MediaManager.lyricIndex();
		String now = MediaManager.lyricNow();
		float sw = g.guiWidth();
		float sh = g.guiHeight();
		float size = m.skySize.getFloat();
		float baseY = sh * m.skyHeight.getFloat();
		float dist = m.skyDistance.getFloat();
		float glow = m.skyGlow.getFloat();
		int rgb = m.skyColor.getRgb();
		int accent = Theme.accentEnd();

		if (!now.equals(lastLine)) {
			lastLine = now;
			LINE_ANIM.snap(0f);
			LINE_ANIM.to(1f);
		}
		float appear = Easing.easeOutCubic(LINE_ANIM.update(dt));
		if (now.isBlank() && (idx < 0 || idx >= lines.size() - 1)) {
			// instrumental gap
			return;
		}
		float arcRadius = sw * 0.85f;

		String prev = idx > 0 && idx - 1 < lines.size() ? lines.get(idx - 1).text() : "";
		String next = idx + 1 >= 0 && idx + 1 < lines.size() ? lines.get(idx + 1).text() : "";
		if (!prev.isBlank()) {
			drawArcLine(g, Text.trim(prev, size * 0.72f, sw * 0.7f), sw * 0.5f, baseY - size * dist * 1.25f, size * 0.72f, arcRadius, Theme.withAlpha(rgb, 0.22f * appear), 0f);
		}
		if (!next.isBlank()) {
			drawArcLine(g, Text.trim(next, size * 0.72f, sw * 0.7f), sw * 0.5f, baseY + size * dist * 1.15f, size * 0.72f, arcRadius, Theme.withAlpha(rgb, 0.26f * appear), 0f);
		}
		String current = now.isBlank() ? "" : Text.trim(now, size, sw * 0.82f);
		if (!current.isBlank()) {
			float y = baseY + (1f - appear) * 10f;
			if (glow > 0.01f) {
				float gOff = Math.max(0.6f, size * 0.03f);
				int glowCol = Theme.withAlpha(accent, 0.35f * glow * appear);
				Text.drawCentered(g, current, sw * 0.5f - gOff, y, size, glowCol);
				Text.drawCentered(g, current, sw * 0.5f + gOff, y, size, glowCol);
				Text.drawCentered(g, current, sw * 0.5f, y - gOff, size, glowCol);
				Text.drawCentered(g, current, sw * 0.5f, y + gOff, size, glowCol);
			}
			Text.drawCentered(g, current, sw * 0.5f, y, size, Theme.withAlpha(rgb, 0.92f * appear));
		}
	}

	private static void drawArcLine(GuiGraphics g, String text, float cx, float y, float size, float arcRadius, int color, float unused) {
		// Simple arc: split the string into a few chunks and drop the edges by x^2 curve.
		if (text.isBlank()) {
			return;
		}
		int chunks = 6;
		float total = Text.width(text, size);
		float x = cx - total * 0.5f;
		int len = text.length();
		for (int c = 0; c < chunks; c++) {
			int a = len * c / chunks;
			int b = len * (c + 1) / chunks;
			if (b <= a) {
				continue;
			}
			String part = text.substring(a, b);
			float partW = Text.width(part, size);
			float midX = x + partW * 0.5f;
			float dx = (midX - cx) / arcRadius;
			float drop = dx * dx * arcRadius * 0.16f;
			Text.draw(g, part, x, y - 0.45f * size + drop, size, color);
			x += partW;
		}
	}
}
