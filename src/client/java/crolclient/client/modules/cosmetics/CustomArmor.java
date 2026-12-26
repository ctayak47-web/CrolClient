package crolclient.client.modules.cosmetics;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.theme.ThemeManager;
import java.awt.Color;

public final class CustomArmor extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Solid", "Solid", "Gradient", "Theme", "Rainbow"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x35E0FF));
	public final ColorSetting color2 = add(new ColorSetting("Color 2", 0x9B4DFF));
	public final NumberSetting strength = add(new NumberSetting("Strength", 1.0, 0.15, 1.0, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.2, 0.2, 4.0, 0.1));

	public CustomArmor() {
		super("CustomArmor", "Recolors all worn armor in a custom tint", Category.COSMETICS, false);
	}

	public static CustomArmor instance() {
		return ModuleManager.get(CustomArmor.class);
	}

	public int applyTint(int originalArgb) {
		int targetRgb = computeTargetRgb();
		float s = strength.getFloat();
		if (s >= 0.99f) {
			return 0xFF000000 | targetRgb;
		}
		int or = (originalArgb >> 16) & 0xFF;
		int og = (originalArgb >> 8) & 0xFF;
		int ob = originalArgb & 0xFF;
		int tr = (targetRgb >> 16) & 0xFF;
		int tg = (targetRgb >> 8) & 0xFF;
		int tb = targetRgb & 0xFF;
		int r = Math.round(or + (tr - or) * s);
		int g = Math.round(og + (tg - og) * s);
		int b = Math.round(ob + (tb - ob) * s);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private int computeTargetRgb() {
		double t = (System.currentTimeMillis() % 100_000L) / 1000.0 * speed.getFloat();
		return switch (mode.get()) {
			case "Theme" -> ThemeManager.accentHoverRgb() & 0xFFFFFF;
			case "Rainbow" -> Color.HSBtoRGB((float) ((t * 0.22) % 1.0), 0.78f, 1.0f) & 0xFFFFFF;
			case "Gradient" -> {
				float f = 0.5f + 0.5f * (float) Math.sin(t * 2.0);
				int c1 = color.getRgb();
				int c2 = color2.getRgb();
				int r = Math.round(((c1 >> 16) & 0xFF) * (1f - f) + ((c2 >> 16) & 0xFF) * f);
				int g = Math.round(((c1 >> 8) & 0xFF) * (1f - f) + ((c2 >> 8) & 0xFF) * f);
				int b = Math.round((c1 & 0xFF) * (1f - f) + (c2 & 0xFF) * f);
				yield (r << 16) | (g << 8) | b;
			}
			default -> color.getRgb() & 0xFFFFFF;
		};
	}
}
