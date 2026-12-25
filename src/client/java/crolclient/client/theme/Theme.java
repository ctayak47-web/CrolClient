package crolclient.client.theme;

import crolclient.client.util.Easing;

/**
 * CrolClient design system: "Dark Green Glass". Every value can be changed live from the
 * THEMES tab and is persisted by ConfigManager.
 */
public final class Theme {
	public enum Preset {
		DARK_GREEN("Dark Green", 0x0A120E, 0x1F4A37, 0x3D6E56, 0xF2F5F3, 0x8FA096, 0xFFFFFF),
		CLEAR_ICE("Clear Ice", 0xDCEBF7, 0x4E7F9E, 0x8FB4CC, 0x0E1A22, 0x4F6270, 0xFFFFFF),
		SLATE_FOG("Slate Fog", 0x1A1E22, 0x4B5563, 0x7C8798, 0xF1F3F5, 0x98A2AE, 0xFFFFFF),
		MIDNIGHT_BLUE("Midnight Blue", 0x0A1020, 0x1E3A8A, 0x3B82F6, 0xF0F4FF, 0x8FA0C0, 0xFFFFFF),
		OBSIDIAN("Obsidian", 0x0A0A0C, 0x2A2A30, 0x5A5A66, 0xF5F5F7, 0x9A9AA4, 0xFFFFFF),
		CUSTOM("Custom", 0x0A120E, 0x1F4A37, 0x3D6E56, 0xF2F5F3, 0x8FA096, 0xFFFFFF);

		public final String label;
		public final int tint;
		public final int accentStart;
		public final int accentEnd;
		public final int text;
		public final int textDim;
		public final int border;

		Preset(String label, int tint, int accentStart, int accentEnd, int text, int textDim, int border) {
			this.label = label;
			this.tint = tint;
			this.accentStart = accentStart;
			this.accentEnd = accentEnd;
			this.text = text;
			this.textDim = textDim;
			this.border = border;
		}
	}

	public enum GlassStyle {
		CLEAR("Clear", 0.35f, 0.4f),
		FROSTED("Frosted", 0.85f, 1.0f),
		TINTED("Tinted", 1.0f, 0.8f),
		MINIMAL("Minimal", 0.55f, 0.45f);

		public final String label;
		public final float tintMul;
		public final float borderMul;

		GlassStyle(String label, float tintMul, float borderMul) {
			this.label = label;
			this.tintMul = tintMul;
			this.borderMul = borderMul;
		}
	}

	public enum Quality {
		ULTRA("Ultra", 3), BALANCED("Balanced", 2), LITE("Lite", 0);

		public final String label;
		public final int blurLevels;

		Quality(String label, int blurLevels) {
			this.label = label;
			this.blurLevels = blurLevels;
		}
	}

	public enum FontFamily {
		POPPINS("Poppins MSDF"), SF_PRO("SF Pro"), INTER("Inter");

		public final String label;

		FontFamily(String label) {
			this.label = label;
		}
	}

	// ---- Global state (persisted) ----
	public static Preset preset = Preset.DARK_GREEN;
	public static GlassStyle glassStyle = GlassStyle.FROSTED;
	public static Quality quality = Quality.BALANCED;
	public static FontFamily fontFamily = FontFamily.POPPINS;
	public static float cornerRadius = 12f;          // 4..22 px
	public static boolean pillRadius = false;        // pill mode
	public static float glassOpacity = 0.42f;        // 0.08..0.65
	public static float blurStrength = 0.65f;        // 0..1
	public static float fresnel = 0.6f;              // 0..1
	public static float shadowGlow = 0.5f;           // 0..1
	public static float uiScale = 1.0f;              // 0.75..1.35
	public static float animSpeed = 1.0f;            // 0.5..2.0
	public static boolean soundsEnabled = true;
	public static float soundVolume = 0.7f;          // 0..1
	public static int customTint = 0x0A120E;
	public static int customAccentStart = 0x1F4A37;
	public static int customAccentEnd = 0x3D6E56;
	public static int customText = 0xF2F5F3;
	public static int customTextDim = 0x8FA096;

	public static final int WHITE = 0xFFFFFF;
	public static final int DANGER = 0xE06A6A;
	public static final int SUCCESS = 0x5FB08A;

	private Theme() {
	}

	public static void applyPreset(Preset p) {
		if (p == null) {
			return;
		}
		preset = p;
		if (p != Preset.CUSTOM) {
			// keep custom slot synchronized with the last real preset look
			customTint = p.tint;
			customAccentStart = p.accentStart;
			customAccentEnd = p.accentEnd;
			customText = p.text;
			customTextDim = p.textDim;
		}
	}

	public static void setCustomAccent(int start, int end) {
		customAccentStart = start & 0xFFFFFF;
		customAccentEnd = end & 0xFFFFFF;
		if (preset != Preset.CUSTOM) {
			preset = Preset.CUSTOM;
		}
	}

	public static int tintRgb() {
		return preset == Preset.CUSTOM ? customTint : preset.tint;
	}

	public static int accentStart() {
		return preset == Preset.CUSTOM ? customAccentStart : preset.accentStart;
	}

	public static int accentEnd() {
		return preset == Preset.CUSTOM ? customAccentEnd : preset.accentEnd;
	}

	public static int textRgb() {
		return preset == Preset.CUSTOM ? customText : preset.text;
	}

	public static int textDimRgb() {
		return preset == Preset.CUSTOM ? customTextDim : preset.textDim;
	}

	public static int text() {
		return 0xFF000000 | textRgb();
	}

	public static int textDim() {
		return 0xFF000000 | textDimRgb();
	}

	public static int accent(float t) {
		return 0xFF000000 | mix(accentStart(), accentEnd(), t);
	}

	public static int accentArgb(float alpha, float t) {
		return withAlpha(accent(t), alpha);
	}

	public static int borderRgb() {
		return preset == Preset.CUSTOM ? WHITE : preset.border;
	}

	/** Glass fill alpha after style and global multipliers. */
	public static float glassAlpha() {
		return Easing.clamp(glassOpacity * glassStyle.tintMul, 0.04f, 0.9f);
	}

	public static int glassTint(float alphaMul) {
		return withAlpha(tintRgb(), Easing.clamp(glassAlpha() * alphaMul, 0f, 1f));
	}

	public static int border(float alphaMul) {
		float a = Easing.clamp((0.10f + 0.08f * fresnel) * glassStyle.borderMul * alphaMul, 0f, 1f);
		return withAlpha(borderRgb(), a);
	}

	public static float radius(float height) {
		if (pillRadius) {
			return height * 0.5f;
		}
		return Easing.clamp(cornerRadius, 0f, Math.max(0f, height * 0.5f));
	}

	// ---- color helpers ----
	public static int withAlpha(int rgbOrArgb, float alpha) {
		int a = Math.round(Easing.clamp01(alpha) * 255f);
		return (a << 24) | (rgbOrArgb & 0xFFFFFF);
	}

	public static int alpha(int argb, float mul) {
		int a = Math.round(Easing.clamp01((argb >>> 24) / 255f * mul) * 255f);
		return (a << 24) | (argb & 0xFFFFFF);
	}

	public static int mix(int rgbA, int rgbB, float t) {
		float c = Easing.clamp01(t);
		int r = Math.round(Easing.lerp((rgbA >> 16) & 0xFF, (rgbB >> 16) & 0xFF, c));
		int g = Math.round(Easing.lerp((rgbA >> 8) & 0xFF, (rgbB >> 8) & 0xFF, c));
		int b = Math.round(Easing.lerp(rgbA & 0xFF, rgbB & 0xFF, c));
		return (r << 16) | (g << 8) | b;
	}

	public static int mixArgb(int argbA, int argbB, float t) {
		float c = Easing.clamp01(t);
		int a = Math.round(Easing.lerp(argbA >>> 24, argbB >>> 24, c));
		int rgb = mix(argbA & 0xFFFFFF, argbB & 0xFFFFFF, c);
		return (a << 24) | rgb;
	}
}
