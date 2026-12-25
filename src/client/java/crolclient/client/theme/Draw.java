package crolclient.client.theme;

import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.util.Easing;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * Glass drawing primitives. Every panel/button/pill/card is built from SDF rounded rects,
 * soft shadow, sdf_glass (Kawase blur) and a 1px Fresnel border. In Lite quality mode, blur,
 * shadows, glows and extra sheen gradients are skipped to save mobile GPU draw calls.
 */
public final class Draw {
	private Draw() {
	}

	private static boolean lite() {
		return Theme.quality == Theme.Quality.LITE;
	}

	public static float radius(float height) {
		return Theme.radius(height);
	}

	public static float radiusFor(float height, float custom) {
		return Easing.clamp(custom, 0f, Math.max(0f, height * 0.5f));
	}

	/** Soft shadow pass only. */
	public static void shadow(GuiGraphics g, float x, float y, float w, float h, float r) {
		if (lite() || Theme.shadowGlow <= 0.01f || Theme.glassStyle == Theme.GlassStyle.MINIMAL) {
			return;
		}
		SdfRenderer.shadow(g, x, y + 1.5f, w, h, r, Theme.withAlpha(0x000000, 0.34f * Theme.shadowGlow));
	}

	/** Accent glow halo. */
	public static void glow(GuiGraphics g, float x, float y, float w, float h, float r, int rgb, float alpha) {
		if (lite() || alpha <= 0.004f || Theme.shadowGlow <= 0.01f) {
			return;
		}
		SdfRenderer.shadow(g, x, y, w, h, r, Theme.withAlpha(rgb, Easing.clamp01(alpha * Theme.shadowGlow)));
	}

	public static void panel(GuiGraphics g, float x, float y, float w, float h, float r) {
		panel(g, x, y, w, h, r, 1f);
	}

	public static void panel(GuiGraphics g, float x, float y, float w, float h, float r, float alphaMul) {
		if (w <= 0f || h <= 0f || alphaMul <= 0.004f) {
			return;
		}
		float rr = Easing.clamp(r, 0f, Math.min(w, h) * 0.5f);
		if (lite()) {
			SdfRenderer.rect(g, x, y, w, h, rr, Theme.withAlpha(Theme.tintRgb(), Math.max(0.55f, Theme.glassAlpha()) * alphaMul));
			SdfRenderer.outline(g, x, y, w, h, rr, Theme.border(alphaMul));
			return;
		}
		shadow(g, x, y, w, h, rr);
		// Kawase-blurred glass fill (falls back to tinted SDF rect in Lite mode)
		SdfRenderer.glass(g, x, y, w, h, rr, Theme.withAlpha(Theme.tintRgb(), Theme.glassAlpha() * alphaMul), Easing.clamp01(alphaMul));
		// Top sheen: gradient shader brightens the top edge, fades down
		SdfRenderer.gradient(g, x + 0.5f, y + 0.5f, w - 1f, h * 0.55f, Math.max(0f, rr - 0.5f), Theme.withAlpha(0xFFFFFF, 0.045f * alphaMul));
		// Fresnel border: weaker bottom, readable top
		SdfRenderer.outline(g, x, y, w, h, rr, Theme.border(alphaMul));
		SdfRenderer.gradient(g, x + rr * 0.6f, y, w - rr * 1.2f, 1.4f, 0.7f, Theme.withAlpha(Theme.borderRgb(), 0.16f * Theme.fresnel * alphaMul));
	}

	/** Tinted glass surface (hover, active tab, accent chips). */
	public static void surface(GuiGraphics g, float x, float y, float w, float h, float r, int rgb, float strength, float alphaMul) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		float rr = Easing.clamp(r, 0f, Math.min(w, h) * 0.5f);
		float a = Easing.clamp01(strength * alphaMul);
		if (lite()) {
			SdfRenderer.rect(g, x, y, w, h, rr, Theme.withAlpha(rgb, Math.min(1f, a * 1.2f)));
			SdfRenderer.outline(g, x, y, w, h, rr, Theme.withAlpha(Theme.borderRgb(), (0.12f + 0.1f * Theme.fresnel) * alphaMul));
			return;
		}
		shadow(g, x, y, w, h, rr);
		SdfRenderer.glass(g, x, y, w, h, rr, Theme.withAlpha(rgb, a), Easing.clamp01(alphaMul));
		SdfRenderer.outline(g, x, y, w, h, rr, Theme.withAlpha(Theme.borderRgb(), (0.12f + 0.1f * Theme.fresnel) * alphaMul));
	}

	/** Accent gradient bar/pill (start -> end color). */
	public static void accent(GuiGraphics g, float x, float y, float w, float h, float r, float strength, float alphaMul) {
		if (w <= 0f || h <= 0f || alphaMul <= 0.004f) {
			return;
		}
		float rr = Easing.clamp(r, 0f, Math.min(w, h) * 0.5f);
		int col = Theme.accent(0.35f);
		SdfRenderer.rect(g, x, y, w, h, rr, Theme.withAlpha(Theme.accentStart(), 0.55f * strength * alphaMul));
		if (!lite()) {
			SdfRenderer.gradient(g, x, y, w, h, rr, Theme.withAlpha(Theme.accentEnd(), 0.75f * strength * alphaMul));
		}
		SdfRenderer.outline(g, x, y, w, h, rr, Theme.withAlpha(col, 0.35f * strength * alphaMul));
	}

	public static void fill(GuiGraphics g, float x, float y, float w, float h, float r, int argb) {
		SdfRenderer.rect(g, x, y, w, h, r, argb);
	}

	public static void gradient(GuiGraphics g, float x, float y, float w, float h, float r, int argb) {
		if (lite()) {
			SdfRenderer.rect(g, x, y, w, h, r, argb);
			return;
		}
		SdfRenderer.gradient(g, x, y, w, h, r, argb);
	}

	public static void outline(GuiGraphics g, float x, float y, float w, float h, float r, int argb) {
		SdfRenderer.outline(g, x, y, w, h, r, argb);
	}

	public static void accentOutline(GuiGraphics g, float x, float y, float w, float h, float r, float strength, float alphaMul) {
		SdfRenderer.outline(g, x, y, w, h, r, Theme.withAlpha(Theme.accent(0.4f), Easing.clamp01(strength * 0.65f * alphaMul)));
	}

	public static void circle(GuiGraphics g, float cx, float cy, float radius, int argb) {
		SdfRenderer.circle(g, cx, cy, radius, argb);
	}

	public static void ring(GuiGraphics g, float cx, float cy, float radius, float thickness, int argb) {
		SdfRenderer.ring(g, cx, cy, radius, thickness, argb);
	}

	public static void image(GuiGraphics g, Identifier texture, float x, float y, float w, float h, float r, int argb) {
		SdfRenderer.image(g, texture, x, y, w, h, r, argb);
	}

	public static void head(GuiGraphics g, Identifier skin, float x, float y, float size, float r, int argb) {
		SdfRenderer.head(g, skin, x, y, size, r, argb);
	}

	public static void divider(GuiGraphics g, float x, float y, float w, float alphaMul) {
		SdfRenderer.rect(g, x, y, w, 0.7f, 0.35f, Theme.withAlpha(0xFFFFFF, 0.10f * alphaMul));
	}

	/** Toggle switch built from SDF pills. */
	public static void toggle(GuiGraphics g, float x, float y, float w, float h, float t, float alphaMul) {
		float tt = Easing.clamp01(t);
		float r = h * 0.5f;
		SdfRenderer.rect(g, x, y, w, h, r, Theme.withAlpha(0x000000, 0.28f * alphaMul));
		SdfRenderer.outline(g, x, y, w, h, r, Theme.withAlpha(Theme.borderRgb(), 0.14f * alphaMul));
		float onW = Easing.lerp(h, w, tt);
		SdfRenderer.rect(g, x, y, onW, h, r, Theme.withAlpha(Theme.mix(0x3A4A42, Theme.accent(0.35f), tt), (0.45f + 0.45f * tt) * alphaMul));
		float knob = h - 3.2f;
		float kx = x + 1.6f + (w - knob - 3.2f) * tt;
		if (!lite()) {
			SdfRenderer.shadow(g, kx, y + 1.6f, knob, knob, knob * 0.5f, Theme.withAlpha(0x000000, 0.35f * alphaMul));
		}
		SdfRenderer.rect(g, kx, y + 1.6f, knob, knob, knob * 0.5f, Theme.withAlpha(Theme.mix(0x9AA8A0, 0xFFFFFF, tt), alphaMul));
	}

	/** Slider track + accent fill + knob. */
	public static void slider(GuiGraphics g, float x, float y, float w, float h, float frac, float hover, float alphaMul) {
		float f = Easing.clamp01(frac);
		float r = h * 0.5f;
		SdfRenderer.rect(g, x, y, w, h, r, Theme.withAlpha(0x000000, 0.30f * alphaMul));
		SdfRenderer.outline(g, x, y, w, h, r, Theme.withAlpha(Theme.borderRgb(), 0.10f * alphaMul));
		float fw = Math.max(h, w * f);
		if (f > 0.001f) {
			SdfRenderer.rect(g, x, y, fw, h, r, Theme.withAlpha(Theme.accent(0.3f), (0.55f + 0.35f * hover) * alphaMul));
			if (!lite()) {
				SdfRenderer.gradient(g, x, y, fw, h, r, Theme.withAlpha(Theme.accentEnd(), (0.55f + 0.3f * hover) * alphaMul));
			}
		}
		float knob = h + 2.4f;
		float kx = x + (w - knob) * f;
		if (!lite()) {
			SdfRenderer.shadow(g, kx, y - 1.2f, knob, knob, knob * 0.5f, Theme.withAlpha(0x000000, 0.4f * alphaMul));
		}
		SdfRenderer.rect(g, kx, y - 1.2f, knob, knob, knob * 0.5f, Theme.withAlpha(Theme.mix(0xE8F0EC, 0xFFFFFF, hover), alphaMul));
		SdfRenderer.outline(g, kx, y - 1.2f, knob, knob, knob * 0.5f, Theme.withAlpha(Theme.accent(0.5f), 0.5f * alphaMul));
	}
}
