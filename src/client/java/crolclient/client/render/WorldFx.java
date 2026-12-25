package crolclient.client.render;

import crolclient.client.hud.HudManager;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.impl.render.AspectRatioModule;
import crolclient.client.modules.impl.cosmetics.CosmeticsCatalogModule;
import crolclient.client.modules.impl.cosmetics.CustomCapeModule;
import crolclient.client.modules.impl.cosmetics.GraffitiModule;
import crolclient.client.modules.impl.cosmetics.PetModule;
import crolclient.client.modules.impl.cosmetics.WingsModule;
import crolclient.client.modules.impl.render.AuraModule;
import crolclient.client.modules.impl.render.BlockOutlineModule;
import crolclient.client.modules.impl.render.ChinaHatModule;
import crolclient.client.modules.impl.hud.HPAlertModule;
import crolclient.client.modules.impl.render.CrosshairModule;
import crolclient.client.modules.impl.render.TNTTimerModule;
import crolclient.client.modules.impl.world.AmbientParticlesModule;
import crolclient.client.modules.impl.world.WaypointsModule;
import crolclient.client.modules.impl.render.HitColorModule;
import crolclient.client.modules.impl.render.HitParticlesModule;
import crolclient.client.modules.impl.render.JumpCircleModule;
import crolclient.client.modules.impl.render.KillEffectModule;
import crolclient.client.modules.impl.render.TargetESPModule;
import crolclient.client.modules.impl.render.TotemEffectModule;
import crolclient.client.modules.impl.render.TrailsModule;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Screen-space world visuals (projected with the camera) drawn in the HUD layer: jump circles,
 * trails, target ESP, hit particles, kill effects, totems and aspect-ratio bars. This avoids
 * raw 3D line rendering (no LineWidth vertex elements) and restores no GL state.
 */
public final class WorldFx {
	public static final class Particle {
		public double x;
		public double y;
		public double z;
		public double vx;
		public double vy;
		public double vz;
		public float life;
		public float maxLife;
		public Identifier texture;
		public float size;
		public float rot;
		public float vrot;
		public float gravity;
		public int color;

		Particle(double x, double y, double z, double vx, double vy, double vz, float life, Identifier texture, float size, int color) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.vx = vx;
			this.vy = vy;
			this.vz = vz;
			this.life = life;
			this.maxLife = life;
			this.texture = texture;
			this.size = size;
			this.color = color;
			this.rot = FX_RANDOM.nextFloat() * 360f;
			this.vrot = (FX_RANDOM.nextFloat() - 0.5f) * 240f;
		}
	}

	public static final class Ring {
		public final double x;
		public final double y;
		public final double z;
		public float life;
		public final float maxLife;
		public final float startSize;
		public final float endSize;
		public final Identifier texture;
		public final int color;

		Ring(double x, double y, double z, float life, float startSize, float endSize, Identifier texture, int color) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.life = life;
			this.maxLife = life;
			this.startSize = startSize;
			this.endSize = endSize;
			this.texture = texture;
			this.color = color;
		}
	}

	private static final Random FX_RANDOM = new Random();
	private static final List<Particle> PARTICLES = new ArrayList<>();
	private static final List<Ring> RINGS = new ArrayList<>();
	private static final Deque<double[]> TRAIL = new ArrayDeque<>();
	private static float hitFlash;
	private static float totemLife;
	private static float totemMax = 0.9f;
	private static int totemColor = 0xFFE08A;
	private static final int MAX_TRAIL = 48;

	private WorldFx() {
	}

	public static void spawnJumpRing(double x, double y, double z) {
		RINGS.add(new Ring(x, y + 0.06, z, 0.6f, 0.6f, 2.6f, Ids.id("textures/particles/circle.png"), Theme.accent(0.4f)));
	}

	public static void spawnRing(double x, double y, double z, float life, float startSize, float endSize, Identifier texture, int rgb) {
		RINGS.add(new Ring(x, y, z, life, startSize, endSize, texture, rgb));
	}

	public static void burst(double x, double y, double z, int count, Identifier texture, float size, double speed, int rgb) {
		for (int i = 0; i < count; i++) {
			double a = FX_RANDOM.nextDouble() * Math.PI * 2.0;
			double up = 0.35 + FX_RANDOM.nextDouble() * 0.9;
			double sp = speed * (0.35 + FX_RANDOM.nextDouble() * 0.75);
			Particle p = new Particle(x, y, z, Math.cos(a) * sp, up * speed, Math.sin(a) * sp, 0.55f + FX_RANDOM.nextFloat() * 0.5f, texture, size * (0.7f + FX_RANDOM.nextFloat() * 0.6f), rgb);
			p.gravity = 2.4f;
			PARTICLES.add(p);
		}
		while (PARTICLES.size() > 180) {
			PARTICLES.remove(0);
		}
	}

	public static void addTrail(double x, double y, double z) {
		TRAIL.addFirst(new double[]{x, y, z});
		while (TRAIL.size() > MAX_TRAIL) {
			TRAIL.removeLast();
		}
	}

	public static void clearTrail() {
		TRAIL.clear();
	}

	public static void hitFlash() {
		hitFlash = 1f;
	}

	public static void totemPop(double x, double y, double z) {
		totemLife = totemMax;
		spawnRing(x, y, z, 0.8f, 0.5f, 3.4f, Ids.id("textures/particles/star.png"), 0xFFE08A);
		burst(x, y + 0.6, z, 18, Ids.id("textures/particles/star.png"), 0.32f, 1.4, 0xFFE08A);
	}

	public static int particleCount() {
		return PARTICLES.size();
	}

	public static void clear() {
		PARTICLES.clear();
		RINGS.clear();
		TRAIL.clear();
		hitFlash = 0f;
		totemLife = 0f;
	}

	/** Project a world point to GUI coordinates. Returns {x, y, depth} or null when behind the camera. */
	public static float[] project(double wx, double wy, double wz) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gameRenderer == null || mc.player == null) {
			return null;
		}
		try {
			Camera cam = mc.gameRenderer.getMainCamera();
			if (cam == null || !cam.isInitialized()) {
				return null;
			}
			Vec3 pos = cam.position();
			double dx = wx - pos.x;
			double dy = wy - pos.y;
			double dz = wz - pos.z;
			double yaw = Math.toRadians(cam.yRot());
			double pitch = Math.toRadians(cam.xRot());
			double cy = Math.cos(yaw);
			double sy = Math.sin(yaw);
			double cp = Math.cos(pitch);
			double sp = Math.sin(pitch);
			double viewX = dx * cy + dz * sy;
			double viewZ = -dx * sy * cp - dy * sp + dz * cy * cp;
			double viewY = dx * sy * sp - dy * cp - dz * cy * sp;
			if (viewZ <= 0.06) {
				return null;
			}
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			float fov = 70f;
			try {
				fov = mc.options.fov().get().floatValue();
			} catch (Throwable ignored) {
			}
			fov /= ZoomModuleAccess.zoomDivisor();
			double tanHalf = Math.tan(Math.toRadians(fov) * 0.5);
			double aspect = sw / (double) Math.max(1, sh);
			double ndcX = viewX / (viewZ * tanHalf * aspect);
			double ndcY = viewY / (viewZ * tanHalf);
			float sx = (float) ((ndcX * 0.5 + 0.5) * sw);
			float syy = (float) ((-ndcY * 0.5 + 0.5) * sh);
			return new float[]{sx, syy, (float) viewZ};
		} catch (Throwable ignored) {
			return null;
		}
	}

	/** Small indirection so WorldFx does not depend on the Zoom module class directly. */
	public static final class ZoomModuleAccess {
		private ZoomModuleAccess() {
		}

		public static float zoomDivisor() {
			crolclient.client.modules.impl.render.ZoomModule z = ModuleManager.get(crolclient.client.modules.impl.render.ZoomModule.class);
			return z == null || !z.enabled ? 1f : z.currentZoom();
		}
	}

	public static void render(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (g == null || mc == null || mc.player == null || mc.level == null) {
			return;
		}
		int sw = g.guiWidth();
		int sh = g.guiHeight();

		// Aspect ratio letterbox (SDF bars)
		AspectRatioModule aspect = ModuleManager.get(AspectRatioModule.class);
		if (aspect != null && aspect.enabled) {
			aspect.renderBars(g, sw, sh);
		}

		// ---- rings (jump circle / totem / generic) ----
		for (Iterator<Ring> it = RINGS.iterator(); it.hasNext(); ) {
			Ring r = it.next();
			r.life -= dt;
			if (r.life <= 0f) {
				it.remove();
				continue;
			}
			float[] p = project(r.x, r.y, r.z);
			if (p == null || p[2] > 48f) {
				continue;
			}
			float t = 1f - r.life / r.maxLife;
			float size = Easing.lerp(r.startSize, r.endSize, Easing.easeOutCubic(t));
			float px = size * 42f / Math.max(1f, p[2]);
			float a = (1f - t) * (1f - t);
			Draw.image(g, r.texture, p[0] - px * 0.5f, p[1] - px * 0.5f, px, px, 0f, Theme.withAlpha(r.color, a));
		}

		// ---- trails ----
		TrailsModule trails = ModuleManager.get(TrailsModule.class);
		if (trails != null && trails.enabled) {
			renderTrail(g, trails);
		} else {
			TRAIL.clear();
		}

		// ---- target ESP ----
		TargetESPModule esp = ModuleManager.get(TargetESPModule.class);
		if (esp != null && esp.enabled) {
			esp.renderWorld(g, dt);
		}

		// ---- particles ----
		for (Iterator<Particle> it = PARTICLES.iterator(); it.hasNext(); ) {
			Particle p = it.next();
			p.life -= dt;
			if (p.life <= 0f) {
				it.remove();
				continue;
			}
			p.x += p.vx * dt;
			p.y += p.vy * dt;
			p.z += p.vz * dt;
			p.vy -= p.gravity * dt;
			p.vx *= (1f - dt * 1.6f);
			p.vz *= (1f - dt * 1.6f);
			p.rot += p.vrot * dt;
			float[] proj = project(p.x, p.y, p.z);
			if (proj == null || proj[2] > 64f) {
				continue;
			}
			float k = p.life / p.maxLife;
			float px = p.size * 60f / Math.max(1f, proj[2]);
			px = Math.min(px, 96f);
			float size = px * (0.45f + 0.55f * k);
			float a = Easing.clamp01(k * 1.4f);
			drawRotatedImage(g, p.texture, proj[0], proj[1], size, p.rot, Theme.withAlpha(p.color, a));
		}

		// ---- totem global pulse ----
		if (totemLife > 0f) {
			totemLife -= dt;
		}

		// ---- hit color flash (soft vignette, SDF gradients) ----
		HitColorModule hitColor = ModuleManager.get(HitColorModule.class);
		if (hitColor != null && hitColor.enabled && hitFlash > 0.01f) {
			hitColor.renderFlash(g, sw, sh, hitFlash);
		}
		if (hitFlash > 0f) {
			hitFlash = Math.max(0f, hitFlash - dt * 4.2f * Theme.animSpeed);
		}

		// ---- flying head particles (HitParticles) ----
		HitParticlesModule hpWorld = ModuleManager.get(HitParticlesModule.class);
		if (hpWorld != null && hpWorld.enabled) {
			hpWorld.renderWorld(g, dt);
		}

		// ---- ChinaHat (conical translucent hat) ----
		ChinaHatModule chinaHat = ModuleManager.get(ChinaHatModule.class);
		if (chinaHat != null && chinaHat.enabled) {
			chinaHat.renderWorld(g, dt);
		}

		// ---- Aura (orbiting cosmetic dots) ----
		AuraModule aura = ModuleManager.get(AuraModule.class);
		if (aura != null && aura.enabled) {
			aura.renderWorld(g, dt);
		}

		// ---- Wings (cosmetic wings) ----
		WingsModule wings = ModuleManager.get(WingsModule.class);
		if (wings != null && wings.enabled) {
			wings.renderWorld(g, dt);
		}

		// ---- Pet (floating companion orb) ----
		PetModule pet = ModuleManager.get(PetModule.class);
		if (pet != null && pet.enabled) {
			pet.renderWorld(g, dt);
		}

		// ---- CustomCape (17 capes) ----
		CustomCapeModule cape = ModuleManager.get(CustomCapeModule.class);
		if (cape != null && cape.enabled) {
			cape.renderWorld(g, dt);
		}

		// ---- CosmeticsPack (49 hats/wings/bodywear/pets) ----
		CosmeticsCatalogModule cat = ModuleManager.get(CosmeticsCatalogModule.class);
		if (cat != null && cat.enabled) {
			cat.renderWorld(g, dt);
		}

		// ---- Graffiti (12 block art stamps) ----
		GraffitiModule graf = ModuleManager.get(GraffitiModule.class);
		if (graf != null && graf.enabled) {
			graf.renderWorld(g, dt);
		}

		// ---- BlockOutline (projected wireframe) ----
		BlockOutlineModule blockOut = ModuleManager.get(BlockOutlineModule.class);
		if (blockOut != null && blockOut.enabled) {
			blockOut.renderWorld(g, dt);
		}

		// ---- AmbientParticles (floating world atmosphere) ----
		AmbientParticlesModule ambP = ModuleManager.get(AmbientParticlesModule.class);
		if (ambP != null && ambP.enabled) {
			ambP.renderWorld(g, dt);
		}

		// ---- Waypoints (in-world distance markers) ----
		WaypointsModule wp = ModuleManager.get(WaypointsModule.class);
		if (wp != null && wp.enabled) {
			wp.renderWorld(g, dt);
		}

		// ---- Crosshair (custom minimal screen-center crosshair) ----
		CrosshairModule ch = ModuleManager.get(CrosshairModule.class);
		if (ch != null && ch.enabled) {
			ch.render(g, sw, sh, dt);
		}

		// ---- TNTTimer (projected fuse countdown) ----
		TNTTimerModule tnt = ModuleManager.get(TNTTimerModule.class);
		if (tnt != null && tnt.enabled) {
			tnt.renderWorld(g, dt);
		}

		// ---- HPAlert (low health screen-edge pulse) ----
		HPAlertModule hpAlert = ModuleManager.get(HPAlertModule.class);
		if (hpAlert != null && hpAlert.enabled) {
			hpAlert.renderOverlay(g, sw, sh);
		}

		// ---- fake player hologram ----
		crolclient.client.modules.impl.render.FakePlayerModule fake = ModuleManager.get(crolclient.client.modules.impl.render.FakePlayerModule.class);
		if (fake != null && fake.enabled) {
			fake.renderWorld(g, dt);
		}

		// cleanup unused module hooks
		JumpCircleModule jump = ModuleManager.get(JumpCircleModule.class);
		KillEffectModule kill = ModuleManager.get(KillEffectModule.class);
		TotemEffectModule totem = ModuleManager.get(TotemEffectModule.class);
		HitParticlesModule hp = ModuleManager.get(HitParticlesModule.class);
		if ((jump == null || !jump.enabled) && (kill == null || !kill.enabled) && (totem == null || !totem.enabled) && (hp == null || !hp.enabled)) {
			if (PARTICLES.size() > 512) {
				PARTICLES.clear();
			}
		}
	}

	private static void renderTrail(GuiGraphics g, TrailsModule trails) {
		List<float[]> pts = new ArrayList<>();
		List<double[]> raw = new ArrayList<>(TRAIL);
		for (double[] p : raw) {
			float[] pr = project(p[0], p[1] + 0.05, p[2]);
			if (pr != null && pr[2] < 40f) {
				pts.add(pr);
			}
		}
		if (pts.size() < 2) {
			return;
		}
		String mode = trails.mode.get();
		int rgb = trails.colorRgb();
		if (mode.equals("Particles")) {
			Identifier tex = Ids.id("textures/particles/firefly.png");
			for (int i = 0; i < raw.size(); i += 3) {
				float[] pr = project(raw.get(i)[0], raw.get(i)[1] + 0.2, raw.get(i)[2]);
				if (pr == null || pr[2] > 40f) {
					continue;
				}
				float k = 1f - i / (float) raw.size();
				float size = 14f * k * 40f / Math.max(1f, pr[2]);
				Draw.image(g, tex, pr[0] - size * 0.5f, pr[1] - size * 0.5f, size, size, 0f, Theme.withAlpha(rgb, k * 0.8f));
			}
			return;
		}
		for (int i = 0; i < pts.size() - 1; i++) {
			float[] a = pts.get(i);
			float[] b = pts.get(i + 1);
			float k = 1f - i / (float) pts.size();
			float dx = b[0] - a[0];
			float dy = b[1] - a[1];
			float len = (float) Math.hypot(dx, dy);
			if (len < 0.4f || len > 260f) {
				continue;
			}
			float thickness = (mode.equals("Ribbon") ? 14f : 6f) * k * 40f / Math.max(1f, a[2]);
			thickness = Math.min(thickness, 46f * k + 1f);
			float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
			g.pose().pushMatrix();
			g.pose().translate(a[0], a[1]);
			g.pose().rotate((float) Math.toRadians(angle));
			Draw.fill(g, -len * 0.5f, -thickness * 0.5f, len, thickness, thickness * 0.5f, Theme.withAlpha(rgb, k * (mode.equals("Ribbon") ? 0.4f : 0.8f)));
			g.pose().popMatrix();
		}
	}

	public static void drawRotatedImage(GuiGraphics g, Identifier texture, float cx, float cy, float size, float rotationDeg, int argb) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) Math.toRadians(rotationDeg));
		Draw.image(g, texture, -size * 0.5f, -size * 0.5f, size, size, 0f, argb);
		g.pose().popMatrix();
	}
}
