package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/**
 * ChinaHat: translucent conical hat rendered over the player's head in projected world-space
 * (MobileGlues / OpenGL ES safe — no custom 3D line shaders or vertex format crashes).
 * Default proportions (r=0.62, h=0.24, spin=40 deg/s) tuned to angelvisuals' HatsModule.
 */
public final class ChinaHatModule extends Module {
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0x34D399), () -> !useTheme.get());
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.62, 0.35, 0.95, 0.02));
	public final NumberSetting height = add(new NumberSetting("Height", 0.24, 0.15, 0.70, 0.02));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.55, 0.15, 0.95, 0.05));
	public final NumberSetting segments = add(new NumberSetting("Segments", 28.0, 12.0, 40.0, 2.0));
	public final BooleanSetting onlyThirdPerson = add(new BooleanSetting("Only 3rd Person", true));
	public final BooleanSetting spin = add(new BooleanSetting("Spin", false));

	// Reusable projection buffers to avoid per-frame allocations.
	private final float[] rimX = new float[41];
	private final float[] rimY = new float[41];
	private final boolean[] rimOk = new boolean[41];

	public ChinaHatModule() {
		super("ChinaHat", "Translucent conical hat above your head", Category.COSMETICS);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static ChinaHatModule instance() {
		return ModuleManager.get(ChinaHatModule.class);
	}

	public int hatRgb() {
		return useTheme.get() ? Theme.accentEnd() : color.getRgb();
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null) {
			return;
		}
		if (onlyThirdPerson.get() && mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		drawForPlayer(g, mc.player, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}

	private void drawForPlayer(GuiGraphics g, Player player, float partialTick) {
		double px = Easing.lerp((float) player.xo, (float) player.getX(), partialTick);
		double py = Easing.lerp((float) player.yo, (float) player.getY(), partialTick);
		double pz = Easing.lerp((float) player.zo, (float) player.getZ(), partialTick);

		// Sit cleanly on top of the player's head (slightly lower when sneaking).
		double headTop = py + player.getBbHeight() + (player.isCrouching() ? -0.04 : 0.02);
		double r = radius.getFloat();
		double h = height.getFloat();
		int segs = Math.max(12, Math.min(40, segments.getInt()));
		float alphaBase = opacity.getFloat();
		int baseRgb = hatRgb();
		int apexRgb = Theme.mix(baseRgb, 0xFFFFFF, 0.25f);
		// 40 deg/s rotation matching angelvisuals' HatsModule when Spin is enabled.
		double spinOffset = spin.get() ? (System.nanoTime() * 1.0e-9) * Math.toRadians(40.0) : 0.0;

		float[] apex = WorldFx.project(px, headTop + h, pz);
		if (apex == null || apex[2] > 48f) {
			return;
		}

		for (int i = 0; i <= segs; i++) {
			double a = (i / (double) segs) * Math.PI * 2.0 + spinOffset;
			double rx = px + Math.cos(a) * r;
			double rz = pz + Math.sin(a) * r;
			float[] pr = WorldFx.project(rx, headTop, rz);
			if (pr != null && pr[2] <= 48f) {
				rimX[i] = pr[0];
				rimY[i] = pr[1];
				rimOk[i] = true;
			} else {
				rimOk[i] = false;
			}
		}

		// Translucent shaded ribs from brim to apex creating the conical fill silhouette.
		int ribColor = Theme.withAlpha(baseRgb, alphaBase * 0.42f);
		int highlightRgb = Theme.mix(apexRgb, Theme.accentStart(), 0.35f);
		for (int i = 0; i < segs; i++) {
			if (!rimOk[i]) {
				continue;
			}
			float shade = 0.68f + 0.32f * (float) Math.cos((i / (double) segs) * Math.PI * 2.0 + spinOffset);
			int segCol = Theme.withAlpha(Theme.mix(baseRgb, highlightRgb, shade * 0.5f), alphaBase * (0.34f + 0.22f * shade));
			drawSegment(g, rimX[i], rimY[i], apex[0], apex[1], Math.max(2.2f, 22f / Math.max(1f, apex[2])), segCol);
		}

		// Crisp outer brim ring.
		float brimThick = Math.max(1.2f, 7.5f / Math.max(1f, apex[2]));
		for (int i = 0; i < segs; i++) {
			if (!rimOk[i] || !rimOk[i + 1]) {
				continue;
			}
			drawSegment(g, rimX[i], rimY[i], rimX[i + 1], rimY[i + 1], brimThick, Theme.withAlpha(apexRgb, Math.min(1f, alphaBase * 1.15f)));
		}

		// Subtle glowing apex tip dot.
		float tipR = Math.max(1.4f, 6.5f / Math.max(1f, apex[2]));
		SdfRenderer.circle(g, apex[0], apex[1], tipR, Theme.withAlpha(apexRgb, Math.min(1f, alphaBase * 1.1f)));
		if (segs >= 16) {
			for (int i = 0; i < segs; i += 2) {
				if (!rimOk[i]) continue;
				float mx = (rimX[i] + apex[0]) * 0.5f;
				float my = (rimY[i] + apex[1]) * 0.5f;
				drawSegment(g, rimX[i], rimY[i], mx, my, Math.max(1.8f, 16f / Math.max(1f, apex[2])), ribColor);
			}
		}
	}

	private static void drawSegment(GuiGraphics g, float x1, float y1, float x2, float y2, float thickness, int argb) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		float len = (float) Math.hypot(dx, dy);
		if (len < 0.35f || len > 420f) {
			return;
		}
		float cx = (x1 + x2) * 0.5f;
		float cy = (y1 + y2) * 0.5f;
		float angle = (float) Math.atan2(dy, dx);
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(angle);
		SdfRenderer.rect(g, -len * 0.5f, -thickness * 0.5f, len, thickness, thickness * 0.5f, argb);
		g.pose().popMatrix();
	}
}
