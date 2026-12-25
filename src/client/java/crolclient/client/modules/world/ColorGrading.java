package crolclient.client.modules.world;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.sdf.SdfRenderer;
import net.minecraft.client.gui.GuiGraphics;

public class ColorGrading extends Module {
	private static ColorGrading INSTANCE;
	public final ModeSetting preset = add(new ModeSetting("Preset", "Dark Green", "Dark Green", "Warm Film", "Cold Clear", "Monochrome", "Custom"));
	public final ColorSetting tintColor = add(new ColorSetting("Tint Color", 0x0E2219));
	public final NumberSetting tintStrength = add(new NumberSetting("Tint Strength", 0.14, 0.0, 0.60, 0.02));
	public final NumberSetting vignette = add(new NumberSetting("Vignette", 0.18, 0.0, 0.50, 0.02));
	public final NumberSetting brightness = add(new NumberSetting("Brightness", 0.0, -0.25, 0.25, 0.02));

	public ColorGrading() {
		super("ColorGrading", "Atmospheric tint & vignette grading", Category.WORLD);
		INSTANCE = this;
	}

	@Override protected boolean defaultEnabled() { return true; }
	public static ColorGrading instance() { return INSTANCE; }

	public int activeTintRgb() {
		return switch (preset.get()) {
			case "Dark Green" -> 0x0E2219;
			case "Warm Film" -> 0x3A2414;
			case "Cold Clear" -> 0x102638;
			case "Monochrome" -> 0x1F2123;
			default -> tintColor.getRgb();
		};
	}

	public static void renderOverlay(GuiGraphics g, int sw, int sh) {
		if (INSTANCE == null || !INSTANCE.enabled) return;
		float str = INSTANCE.tintStrength.getFloat();
		if (str > 0.005f) {
			SdfRenderer.rect(g, 0, 0, sw, sh, 0f, CrolDraw.withAlpha(INSTANCE.activeTintRgb(), str));
		}
		float b = INSTANCE.brightness.getFloat();
		if (b > 0.005f) {
			SdfRenderer.rect(g, 0, 0, sw, sh, 0f, CrolDraw.withAlpha(0xFFFFFF, b));
		} else if (b < -0.005f) {
			SdfRenderer.rect(g, 0, 0, sw, sh, 0f, CrolDraw.withAlpha(0x000000, -b));
		}
		float vig = INSTANCE.vignette.getFloat();
		if (vig > 0.01f) {
			SdfRenderer.gradient(g, 0, 0, sw, sh * 0.26f, 0f, CrolDraw.withAlpha(0x000000, vig * 0.65f));
		}
	}
}
