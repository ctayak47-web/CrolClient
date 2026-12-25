package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.Level;

/**
 * Coordinates: compact glass HUD capsule showing X/Y/Z, facing direction,
 * and optional Nether / Overworld equivalent coordinates (inspired by angelvisuals & Svintus).
 */
public final class CoordinatesModule extends Module {
	public final BooleanSetting direction = add(new BooleanSetting("Direction", true));
	public final BooleanSetting nether = add(new BooleanSetting("Nether Coords", true));
	public final BooleanSetting decimals = add(new BooleanSetting("Decimals", false));
	public final CoordsHud hud;

	public CoordinatesModule() {
		super("Coordinates", "Compact XYZ, direction and Nether coords", Category.HUD);
		this.hud = new CoordsHud(this);
		HudManager.register(hud);
	}

	public static CoordinatesModule instance() {
		return ModuleManager.get(CoordinatesModule.class);
	}

	private static String facingLabel(float yaw) {
		float a = (yaw % 360f + 360f) % 360f;
		if (a >= 337.5f || a < 22.5f) return "S (+Z)";
		if (a < 67.5f) return "SW";
		if (a < 112.5f) return "W (-X)";
		if (a < 157.5f) return "NW";
		if (a < 202.5f) return "N (-Z)";
		if (a < 247.5f) return "NE";
		if (a < 292.5f) return "E (+X)";
		return "SE";
	}

	public static final class CoordsHud extends HudElement {
		private static final float FONT = 8.0f;
		private static final float PAD_X = 9.0f;
		private static final float ROW_H = 11.5f;
		private float measuredW = 110f;
		private float measuredH = 22f;

		public CoordsHud(CoordinatesModule m) {
			super("coordinates", m, 8f, 118f);
		}

		@Override
		public float width() {
			return measuredW;
		}

		@Override
		public float height() {
			return measuredH;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			Minecraft mc = mc();
			if (mc.player == null || mc.level == null) {
				return;
			}
			CoordinatesModule m = (CoordinatesModule) module;
			double px = mc.player.getX();
			double py = mc.player.getY();
			double pz = mc.player.getZ();
			String fmt = m.decimals.get() ? "XYZ  %.1f  %.1f  %.1f" : "XYZ  %.0f  %.0f  %.0f";
			String mainLine = String.format(Locale.ROOT, fmt, px, py, pz);
			if (m.direction.get()) {
				mainLine += "  " + facingLabel(mc.player.getYRot());
			}

			String subLine = null;
			if (m.nether.get()) {
				if (mc.level.dimension() == Level.NETHER) {
					subLine = String.format(Locale.ROOT, "OW  %.0f  %.0f", px * 8.0, pz * 8.0);
				} else if (mc.level.dimension() == Level.OVERWORLD) {
					subLine = String.format(Locale.ROOT, "Nether  %.0f  %.0f", px / 8.0, pz / 8.0);
				}
			}

			float w = Text.width(mainLine, FONT);
			if (subLine != null) {
				w = Math.max(w, Text.width(subLine, FONT - 0.5f));
			}
			measuredW = w + PAD_X * 2f;
			measuredH = subLine != null ? ROW_H * 2f + 7f : ROW_H + 8f;

			Draw.panel(g, 0f, 0f, measuredW, measuredH, corner(measuredH), alpha);
			int tc = Theme.withAlpha(Theme.textRgb(), alpha);
			int dc = Theme.withAlpha(Theme.textDimRgb(), alpha);
			Text.draw(g, mainLine, PAD_X, 4.5f, FONT, tc);
			if (subLine != null) {
				Text.draw(g, subLine, PAD_X, 4.5f + ROW_H, FONT - 0.5f, dc);
			}
		}
	}
}
