package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;

/**
 * AspectRatio: stretches/compresses the 3D world projection matrix to the target aspect ratio
 * (0.8 - 2.5) via GameRendererMixin, plus optional cinematic glass letterbox bars.
 */
public final class AspectRatioModule extends Module {
	public final NumberSetting ratio = add(new NumberSetting("Ratio", 1.78, 0.8, 2.5, 0.02));
	public final BooleanSetting bars = add(new BooleanSetting("Letterbox Bars", false));

	public AspectRatioModule() {
		super("AspectRatio", "Force a custom widescreen/stretched aspect ratio", Category.RENDER);
	}

	public static AspectRatioModule instance() {
		return ModuleManager.get(AspectRatioModule.class);
	}

	public float targetRatio() {
		return ratio.getFloat();
	}

	/** Optional letterbox overlay when bars are enabled. */
	public void renderBars(GuiGraphics g, int sw, int sh) {
		if (!bars.get()) {
			return;
		}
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
