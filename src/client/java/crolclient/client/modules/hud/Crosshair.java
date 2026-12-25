package crolclient.client.modules.hud;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.modules.render.TargetESP;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.sdf.SdfRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Crosshair extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Cross+Dot", "Cross+Dot", "Cross", "T-Shape", "Dot", "Circle"));
	public final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFF));
	public final BooleanSetting outline = add(new BooleanSetting("Outline", true));
	public final NumberSetting length = add(new NumberSetting("Length", 4.5, 1.5, 12.0, 0.5));
	public final NumberSetting gap = add(new NumberSetting("Gap", 2.5, 0.0, 10.0, 0.5));
	public final NumberSetting thickness = add(new NumberSetting("Thickness", 1.2, 0.6, 3.0, 0.2));
	public final BooleanSetting dynamic = add(new BooleanSetting("Dynamic", true));
	public final BooleanSetting hitMarker = add(new BooleanSetting("Hit Marker", true));
	public final ColorSetting hitColor = add(new ColorSetting("Hit Color", 0xFF4F64));

	public Crosshair() {
		super("Crosshair", "Custom SDF crosshair with hit marker", Category.HUD, false);
	}

	public static Crosshair instance() {
		return ModuleManager.get(Crosshair.class);
	}

	public void render(GuiGraphics g, int sw, int sh) {
		if (!enabled) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.screen != null) return;

		float cx = sw * 0.5f;
		float cy = sh * 0.5f;
		float spread = 0f;
		if (dynamic.isEnabled()) {
			double speed = mc.player.getDeltaMovement().horizontalDistance();
			spread = (float) Math.min(4.0, speed * 12.0)
				+ (mc.player.onGround() ? 0f : 1.5f)
				+ (1f - mc.player.getAttackStrengthScale(0f)) * 2.5f;
		}
		float open = gap.getFloat() + spread;
		float len = length.getFloat();
		float t = thickness.getFloat();
		int main = 0xFF000000 | (color.getRgb() & 0xFFFFFF);
		String s = style.get();

		if ("Dot".equals(s)) {
			dot(g, cx, cy, Math.max(1.4f, t * 1.4f), main);
		} else if ("Circle".equals(s)) {
			float rad = open + len * 0.6f;
			if (outline.isEnabled()) {
				SdfRenderer.outline(g, cx - rad - 0.5f, cy - rad - 0.5f, rad * 2f + 1f, rad * 2f + 1f, rad + 0.5f, 0xA0000000);
			}
			SdfRenderer.outline(g, cx - rad, cy - rad, rad * 2f, rad * 2f, rad, main);
			dot(g, cx, cy, Math.max(1.0f, t * 0.85f), main);
		} else {
			if (!"T-Shape".equals(s)) {
				bar(g, cx - t * 0.5f, cy - open - len, t, len, main);
			}
			bar(g, cx - t * 0.5f, cy + open, t, len, main);
			bar(g, cx - open - len, cy - t * 0.5f, len, t, main);
			bar(g, cx + open, cy - t * 0.5f, len, t, main);
			if ("Cross+Dot".equals(s)) {
				dot(g, cx, cy, Math.max(1.0f, t * 0.9f), main);
			}
		}

		if (hitMarker.isEnabled()) {
			long since = System.currentTimeMillis() - TargetESP.lastAttackMs();
			if (since >= 0 && since < 320L) {
				float p = since / 320f;
				float a = 1f - p * p;
				float off = open + 2.2f + p * 3.0f;
				int hc = CrolDraw.withAlpha(hitColor.getRgb(), a);
				float sz = 2.0f;
				SdfRenderer.rect(g, cx - off - sz * 0.5f, cy - off - sz * 0.5f, sz, sz, sz * 0.5f, hc);
				SdfRenderer.rect(g, cx + off - sz * 0.5f, cy - off - sz * 0.5f, sz, sz, sz * 0.5f, hc);
				SdfRenderer.rect(g, cx - off - sz * 0.5f, cy + off - sz * 0.5f, sz, sz, sz * 0.5f, hc);
				SdfRenderer.rect(g, cx + off - sz * 0.5f, cy + off - sz * 0.5f, sz, sz, sz * 0.5f, hc);
			}
		}
	}

	private void bar(GuiGraphics g, float x, float y, float w, float h, int col) {
		if (outline.isEnabled()) {
			SdfRenderer.rect(g, x - 0.5f, y - 0.5f, w + 1f, h + 1f, 0.5f, 0x9A000000);
		}
		SdfRenderer.rect(g, x, y, w, h, 0.25f, col);
	}

	private void dot(GuiGraphics g, float cx, float cy, float r, int col) {
		if (outline.isEnabled()) {
			SdfRenderer.rect(g, cx - r - 0.5f, cy - r - 0.5f, r * 2f + 1f, r * 2f + 1f, r + 0.5f, 0x9A000000);
		}
		SdfRenderer.rect(g, cx - r, cy - r, r * 2f, r * 2f, r, col);
	}
}
