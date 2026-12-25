package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Crosshair: minimal custom screen-center crosshair (Cross, Cross+Dot, Dot, Circle, Brackets)
 * with dynamic movement/swing spread, optional outline, and MobileGlues-safe SDF rendering.
 */
public final class CrosshairModule extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Cross+Dot", "Cross+Dot", "Cross", "Dot", "Circle", "Brackets"));
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", false));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFF), () -> !useTheme.get());
	public final BooleanSetting outline = add(new BooleanSetting("Outline", true));
	public final NumberSetting length = add(new NumberSetting("Length", 4.5, 1.5, 12.0, 0.5));
	public final NumberSetting gap = add(new NumberSetting("Gap", 2.5, 0.0, 10.0, 0.5));
	public final NumberSetting thickness = add(new NumberSetting("Thickness", 1.2, 0.6, 3.0, 0.2));
	public final BooleanSetting dynamic = add(new BooleanSetting("Dynamic Spread", true));

	private float spread;

	public CrosshairModule() {
		super("Crosshair", "Custom minimal screen-center crosshair", Category.RENDER);
	}

	public static CrosshairModule instance() {
		return ModuleManager.get(CrosshairModule.class);
	}

	public void render(GuiGraphics g, int sw, int sh, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		float targetSpread = 0f;
		if (dynamic.get()) {
			double horiz = Math.hypot(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().z);
			targetSpread += Math.min(6.0f, (float) horiz * 18.0f);
			float atk = mc.player.getAttackAnim(0f);
			if (atk > 0.01f) {
				targetSpread += (float) Math.sin(atk * Math.PI) * 3.5f;
			}
			if (!mc.player.onGround()) {
				targetSpread += 2.0f;
			}
		}
		spread = Easing.lerp(spread, targetSpread, Math.min(1f, dt * 14f));

		float cx = sw * 0.5f;
		float cy = sh * 0.5f;
		float len = length.getFloat();
		float gp = gap.getFloat() + spread;
		float th = thickness.getFloat();
		int fg = Theme.withAlpha(useTheme.get() ? Theme.accentEnd() : color.getRgb(), 0.95f);
		int bg = Theme.withAlpha(0x000000, 0.65f);
		boolean out = outline.get();

		String s = style.get();
		if (s.equals("Dot")) {
			float r = Math.max(1.2f, th * 1.1f);
			if (out) SdfRenderer.circle(g, cx, cy, r + 0.9f, bg);
			SdfRenderer.circle(g, cx, cy, r, fg);
			return;
		}
		if (s.equals("Circle")) {
			float r = gp + len * 0.5f;
			int segs = 18;
			for (int i = 0; i < segs; i++) {
				double a1 = (i / (double) segs) * Math.PI * 2.0;
				double a2 = ((i + 1) / (double) segs) * Math.PI * 2.0;
				float x1 = cx + (float) Math.cos(a1) * r;
				float y1 = cy + (float) Math.sin(a1) * r;
				float x2 = cx + (float) Math.cos(a2) * r;
				float y2 = cy + (float) Math.sin(a2) * r;
				drawSeg(g, x1, y1, x2, y2, th, fg, bg, out);
			}
			SdfRenderer.circle(g, cx, cy, Math.max(0.9f, th * 0.7f), fg);
			return;
		}
		if (s.equals("Brackets")) {
			float bw = gp + len * 0.45f;
			float bh = gp + len * 0.85f;
			// Left bracket
			bar(g, cx - bw - th * 0.5f, cy - bh, th, bh * 2f, fg, bg, out);
			bar(g, cx - bw - th * 0.5f, cy - bh, len * 0.45f, th, fg, bg, out);
			bar(g, cx - bw - th * 0.5f, cy + bh - th, len * 0.45f, th, fg, bg, out);
			// Right bracket
			bar(g, cx + bw - th * 0.5f, cy - bh, th, bh * 2f, fg, bg, out);
			bar(g, cx + bw - len * 0.45f + th * 0.5f, cy - bh, len * 0.45f, th, fg, bg, out);
			bar(g, cx + bw - len * 0.45f + th * 0.5f, cy + bh - th, len * 0.45f, th, fg, bg, out);
			SdfRenderer.circle(g, cx, cy, Math.max(0.9f, th * 0.75f), fg);
			return;
		}

		// Cross / Cross+Dot
		bar(g, cx - gp - len, cy - th * 0.5f, len, th, fg, bg, out);
		bar(g, cx + gp, cy - th * 0.5f, len, th, fg, bg, out);
		bar(g, cx - th * 0.5f, cy - gp - len, th, len, fg, bg, out);
		bar(g, cx - th * 0.5f, cy + gp, th, len, fg, bg, out);
		if (s.equals("Cross+Dot")) {
			float dr = Math.max(0.9f, th * 0.75f);
			if (out) SdfRenderer.circle(g, cx, cy, dr + 0.75f, bg);
			SdfRenderer.circle(g, cx, cy, dr, fg);
		}
	}

	private static void bar(GuiGraphics g, float x, float y, float w, float h, int fg, int bg, boolean out) {
		if (out) {
			SdfRenderer.rect(g, x - 0.8f, y - 0.8f, w + 1.6f, h + 1.6f, 0.8f, bg);
		}
		SdfRenderer.rect(g, x, y, w, h, 0.4f, fg);
	}

	private static void drawSeg(GuiGraphics g, float x1, float y1, float x2, float y2, float th, int fg, int bg, boolean out) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		float len = (float) Math.hypot(dx, dy);
		if (len < 0.25f) return;
		float cx = (x1 + x2) * 0.5f;
		float cy = (y1 + y2) * 0.5f;
		float angle = (float) Math.atan2(dy, dx);
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(angle);
		if (out) {
			SdfRenderer.rect(g, -len * 0.5f - 0.6f, -th * 0.5f - 0.6f, len + 1.2f, th + 1.2f, th * 0.5f, bg);
		}
		SdfRenderer.rect(g, -len * 0.5f, -th * 0.5f, len, th, th * 0.5f, fg);
		g.pose().popMatrix();
	}
}
