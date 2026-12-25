package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.sdf.SdfRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HitColor extends Module {
	public final ModeSetting mode = add(new ModeSetting("Mode", "Border", "Border", "Pulse", "Full"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x5CE1A0));
	public final NumberSetting intensity = add(new NumberSetting("Intensity", 0.35, 0.05, 0.85, 0.05));

	public HitColor() {
		super("HitColor", "Custom colored hurt flash vignette on damage", Category.RENDER, false);
	}

	public static HitColor instance() {
		return ModuleManager.get(HitColor.class);
	}

	public static void renderOverlay(GuiGraphics g, int sw, int sh) {
		HitColor hc = instance();
		if (hc == null || !hc.enabled) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.player.hurtTime <= 0) return;

		float frac = Math.min(1f, mc.player.hurtTime / 10f);
		float alpha = frac * hc.intensity.getFloat();
		int rgb = hc.color.getRgb();
		String m = hc.mode.get();

		if (m.equalsIgnoreCase("Full")) {
			SdfRenderer.rect(g, 0, 0, sw, sh, 0f, CrolDraw.withAlpha(rgb, alpha * 0.55f));
		} else if (m.equalsIgnoreCase("Pulse")) {
			float t = 18f + 16f * frac;
			int edge = CrolDraw.withAlpha(rgb, alpha);
			SdfRenderer.rect(g, 0, 0, sw, t, 0f, edge);
			SdfRenderer.rect(g, 0, sh - t, sw, t, 0f, edge);
			SdfRenderer.rect(g, 0, 0, t, sh, 0f, edge);
			SdfRenderer.rect(g, sw - t, 0, t, sh, 0f, edge);
		} else {
			int col = CrolDraw.withAlpha(rgb, alpha * 0.85f);
			SdfRenderer.rect(g, 0, 0, sw, 4f, 0f, col);
			SdfRenderer.rect(g, 0, sh - 4f, sw, 4f, 0f, col);
			SdfRenderer.rect(g, 0, 0, 4f, sh, 0f, col);
			SdfRenderer.rect(g, sw - 4f, 0, 4f, sh, 0f, col);
			int soft = CrolDraw.withAlpha(rgb, alpha * 0.25f);
			SdfRenderer.rect(g, 0, 4f, sw, 14f, 0f, soft);
			SdfRenderer.rect(g, 0, sh - 18f, sw, 14f, 0f, soft);
			SdfRenderer.rect(g, 4f, 0, 14f, sh, 0f, soft);
			SdfRenderer.rect(g, sw - 18f, 0, 14f, sh, 0f, soft);
		}
	}
}
