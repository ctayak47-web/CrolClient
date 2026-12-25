package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;

/**
 * TNTTimer: projects a color-coded countdown badge above lit PrimedTnt entities
 * via WorldFx.project (MobileGlues-safe). Inspired by srcxueta's TNTTimerModule.
 */
public final class TNTTimerModule extends Module {
	public final NumberSetting maxDistance = add(new NumberSetting("Max Distance", 32.0, 8.0, 64.0, 4.0));

	public TNTTimerModule() {
		super("TNTTimer", "Countdown timer above lit TNT", Category.RENDER);
	}

	public static TNTTimerModule instance() {
		return ModuleManager.get(TNTTimerModule.class);
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null) {
			return;
		}
		float maxD = maxDistance.getFloat();
		double maxDSq = maxD * maxD;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof PrimedTnt tnt)) {
				continue;
			}
			if (mc.player.distanceToSqr(tnt) > maxDSq) {
				continue;
			}
			int fuse = Math.max(0, tnt.getFuse());
			float sec = fuse / 20.0f;
			float[] pr = WorldFx.project(tnt.getX(), tnt.getY() + tnt.getBbHeight() + 0.45, tnt.getZ());
			if (pr == null || pr[2] > maxD) {
				continue;
			}
			int col = sec > 2.0f ? 0x34D399 : (sec > 1.0f ? 0xFBBF24 : 0xEF4444);
			String label = String.format(Locale.ROOT, "%.1fs", sec);
			float tw = Text.width(label, 7.6f);
			float w = tw + 12f;
			float h = 14f;
			float x = pr[0] - w * 0.5f;
			float y = pr[1] - h * 0.5f;

			Draw.panel(g, x, y, w, h, 4.0f, 0.88f);
			SdfRenderer.rect(g, x + 1f, y + 3f, 2f, h - 6f, 1f, Theme.withAlpha(col, 0.95f));
			Text.draw(g, label, x + 6f, y + 3.0f, 7.6f, Theme.withAlpha(col, 0.98f));
		}
	}
}
