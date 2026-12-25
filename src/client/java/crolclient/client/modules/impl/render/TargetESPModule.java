package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.CombatState;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/**
 * TargetESP: upgraded 3D-projected and textured target indicators (MobileGlues-safe).
 * Includes 4 true 3D modes (3D Circle, 3D Helix, 3D Box, 3D Ghosts) plus textured reticles.
 */
public final class TargetESPModule extends Module {
	public final ModeSetting style = add(new ModeSetting(
		"Style", "3D Circle",
		"3D Circle", "3D Helix", "3D Box", "3D Ghosts", "Target Pro", "Capture", "Ring", "Orbit"
	));
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0x34D399), () -> !useTheme.get());
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.1, 0.4, 2.5, 0.05));
	public final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.6, 1.6, 0.05));
	public final BooleanSetting hitPulse = add(new BooleanSetting("Hit Pulse", true));

	private static final Identifier TEX_TARGET = Ids.id("textures/targetesp/target.png");
	private static final Identifier TEX_TARGET_PRO = Ids.id("textures/targetesp/targetpro.png");
	private static final Identifier TEX_CAPTURE = Ids.id("textures/targetesp/capture2.png");
	private static final Identifier TEX_GLOW = Ids.id("textures/particles/firefly.png");
	private static final Identifier TEX_STAR = Ids.id("textures/particles/star.png");

	private static final int[][] BOX_EDGES = {
		{0, 1}, {1, 2}, {2, 3}, {3, 0},
		{4, 5}, {5, 6}, {6, 7}, {7, 4},
		{0, 4}, {1, 5}, {2, 6}, {3, 7}
	};

	private final float[] ringX = new float[29];
	private final float[] ringY = new float[29];
	private final boolean[] ringOk = new boolean[29];
	private final float[][] boxPts = new float[8][];

	public TargetESPModule() {
		super("TargetESP", "3D and textured visuals around your target", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public void renderWorld(GuiGraphics g, float dt) {
		LivingEntity target = CombatState.target();
		if (!enabled || target == null || g == null) {
			return;
		}
		float time = (System.nanoTime() % 100_000_000_000L) * 1.0e-9f * speed.getFloat();
		float sz = size.getFloat();
		int baseRgb = useTheme.get() ? Theme.accentEnd() : color.getRgb();
		float hurt = (hitPulse.get() && target.hurtTime > 0) ? Math.min(1f, target.hurtTime / 10.0f) : 0f;
		int mainRgb = hurt > 0.01f ? Theme.mix(baseRgb, 0xFF4D6D, hurt * 0.75f) : baseRgb;
		int altRgb = Theme.mix(mainRgb, Theme.accentStart(), 0.45f);

		double tx = target.getX();
		double ty = target.getY();
		double tz = target.getZ();
		AABB bb = target.getBoundingBox();
		double h = bb.getYsize();
		double r = Math.max(0.55, bb.getXsize() * 0.78) * sz;

		String mode = style.get();
		switch (mode) {
			case "3D Circle" -> render3DCircle(g, tx, ty, tz, h, r, time, mainRgb, altRgb);
			case "3D Helix" -> render3DHelix(g, tx, ty, tz, h, r, time, mainRgb, altRgb);
			case "3D Box" -> render3DBox(g, bb, time, mainRgb, altRgb, hurt);
			case "3D Ghosts" -> render3DGhosts(g, tx, ty, tz, h, r, time, mainRgb, altRgb);
			case "Target Pro" -> renderTextured(g, tx, ty + h * 0.55, tz, TEX_TARGET_PRO, sz * (1f + hurt * 0.22f), time * 65f, mainRgb);
			case "Capture" -> renderTextured(g, tx, ty + h * 0.55, tz, TEX_CAPTURE, sz * (1.05f + hurt * 0.2f), -time * 55f, mainRgb);
			case "Orbit" -> renderOrbit(g, tx, ty + h * 0.55, tz, sz, time, mainRgb, altRgb);
			default -> renderRing(g, tx, ty + h * 0.55, tz, sz, time, mainRgb, altRgb, hurt);
		}
	}

	private void render3DCircle(GuiGraphics g, double tx, double ty, double tz, double h, double r, float t, int mainRgb, int altRgb) {
		int segs = 28;
		float waveY = (float) ((Math.sin(t * 2.1) * 0.5 + 0.5) * h);
		float prevY = (float) ((Math.sin((t - 0.14) * 2.1) * 0.5 + 0.5) * h);

		// Main glowing 3D ring
		for (int i = 0; i <= segs; i++) {
			double a = (i / (double) segs) * Math.PI * 2.0 + t * 1.4;
			float[] pr = WorldFx.project(tx + Math.cos(a) * r, ty + waveY, tz + Math.sin(a) * r);
			if (pr != null && pr[2] <= 48f) {
				ringX[i] = pr[0];
				ringY[i] = pr[1];
				ringOk[i] = true;
			} else {
				ringOk[i] = false;
			}
		}
		for (int i = 0; i < segs; i++) {
			if (!ringOk[i] || !ringOk[i + 1]) continue;
			float grad = 0.5f + 0.5f * (float) Math.sin((i / (double) segs) * Math.PI * 2.0 + t * 3.0);
			int col = Theme.withAlpha(Theme.mix(mainRgb, altRgb, grad), 0.92f);
			drawSeg(g, ringX[i], ringY[i], ringX[i + 1], ringY[i + 1], 2.2f, col);
		}

		// Secondary soft trailing ring
		for (int i = 0; i <= segs; i++) {
			double a = (i / (double) segs) * Math.PI * 2.0 + t * 1.4;
			float[] pr = WorldFx.project(tx + Math.cos(a) * r * 1.02, ty + prevY, tz + Math.sin(a) * r * 1.02);
			if (pr != null && pr[2] <= 48f) {
				ringX[i] = pr[0];
				ringY[i] = pr[1];
				ringOk[i] = true;
			} else {
				ringOk[i] = false;
			}
		}
		for (int i = 0; i < segs; i++) {
			if (!ringOk[i] || !ringOk[i + 1]) continue;
			drawSeg(g, ringX[i], ringY[i], ringX[i + 1], ringY[i + 1], 3.4f, Theme.withAlpha(mainRgb, 0.28f));
		}
	}

	private void render3DHelix(GuiGraphics g, double tx, double ty, double tz, double h, double r, float t, int mainRgb, int altRgb) {
		int points = 20;
		for (int strand = 0; strand < 2; strand++) {
			double offset = strand * Math.PI;
			int colBase = strand == 0 ? mainRgb : altRgb;
			for (int i = 0; i < points; i++) {
				double frac = i / (double) (points - 1);
				double a = frac * Math.PI * 2.6 + t * 2.4 + offset;
				double py = ty + frac * h;
				float[] pr = WorldFx.project(tx + Math.cos(a) * r, py, tz + Math.sin(a) * r);
				if (pr == null || pr[2] > 48f) continue;
				float dotSz = Math.max(5f, Math.min(24f, 34f / Math.max(1f, pr[2])));
				float alpha = 0.45f + 0.5f * (float) Math.sin(frac * Math.PI);
				Draw.image(g, TEX_GLOW, pr[0] - dotSz * 0.5f, pr[1] - dotSz * 0.5f, dotSz, dotSz, 0f, Theme.withAlpha(colBase, alpha * 0.85f));
				SdfRenderer.circle(g, pr[0], pr[1], Math.max(1.0f, dotSz * 0.14f), Theme.withAlpha(0xFFFFFF, alpha * 0.9f));
			}
		}
	}

	private void render3DBox(GuiGraphics g, AABB bb, float t, int mainRgb, int altRgb, float hurt) {
		double pad = 0.04 + Math.sin(t * 2.6) * 0.025 + hurt * 0.06;
		double x0 = bb.minX - pad, y0 = bb.minY - pad * 0.5, z0 = bb.minZ - pad;
		double x1 = bb.maxX + pad, y1 = bb.maxY + pad * 0.5, z1 = bb.maxZ + pad;

		boxPts[0] = WorldFx.project(x0, y0, z0);
		boxPts[1] = WorldFx.project(x1, y0, z0);
		boxPts[2] = WorldFx.project(x1, y0, z1);
		boxPts[3] = WorldFx.project(x0, y0, z1);
		boxPts[4] = WorldFx.project(x0, y1, z0);
		boxPts[5] = WorldFx.project(x1, y1, z0);
		boxPts[6] = WorldFx.project(x1, y1, z1);
		boxPts[7] = WorldFx.project(x0, y1, z1);

		for (int i = 0; i < BOX_EDGES.length; i++) {
			float[] a = boxPts[BOX_EDGES[i][0]];
			float[] b = boxPts[BOX_EDGES[i][1]];
			if (a == null || b == null || a[2] > 48f || b[2] > 48f) continue;
			int col = Theme.withAlpha(Theme.mix(mainRgb, altRgb, i / 12.0f), 0.90f);
			drawSeg(g, a[0], a[1], b[0], b[1], 1.8f, col);
		}
		for (int i = 0; i < 8; i++) {
			float[] p = boxPts[i];
			if (p == null || p[2] > 48f) continue;
			SdfRenderer.circle(g, p[0], p[1], 2.2f, Theme.withAlpha(0xFFFFFF, 0.9f));
		}
	}

	private void render3DGhosts(GuiGraphics g, double tx, double ty, double tz, double h, double r, float t, int mainRgb, int altRgb) {
		int ghosts = 3;
		int tail = 8;
		for (int gi = 0; gi < ghosts; gi++) {
			double gOff = gi * (Math.PI * 2.0 / ghosts);
			int gRgb = gi % 2 == 0 ? mainRgb : altRgb;
			for (int ti = tail - 1; ti >= 0; ti--) {
				float dtBack = ti * 0.09f;
				double a = (t - dtBack) * 2.2 + gOff;
				double wave = Math.sin((t - dtBack) * 3.0 + gi * 2.1) * 0.35;
				double py = ty + h * 0.52 + wave * h * 0.55;
				float[] pr = WorldFx.project(tx + Math.cos(a) * r, py, tz + Math.sin(a) * r);
				if (pr == null || pr[2] > 48f) continue;
				float k = 1f - ti / (float) tail;
				float sz = Math.max(6f, Math.min(34f, (56f * (0.35f + 0.65f * k)) / Math.max(1f, pr[2])));
				Draw.image(g, TEX_GLOW, pr[0] - sz * 0.5f, pr[1] - sz * 0.5f, sz, sz, 0f, Theme.withAlpha(gRgb, k * 0.78f));
				if (ti == 0) {
					SdfRenderer.circle(g, pr[0], pr[1], Math.max(1.8f, sz * 0.16f), Theme.withAlpha(0xFFFFFF, 0.95f));
				}
			}
		}
	}

	private static void renderTextured(GuiGraphics g, double tx, double ty, double tz, Identifier tex, float szMul, float rotDeg, int rgb) {
		float[] p = WorldFx.project(tx, ty, tz);
		if (p == null || p[2] > 42f) return;
		float px = Math.max(24f, Math.min(180f, (190f * szMul) / Math.max(0.8f, p[2])));
		WorldFx.drawRotatedImage(g, tex, p[0], p[1], px, rotDeg, Theme.withAlpha(rgb, 0.94f));
	}

	private static void renderOrbit(GuiGraphics g, double tx, double ty, double tz, float szMul, float t, int mainRgb, int altRgb) {
		float[] p = WorldFx.project(tx, ty, tz);
		if (p == null || p[2] > 42f) return;
		float radius = Math.min(110f, (42f * szMul) / Math.max(0.6f, p[2]));
		for (int i = 0; i < 4; i++) {
			double a = t * 2.0 + i * (Math.PI * 0.5);
			float ox = p[0] + (float) Math.cos(a) * radius;
			float oy = p[1] + (float) Math.sin(a) * radius * 0.5f;
			float starSz = 14f + 4f * (float) Math.sin(t * 4.0 + i);
			WorldFx.drawRotatedImage(g, TEX_STAR, ox, oy, starSz, t * 110f + i * 35f, Theme.withAlpha(i % 2 == 0 ? mainRgb : altRgb, 0.95f));
		}
		Draw.ring(g, p[0], p[1], radius * 0.85f, 1.3f, Theme.withAlpha(altRgb, 0.45f));
	}

	private static void renderRing(GuiGraphics g, double tx, double ty, double tz, float szMul, float t, int mainRgb, int altRgb, float hurt) {
		float[] p = WorldFx.project(tx, ty, tz);
		if (p == null || p[2] > 42f) return;
		float radius = Math.min(120f, (46f * szMul) / Math.max(0.6f, p[2]));
		WorldFx.drawRotatedImage(g, TEX_TARGET, p[0], p[1], radius * (2.0f + hurt * 0.3f), t * 65f, Theme.withAlpha(mainRgb, 0.85f));
		Draw.ring(g, p[0], p[1], radius, 1.5f, Theme.withAlpha(altRgb, 0.65f + 0.3f * (float) Math.sin(t * 3.0)));
		float pulse = Easing.easeOutCubic((float) ((Math.sin(t * 2.2) + 1.0) * 0.5));
		Draw.ring(g, p[0], p[1], radius * (0.8f + 0.25f * pulse), 0.9f, Theme.withAlpha(altRgb, 0.28f * (1f - pulse)));
	}

	private static void drawSeg(GuiGraphics g, float x1, float y1, float x2, float y2, float th, int argb) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		float len = (float) Math.hypot(dx, dy);
		if (len < 0.35f || len > 520f) return;
		g.pose().pushMatrix();
		g.pose().translate((x1 + x2) * 0.5f, (y1 + y2) * 0.5f);
		g.pose().rotate((float) Math.atan2(dy, dx));
		SdfRenderer.rect(g, -len * 0.5f, -th * 0.5f, len, th, th * 0.5f, argb);
		g.pose().popMatrix();
	}
}
