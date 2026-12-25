package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;

/** AspectRatio: 1.0 - 2.2 letterbox with SDF glass bars. */
public final class AspectRatioModule extends Module {
	public final NumberSetting ratio = add(new NumberSetting("Ratio", 1.0, 1.0, 2.2, 0.05));

	public AspectRatioModule() {
		super("AspectRatio", "Force a widescreen aspect ratio with glass bars", Category.RENDER);
	}

	public void renderBars(GuiGraphics g, int sw, int sh) {
		float r = ratio.getFloat();
		if (r <= 1.001f || sw <= 0 || sh <= 0) {
			return;
		}
		float targetH = sw / r;
		if (targetH >= sh) {
			return;
		}
		float bar = (sh - targetH) * 0.5f;
		int fill = Theme.withAlpha(0x030605, 0.92f);
		Draw.fill(g, 0f, 0f, sw, bar, 0f, fill);
		Draw.fill(g, 0f, sh - bar, sw, bar, 0f, fill);
		Draw.gradient(g, 0f, 0f, sw, Math.min(18f, bar), 0f, Theme.withAlpha(Theme.accentStart(), 0.35f));
	}
}
