package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.sdf.SdfRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HitColor extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Solid", "Solid", "Pulse", "Theme"));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFF3366));
	public final NumberSetting intensity = add(new NumberSetting("Intensity", 0.90, 0.2, 1.0, 0.05));
	public final BooleanSetting screenFlash = add(new BooleanSetting("Screen Flash", false));

	public HitColor() {
		super("HitColor", "Colors entities in custom color when hit", Category.RENDER, false);
	}

	public static HitColor instance() {
		return ModuleManager.get(HitColor.class);
	}

	/**
	 * Computes ARGB model tint when an entity is hurt (hasRedOverlay == true).
	 */
	public int getEntityTintArgb() {
		int rgb;
		String m = mode.get();
		if ("Theme".equalsIgnoreCase(m)) {
			rgb = crolclient.client.theme.ThemeManager.accentHoverRgb() & 0xFFFFFF;
		} else {
			rgb = color.getRgb() & 0xFFFFFF;
		}
		float strength = intensity.getFloat();
		if ("Pulse".equalsIgnoreCase(m)) {
			float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() * 0.018);
			strength = Math.max(0.25f, Math.min(1f, strength * pulse));
		}
		// Lerp from white (no tint) toward the target RGB so the entity becomes strongly colored
		int tr = (rgb >> 16) & 0xFF;
		int tg = (rgb >> 8) & 0xFF;
		int tb = rgb & 0xFF;
		int r = Math.round(255f + (tr - 255f) * strength);
		int g = Math.round(255f + (tg - 255f) * strength);
		int b = Math.round(255f + (tb - 255f) * strength);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	public static void renderOverlay(GuiGraphics g, int sw, int sh) {
		HitColor hc = instance();
		if (hc == null || !hc.enabled || !hc.screenFlash.isEnabled()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.player.hurtTime <= 0) return;

		float frac = Math.min(1f, mc.player.hurtTime / 10f);
		float alpha = frac * hc.intensity.getFloat() * 0.25f;
		int col = CrolDraw.withAlpha(hc.color.getRgb(), alpha);
		SdfRenderer.rect(g, 0, 0, sw, 6f, 0f, col);
		SdfRenderer.rect(g, 0, sh - 6f, sw, 6f, 0f, col);
		SdfRenderer.rect(g, 0, 0, 6f, sh, 0f, col);
		SdfRenderer.rect(g, sw - 6f, 0, 6f, sh, 0f, col);
	}
}
