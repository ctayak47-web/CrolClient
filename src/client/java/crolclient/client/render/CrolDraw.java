package crolclient.client.render;

import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;

public final class CrolDraw {
	private CrolDraw() {
	}

	public static int withAlpha(int rgbOrArgb, float alpha) {
		int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
		return (a << 24) | (rgbOrArgb & 0x00FFFFFF);
	}

	public static int lerpColor(int c0, int c1, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int a0 = (c0 >>> 24) & 0xFF, r0 = (c0 >>> 16) & 0xFF, g0 = (c0 >>> 8) & 0xFF, b0 = c0 & 0xFF;
		int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
		return (Math.round(a0 + (a1 - a0) * t) << 24)
			| (Math.round(r0 + (r1 - r0) * t) << 16)
			| (Math.round(g0 + (g1 - g0) * t) << 8)
			| Math.round(b0 + (b1 - b0) * t);
	}

	public static void glassPanel(GuiGraphics g, float x, float y, float w, float h, float radius, float alphaMul) {
		float shadowStr = ThemeManager.shadowGlow() * alphaMul;
		if (shadowStr > 0.01f && ThemeManager.qualityMode() != ThemeManager.QualityMode.LITE) {
			SdfRenderer.shadow(g, x, y + 1f, w, h, radius, withAlpha(0x000000, 0.34f * shadowStr));
		}

		ThemeManager.GlassStyle style = ThemeManager.glassStyle();
		float opacity = ThemeManager.glassOpacity() * alphaMul;
		int baseRgb = ThemeManager.glassRgb();
		int fill = switch (style) {
			case CLEAR -> withAlpha(baseRgb, opacity * 0.55f);
			case FROSTED -> withAlpha(baseRgb, Math.min(0.85f, opacity * 1.12f));
			case TINTED -> withAlpha(lerpColor(baseRgb, ThemeManager.accentStartRgb(), 0.25f), opacity);
			case MINIMAL -> withAlpha(baseRgb, opacity * 0.80f);
		};

		if (style == ThemeManager.GlassStyle.MINIMAL || !GuiBlur.isAvailable()) {
			SdfRenderer.rect(g, x, y, w, h, radius, withAlpha(baseRgb, Math.min(0.88f, opacity + 0.16f)));
		} else {
			SdfRenderer.glass(g, x, y, w, h, radius, fill, Math.min(1f, alphaMul));
		}

		float fresnel = ThemeManager.edgeHighlight() * alphaMul;
		if (fresnel > 0.01f) {
			SdfRenderer.outline(g, x, y, w, h, radius, withAlpha(0xFFFFFF, 0.16f * fresnel));
		}
	}

	public static void pill(GuiGraphics g, float x, float y, float w, float h, int color, float borderAlpha) {
		float r = h * 0.5f;
		SdfRenderer.rect(g, x, y, w, h, r, color);
		if (borderAlpha > 0.01f) {
			SdfRenderer.outline(g, x, y, w, h, r, withAlpha(0xFFFFFF, borderAlpha));
		}
	}

	/**
	 * Lightweight SDF card (no per-card Kawase blur/shadow!) so ClickGUI runs smoothly at 60+ FPS on Android MobileGlues.
	 */
	public static void card(GuiGraphics g, float x, float y, float w, float h, float radius, boolean active, float hoverAnim, float alphaMul) {
		int baseRgb = ThemeManager.glassRgb();
		float opacity = Math.min(0.88f, ThemeManager.glassOpacity() + 0.22f) * alphaMul;
		int fill = active
			? lerpColor(baseRgb, ThemeManager.accentStartRgb(), 0.16f)
			: (hoverAnim > 0.01f ? lerpColor(baseRgb, ThemeManager.accentHoverRgb(), 0.10f * hoverAnim) : baseRgb);
		SdfRenderer.rect(g, x, y, w, h, radius, withAlpha(fill, opacity));
		int borderCol = (active || hoverAnim > 0.01f) ? ThemeManager.accentStartRgb() : 0xFFFFFF;
		float borderA = (active ? 0.50f : (0.12f + hoverAnim * 0.22f)) * alphaMul;
		SdfRenderer.outline(g, x, y, w, h, radius, withAlpha(borderCol, borderA));
	}

	public static void toggle(GuiGraphics g, float x, float y, float w, float h, float anim, float alphaMul) {
		float r = h * 0.5f;
		int trackOff = withAlpha(0x16221C, 0.78f * alphaMul);
		int trackOn = withAlpha(ThemeManager.accentHoverRgb(), 0.92f * alphaMul);
		SdfRenderer.rect(g, x, y, w, h, r, lerpColor(trackOff, trackOn, anim));
		SdfRenderer.outline(g, x, y, w, h, r, withAlpha(0xFFFFFF, 0.14f * alphaMul));

		float pad = 2.0f;
		float knobSize = h - pad * 2f;
		float knobX = x + pad + (w - knobSize - pad * 2f) * anim;
		SdfRenderer.rect(g, knobX, y + pad, knobSize, knobSize, knobSize * 0.5f, withAlpha(0xF2F5F3, alphaMul));
	}

	/**
	 * Lightweight SDF button (no per-button Kawase blur) for zero-lag tabs and grids.
	 */
	public static void button(GuiGraphics g, float x, float y, float w, float h, float radius, boolean primary, float hoverAnim, float alphaMul) {
		if (primary) {
			int col = lerpColor(ThemeManager.accentStartRgb(), ThemeManager.accentHoverRgb(), hoverAnim);
			SdfRenderer.rect(g, x, y, w, h, radius, withAlpha(col, 0.88f * alphaMul));
			SdfRenderer.outline(g, x, y, w, h, radius, withAlpha(0xFFFFFF, (0.16f + hoverAnim * 0.12f) * alphaMul));
		} else {
			int base = lerpColor(ThemeManager.glassRgb(), ThemeManager.accentHoverRgb(), 0.14f * hoverAnim);
			SdfRenderer.rect(g, x, y, w, h, radius, withAlpha(base, Math.min(0.86f, ThemeManager.glassOpacity() + 0.24f) * alphaMul));
			SdfRenderer.outline(g, x, y, w, h, radius, withAlpha(0xFFFFFF, (0.13f + hoverAnim * 0.18f) * alphaMul));
		}
	}

	public static void glow(GuiGraphics g, float x, float y, float w, float h, float radius, int rgb, float alpha) {
		float strength = ThemeManager.shadowGlow();
		if (strength <= 0.01f || alpha <= 0.005f || ThemeManager.qualityMode() == ThemeManager.QualityMode.LITE) {
			return;
		}
		SdfRenderer.shadow(g, x, y, w, h, radius, withAlpha(rgb, Math.min(1f, alpha * strength)));
	}
}
