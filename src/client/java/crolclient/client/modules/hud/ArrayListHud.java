package crolclient.client.modules.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class ArrayListHud extends Module {
	public final BooleanSetting rightAlign = add(new BooleanSetting("Right Align", true));
	public final BooleanSetting hideHud = add(new BooleanSetting("Hide HUD", true));
	public final BooleanSetting background = add(new BooleanSetting("Background", true));
	public final BooleanSetting accentBar = add(new BooleanSetting("Accent Bar", true));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.35, 0.05, "x"));

	private float lastW = 110f;
	private float lastH = 40f;

	public ArrayListHud() {
		super("ArrayList", "Animated list of enabled modules with theme gradient", Category.HUD, false);
		HudManager.register(new HudElement("ArrayList", this, 420f, 8f) {
			@Override public float width() { return lastW * scale.getFloat(); }
			@Override public float height() { return lastH * scale.getFloat(); }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderList(g, dx, dy, alpha);
			}
		});
	}

	private void renderList(GuiGraphics g, float dx, float dy, float alpha) {
		float s = scale.getFloat();
		float font = 8.2f * s;
		float rowH = 13.5f * s;
		List<Module> active = new ArrayList<>();
		for (Module m : ModuleManager.all()) {
			if (!m.enabled) continue;
			if (hideHud.isEnabled() && m.category == Category.HUD) continue;
			active.add(m);
		}
		if (active.isEmpty()) {
			lastW = 80f;
			lastH = 16f;
			return;
		}
		active.sort(Comparator.comparingDouble((Module m) -> MsdfText.width(m.name, font)).reversed());

		float maxW = 0f;
		for (Module m : active) {
			float w = MsdfText.width(m.name, font) + 12f * s;
			if (w > maxW) maxW = w;
		}
		lastW = maxW / s;
		lastH = (active.size() * rowH) / s;

		int c1 = ThemeManager.accentStartRgb();
		int c2 = ThemeManager.accentEndRgb();
		int n = active.size();
		boolean right = rightAlign.isEnabled();
		float y = dy;

		for (int i = 0; i < n; i++) {
			Module m = active.get(i);
			float t = n <= 1 ? 0f : i / (float) (n - 1);
			int acc = CrolDraw.lerpColor(0xFF000000 | c1, 0xFF000000 | c2, t) & 0x00FFFFFF;
			float tw = MsdfText.width(m.name, font);
			float rw = tw + 11f * s;
			float rx = right ? (dx + maxW - rw) : dx;

			if (background.isEnabled()) {
				SdfRenderer.rect(g, rx, y, rw, rowH - 0.5f, 3f * s, CrolDraw.withAlpha(0x0B1210, 0.68f * alpha));
			}
			if (accentBar.isEnabled()) {
				float bx = right ? (rx + rw - 2f * s) : rx;
				SdfRenderer.rect(g, bx, y + 1f * s, 2f * s, rowH - 2.5f * s, 1f * s, CrolDraw.withAlpha(acc, 0.95f * alpha));
			}
			float tx = right ? (rx + 4.5f * s) : (rx + 6f * s);
			MsdfText.drawBold(g, m.name, tx, y + (rowH - font) * 0.5f, font, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
			y += rowH;
		}
	}
}
