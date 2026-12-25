package crolclient.client.modules.impl.hud;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * HPAlert: subtle pulsing red screen-edge warning when player health falls below threshold.
 * Uses pure SDF edge strips (zero custom shaders — MobileGlues-safe).
 * Inspired by srcxueta's HPAlertModule.
 */
public final class HPAlertModule extends Module {
	public final NumberSetting threshold = add(new NumberSetting("Threshold HP", 8.0, 2.0, 16.0, 1.0));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.35, 0.1, 0.8, 0.05));

	public HPAlertModule() {
		super("HPAlert", "Pulsing red edge warning on low HP", Category.UTILITY);
	}

	public static HPAlertModule instance() {
		return ModuleManager.get(HPAlertModule.class);
	}

	public void renderOverlay(GuiGraphics g, int sw, int sh) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) {
			return;
		}
		float hp = mc.player.getHealth();
		float thr = threshold.getFloat();
		if (hp > thr || hp <= 0f) {
			return;
		}
		float severity = 1f - Math.clamp(hp / Math.max(1f, thr), 0f, 1f);
		float pulse = 0.55f + 0.45f * (float) Math.sin(System.nanoTime() * 1.0e-9 * (4.0 + severity * 5.0));
		float baseA = opacity.getFloat() * severity * pulse;
		int colOuter = Theme.withAlpha(0xEF4444, baseA);
		int colInner = Theme.withAlpha(0xEF4444, baseA * 0.45f);
		float b1 = 10f;
		float b2 = 22f;

		// Soft 2-layer border vignette
		SdfRenderer.rect(g, 0f, 0f, sw, b1, 0f, colOuter);
		SdfRenderer.rect(g, 0f, sh - b1, sw, b1, 0f, colOuter);
		SdfRenderer.rect(g, 0f, b1, b1, sh - b1 * 2f, 0f, colOuter);
		SdfRenderer.rect(g, sw - b1, b1, b1, sh - b1 * 2f, 0f, colOuter);

		SdfRenderer.rect(g, b1, b1, sw - b1 * 2f, b2, 0f, colInner);
		SdfRenderer.rect(g, b1, sh - b1 - b2, sw - b1 * 2f, b2, 0f, colInner);
		SdfRenderer.rect(g, b1, b1 + b2, b2, sh - (b1 + b2) * 2f, 0f, colInner);
		SdfRenderer.rect(g, sw - b1 - b2, b1 + b2, b2, sh - (b1 + b2) * 2f, 0f, colInner);
	}
}
