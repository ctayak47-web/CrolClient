package crolclient.client.modules.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;

public class GuiToggleButtonHud extends Module {
	private static GuiToggleButtonHud INSTANCE;
	public final NumberSetting size = add(new NumberSetting("Size", 30.0, 26.0, 40.0, 1.0, "px"));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.55, 0.15, 0.90, 0.05));
	private final HudElement element;

	public GuiToggleButtonHud() {
		super("GuiToggleButton", "Touch button 'C' for Zalith Launcher", Category.HUD);
		INSTANCE = this;
		this.element = new HudElement("GuiButton", this, 10f, 80f) {
			@Override public float width() { return size.getFloat(); }
			@Override public float height() { return size.getFloat(); }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				float s = size.getFloat();
				float r = s * 0.5f;
				float a = alpha * opacity.getFloat();
				CrolDraw.glassPanel(g, dx, dy, s, s, r, Math.min(1f, a * 1.4f));
				SdfRenderer.outline(g, dx, dy, s, s, r, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.55f * alpha));
				MsdfText.drawBoldCentered(g, "C", dx + s * 0.5f, dy + (s - 12f) * 0.5f, 12f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
			}
		};
		HudManager.register(this.element);
	}

	@Override protected boolean defaultEnabled() { return true; }
	public static GuiToggleButtonHud instance() { return INSTANCE; }

	public boolean hitTest(double mx, double my, int sw, int sh) {
		if (!enabled) return false;
		float dx = element.clampedX(sw);
		float dy = element.clampedY(sh);
		float s = size.getFloat();
		return mx >= dx && mx <= dx + s && my >= dy && my <= dy + s;
	}
}
