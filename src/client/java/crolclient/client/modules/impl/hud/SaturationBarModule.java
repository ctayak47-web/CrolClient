package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.food.FoodData;

/**
 * SaturationBar: compact survival HUD capsule showing current Hunger & Saturation bars.
 * Inspired by srcxueta's SaturationBarModule.
 */
public final class SaturationBarModule extends Module {
	public final SaturationHud hud;

	public SaturationBarModule() {
		super("SaturationBar", "Food and saturation level HUD", Category.UTILITY);
		this.hud = new SaturationHud(this);
		HudManager.register(hud);
	}

	public static SaturationBarModule instance() {
		return ModuleManager.get(SaturationBarModule.class);
	}

	public static final class SaturationHud extends HudElement {
		private static final float W = 114f;
		private static final float H = 22f;

		public SaturationHud(SaturationBarModule m) {
			super("saturation_bar", m, 8f, 206f);
		}

		@Override
		public float width() {
			return W;
		}

		@Override
		public float height() {
			return H;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			Minecraft mc = mc();
			if (mc.player == null) {
				return;
			}
			FoodData food = mc.player.getFoodData();
			int hunger = food.getFoodLevel();
			float sat = food.getSaturationLevel();
			float hFrac = Math.clamp(hunger / 20.0f, 0f, 1f);
			float sFrac = Math.clamp(sat / 20.0f, 0f, 1f);

			Draw.panel(g, 0f, 0f, W, H, corner(H), alpha);
			String txt = String.format(Locale.ROOT, "Food %d  Sat %.1f", hunger, sat);
			Text.draw(g, txt, 8f, 3.2f, 7.2f, Theme.withAlpha(Theme.textRgb(), alpha));

			float bx = 8f;
			float by = 14f;
			float bw = W - 16f;
			SdfRenderer.rect(g, bx, by, bw, 4f, 2f, Theme.withAlpha(0x000000, 0.35f * alpha));
			if (hFrac > 0.01f) {
				SdfRenderer.rect(g, bx, by, bw * hFrac, 4f, 2f, Theme.withAlpha(0xF59E0B, 0.85f * alpha));
			}
			if (sFrac > 0.01f) {
				SdfRenderer.rect(g, bx, by + 1f, bw * sFrac, 2f, 1f, Theme.withAlpha(0xFEF08A, 0.95f * alpha));
			}
		}
	}
}
