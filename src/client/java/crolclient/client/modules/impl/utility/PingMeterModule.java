package crolclient.client.modules.impl.utility;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * PingMeter: compact live latency badge with green/amber/red status dot.
 */
public final class PingMeterModule extends Module {
	public final PingHud hud;

	public PingMeterModule() {
		super("PingMeter", "Live ping badge with status dot", Category.UTILITY);
		this.hud = new PingHud(this);
		HudManager.register(hud);
	}

	public static PingMeterModule instance() {
		return ModuleManager.get(PingMeterModule.class);
	}

	public static final class PingHud extends HudElement {
		private static final float FONT = 7.6f;
		private float measuredW = 64f;

		public PingHud(PingMeterModule m) {
			super("ping_meter", m, 330f, 238f);
		}

		@Override
		public float width() {
			return measuredW;
		}

		@Override
		public float height() {
			return 18f;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			Minecraft mc = mc();
			if (mc.player == null) {
				return;
			}
			int ping = 0;
			if (mc.getConnection() != null) {
				PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
				if (info != null) {
					ping = info.getLatency();
				}
			}
			int dotCol = ping <= 70 ? 0x34D399 : (ping <= 150 ? 0xFBBF24 : 0xEF4444);
			String txt = ping + " ms";
			measuredW = Text.width(txt, FONT) + 24f;
			Draw.panel(g, 0f, 0f, measuredW, 18f, corner(18f), alpha);
			SdfRenderer.circle(g, 9f, 9f, 2.6f, Theme.withAlpha(dotCol, alpha));
			Text.draw(g, txt, 16f, 5.2f, FONT, Theme.withAlpha(Theme.textRgb(), alpha));
		}
	}
}
