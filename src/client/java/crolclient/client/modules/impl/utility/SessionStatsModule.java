package crolclient.client.modules.impl.utility;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * SessionStats: compact HUD pill showing session uptime, distance walked, and jumps.
 */
public final class SessionStatsModule extends Module {
	private long startMs = System.currentTimeMillis();
	private double distance;
	private int jumps;
	private double lastX, lastZ;
	private boolean hasLast;
	private boolean wasGround = true;
	public final StatsHud hud;

	public SessionStatsModule() {
		super("SessionStats", "Session time, distance and jumps", Category.UTILITY);
		this.hud = new StatsHud(this);
		HudManager.register(hud);
	}

	public static SessionStatsModule instance() {
		return ModuleManager.get(SessionStatsModule.class);
	}

	@Override
	protected void onTick() {
		if (mc.player == null) {
			hasLast = false;
			return;
		}
		double x = mc.player.getX();
		double z = mc.player.getZ();
		if (hasLast) {
			double d = Math.hypot(x - lastX, z - lastZ);
			if (d > 0.001 && d < 12.0) {
				distance += d;
			}
		}
		lastX = x;
		lastZ = z;
		hasLast = true;
		boolean onGround = mc.player.onGround();
		if (wasGround && !onGround && mc.player.getDeltaMovement().y > 0.1) {
			jumps++;
		}
		wasGround = onGround;
	}

	public static final class StatsHud extends HudElement {
		private static final float FONT = 7.4f;
		private float measuredW = 126f;

		public StatsHud(SessionStatsModule m) {
			super("session_stats", m, 180f, 238f);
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
			SessionStatsModule s = (SessionStatsModule) module;
			long sec = Math.max(0L, (System.currentTimeMillis() - s.startMs) / 1000L);
			String txt = String.format(Locale.ROOT, "%02d:%02d  ·  %.0fm  ·  %d jumps", sec / 60L, sec % 60L, s.distance, s.jumps);
			measuredW = Text.width(txt, FONT) + 16f;
			Draw.panel(g, 0f, 0f, measuredW, 18f, corner(18f), alpha);
			Text.draw(g, txt, 8f, 5.2f, FONT, Theme.withAlpha(Theme.textRgb(), alpha));
		}
	}
}
