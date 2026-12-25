package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;

/** HitColor: soft screen-edge damage flash with color and alpha. */
public final class HitColorModule extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0xD8EEFF));
	public final NumberSetting alpha = add(new NumberSetting("Alpha", 0.35, 0.05, 0.8, 0.01));

	public HitColorModule() {
		super("HitColor", "Soft damage flash around the screen edges", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public void renderFlash(GuiGraphics g, int sw, int sh, float flash) {
		float a = Math.min(1f, flash) * alpha.getFloat();
		if (a <= 0.01f) {
			return;
		}
		int col = Theme.withAlpha(color.getRgb(), a);
		float band = sh * 0.42f;
		// top gradient (bright at top edge, fading down)
		SdfRenderer.gradient(g, 0f, 0f, sw, band, 0f, col);
		// bottom gradient (flip Y with pose so it fades upward)
		g.pose().pushMatrix();
		g.pose().translate(0f, sh);
		g.pose().scale(1f, -1f);
		try {
			SdfRenderer.gradient(g, 0f, 0f, sw, band, 0f, col);
		} finally {
			g.pose().popMatrix();
		}
	}
}
