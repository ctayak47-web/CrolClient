package crolclient.client.modules.impl.world;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.theme.Theme;

/**
 * ColorGrading: post-process pass (post_effect/color_grading.json + shaders/post/color_grading.fsh).
 * Presets: Dark Green (#0E2219 default), Warm Film, Cold Clear, Monochrome, Custom.
 */
public final class ColorGradingModule extends Module {
	public final ModeSetting preset = add(new ModeSetting("Preset", "Dark Green", "Dark Green", "Warm Film", "Cold Clear", "Monochrome", "Custom"));
	public final ColorSetting tint = add(new ColorSetting("Tint Color", 0x0E2219));
	public final NumberSetting tintStrength = add(new NumberSetting("Tint Strength", 0.22, 0.0, 1.0, 0.01));
	public final NumberSetting saturation = add(new NumberSetting("Saturation", 1.0, 0.0, 1.6, 0.01));
	public final NumberSetting contrast = add(new NumberSetting("Contrast", 1.0, 0.6, 1.5, 0.01));
	public final NumberSetting brightness = add(new NumberSetting("Brightness", 1.0, 0.6, 1.5, 0.01));
	public final NumberSetting vignette = add(new NumberSetting("Vignette", 0.35, 0.0, 1.0, 0.01));

	public ColorGradingModule() {
		super("ColorGrading", "World color grading with presets and vignette", Category.WORLD);
	}

	public static ColorGradingModule instance() {
		return ModuleManager.get(ColorGradingModule.class);
	}

	public float[] grading() {
		String p = preset.get();
		return switch (p) {
			case "Dark Green" -> new float[]{0.22f, 1.0f, 1.0f, 1.0f, 0.35f, 0x0E2219};
			case "Warm Film" -> new float[]{0.20f, 1.08f, 1.05f, 1.02f, 0.40f, 0x6B3E1E};
			case "Cold Clear" -> new float[]{0.18f, 1.02f, 1.04f, 1.04f, 0.25f, 0x1E3A5F};
			case "Monochrome" -> new float[]{0.0f, 0.0f, 1.08f, 1.0f, 0.45f, 0x808080};
			default -> new float[]{tintStrength.getFloat(), saturation.getFloat(), contrast.getFloat(), brightness.getFloat(), vignette.getFloat(), tint.getRgb()};
		};
	}

	public static int themeFallbackTint() {
		return Theme.mix(0x0E2219, 0x0A120E, 0.4f);
	}
}
