package crolclient.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import crolclient.client.media.LyricsManager;
import crolclient.client.modules.cosmetics.Halo;
import crolclient.client.modules.media.SkyLyricsModule;
import crolclient.client.modules.render.ChinaHat;
import crolclient.client.modules.render.HitboxVisualizer;
import crolclient.client.modules.render.Predictions;
import crolclient.client.modules.render.ProjectileWarning;
import crolclient.client.modules.render.SpeedLines;
import crolclient.client.modules.world.BlockOutline;
import crolclient.client.modules.world.Fireflies;
import crolclient.client.modules.world.Snowfall;
import crolclient.client.render.CrolDraw;
import crolclient.client.theme.ThemeManager;
import crolclient.client.waypoints.WaypointManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Объёмная 3D-геометрия (только QUADS, только render thread).
 * Все координаты камеро-относительные: камера находится в (0,0,0) базовой матрицы.
 */
final class WorldRender3D_polish {
	private WorldRender3D_polish() {
	}

	private static final float TAU = (float) (Math.PI * 2.0);

	// Базис камеры, обновляется перед каждым билбордом
	private static final Vector3f R = new Vector3f();
	private static final Vector3f U = new Vector3f();

	private static void basis(Camera cam) {
		R.set(1f, 0f, 0f).rotate(cam.rotation());
		U.set(0f, 1f, 0f).rotate(cam.rotation());
	}

	private static VertexConsumer faces(MultiBufferSource.BufferSource b) {
		return b.getBuffer(CrolRenderTypes.FACES);
	}

	private static VertexConsumer glow(MultiBufferSource.BufferSource b) {
		return b.getBuffer(CrolRenderTypes.GLOW);
	}

	// ───────────────────────── Примитивы ─────────────────────────

	private static void quad(VertexConsumer vc, Matrix4f m,
			float x0, float y0, float z0, int c0, float x1, float y1, float z1, int c1,
			float x2, float y2, float z2, int c2, float x3, float y3, float z3, int c3) {
		vc.addVertex(m, x0, y0, z0).setColor(c0);
		vc.addVertex(m, x1, y1, z1).setColor(c1);
		vc.addVertex(m, x2, y2, z2).setColor(c2);
		vc.addVertex(m, x3, y3, z3).setColor(c3);
	}

	private static int argb(int rgb, float a) {
		return CrolDraw.withAlpha(rgb, a);
	}

	private static int mix(int a, int b, float t) {
		return CrolDraw.lerpColor(0xFF000000 | a, 0xFF000000 | b, t) & 0xFFFFFF;
	}

	private static int white(int rgb, float t) {
		return mix(rgb, 0xFFFFFF, t);
	}

	private static int dark(int rgb, float t) {
		return mix(rgb, 0x000000, t);
	}

	private static void box(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int c) {
		WorldRender3D.drawShadedBox(vc, m, x0, y0, z0, x1, y1, z1, c, c, c);
	}

	/** Мягкий диск лицом к камере: яркий центр, прозрачный край. */
	private static void disc(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, int in, int out, int segs) {
		float step = TAU / segs;
		for (int i = 0; i < segs; i += 2) {
			float a0 = i * step, a1 = a0 + step, a2 = a1 + step;
			float c0 = Mth.cos(a0) * r, s0 = Mth.sin(a0) * r;
			float c1 = Mth.cos(a1) * r, s1 = Mth.sin(a1) * r;
			float c2 = Mth.cos(a2) * r, s2 = Mth.sin(a2) * r;
			quad(vc, m, x, y, z, in,
					x + R.x * c0 + U.x * s0, y + R.y * c0 + U.y * s0, z + R.z * c0 + U.z * s0, out,
					x + R.x * c1 + U.x * s1, y + R.y * c1 + U.y * s1, z + R.z * c1 + U.z * s1, out,
					x + R.x * c2 + U.x * s2, y + R.y * c2 + U.y * s2, z + R.z * c2 + U.z * s2, out);
		}
	}

	/** Вертикальный октаэдр-кристалл с простым светом по граням. */
	private static void crystal(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, float h,
			float spin, int rgb, float a) {
		for (int i = 0; i < 4; i++) {
			float a0 = spin + i * Mth.HALF_PI, a1 = a0 + Mth.HALF_PI;
			float x0 = x + Mth.cos(a0) * r, z0 = z + Mth.sin(a0) * r;
			float x1 = x + Mth.cos(a1) * r, z1 = z + Mth.sin(a1) * r;
			float k = 0.5f + 0.5f * Mth.sin(a0 + 0.8f);
			int top = argb(white(rgb, 0.15f + 0.55f * k), a);
			int bot = argb(dark(rgb, 0.55f - 0.35f * k), a);
			int mid = argb(mix(dark(rgb, 0.3f), white(rgb, 0.2f), k), a);
			quad(vc, m, x, y + h, z, top, x0, y, z0, mid, x1, y, z1, mid, x, y + h, z, top);
			quad(vc, m, x, y - h, z, bot, x1, y, z1, mid, x0, y, z0, mid, x, y - h, z, bot);
		}
	}

	/** Лента между двумя точками, развёрнутая к камере. */
	private static void ribbon(VertexConsumer vc, Matrix4f m,
			float x0, float y0, float z0, float w0, int c0,
			float x1, float y1, float z1, float w1, int c1) {
		float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
		float mx = (x0 + x1) * 0.5f, my = (y0 + y1) * 0.5f, mz = (z0 + z1) * 0.5f;
		float sx = dy * mz - dz * my, sy = dz * mx - dx * mz, sz = dx * my - dy * mx;
		float len = Mth.sqrt(sx * sx + sy * sy + sz * sz);
		if (len < 1.0e-6f) return;
		sx /= len;
		sy /= len;
		sz /= len;
		quad(vc, m, x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, c0,
				x0 + sx * w0, y0 + sy * w0, z0 + sz * w0, c0,
				x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, c1,
				x1 - sx * w1, y1 - sy * w1, z1 - sz * w1, c1);
	}

	/** Плоское кольцо в плоскости XZ с градиентом. */
	private static void annulus(VertexConsumer vc, Matrix4f m, float y, float r0, float r1, int segs, int c0, int c1) {
		for (int i = 0; i < segs; i++) {
			float a0 = TAU * i / segs, a1 = TAU * (i + 1) / segs;
			float cx0 = Mth.cos(a0), sz0 = Mth.sin(a0), cx1 = Mth.cos(a1), sz1 = Mth.sin(a1);
			quad(vc, m, cx0 * r0, y, sz0 * r0, c0, cx1 * r0, y, sz1 * r0, c0,
					cx1 * r1, y, sz1 * r1, c1, cx0 * r1, y, sz0 * r1, c1);
		}
	}

	/**
	 * Лофт-тор (дуга) в плоскости XZ: сечение из sides точек, сплюснутое по Y в flat раз.
	 * Свет запекается в цвет вершин по нормали.
	 */
	private static void torus(VertexConsumer vc, Matrix4f m, float radius, float tube, float flat,
			float from, float to, int segs, int sides, int rgbLow, int rgbHigh, float alpha, float shimmer) {
		for (int i = 0; i < segs; i++) {
			float a0 = from + (to - from) * i / segs, a1 = from + (to - from) * (i + 1) / segs;
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
			float g0 = (float) Math.pow(Math.max(0f, Mth.cos(a0 - shimmer)), 8);
			float g1 = (float) Math.pow(Math.max(0f, Mth.cos(a1 - shimmer)), 8);
			for (int k = 0; k < sides; k++) {
				float b0 = TAU * k / sides, b1 = TAU * (k + 1) / sides;
				float o0 = Mth.cos(b0) * tube, h0 = Mth.sin(b0) * tube * flat;
				float o1 = Mth.cos(b1) * tube, h1 = Mth.sin(b1) * tube * flat;
				float l0 = 0.5f + 0.5f * Mth.sin(b0), l1 = 0.5f + 0.5f * Mth.sin(b1);
				int p00 = argb(white(mix(rgbLow, rgbHigh, l0), g0 * 0.7f), alpha);
				int p10 = argb(white(mix(rgbLow, rgbHigh, l0), g1 * 0.7f), alpha);
				int p11 = argb(white(mix(rgbLow, rgbHigh, l1), g1 * 0.7f), alpha);
				int p01 = argb(white(mix(rgbLow, rgbHigh, l1), g0 * 0.7f), alpha);
				quad(vc, m,
						c0 * (radius + o0), h0, s0 * (radius + o0), p00,
						c1 * (radius + o0), h0, s1 * (radius + o0), p10,
						c1 * (radius + o1), h1, s1 * (radius + o1), p11,
						c0 * (radius + o1), h1, s0 * (radius + o1), p01);
			}
		}
	}

	/** 12 объёмных рёбер AABB; frac < 0.5 даёт только уголки. */
	private static void boxEdges(VertexConsumer vc, Matrix4f m,
			float x0, float y0, float z0, float x1, float y1, float z1, float t, float frac, int c) {
		float h = t * 0.5f;
		float lx = (x1 - x0) * Math.min(frac, 0.5f);
		float ly = (y1 - y0) * Math.min(frac, 0.5f);
		float lz = (z1 - z0) * Math.min(frac, 0.5f);
		boolean full = frac >= 0.5f;
		for (int i = 0; i < 4; i++) {
			float ya = (i & 1) == 0 ? y0 : y1, za = (i & 2) == 0 ? z0 : z1;
			float xa = (i & 1) == 0 ? x0 : x1, zb = (i & 2) == 0 ? z0 : z1;
			float xb = (i & 1) == 0 ? x0 : x1, yb = (i & 2) == 0 ? y0 : y1;
			// вдоль X, Y, Z
			if (full) {
				box(vc, m, x0 - h, ya - h, za - h, x1 + h, ya + h, za + h, c);
				box(vc, m, xa - h, y0 + h, zb - h, xa + h, y1 - h, zb + h, c);
				box(vc, m, xb - h, yb - h, z0 + h, xb + h, yb + h, z1 - h, c);
			} else {
				box(vc, m, x0 - h, ya - h, za - h, x0 + lx, ya + h, za + h, c);
				box(vc, m, x1 - lx, ya - h, za - h, x1 + h, ya + h, za + h, c);
				box(vc, m, xa - h, y0 + h, zb - h, xa + h, y0 + ly, zb + h, c);
				box(vc, m, xa - h, y1 - ly, zb - h, xa + h, y1 - h, zb + h, c);
				box(vc, m, xb - h, yb - h, z0 + h, xb + h, yb + h, z0 + lz, c);
				box(vc, m, xb - h, yb - h, z1 - lz, xb + h, yb + h, z1 - h, c);
			}
		}
	}

	private static void boxFill(VertexConsumer vc, Matrix4f m,
			float x0, float y0, float z0, float x1, float y1, float z1, int bottom, int top) {
		quad(vc, m, x0, y0, z0, bottom, x1, y0, z0, bottom, x1, y0, z1, bottom, x0, y0, z1, bottom);
		quad(vc, m, x0, y1, z0, top, x0, y1, z1, top, x1, y1, z1, top, x1, y1, z0, top);
		quad(vc, m, x0, y0, z0, bottom, x0, y1, z0, top, x1, y1, z0, top, x1, y0, z0, bottom);
		quad(vc, m, x0, y0, z1, bottom, x1, y0, z1, bottom, x1, y1, z1, top, x0, y1, z1, top);
		quad(vc, m, x0, y0, z0, bottom, x0, y0, z1, bottom, x0, y1, z1, top, x0, y1, z0, top);
		quad(vc, m, x1, y0, z0, bottom, x1, y1, z0, top, x1, y1, z1, top, x1, y0, z1, bottom);
	}

	// ───────────────────────── Predictions ─────────────────────────

	private static final int PATH_MAX = 128;
	private static final double[] PX = new double[PATH_MAX], PY = new double[PATH_MAX], PZ = new double[PATH_MAX];
	private static final List<Entity> CANDIDATES = new ArrayList<>(64);
	private static int pathLen;
	private static Entity pathHitEntity;
	private static Direction pathHitFace;

	static void renderPredictions(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Predictions mod, Minecraft mc, Camera cam, Vec3 camPos, float partial) {
		LocalPlayer p = mc.player;
		ItemStack stack = p.getMainHandItem();
		if (!isThrowable(stack)) stack = p.getOffhandItem();
		if (!isThrowable(stack)) return;
		Item item = stack.getItem();

		double speed = 1.5, gravity = 0.03;
		float pitchOffset = 0f;
		boolean arrowPhysics = false;
		if (item instanceof BowItem) {
			// натянутый лук показывает реальную силу, ненатянутый — полный заряд
			float power = p.isUsingItem() && p.getUseItem() == stack ? BowItem.getPowerForTime(p.getTicksUsingItem()) : 1f;
			speed = 3.0 * Math.max(0.1f, power);
			gravity = 0.05;
			arrowPhysics = true;
		} else if (item instanceof CrossbowItem) {
			speed = 3.15;
			gravity = 0.05;
			arrowPhysics = true;
		} else if (item instanceof TridentItem) {
			speed = 2.5;
			gravity = 0.05;
			arrowPhysics = true;
		} else if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
			speed = 0.5;
			gravity = 0.05;
			pitchOffset = -20f;
		}

		simulate(mc, p, speed, gravity, pitchOffset, arrowPhysics, partial);
		if (pathLen < 2) return;

		basis(cam);
		Matrix4f m = pose.last().pose();
		VertexConsumer g = glow(buffers);
		int base = mod.color.getRgb();
		int rgb = pathHitEntity != null ? mod.hitColor.getRgb() : base;
		float w = mod.width.getFloat();
		float time = (System.currentTimeMillis() % 100_000L) * 0.006f;

		for (int i = 0; i < pathLen - 1; i++) {
			float f0 = i / (float) (pathLen - 1), f1 = (i + 1) / (float) (pathLen - 1);
			// плавное появление у руки, затухание к концу и бегущая волна яркости
			float a0 = Math.min(1f, (i + 0.3f) / 4f) * (1f - 0.5f * f0) * (0.78f + 0.22f * Mth.sin(i * 0.7f - time));
			float a1 = Math.min(1f, (i + 1.3f) / 4f) * (1f - 0.5f * f1) * (0.78f + 0.22f * Mth.sin((i + 1) * 0.7f - time));
			float x0 = (float) (PX[i] - camPos.x), y0 = (float) (PY[i] - camPos.y), z0 = (float) (PZ[i] - camPos.z);
			float x1 = (float) (PX[i + 1] - camPos.x), y1 = (float) (PY[i + 1] - camPos.y), z1 = (float) (PZ[i + 1] - camPos.z);
			int c0 = mix(base, rgb, f0), c1 = mix(base, rgb, f1);
			ribbon(g, m, x0, y0, z0, w * 2.2f, argb(c0, a0 * 0.22f), x1, y1, z1, w * 2.2f, argb(c1, a1 * 0.22f));
			ribbon(g, m, x0, y0, z0, w * 0.55f, argb(white(c0, 0.45f), a0 * 0.9f), x1, y1, z1, w * 0.55f, argb(white(c1, 0.45f), a1 * 0.9f));
		}

		int last = pathLen - 1;
		if (pathHitFace == null && pathHitEntity == null) return;
		float x = (float) (PX[last] - camPos.x), y = (float) (PY[last] - camPos.y), z = (float) (PZ[last] - camPos.z);
		float pulse = 0.5f + 0.5f * Mth.sin(time * 1.2f);
		float r = 0.34f + 0.05f * pulse;

		pose.pushPose();
		pose.translate(x, y, z);
		if (pathHitFace != null) pose.mulPose(pathHitFace.getRotation());
		pose.translate(0f, 0.025f, 0f);
		pose.mulPose(Axis.YP.rotation(time * 0.35f));
		Matrix4f hm = pose.last().pose();
		VertexConsumer f = faces(buffers);
		for (int k = 0; k < 4; k++) {
			float from = k * Mth.HALF_PI;
			torus(f, hm, r, 0.028f, 0.7f, from, from + Mth.HALF_PI * 0.7f, 8, 6, dark(rgb, 0.3f), white(rgb, 0.35f), 0.95f, -10f);
		}
		annulus(g, hm, 0f, 0.02f, r * 0.85f, 24, argb(rgb, 0.05f), argb(rgb, 0.30f));
		annulus(g, hm, 0f, r, r * (1.45f + 0.25f * pulse), 24, argb(rgb, 0.45f), argb(rgb, 0f));
		crystal(f, hm, 0f, 0.20f + 0.04f * pulse, 0f, 0.05f, 0.09f, time * 0.5f, rgb, 0.95f);
		pose.popPose();

		if (pathHitEntity != null) {
			AABB bb = pathHitEntity.getBoundingBox();
			Vec3 pos = pathHitEntity.getPosition(partial);
			double ox = pos.x - pathHitEntity.getX() - camPos.x;
			double oy = pos.y - pathHitEntity.getY() - camPos.y;
			double oz = pos.z - pathHitEntity.getZ() - camPos.z;
			boxEdges(faces(buffers), m, (float) (bb.minX + ox), (float) (bb.minY + oy), (float) (bb.minZ + oz),
					(float) (bb.maxX + ox), (float) (bb.maxY + oy), (float) (bb.maxZ + oz), 0.025f, 0.28f,
					argb(rgb, 0.75f + 0.25f * pulse));
		}
	}

	private static boolean isThrowable(ItemStack stack) {
		Item i = stack.getItem();
		if (i instanceof CrossbowItem) return CrossbowItem.isCharged(stack);
		return i instanceof EnderpearlItem || i instanceof SnowballItem || i instanceof EggItem
				|| i instanceof SplashPotionItem || i instanceof LingeringPotionItem
				|| i instanceof BowItem || i instanceof TridentItem;
	}

	private static void simulate(Minecraft mc, LocalPlayer p, double speed, double gravity,
			float pitchOffset, boolean arrowPhysics, float partial) {
		float yaw = p.getViewYRot(partial) * Mth.DEG_TO_RAD;
		float pitch = p.getViewXRot(partial) * Mth.DEG_TO_RAD;
		double dx = -Mth.sin(yaw) * Mth.cos(pitch);
		double dy = -Mth.sin(pitch + pitchOffset * Mth.DEG_TO_RAD);
		double dz = Mth.cos(yaw) * Mth.cos(pitch);
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		// скорость игрока наследуется снарядом, как в ваниле
		double vx = dx / len * speed + (p.getX() - p.xo);
		double vy = dy / len * speed + (p.onGround() ? 0.0 : p.getY() - p.yo);
		double vz = dz / len * speed + (p.getZ() - p.zo);

		Vec3 cur = p.getEyePosition(partial).add(0.0, -0.1, 0.0);
		CANDIDATES.clear();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == p || !e.isAlive() || e.isSpectator() || !e.isPickable()) continue;
			if (e.distanceToSqr(p) > 128.0 * 128.0) continue;
			CANDIDATES.add(e);
		}

		pathHitEntity = null;
		pathHitFace = null;
		PX[0] = cur.x;
		PY[0] = cur.y;
		PZ[0] = cur.z;
		pathLen = 1;

		while (pathLen < PATH_MAX) {
			if (!arrowPhysics) {
				vy -= gravity;
				vx *= 0.99;
				vy *= 0.99;
				vz *= 0.99;
			}
			Vec3 next = new Vec3(cur.x + vx, cur.y + vy, cur.z + vz);
			BlockHitResult block = mc.level.clip(new ClipContext(cur, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
			Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();

			double best = Double.MAX_VALUE;
			Vec3 entityPoint = null;
			double minX = Math.min(cur.x, end.x) - 0.3, maxX = Math.max(cur.x, end.x) + 0.3;
			double minY = Math.min(cur.y, end.y) - 0.3, maxY = Math.max(cur.y, end.y) + 0.3;
			double minZ = Math.min(cur.z, end.z) - 0.3, maxZ = Math.max(cur.z, end.z) + 0.3;
			for (int i = 0; i < CANDIDATES.size(); i++) {
				Entity e = CANDIDATES.get(i);
				AABB bb = e.getBoundingBox();
				if (bb.maxX < minX || bb.minX > maxX || bb.maxY < minY || bb.minY > maxY || bb.maxZ < minZ || bb.minZ > maxZ) continue;
				Vec3 hit = bb.inflate(0.3).clip(cur, end).orElse(null);
				if (hit != null && cur.distanceToSqr(hit) < best) {
					best = cur.distanceToSqr(hit);
					entityPoint = hit;
					pathHitEntity = e;
				}
			}
			if (entityPoint != null) {
				end = entityPoint;
			} else if (block.getType() != HitResult.Type.MISS) {
				pathHitFace = block.getDirection();
			}

			PX[pathLen] = end.x;
			PY[pathLen] = end.y;
			PZ[pathLen] = end.z;
			pathLen++;
			if (pathHitEntity != null || pathHitFace != null || end.y < mc.level.getMinY() - 8) break;

			cur = next;
			if (arrowPhysics) {
				vx *= 0.99;
				vy = vy * 0.99 - gravity;
				vz *= 0.99;
			}
		}
		CANDIDATES.clear();
	}

	// ───────────────────────── ProjectileWarning ─────────────────────────

	static void renderProjectileWarnings(PoseStack pose, MultiBufferSource.BufferSource buffers,
			ProjectileWarning mod, Minecraft mc, Camera cam, Vec3 camPos, float partial) {
		if (!mod.worldRing.isEnabled()) return;
		double range = mod.range.get();
		basis(cam);
		Matrix4f m = pose.last().pose();
		float time = (System.currentTimeMillis() % 100_000L) * 0.001f;
		int shown = 0;

		for (Entity e : mc.level.entitiesForRendering()) {
			if (shown >= 12) break;
			if (!mod.isThreat(e)) continue;
			double d2 = e.distanceToSqr(mc.player);
			if (d2 > range * range) continue;
			shown++;

			// 0 = далеко, 1 = вплотную
			float near = 1f - (float) (Math.sqrt(d2) / range);
			float pulse = 0.5f + 0.5f * Mth.sin(time * (7f + near * 11f));
			int rgb = mix(0xFFC85C, mod.color.getRgb(), Math.min(1f, near * 1.7f));
			float a = 0.45f + 0.5f * near;

			Vec3 pos = e.getPosition(partial);
			float x = (float) (pos.x - camPos.x), y = (float) (pos.y + e.getBbHeight() * 0.5 - camPos.y), z = (float) (pos.z - camPos.z);
			Vec3 v = e.getDeltaMovement();
			VertexConsumer g = glow(buffers);

			// трасса: вперёд по курсу (предупреждение) и хвост назад
			float px = x, py = y, pz = z;
			double vx = v.x, vy = v.y, vz = v.z;
			double gravity = e.isNoGravity() ? 0.0 : mod.gravityOf(e);
			for (int i = 0; i < 10; i++) {
				float nx = px + (float) vx * 0.8f, ny = py + (float) vy * 0.8f, nz = pz + (float) vz * 0.8f;
				float f0 = 1f - i / 10f, f1 = 1f - (i + 1) / 10f;
				ribbon(g, m, px, py, pz, 0.05f * f0 + 0.01f, argb(rgb, a * f0 * 0.8f),
						nx, ny, nz, 0.05f * f1 + 0.01f, argb(rgb, a * f1 * 0.8f));
				px = nx;
				py = ny;
				pz = nz;
				vy -= gravity * 0.8;
			}
			ribbon(g, m, x, y, z, 0.07f, argb(rgb, a * 0.6f),
					x - (float) v.x * 1.5f, y - (float) v.y * 1.5f, z - (float) v.z * 1.5f, 0.005f, argb(rgb, 0f));

			float r = 0.24f + 0.12f * near + 0.05f * pulse;
			disc(g, m, x, y, z, r * 2.1f, argb(rgb, a * 0.35f), argb(rgb, 0f), 12);
			pose.pushPose();
			pose.translate(x, y, z);
			Matrix4f lm = pose.last().pose();
			VertexConsumer f = faces(buffers);
			crystal(f, lm, 0f, r + 0.28f, 0f, 0.09f, 0.14f, time * 4f, rgb, 0.7f + 0.3f * pulse);
			pose.mulPose(Axis.YP.rotation(time * 2.5f));
			torus(f, pose.last().pose(), r, 0.022f, 1f, 0f, TAU, 18, 5, dark(rgb, 0.35f), white(rgb, 0.3f), 0.6f + 0.35f * pulse, -time * 6f);
			pose.popPose();
		}
	}

	// ───────────────────────── BlockOutline ─────────────────────────

	private static final double[] OUT = new double[6];
	private static long outlineLast;

	static void renderBlockOutline(PoseStack pose, MultiBufferSource.BufferSource buffers,
			BlockOutline mod, Minecraft mc, Vec3 camPos) {
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
		BlockPos bp = hit.getBlockPos();
		BlockState state = mc.level.getBlockState(bp);
		if (state.isAir()) return;
		VoxelShape shape = state.getShape(mc.level, bp);
		if (shape.isEmpty()) return;
		AABB b = shape.bounds();

		double tx0 = bp.getX() + b.minX, ty0 = bp.getY() + b.minY, tz0 = bp.getZ() + b.minZ;
		double tx1 = bp.getX() + b.maxX, ty1 = bp.getY() + b.maxY, tz1 = bp.getZ() + b.maxZ;
		long now = System.currentTimeMillis();
		long dt = now - outlineLast;
		outlineLast = now;
		double k = dt > 200 || Math.abs(OUT[0] - tx0) + Math.abs(OUT[1] - ty0) + Math.abs(OUT[2] - tz0) > 8.0
				? 1.0 : 1.0 - Math.exp(-dt / 45.0);
		OUT[0] += (tx0 - OUT[0]) * k;
		OUT[1] += (ty0 - OUT[1]) * k;
		OUT[2] += (tz0 - OUT[2]) * k;
		OUT[3] += (tx1 - OUT[3]) * k;
		OUT[4] += (ty1 - OUT[4]) * k;
		OUT[5] += (tz1 - OUT[5]) * k;

		String mode = mod.mode.get();
		float wave = 0.5f + 0.5f * Mth.sin((now % 100_000L) * 0.005f);
		boolean pulseMode = "Pulse".equals(mode);
		float breathe = mod.pulse.isEnabled() || pulseMode ? 0.78f + 0.22f * wave : 1f;
		float grow = 0.004f + (pulseMode ? 0.028f * wave : 0f);

		float x0 = (float) (OUT[0] - camPos.x) - grow, y0 = (float) (OUT[1] - camPos.y) - grow, z0 = (float) (OUT[2] - camPos.z) - grow;
		float x1 = (float) (OUT[3] - camPos.x) + grow, y1 = (float) (OUT[4] - camPos.y) + grow, z1 = (float) (OUT[5] - camPos.z) + grow;
		int rgb = mod.color.getRgb();
		float w = mod.width.getFloat();
		Matrix4f m = pose.last().pose();
		VertexConsumer f = faces(buffers);

		if ("Fill".equals(mode)) {
			float a = Math.min(0.8f, mod.fillAlpha.getFloat() * 1.6f) * breathe;
			boxFill(f, m, x0, y0, z0, x1, y1, z1, argb(rgb, a), argb(white(rgb, 0.2f), a * 0.55f));
			boxEdges(f, m, x0, y0, z0, x1, y1, z1, w * 0.6f, 0.5f, argb(white(rgb, 0.3f), 0.8f * breathe));
			return;
		}
		float frac = "Corners".equals(mode) ? 0.24f : 0.5f;
		boxFill(f, m, x0, y0, z0, x1, y1, z1, argb(rgb, mod.fillAlpha.getFloat() * 0.55f * breathe),
				argb(rgb, mod.fillAlpha.getFloat() * 0.2f * breathe));
		boxEdges(f, m, x0, y0, z0, x1, y1, z1, w, frac, argb(white(rgb, 0.45f), 0.96f * breathe));
		boxEdges(glow(buffers), m, x0, y0, z0, x1, y1, z1, w * 2.8f, frac, argb(rgb, 0.16f * breathe));
	}

	// ───────────────────────── Hitboxes ─────────────────────────

	static void renderHitboxes(PoseStack pose, MultiBufferSource.BufferSource buffers,
			HitboxVisualizer mod, Minecraft mc, Vec3 camPos, float partial) {
		double range = mod.range.get();
		float fillA = mod.fillAlpha.getFloat();
		Matrix4f m = pose.last().pose();
		int shown = 0;

		for (Entity e : mc.level.entitiesForRendering()) {
			if (shown >= 64) break;
			if (e == mc.player || e.isInvisible()) continue;
			double d2 = e.distanceToSqr(mc.player);
			if (d2 > range * range) continue;

			int rgb;
			if (e instanceof Player) {
				if (!mod.players.isEnabled()) continue;
				rgb = mod.color.getRgb();
			} else if (e instanceof Enemy) {
				if (!mod.hostile.isEnabled()) continue;
				rgb = mod.hostileColor.getRgb();
			} else if (e instanceof Mob) {
				if (!mod.passive.isEnabled()) continue;
				rgb = mod.passiveColor.getRgb();
			} else if (e instanceof ItemEntity) {
				if (!mod.items.isEnabled()) continue;
				rgb = mod.itemColor.getRgb();
			} else if (e instanceof Projectile) {
				if (!mod.projectiles.isEnabled()) continue;
				rgb = mod.projectileColor.getRgb();
			} else {
				continue;
			}
			shown++;

			boolean hovered = e == mc.crosshairPickEntity;
			if (hovered) rgb = mod.hoverColor.getRgb();

			Vec3 pos = e.getPosition(partial);
			AABB bb = e.getBoundingBox();
			double ox = pos.x - e.getX() - camPos.x, oy = pos.y - e.getY() - camPos.y, oz = pos.z - e.getZ() - camPos.z;
			float x0 = (float) (bb.minX + ox), y0 = (float) (bb.minY + oy), z0 = (float) (bb.minZ + oz);
			float x1 = (float) (bb.maxX + ox), y1 = (float) (bb.maxY + oy), z1 = (float) (bb.maxZ + oz);

			// вдали рёбра чуть толще, чтобы не мерцали на субпикселе
			float ew = mod.edgeWidth.getFloat() * Mth.clamp((float) Math.sqrt(d2) / 10f, 1f, 3f) * (hovered ? 1.6f : 1f);
			float fade = Mth.clamp((float) ((range - Math.sqrt(d2)) / (range * 0.2)), 0f, 1f);

			VertexConsumer f = faces(buffers);
			float fa = (fillA + (hovered ? 0.08f : 0f)) * fade;
			if (fa > 0.005f) boxFill(f, m, x0, y0, z0, x1, y1, z1, argb(rgb, fa * 1.6f), argb(rgb, fa * 0.4f));
			boxEdges(f, m, x0, y0, z0, x1, y1, z1, ew, 0.5f, argb(white(rgb, 0.2f), 0.9f * fade));
			if (hovered) boxEdges(glow(buffers), m, x0, y0, z0, x1, y1, z1, ew * 3f, 0.5f, argb(rgb, 0.22f * fade));

			if (mod.eyeLine.isEnabled() && e instanceof LivingEntity) {
				Vec3 eye = e.getEyePosition(partial);
				Vec3 look = e.getViewVector(partial);
				float ex = (float) (eye.x - camPos.x), ey = (float) (eye.y - camPos.y), ez = (float) (eye.z - camPos.z);
				ribbon(glow(buffers), m, ex, ey, ez, ew, argb(0xFFFFFF, 0.85f * fade),
						ex + (float) look.x * 1.15f, ey + (float) look.y * 1.15f, ez + (float) look.z * 1.15f, ew * 0.4f, argb(rgb, 0.2f * fade));
			}
		}
	}

	// ───────────────────────── Fireflies ─────────────────────────

	private static float hash(int i, int salt) {
		int h = i * 374761393 + salt * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFF) / 65536f;
	}

	private static float wrap(double v, double span) {
		return (float) (v - Math.floor(v / span + 0.5) * span);
	}

	static void renderFireflies(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Fireflies mod, Camera cam, Vec3 camPos) {
		int count = Mth.clamp((int) Math.round(mod.count.get()), 8, 110);
		float radius = mod.radius.getFloat();
		double span = radius * 2.0;
		float sc = mod.scale.getFloat();
		double t = (System.currentTimeMillis() % 3_600_000L) * 0.0005 * mod.speed.getFloat();
		int rgb = mod.color.getRgb();
		String style = mod.style.get();
		basis(cam);
		Matrix4f m = pose.last().pose();
		VertexConsumer f = faces(buffers);
		VertexConsumer g = glow(buffers);

		for (int i = 0; i < count; i++) {
			float s1 = hash(i, 1), s2 = hash(i, 2), s3 = hash(i, 3);
			// точки привязаны к миру и заворачиваются вокруг камеры
			double hx = s1 * span - camPos.x, hz = s3 * span - camPos.z;

			if ("Embers".equals(style)) {
				double life = (t * (0.18 + s2 * 0.12) + s2) % 1.0;
				float x = wrap(hx + Math.sin(t * 1.6 + i) * 0.6, span);
				float y = (float) (life * 7.0 - 3.0);
				float z = wrap(hz + Math.cos(t * 1.4 + i) * 0.6, span);
				float a = Mth.sin((float) life * Mth.PI) * edgeFade(x, y, z, radius);
				if (a < 0.02f) continue;
				float r = 0.03f * sc;
				disc(g, m, x, y, z, r * 3f, argb(rgb, 0.35f * a), argb(rgb, 0f), 8);
				crystal(f, m, x, y, z, r * 0.6f, r, (float) t * 3f + i, white(rgb, 0.4f), a);
				ribbon(g, m, x, y, z, r * 0.5f, argb(rgb, 0.6f * a), x, y - 0.28f, z, 0f, argb(rgb, 0f));
			} else if ("Leaves".equals(style)) {
				double life = (t * (0.09 + s2 * 0.05) + s2) % 1.0;
				float x = wrap(hx + Math.sin(t * 1.2 + i * 0.8) * 1.4, span);
				float y = (float) (5.0 - life * 9.0);
				float z = wrap(hz + Math.cos(t * 0.9 + i * 1.1) * 1.4, span);
				float a = Math.min(1f, Mth.sin((float) life * Mth.PI) * 2.5f) * edgeFade(x, y, z, radius);
				if (a < 0.02f) continue;
				float r = 0.09f * sc;
				pose.pushPose();
				pose.translate(x, y, z);
				pose.mulPose(Axis.YP.rotation((float) (t * 1.5) + i));
				pose.mulPose(Axis.XP.rotation(Mth.sin((float) (t * 2.5) + i) * 0.9f));
				Matrix4f lm = pose.last().pose();
				int tip = argb(white(rgb, 0.15f), 0.9f * a), side = argb(dark(rgb, 0.35f), 0.85f * a);
				quad(f, lm, 0f, 0f, -r, tip, r * 0.55f, r * 0.14f, 0f, side, 0f, 0f, r, tip, 0f, 0f, 0f, tip);
				quad(f, lm, 0f, 0f, -r, tip, 0f, 0f, 0f, tip, 0f, 0f, r, tip, -r * 0.55f, r * 0.14f, 0f, side);
				pose.popPose();
			} else {
				float x = wrap(hx + Math.sin(t * 1.1 + i * 1.3) * 1.5, span);
				float y = (float) ((s2 - 0.5) * 6.5 + Math.sin(t * 1.9 + i * 2.1) * 0.65);
				float z = wrap(hz + Math.cos(t * 0.95 + i * 1.7) * 1.5, span);
				float breath = 0.5f + 0.5f * Mth.sin((float) (t * (2.4 + s1 * 1.6)) + i * 2.3f);
				float a = (0.25f + 0.75f * breath * breath) * edgeFade(x, y, z, radius);
				if (a < 0.02f) continue;
				float r = 0.035f * sc;
				disc(g, m, x, y, z, r * (5f + breath * 2f), argb(rgb, 0.16f * a), argb(rgb, 0f), 10);
				disc(g, m, x, y, z, r * 2.3f, argb(white(rgb, 0.2f), 0.55f * a), argb(rgb, 0f), 10);
				crystal(f, m, x, y, z, r * 0.65f, r * 0.8f, (float) t * 2f + i, white(rgb, 0.55f), a);
				// хвост по той же траектории в прошлые моменты
				float px = x, py = y, pz = z;
				for (int k = 1; k <= 5; k++) {
					double pt = t - k * 0.07;
					float nx = x + (float) ((Math.sin(pt * 1.1 + i * 1.3) - Math.sin(t * 1.1 + i * 1.3)) * 1.5);
					float ny = y + (float) ((Math.sin(pt * 1.9 + i * 2.1) - Math.sin(t * 1.9 + i * 2.1)) * 0.65);
					float nz = z + (float) ((Math.cos(pt * 0.95 + i * 1.7) - Math.cos(t * 0.95 + i * 1.7)) * 1.5);
					float f0 = 1f - (k - 1) / 5f, f1 = 1f - k / 5f;
					ribbon(g, m, px, py, pz, r * 0.7f * f0, argb(rgb, 0.5f * a * f0), nx, ny, nz, r * 0.7f * f1, argb(rgb, 0.5f * a * f1));
					px = nx;
					py = ny;
					pz = nz;
				}
			}
		}
	}

	/** Затухание на границе облака и вплотную к камере (меньше overdraw). */
	private static float edgeFade(float x, float y, float z, float radius) {
		float horiz = Math.max(Math.abs(x), Math.abs(z));
		float outer = Mth.clamp((radius - horiz) / (radius * 0.25f), 0f, 1f);
		float d = Mth.sqrt(x * x + y * y + z * z);
		return outer * Mth.clamp((d - 0.6f) / 1.2f, 0f, 1f);
	}

	// ───────────────────────── Snowfall ─────────────────────────

	static void renderSnowfall(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Snowfall mod, Minecraft mc, Camera cam, Vec3 camPos) {
		int count = Mth.clamp((int) Math.round(mod.density.get()), 20, 240);
		float speed = mod.speed.getFloat();
		float size = mod.size.getFloat();
		float wind = mod.wind.getFloat();
		int rgb = mod.color.getRgb();
		double t = (System.currentTimeMillis() % 3_600_000L) * 0.001;
		double span = 22.0, height = 14.0;
		basis(cam);
		Matrix4f m = pose.last().pose();
		VertexConsumer g = glow(buffers);

		for (int i = 0; i < count; i++) {
			float h1 = hash(i, 11), h2 = hash(i, 12), h3 = hash(i, 13);
			float big = h3 * h3; // мелких хлопьев больше, чем крупных
			double driftX = t * wind * 0.9 + Math.sin(t * (0.7 + h1) + i) * (0.25 + wind * 0.4);
			double driftZ = t * wind * 0.35 + Math.cos(t * (0.6 + h2) + i) * (0.25 + wind * 0.3);
			float x = wrap(h1 * span + driftX - camPos.x, span);
			float y = wrap(h2 * height - t * speed * (0.6 + big * 0.7) - camPos.y, height);
			float z = wrap(h3 * 7.31 * span + driftZ - camPos.z, span);

			double wy = camPos.y + y;
			int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(camPos.x + x), Mth.floor(camPos.z + z));
			float a = Mth.clamp((float) (wy - ground) / 1.2f, 0f, 1f);
			if (a <= 0f) continue;
			float dist = Mth.sqrt(x * x + z * z);
			a *= Mth.clamp((11f - dist) / 3.5f, 0f, 1f)
					* Mth.clamp(((float) height * 0.5f - Math.abs(y)) / 2f, 0f, 1f)
					* Mth.clamp((Mth.sqrt(dist * dist + y * y) - 0.5f) / 1.5f, 0f, 1f)
					* (0.55f + 0.4f * h2);
			if (a < 0.02f) continue;
			float s = size * (0.45f + big * 1.3f);

			disc(g, m, x, y, z, s, argb(white(rgb, 0.6f), a), argb(rgb, 0f), 8);
			if (big > 0.45f && dist < 8f) {
				float rot = (float) (t * (h1 - 0.5) * 2.4) + i;
				for (int k = 0; k < 3; k++) {
					float ang = rot + k * Mth.PI / 3f;
					float c = Mth.cos(ang) * s * 1.5f, sn = Mth.sin(ang) * s * 1.5f;
					float ax = R.x * c + U.x * sn, ay = R.y * c + U.y * sn, az = R.z * c + U.z * sn;
					int mid = argb(white(rgb, 0.5f), a * 0.75f), tip = argb(rgb, 0f);
					ribbon(g, m, x - ax, y - ay, z - az, 0f, tip, x, y, z, s * 0.14f, mid);
					ribbon(g, m, x, y, z, s * 0.14f, mid, x + ax, y + ay, z + az, 0f, tip);
				}
			}
		}
	}

	// ───────────────────────── Голова игрока ─────────────────────────

	/** Начало координат на макушке, +Z вперёд. Возвращает false, если рисовать нечего. */
	private static boolean pushHead(PoseStack pose, LocalPlayer p, Vec3 camPos, float partial, float tilt) {
		if (p.isInvisible() || p.isSpectator() || p.isSleeping() || p.isVisuallySwimming() || p.isFallFlying()) return false;
		Vec3 pos = p.getPosition(partial);
		boolean sneak = p.isShiftKeyDown() && !p.getAbilities().flying;
		pose.pushPose();
		pose.translate(pos.x - camPos.x, pos.y - camPos.y + (sneak ? 1.10 : 1.40), pos.z - camPos.z);
		pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot)));
		pose.mulPose(Axis.XP.rotationDegrees(p.getViewXRot(partial) * tilt));
		pose.translate(0.0, 0.48, 0.0);
		return true;
	}

	// ───────────────────────── Halo ─────────────────────────

	static void renderHalo(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Halo mod, Minecraft mc, Camera cam, Vec3 camPos, float partial) {
		if (!mod.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;
		basis(cam);
		if (!pushHead(pose, mc.player, camPos, partial, 0.75f)) return;

		float time = (System.currentTimeMillis() % 3_600_000L) * 0.0012f;
		float t = time * mod.speed.getFloat();
		float r = mod.radius.getFloat();
		float a = mod.opacity.getFloat();
		int rgb = mod.color.getRgb();
		int acc = mod.accent.getRgb();
		String style = mod.style.get();
		pose.translate(0.0, mod.height.getFloat() + Mth.sin(time * 2f) * 0.022f, 0.0);
		VertexConsumer f = faces(buffers);
		VertexConsumer g = glow(buffers);

		if ("Angel".equals(style)) {
			pose.mulPose(Axis.XP.rotationDegrees(-10f));
			Matrix4f m = pose.last().pose();
			torus(f, m, r, 0.032f, 0.7f, 0f, TAU, 36, 8, rgb, white(acc, 0.4f), a, t * 2f);
			annulus(g, m, 0f, r * 0.45f, r, 36, argb(rgb, 0f), argb(rgb, a * 0.26f));
			annulus(g, m, 0f, r, r * 1.5f, 36, argb(rgb, a * 0.34f), argb(rgb, 0f));
			// лучи сияния
			for (int i = 0; i < 12; i++) {
				float ang = TAU * i / 12f + t * 0.25f;
				float len = r * (1.35f + 0.2f * Mth.sin(time * 3f + i * 1.7f));
				float c = Mth.cos(ang), s = Mth.sin(ang), w = 0.022f;
				quad(g, m, c * r - s * w, 0f, s * r + c * w, argb(acc, a * 0.4f), c * r + s * w, 0f, s * r - c * w, argb(acc, a * 0.4f),
						c * len, 0.03f, s * len, argb(acc, 0f), c * len, 0.03f, s * len, argb(acc, 0f));
			}
		} else if ("Crown Ring".equals(style)) {
			pose.mulPose(Axis.YP.rotation(t * 0.7f));
			Matrix4f m = pose.last().pose();
			torus(f, m, r, 0.028f, 1.4f, 0f, TAU, 32, 8, dark(rgb, 0.35f), white(rgb, 0.3f), a, t * 3f);
			for (int i = 0; i < 8; i++) {
				float ang = TAU * i / 8f;
				float h = (i & 1) == 0 ? 0.17f : 0.10f;
				float c = Mth.cos(ang), s = Mth.sin(ang);
				float lx = Mth.cos(ang - 0.2f) * r, lz = Mth.sin(ang - 0.2f) * r;
				float rx = Mth.cos(ang + 0.2f) * r, rz = Mth.sin(ang + 0.2f) * r;
				float ox = c * (r + 0.035f), oz = s * (r + 0.035f), ix = c * (r - 0.035f), iz = s * (r - 0.035f);
				int base = argb(rgb, a), shade = argb(dark(rgb, 0.3f), a), tip = argb(acc, a);
				quad(f, m, lx, 0.02f, lz, base, ox, 0.02f, oz, argb(white(rgb, 0.25f), a), c * r, h, s * r, tip, c * r, h, s * r, tip);
				quad(f, m, ox, 0.02f, oz, argb(white(rgb, 0.25f), a), rx, 0.02f, rz, base, c * r, h, s * r, tip, c * r, h, s * r, tip);
				quad(f, m, rx, 0.02f, rz, shade, ix, 0.02f, iz, shade, c * r, h, s * r, base, c * r, h, s * r, base);
				quad(f, m, ix, 0.02f, iz, shade, lx, 0.02f, lz, shade, c * r, h, s * r, base, c * r, h, s * r, base);
				crystal(f, m, c * r, h + 0.035f, s * r, 0.018f, 0.028f, t * 2f + i, acc, a);
				disc(g, m, c * r, h + 0.035f, s * r, 0.05f, argb(acc, a * 0.5f), argb(acc, 0f), 8);
			}
			annulus(g, m, 0f, r, r * 1.35f, 32, argb(rgb, a * 0.24f), argb(rgb, 0f));
		} else if ("Tech".equals(style)) {
			pose.pushPose();
			pose.mulPose(Axis.YP.rotation(t));
			Matrix4f m = pose.last().pose();
			for (int i = 0; i < 4; i++) {
				float from = i * Mth.HALF_PI;
				torus(f, m, r, 0.026f, 0.55f, from, from + 1.05f, 8, 4, dark(rgb, 0.45f), white(rgb, 0.2f), a, -10f);
				torus(g, m, r + 0.045f, 0.006f, 1f, from + 0.1f, from + 0.95f, 8, 4, acc, acc, a * 0.8f, -10f);
				float mid = from + Mth.HALF_PI * 0.83f;
				crystal(f, m, Mth.cos(mid) * r, 0f, Mth.sin(mid) * r, 0.024f, 0.04f, t * 3f, acc, a);
			}
			pose.popPose();
			pose.pushPose();
			pose.mulPose(Axis.YP.rotation(-t * 1.8f));
			Matrix4f in = pose.last().pose();
			for (int i = 0; i < 12; i++) {
				float from = TAU * i / 12f;
				torus(g, in, r * 0.68f, 0.008f, 1f, from, from + 0.3f, 3, 4, rgb, white(rgb, 0.5f), a * 0.9f, -10f);
			}
			annulus(g, in, 0f, r * 0.68f, r, 24, argb(rgb, a * 0.14f), argb(rgb, 0f));
			pose.popPose();
		} else { // Classic
			Matrix4f m = pose.last().pose();
			torus(f, m, r, 0.04f, 0.6f, 0f, TAU, 36, 8, dark(rgb, 0.2f), white(rgb, 0.45f), a, t * 2f);
			torus(g, m, r, 0.07f, 0.6f, 0f, TAU, 24, 6, rgb, rgb, a * 0.10f, -10f);
			annulus(g, m, 0f, r * 0.6f, r, 36, argb(rgb, 0f), argb(rgb, a * 0.22f));
			annulus(g, m, 0f, r, r * 1.4f, 36, argb(rgb, a * 0.28f), argb(rgb, 0f));
		}

		// парящие микро-кристаллы
		Matrix4f m = pose.last().pose();
		for (int i = 0; i < 5; i++) {
			float ang = t * 1.1f + TAU * i / 5f;
			float x = Mth.cos(ang) * r * 1.2f, z = Mth.sin(ang) * r * 1.2f;
			float y = Mth.sin(time * 2.6f + i * 1.9f) * 0.055f;
			crystal(f, m, x, y, z, 0.012f, 0.026f, t * 3f + i, acc, a);
			disc(g, m, x, y, z, 0.045f, argb(acc, a * 0.35f), argb(acc, 0f), 8);
		}
		pose.popPose();
	}

	// ───────────────────────── Hats ─────────────────────────

	private static final float[] HAT_PROFILE_R = {1f, 0.78f, 0.52f, 0.26f, 0.03f};
	private static final float[] HAT_PROFILE_Y = {0f, 0.17f, 0.42f, 0.71f, 1f};

	static void renderHats(PoseStack pose, MultiBufferSource.BufferSource buffers,
			ChinaHat mod, Minecraft mc, Camera cam, Vec3 camPos, float partial) {
		if (!mod.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;
		basis(cam);
		if (!pushHead(pose, mc.player, camPos, partial, 1f)) return;

		float r = mod.radius.getFloat();
		float h = mod.height.getFloat();
		float alpha = mod.opacity.getFloat();
		int rgb = mod.color.getRgb();
		long ms = System.currentTimeMillis() % 3_600_000L;
		float phase = (float) (ms * 0.0012 * mod.rotateSpeed.get());
		String style = mod.style.get();
		VertexConsumer f = faces(buffers);

		if ("Santa".equals(style)) {
			santa(pose, buffers, r, alpha);
		} else if ("Halo".equals(style)) {
			pose.translate(0f, 0.20f + 0.03f * Mth.sin(phase * 2.5f), 0f);
			pose.mulPose(Axis.YP.rotation(phase));
			Matrix4f m = pose.last().pose();
			torus(f, m, r * 0.76f, 0.035f, 0.6f, 0f, TAU, 36, 8, dark(rgb, 0.2f), white(rgb, 0.45f), alpha, phase * 2f);
			annulus(glow(buffers), m, 0f, r * 0.76f, r * 1.05f, 36, argb(rgb, alpha * 0.4f), argb(rgb, 0f));
		} else if ("Crown".equals(style)) {
			pose.mulPose(Axis.YP.rotation(phase * 0.6f));
			Matrix4f m = pose.last().pose();
			float cr = r * 0.55f;
			torus(f, m, cr, 0.025f, 1.5f, 0f, TAU, 32, 6, dark(rgb, 0.35f), white(rgb, 0.25f), alpha, phase * 3f);
			for (int i = 0; i < 8; i++) {
				float a0 = TAU * i / 8f, a1 = TAU * (i + 1) / 8f, am = (a0 + a1) * 0.5f;
				int base = argb((i & 1) == 0 ? rgb : dark(rgb, 0.2f), alpha), tip = argb(0xFFE066, alpha);
				quad(f, m, Mth.cos(a0) * cr, 0.02f, Mth.sin(a0) * cr, base, Mth.cos(a1) * cr, 0.02f, Mth.sin(a1) * cr, base,
						Mth.cos(am) * cr, h * 0.8f, Mth.sin(am) * cr, tip, Mth.cos(am) * cr, h * 0.8f, Mth.sin(am) * cr, tip);
				crystal(f, m, Mth.cos(am) * cr, h * 0.8f + 0.03f, Mth.sin(am) * cr, 0.018f, 0.028f, phase * 3f, 0xFFF2B0, alpha);
			}
		} else if ("Horns".equals(style)) {
			Matrix4f m = pose.last().pose();
			for (int side = -1; side <= 1; side += 2) {
				float px = side * 0.17f, py = -0.06f, pz = 0.04f, pr = 0.065f;
				for (int i = 1; i <= 6; i++) {
					float k = i / 6f;
					float x = side * (0.17f + 0.20f * Mth.sin(k * 1.9f)), y = -0.06f + 0.34f * k * k, z = 0.04f - 0.09f * k;
					float rr = 0.065f * (1f - k) + 0.004f;
					int c0 = mix(rgb, 0xFFFFFF, (k - 1f / 6f) * 0.8f), c1 = mix(rgb, 0xFFFFFF, k * 0.8f);
					for (int s = 0; s < 6; s++) {
						float b0 = TAU * s / 6f, b1 = TAU * (s + 1) / 6f;
						float lit = 0.35f * (0.5f - 0.5f * Mth.sin(b0));
						quad(f, m, px + Mth.cos(b0) * pr, py, pz + Mth.sin(b0) * pr, argb(dark(c0, lit), alpha),
								px + Mth.cos(b1) * pr, py, pz + Mth.sin(b1) * pr, argb(dark(c0, lit), alpha),
								x + Mth.cos(b1) * rr, y, z + Mth.sin(b1) * rr, argb(dark(c1, lit), alpha),
								x + Mth.cos(b0) * rr, y, z + Mth.sin(b0) * rr, argb(dark(c1, lit), alpha));
					}
					px = x;
					py = y;
					pz = z;
					pr = rr;
				}
			}
		} else {
			china(pose, buffers, r, h, alpha, rgb, phase);
		}
		pose.popPose();
	}

	private static void china(PoseStack pose, MultiBufferSource.BufferSource buffers,
			float r, float h, float alpha, int rgb, float phase) {
		pose.translate(0f, -0.07f, 0f);
		Matrix4f m = pose.last().pose();
		VertexConsumer f = faces(buffers);
		int segs = 48;
		int rimRgb = dark(rgb, 0.18f), topRgb = white(rgb, 0.5f);

		for (int i = 0; i < segs; i++) {
			float a0 = TAU * i / segs, a1 = TAU * (i + 1) / segs;
			float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
			// свет по кругу + бегущий блик
			float l0 = 0.24f * (0.5f - 0.5f * Mth.sin(a0 - 0.9f));
			float l1 = 0.24f * (0.5f - 0.5f * Mth.sin(a1 - 0.9f));
			float g0 = (float) Math.pow(Math.max(0f, Mth.cos(a0 - phase)), 12);
			float g1 = (float) Math.pow(Math.max(0f, Mth.cos(a1 - phase)), 12);
			for (int k = 0; k < HAT_PROFILE_R.length - 1; k++) {
				float t0 = HAT_PROFILE_Y[k], t1 = HAT_PROFILE_Y[k + 1];
				float r0 = r * HAT_PROFILE_R[k], r1 = r * HAT_PROFILE_R[k + 1];
				int b0 = mix(rimRgb, topRgb, t0), b1 = mix(rimRgb, topRgb, t1);
				float al0 = alpha * (0.78f + 0.2f * t0), al1 = alpha * (0.78f + 0.2f * t1);
				quad(f, m,
						c0 * r0, h * t0, s0 * r0, argb(white(dark(b0, l0), g0 * 0.45f), al0),
						c1 * r0, h * t0, s1 * r0, argb(white(dark(b0, l1), g1 * 0.45f), al0),
						c1 * r1, h * t1, s1 * r1, argb(white(dark(b1, l1), g1 * 0.45f), al1),
						c0 * r1, h * t1, s0 * r1, argb(white(dark(b1, l0), g0 * 0.45f), al1));
			}
		}
		torus(f, m, r, 0.014f, 1f, 0f, TAU, segs, 6, rgb, white(rgb, 0.55f), alpha, phase);
		crystal(f, m, 0f, h + 0.035f, 0f, 0.028f, 0.045f, phase, white(rgb, 0.3f), alpha);
		VertexConsumer g = glow(buffers);
		annulus(g, m, 0.002f, r, r + 0.07f, segs, argb(rgb, alpha * 0.45f), argb(rgb, 0f));
		disc(g, m, 0f, h + 0.035f, 0f, 0.11f, argb(white(rgb, 0.4f), alpha * 0.35f), argb(rgb, 0f), 10);
	}

	/** Воксельная Santa: 5 боксов из santahat/model.cfg, геометрия и цвета без изменений. */
	private static void santa(PoseStack pose, MultiBufferSource.BufferSource buffers, float r, float alpha) {
		pose.mulPose(Axis.YP.rotationDegrees(180f));
		float s = 1f / 16f * Math.max(0.85f, r / 0.56f);
		pose.translate(0f, -0.02f, 0f);
		VertexConsumer f = faces(buffers);

		int furTop = argb(0xFFFFFF, Math.min(1f, alpha + 0.14f));
		int furMid = argb(0xEAEFF5, Math.min(1f, alpha + 0.10f));
		int furSide = argb(0xCFD8E3, Math.min(1f, alpha + 0.06f));
		int redTop = argb(0xF03242, alpha);
		int redMid = argb(0xCE2030, alpha);
		int redDark = argb(0x9E1522, alpha);

		WorldRender3D.drawShadedBox(f, pose.last().pose(), -5f * s, 0f, -5f * s, 5f * s, 3f * s, 5f * s, furTop, furMid, furSide);

		pose.pushPose();
		pose.mulPose(Axis.XP.rotationDegrees(5f));
		pose.mulPose(Axis.ZP.rotationDegrees(10f));
		WorldRender3D.drawShadedBox(f, pose.last().pose(), -4.05f * s, 1.77f * s, -4.67f * s, 4.95f * s, 5.77f * s, 4.33f * s, redTop, redMid, redDark);
		pose.popPose();

		pose.pushPose();
		pose.mulPose(Axis.XP.rotationDegrees(20f));
		pose.mulPose(Axis.ZP.rotationDegrees(15f));
		WorldRender3D.drawShadedBox(f, pose.last().pose(), -3.16f * s, 4.78f * s, -3.69f * s, 2.84f * s, 7.78f * s, 2.31f * s, redTop, redMid, redDark);
		pose.popPose();

		pose.pushPose();
		pose.mulPose(Axis.XP.rotationDegrees(-15f));
		WorldRender3D.drawShadedBox(f, pose.last().pose(), -5.5f * s, 0.45f * s, 3.99f * s, -3.5f * s, 5.45f * s, 5.99f * s, redTop, redMid, redDark);
		pose.popPose();

		float pomBob = Mth.sin((System.currentTimeMillis() % 100_000L) * 0.004f) * 0.012f;
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(-10f));
		pose.translate(0f, pomBob, 0f);
		WorldRender3D.drawShadedBox(f, pose.last().pose(), -4.85f * s, -1.5f * s, 3.88f * s, -1.85f * s, 1.5f * s, 6.88f * s, furTop, furMid, furSide);
		pose.translate(-3.35f * s, 0f, 5.38f * s);
		crystal(glow(buffers), pose.last().pose(), 0f, 0f, 0f, 2.6f * s, 3.2f * s, 0f, 0xFFE0E4, 0.14f * alpha);
		pose.popPose();
	}

	// ───────────────────────── SpeedLines ─────────────────────────

	private static float speedLevel;
	private static long speedLast;

	static void renderSpeedLines(PoseStack pose, MultiBufferSource.BufferSource buffers,
			SpeedLines mod, Minecraft mc, Camera cam) {
		LocalPlayer p = mc.player;
		String trig = mod.trigger.get();
		boolean always = "Always".equalsIgnoreCase(trig);
		boolean active = always || p.isFallFlying() || ("Sprint+Elytra".equalsIgnoreCase(trig) && p.isSprinting());

		double dx = p.getX() - p.xo, dy = p.getY() - p.yo, dz = p.getZ() - p.zo;
		// падение/прыжок учитываются слабее горизонтального хода
		float v = (float) Math.sqrt(dx * dx + dz * dz + dy * dy * 0.35);
		float target = active ? Mth.clamp((v - 0.2f) / 0.9f, 0f, 1f) : 0f;
		if (active && v > 0.24f) target = Math.max(target, 0.22f);

		long now = System.currentTimeMillis();
		float dt = Math.min(100L, now - speedLast);
		speedLast = now;
		speedLevel += (target - speedLevel) * (float) (1.0 - Math.exp(-dt / 180.0));
		if (speedLevel < 0.02f) return;

		int count = Mth.clamp((int) Math.round(mod.density.get()), 12, 48);
		float len = mod.length.getFloat() * (0.55f + speedLevel);
		float alpha = mod.opacity.getFloat() * Math.min(1f, speedLevel * 1.6f) * 0.8f;
		int rgb = mod.color.getRgb();

		float dist = 0.6f;
		float halfH = dist * (float) Math.tan(Math.toRadians(mc.options.fov().get() * 0.5));
		float halfW = halfH * mc.getWindow().getWidth() / Math.max(1f, mc.getWindow().getHeight());

		VertexConsumer g = glow(buffers);
		pose.pushPose();
		pose.mulPose(cam.rotation());
		Matrix4f m = pose.last().pose();
		float t = (now % 3_600_000L) * 0.001f;

		for (int i = 0; i < count; i++) {
			float cycle = t * (1.3f + hash(i, 21)) + hash(i, 22);
			int gen = (int) cycle;
			float life = cycle - gen;
			// новый угол на каждом цикле, без «вращающегося веера»
			float ang = TAU * (i + hash(i, gen + 30)) / count;
			float c = Mth.cos(ang), s = Mth.sin(ang);
			// эллипс по экрану: центр (до 0.72 радиуса) всегда пуст
			float r0 = 0.72f + 0.2f * hash(i, gen + 60) + life * 0.35f;
			float r1 = r0 + len * (0.5f + hash(i, gen + 90));
			float w = (0.0018f + 0.0035f * hash(i, gen + 120)) * (0.7f + speedLevel);
			float a = alpha * Mth.sin(life * Mth.PI);
			float x0 = c * halfW * r0, y0 = s * halfH * r0, x1 = c * halfW * r1, y1 = s * halfH * r1;
			float nx = y0 - y1, ny = x1 - x0;
			float nl = Mth.sqrt(nx * nx + ny * ny);
			if (nl < 1.0e-5f) continue;
			nx = nx / nl * w;
			ny = ny / nl * w;
			int in = argb(rgb, 0f), out = argb(rgb, a);
			quad(g, m, x0, y0, -dist, in, x0, y0, -dist, in, x1 + nx, y1 + ny, -dist, out, x1 - nx, y1 - ny, -dist, out);
		}
		pose.popPose();
	}

	// ───────────────────────── Waypoints ─────────────────────────

	static void renderWaypoints(PoseStack pose, MultiBufferSource.BufferSource buffers,
			List<WaypointManager.Waypoint> wps, Camera cam, Vec3 camPos) {
		String dim = WaypointManager.currentDimension();
		int gps = WaypointManager.gpsIndex();
		float time = (System.currentTimeMillis() % 3_600_000L) * 0.001f;
		basis(cam);
		Matrix4f m = pose.last().pose();

		for (int i = 0; i < wps.size(); i++) {
			WaypointManager.Waypoint wp = wps.get(i);
			if (wp == null || (wp.dimension != null && !wp.dimension.equals(dim))) continue;
			boolean isGps = i == gps;
			double dx = wp.x - camPos.x, dy = wp.y - camPos.y, dz = wp.z - camPos.z;
			double horiz = Math.sqrt(dx * dx + dz * dz);
			// дальние метки подтягиваются ближе, чтобы не срезались дальней плоскостью
			double k = horiz > 96.0 ? 96.0 / horiz : 1.0;
			float x = (float) (dx * k), y = (float) (dy * k), z = (float) (dz * k);
			float shown = (float) (horiz * k);
			float fade = Mth.clamp((float) (horiz - 1.5) / 6f, 0.12f, 1f);
			float far = Mth.clamp(1f - (float) (horiz - 96.0) / 900f, 0.55f, 1f);
			int rgb = wp.color != 0 ? (wp.color & 0xFFFFFF) : (isGps ? 0x19E06B : 0x5CE0A0);
			float a = fade * far * (isGps ? 1f : 0.75f);
			float w = Math.max(0.12f, shown * 0.006f) * (isGps ? 1.4f : 1f);

			VertexConsumer g = glow(buffers);
			beam(g, m, x, y, z, w * 2.4f, 48f, time * 0.4f, argb(rgb, 0.17f * a), argb(rgb, 0f));
			beam(g, m, x, y, z, w * 0.8f, 48f, -time * 0.9f, argb(white(rgb, 0.35f), 0.45f * a), argb(rgb, 0f));

			float s = Mth.clamp(shown * 0.018f, 0.28f, 1.7f);
			float cy = y + 1.6f + s + Mth.sin(time * 2.2f + i) * 0.18f;
			crystal(faces(buffers), m, x, cy, z, s * 0.55f, s, time * 1.6f + i, rgb, Math.max(0.35f, a));
			g = glow(buffers);
			disc(g, m, x, cy, z, s * 2.1f, argb(rgb, 0.34f * a), argb(rgb, 0f), 14);

			pose.pushPose();
			pose.translate(x, y + 0.06f, z);
			float ring = (time * 0.8f + i * 0.3f) % 1f;
			annulus(g, pose.last().pose(), 0f, 0.4f + ring * 1.4f, 0.55f + ring * 1.4f, 28,
					argb(rgb, 0f), argb(rgb, a * (1f - ring) * 0.7f));
			pose.popPose();
		}
	}

	/** Восьмигранный столб света с затуханием кверху. */
	private static void beam(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, float h,
			float spin, int bottom, int top) {
		for (int i = 0; i < 8; i++) {
			float a0 = spin + TAU * i / 8f, a1 = spin + TAU * (i + 1) / 8f;
			float x0 = x + Mth.cos(a0) * r, z0 = z + Mth.sin(a0) * r;
			float x1 = x + Mth.cos(a1) * r, z1 = z + Mth.sin(a1) * r;
			quad(vc, m, x0, y, z0, bottom, x1, y, z1, bottom, x1, y + h, z1, top, x0, y + h, z0, top);
		}
	}

	// ───────────────────────── SkyLyrics ─────────────────────────

	private static String lyricLine = "", lyricPrev = "";
	private static String[] lyricWords = new String[0];
	private static long lyricSince, lyricLastFrame;
	private static double lyricX, lyricY, lyricZ;
	private static float lyricYaw;
	private static String lyricMode = "";

	static void renderSkyLyrics(PoseStack pose, MultiBufferSource.BufferSource buffers,
			SkyLyricsModule mod, Minecraft mc, Camera cam, Vec3 camPos) {
		String mode = mod.mode.get();
		if ("HUD".equals(mode)) return;
		String line = LyricsManager.currentLine();
		long now = System.currentTimeMillis();
		if (!line.equals(lyricLine)) {
			lyricPrev = lyricLine;
			lyricLine = line;
			lyricWords = line.isEmpty() ? new String[0] : line.split("\\s+");
			lyricSince = now;
		}
		float in = Mth.clamp((now - lyricSince) / 320f, 0f, 1f);
		in = in * in * (3f - 2f * in);
		if (line.isEmpty() && in >= 1f) return;

		Font font = mc.font;
		float opacity = mod.opacity.getFloat();
		int rgb = mod.color.getRgb();
		float sizeScale = mod.fontSize.getFloat() / 16f;
		boolean flat = "Flat Block".equals(mode);
		boolean above = "Above Block".equals(mode);

		double tx, ty, tz;
		float scale;
		float targetYaw = mc.player.getYRot();
		if (flat || above) {
			BlockPos bp = mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK
					? bhr.getBlockPos() : mc.player.blockPosition().below();
			tx = bp.getX() + 0.5;
			ty = bp.getY() + (flat ? 1.03 : 1.78);
			tz = bp.getZ() + 0.5;
			scale = (flat ? 0.022f : 0.026f) * sizeScale;
		} else {
			double yaw = Math.toRadians(targetYaw);
			tx = mc.player.getX() - Math.sin(yaw) * 16.0;
			ty = mc.player.getY() + 10.0 + mod.heightPct.getFloat() * 24.0;
			tz = mc.player.getZ() + Math.cos(yaw) * 16.0;
			scale = 0.088f * sizeScale;
		}

		// якорь догоняет цель плавно; при долгой паузе или смене режима прыгает сразу
		long dt = now - lyricLastFrame;
		lyricLastFrame = now;
		double k = dt > 250 || !mode.equals(lyricMode) ? 1.0 : 1.0 - Math.exp(-dt / (flat || above ? 90.0 : 420.0));
		lyricMode = mode;
		lyricX += (tx - lyricX) * k;
		lyricY += (ty - lyricY) * k;
		lyricZ += (tz - lyricZ) * k;
		lyricYaw += Mth.wrapDegrees(targetYaw - lyricYaw) * (float) k;

		pose.pushPose();
		pose.translate(lyricX - camPos.x, lyricY - camPos.y + Math.sin((now % 100_000L) * 0.0012) * scale * 1.6, lyricZ - camPos.z);
		if (flat) {
			pose.mulPose(Axis.YP.rotationDegrees(-lyricYaw));
			pose.mulPose(Axis.XP.rotationDegrees(90f));
		} else {
			pose.mulPose(cam.rotation());
		}
		// Подложка строго позади текста: у билборда это -Z, у лежащего на блоке +Z
		float back = flat ? 0.006f : -scale * 1.5f;
		float lineW = font.width(line);
		if (!line.isEmpty()) {
			Matrix4f m = pose.last().pose();
			float bw = (lineW * 0.5f + 12f) * scale, bh = 10f * scale, a = opacity * in;
			if (flat || above) {
				int c = argb(0x07120D, 0.55f * a);
				quad(faces(buffers), m, -bw, -bh, back, c, bw, -bh, back, c, bw, bh, back, c, -bw, bh, back, c);
			}
			int accent = above ? ThemeManager.accentStartRgb() : ThemeManager.accentHoverRgb();
			VertexConsumer g = glow(buffers);
			int mid = argb(accent, 0.16f * a), none = argb(accent, 0f);
			if (!flat) {
				quad(g, m, -bw, 0f, back, mid, bw, 0f, back, mid, bw, bh * 1.8f, back, none, -bw, bh * 1.8f, back, none);
				quad(g, m, -bw, -bh * 1.8f, back, none, bw, -bh * 1.8f, back, none, bw, 0f, back, mid, -bw, 0f, back, mid);
			}
		}
		buffers.endBatch(CrolRenderTypes.FACES);
		buffers.endBatch(CrolRenderTypes.GLOW);

		// У билборда ось X не отражается (как у ванильных неймтегов), у лежащего текста отражается
		pose.scale(flat ? -scale : scale, -scale, scale);
		Matrix4f tm = pose.last().pose();
		Font.DisplayMode dm = flat ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH;

		// уходящая строка всплывает и гаснет
		if (!lyricPrev.isEmpty() && in < 1f) {
			text(font, buffers, tm, lyricPrev, -font.width(lyricPrev) * 0.5f, -4f - in * 11f, rgb, opacity * (1f - in) * 0.7f, dm);
		}

		if (!line.isEmpty()) {
			float rise = (1f - in) * 8f;
			if (mod.wordFade.isEnabled() && lyricWords.length > 0) {
				float prog = SkyLyricsModule.lineProgress();
				float end = Mth.clamp(1f - (prog - 0.86f) / 0.14f, 0.25f, 1f);
				float space = font.width(" ");
				float total = -space;
				for (String word : lyricWords) total += font.width(word) + space;
				float x = -total * 0.5f;
				for (int i = 0; i < lyricWords.length; i++) {
					float local = (prog - i / (float) lyricWords.length * 0.72f) / 0.22f;
					float w = Mth.clamp(local, 0f, 1f);
					w = w * w * (3f - 2f * w);
					int col = local >= 0f && local <= 1.15f ? mix(rgb, ThemeManager.accentHoverRgb(), 0.45f) : rgb;
					text(font, buffers, tm, lyricWords[i], x, -4f + rise + (1f - w) * 2.5f, col, opacity * in * end * (0.22f + 0.78f * w), dm);
					x += font.width(lyricWords[i]) + space;
				}
			} else {
				text(font, buffers, tm, line, -lineW * 0.5f, -4f + rise, rgb, opacity * in, dm);
			}
			String next = LyricsManager.nextLine();
			if (!next.isEmpty() && !above) {
				pose.scale(0.68f, 0.68f, 0.68f);
				text(font, buffers, pose.last().pose(), next, -font.width(next) * 0.5f, 14f, rgb, opacity * in * 0.4f, dm);
			}
		}
		pose.popPose();
		buffers.endBatch();
	}

	private static void text(Font font, MultiBufferSource.BufferSource buffers, Matrix4f m, String s,
			float x, float y, int rgb, float alpha, Font.DisplayMode mode) {
		int color = argb(rgb, alpha);
		// почти нулевую альфу Font трактует как непрозрачный цвет и текст мигает
		if ((color >>> 24) < 8) return;
		font.drawInBatch(s, x, y, color, false, m, buffers, mode, 0, LightTexture.FULL_BRIGHT);
	}
}
