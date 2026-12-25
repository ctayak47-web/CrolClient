package crolclient.client.theme;

import com.google.gson.JsonObject;

public final class ThemeManager {
	public enum Preset {
		DARK_GREEN("Dark Green", 0x0A120E, 0x1F4A37, 0x3D6E56, 0xF2F5F3, 0x8FA096),
		CLEAR_ICE("Clear Ice", 0x0E1418, 0x2F5E72, 0x4E8AA3, 0xF2F7FA, 0x9BB0BC),
		SLATE_FOG("Slate Fog", 0x121519, 0x3A4554, 0x56677D, 0xF1F3F6, 0x96A0AD),
		MIDNIGHT_BLUE("Midnight Blue", 0x0B1020, 0x263E7A, 0x3E62B5, 0xF0F4FA, 0x8D9BBE),
		OBSIDIAN("Obsidian", 0x0C0D0E, 0x2E3033, 0x4D5258, 0xF2F3F4, 0x93989E),
		CUSTOM("Custom", 0x0A120E, 0x1F4A37, 0x3D6E56, 0xF2F5F3, 0x8FA096);

		public final String title;
		public final int glassRgb;
		public final int accentStartRgb;
		public final int accentEndRgb;
		public final int textPrimary;
		public final int textSecondary;

		Preset(String title, int glassRgb, int accentStartRgb, int accentEndRgb, int textPrimary, int textSecondary) {
			this.title = title;
			this.glassRgb = glassRgb;
			this.accentStartRgb = accentStartRgb;
			this.accentEndRgb = accentEndRgb;
			this.textPrimary = textPrimary;
			this.textSecondary = textSecondary;
		}
	}

	public enum GlassStyle {
		CLEAR("Clear"),
		FROSTED("Frosted"),
		TINTED("Tinted"),
		MINIMAL("Minimal");

		public final String title;

		GlassStyle(String title) {
			this.title = title;
		}
	}

	public enum GuiLayout {
		MODERN("Modern"),
		COLUMNS("Columns"),
		SIDEBAR("Sidebar"),
		COMPACT("Compact");

		public final String title;

		GuiLayout(String title) {
			this.title = title;
		}
	}

	public enum QualityMode {
		ULTRA("Ultra"),
		BALANCED("Balanced"),
		LITE("Lite");

		public final String title;

		QualityMode(String title) {
			this.title = title;
		}
	}

	public static final String[] FONT_FAMILIES = {"SF Pro", "Poppins MSDF", "Onest", "GT Regular", "Inter"};

	private static Preset preset = Preset.DARK_GREEN;
	private static float cornerRadius = 12f;      // 4..22
	private static boolean pillMode = false;
	private static GlassStyle glassStyle = GlassStyle.FROSTED;
	private static float glassOpacity = 0.46f;    // 0.08..0.65
	private static float blurStrength = 0.72f;    // 0..1
	private static float edgeHighlight = 0.90f;   // 0..1
	private static float shadowGlow = 0.65f;      // 0..1
	private static int accentStartRgb = Preset.DARK_GREEN.accentStartRgb;
	private static int accentEndRgb = Preset.DARK_GREEN.accentEndRgb;
	private static String fontFamily = "SF Pro";
	private static float uiScale = 1.0f;          // 0.75..1.35
	private static float animationSpeed = 1.65f;   // 0.5..2.0
	private static QualityMode qualityMode = QualityMode.BALANCED;
	private static GuiLayout guiLayout = GuiLayout.MODERN;
	private static boolean uiSounds = true;
	private static float uiSoundVolume = 0.65f;   // 0..1

	private ThemeManager() {
	}

	public static Preset preset() { return preset; }
	public static void setPreset(Preset p) {
		preset = p;
		if (p != Preset.CUSTOM) {
			accentStartRgb = p.accentStartRgb;
			accentEndRgb = p.accentEndRgb;
		}
	}

	public static int glassRgb() { return preset.glassRgb; }
	public static int accentStartRgb() { return accentStartRgb; }
	public static int accentRgb() { return accentStartRgb; }
	public static int accentEndRgb() { return accentEndRgb; }
	public static int accentHoverRgb() { return accentEndRgb; }
	public static int textPrimary() { return 0xFF000000 | preset.textPrimary; }
	public static int textSecondary() { return 0xFF000000 | preset.textSecondary; }

	public static void setAccentStartRgb(int rgb) { accentStartRgb = rgb & 0xFFFFFF; preset = Preset.CUSTOM; }
	public static void setAccentEndRgb(int rgb) { accentEndRgb = rgb & 0xFFFFFF; preset = Preset.CUSTOM; }

	public static float cornerRadius() { return cornerRadius; }
	public static void setCornerRadius(float r) { cornerRadius = Math.max(4f, Math.min(22f, r)); }
	public static boolean pillMode() { return pillMode; }
	public static void setPillMode(boolean b) { pillMode = b; }

	public static float effectiveRadius(float height) {
		return pillMode ? height * 0.5f : Math.min(cornerRadius, height * 0.5f);
	}

	public static GlassStyle glassStyle() { return glassStyle; }
	public static void setGlassStyle(GlassStyle s) { glassStyle = s; }

	public static float glassOpacity() { return glassOpacity; }
	public static void setGlassOpacity(float v) { glassOpacity = Math.max(0.08f, Math.min(0.65f, v)); }

	public static float blurStrength() { return blurStrength; }
	public static void setBlurStrength(float v) { blurStrength = Math.max(0f, Math.min(1f, v)); }

	public static float edgeHighlight() { return edgeHighlight; }
	public static void setEdgeHighlight(float v) { edgeHighlight = Math.max(0f, Math.min(1f, v)); }

	public static float shadowGlow() { return shadowGlow; }
	public static void setShadowGlow(float v) { shadowGlow = Math.max(0f, Math.min(1f, v)); }

	public static String fontFamily() { return fontFamily; }
	public static void setFontFamily(String f) { fontFamily = f; }

	public static float uiScale() { return uiScale; }
	public static void setUiScale(float v) { uiScale = Math.max(0.75f, Math.min(1.35f, v)); }

	public static float animationSpeed() { return animationSpeed; }
	public static void setAnimationSpeed(float v) { animationSpeed = Math.max(0.5f, Math.min(2.0f, v)); }

	public static QualityMode qualityMode() { return qualityMode; }
	public static void setQualityMode(QualityMode q) { qualityMode = q; }

	public static GuiLayout guiLayout() { return guiLayout; }
	public static void setGuiLayout(GuiLayout l) { guiLayout = l == null ? GuiLayout.MODERN : l; }

	public static boolean uiSounds() { return uiSounds; }
	public static void setUiSounds(boolean b) { uiSounds = b; }

	public static float uiSoundVolume() { return uiSoundVolume; }
	public static void setUiSoundVolume(float v) { uiSoundVolume = Math.max(0f, Math.min(1f, v)); }

	public static JsonObject toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("preset", preset.name());
		o.addProperty("cornerRadius", cornerRadius);
		o.addProperty("pillMode", pillMode);
		o.addProperty("glassStyle", glassStyle.name());
		o.addProperty("glassOpacity", glassOpacity);
		o.addProperty("blurStrength", blurStrength);
		o.addProperty("edgeHighlight", edgeHighlight);
		o.addProperty("shadowGlow", shadowGlow);
		o.addProperty("accentStartRgb", accentStartRgb);
		o.addProperty("accentEndRgb", accentEndRgb);
		o.addProperty("fontFamily", fontFamily);
		o.addProperty("uiScale", uiScale);
		o.addProperty("animationSpeed", animationSpeed);
		o.addProperty("qualityMode", qualityMode.name());
		o.addProperty("guiLayout", guiLayout.name());
		o.addProperty("uiSounds", uiSounds);
		o.addProperty("uiSoundVolume", uiSoundVolume);
		return o;
	}

	public static void fromJson(JsonObject o) {
		if (o == null) return;
		try {
			if (o.has("preset")) setPreset(Preset.valueOf(o.get("preset").getAsString()));
			if (o.has("cornerRadius")) setCornerRadius(o.get("cornerRadius").getAsFloat());
			if (o.has("pillMode")) setPillMode(o.get("pillMode").getAsBoolean());
			if (o.has("glassStyle")) setGlassStyle(GlassStyle.valueOf(o.get("glassStyle").getAsString()));
			if (o.has("glassOpacity")) setGlassOpacity(o.get("glassOpacity").getAsFloat());
			if (o.has("blurStrength")) setBlurStrength(o.get("blurStrength").getAsFloat());
			if (o.has("edgeHighlight")) setEdgeHighlight(o.get("edgeHighlight").getAsFloat());
			if (o.has("shadowGlow")) setShadowGlow(o.get("shadowGlow").getAsFloat());
			if (o.has("accentStartRgb")) accentStartRgb = o.get("accentStartRgb").getAsInt() & 0xFFFFFF;
			if (o.has("accentEndRgb")) accentEndRgb = o.get("accentEndRgb").getAsInt() & 0xFFFFFF;
			if (o.has("fontFamily")) setFontFamily(o.get("fontFamily").getAsString());
			if (o.has("uiScale")) setUiScale(o.get("uiScale").getAsFloat());
			if (o.has("animationSpeed")) setAnimationSpeed(o.get("animationSpeed").getAsFloat());
			if (o.has("qualityMode")) setQualityMode(QualityMode.valueOf(o.get("qualityMode").getAsString()));
			if (o.has("guiLayout")) {
				String gl = o.get("guiLayout").getAsString();
				if ("CLASSIC".equals(gl)) setGuiLayout(GuiLayout.COLUMNS);
				else if ("MINIMAL".equals(gl)) setGuiLayout(GuiLayout.COMPACT);
				else setGuiLayout(GuiLayout.valueOf(gl));
			}
			if (o.has("uiSounds")) setUiSounds(o.get("uiSounds").getAsBoolean());
			if (o.has("uiSoundVolume")) setUiSoundVolume(o.get("uiSoundVolume").getAsFloat());
		} catch (Throwable ignored) {
		}
	}
}
