package crolclient.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import crolclient.client.modules.cosmetics.Aura;
import crolclient.client.modules.cosmetics.BackSword;
import crolclient.client.modules.cosmetics.Wings;
import crolclient.client.modules.render.Breadcrumbs;
import crolclient.client.modules.render.ChinaHat;
import crolclient.client.modules.render.HitBubbles;
import crolclient.client.modules.render.JumpCircle;
import crolclient.client.modules.render.Predictions;
import crolclient.client.modules.render.TargetESP;
import crolclient.client.modules.render.Trails;
import crolclient.client.modules.world.BlockOutline;
import crolclient.client.modules.world.Snowfall;
import crolclient.client.render.CrolDraw;
import crolclient.client.waypoints.WaypointManager;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WorldRender3D {
	private WorldRender3D() {
	}

	public static void renderWorld(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return;
		PoseStack pose = context.matrices();
		if (pose == null) return;

		ChinaHat hat = ChinaHat.instance();
		Wings wings = Wings.instance();
		Aura aura = Aura.instance();
		BackSword sword = BackSword.instance();
		JumpCircle jc = JumpCircle.instance();
		Trails tr = Trails.instance();
		TargetESP esp = TargetESP.instance();
		BlockOutline bo = BlockOutline.instance();
		Snowfall snow = Snowfall.instance();
		Predictions pred = Predictions.instance();
		HitBubbles hb = HitBubbles.instance();
		Breadcrumbs bc = Breadcrumbs.instance();
		WaypointManager.Waypoint wp = WaypointManager.activeGps();

		boolean any = (hat != null && hat.enabled)
			|| (wings != null && wings.enabled)
			|| (aura != null && aura.enabled)
			|| (sword != null && sword.enabled)
			|| (jc != null && jc.enabled)
			|| (tr != null && tr.enabled)
			|| (esp != null && esp.enabled)
			|| (bo != null && bo.enabled)
			|| (pred != null && pred.enabled)
			|| (hb != null && hb.enabled)
			|| (bc != null && bc.enabled)
			|| (wp != null);
		if (!any) return;

		Camera cam = context.gameRenderer().getMainCamera();
		Vec3 camPos = cam.position();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

		try {
			if (bo != null && bo.enabled) renderBlockOutline(pose, buffers, bo, mc, camPos);
			if (snow != null && snow.enabled) renderSnowfall(pose, buffers, snow, cam, camPos);
			if (jc != null && jc.enabled) renderJumpCircles(pose, buffers, jc, camPos);
			if (tr != null && tr.enabled) renderTrails(pose, buffers, tr, cam, camPos);
			if (bc != null && bc.enabled) renderBreadcrumbs(pose, buffers, bc, camPos);
			if (hb != null && hb.enabled) renderHitBubbles(pose, buffers, hb, camPos);
			if (pred != null && pred.enabled) renderPredictions(pose, buffers, pred, mc, camPos, partial);
			if (esp != null && esp.enabled) renderTargetEsp(pose, buffers, esp, camPos, partial);
			if (hat != null && hat.enabled) renderHats(pose, buffers, hat, mc, camPos, partial);
			if (wings != null && wings.enabled) renderWings(pose, buffers, wings, mc, camPos, partial);
			if (aura != null && aura.enabled) renderAura(pose, buffers, aura, mc, camPos, partial);
			if (sword != null && sword.enabled) renderBackSword(pose, buffers, sword, mc, camPos, partial);
			if (wp != null) renderWaypointBeacon(pose, buffers, wp, camPos);

			buffers.endBatch(CrolRenderTypes.FACES);
			buffers.endBatch(CrolRenderTypes.GLOW);
		} catch (Throwable ignored) {
		}
	}

	private static void quad(VertexConsumer vc, Matrix4f mat,
			float x0, float y0, float z0, int c0,
			float x1, float y1, float z1, int c1,
			float x2, float y2, float z2, int c2,
			float x3, float y3, float z3, int c3) {
		vc.addVertex(mat, x0, y0, z0).setColor(c0);
		vc.addVertex(mat, x1, y1, z1).setColor(c1);
		vc.addVertex(mat, x2, y2, z2).setColor(c2);
		vc.addVertex(mat, x3, y3, z3).setColor(c3);
	}

	private static void ringAnnulus(VertexConsumer vc, Matrix4f mat,
			float y, float innerR, float outerR, int segs,
			float phase, int innerCol, int outerCol) {
		for (int i = 0; i < segs; i++) {
			double a0 = (Math.PI * 2.0 * i) / segs + phase;
			double a1 = (Math.PI * 2.0 * (i + 1)) / segs + phase;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
			float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			quad(vc, mat,
				c0 * innerR, y, s0 * innerR, innerCol,
				c1 * innerR, y, s1 * innerR, innerCol,
				c1 * outerR, y, s1 * outerR, outerCol,
				c0 * outerR, y, s0 * outerR, outerCol);
		}
	}

	private static void renderHats(PoseStack pose, MultiBufferSource.BufferSource buffers,
			ChinaHat hat, Minecraft mc, Vec3 camPos, float partial) {
		if (mc.player.isInvisible()) return;
		if (!hat.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

		double px = mc.player.xo + (mc.player.getX() - mc.player.xo) * partial - camPos.x;
		double py = mc.player.yo + (mc.player.getY() - mc.player.yo) * partial + mc.player.getBbHeight() + 0.04 - camPos.y;
		double pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * partial - camPos.z;
		float r = hat.radius.getFloat();
		float h = hat.height.getFloat();
		float alpha = hat.opacity.getFloat();
		int rgb = hat.color.getRgb();
		float phase = (float) (System.currentTimeMillis() * 0.0012 * hat.rotateSpeed.get());
		String style = hat.style.get();

		pose.pushPose();
		pose.translate(px, py, pz);
		Matrix4f mat = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);

				if ("Santa".equals(style)) {
			pose.mulPose(Axis.YP.rotationDegrees(-mc.player.getYRot()));
			Matrix4f sm = pose.last().pose();
			VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
			int segs = 24;
			float baseR = Math.max(0.32f, r * 0.62f);
			int furCol = CrolDraw.withAlpha(0xF7FBFF, Math.min(1f, alpha + 0.12f));
			int furShade = CrolDraw.withAlpha(0xD8E2EC, Math.min(1f, alpha + 0.08f));
			int redBase = CrolDraw.withAlpha(0xD92332, alpha);
			int redTip = CrolDraw.withAlpha(0xFF4252, alpha);

			// 1) Fluffy white fur rim band (3D cylinder ring)
			float bandH = 0.095f;
			for (int i = 0; i < segs; i++) {
				double a0 = (Math.PI * 2.0 * i) / segs;
				double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
				float x0 = (float) Math.cos(a0) * baseR, z0 = (float) Math.sin(a0) * baseR;
				float x1 = (float) Math.cos(a1) * baseR, z1 = (float) Math.sin(a1) * baseR;
				quad(faces, sm, x0, -0.02f, z0, furShade, x1, -0.02f, z1, furShade, x1, bandH, z1, furCol, x0, bandH, z0, furCol);
			}

			// 2) Curved drooping crimson-red 3D cone (stacked tapering quad rings)
			int layers = 6;
			float prevR = baseR * 0.94f, prevY = bandH - 0.01f, prevZ = 0f;
			for (int l = 1; l <= layers; l++) {
				float f = l / (float) layers;
				float nextR = baseR * 0.94f * (1.0f - f * 0.92f);
				float nextY = bandH + h * 1.45f * (float) Math.sin(f * Math.PI * 0.56);
				float nextZ = -f * f * 0.42f; // droops gracefully backward
				int c0 = CrolDraw.lerpColor(redBase, redTip, (l - 1) / (float) layers);
				int c1 = CrolDraw.lerpColor(redBase, redTip, f);
				for (int i = 0; i < segs; i++) {
					double a0 = (Math.PI * 2.0 * i) / segs;
					double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
					float cx0 = (float) Math.cos(a0), sz0 = (float) Math.sin(a0);
					float cx1 = (float) Math.cos(a1), sz1 = (float) Math.sin(a1);
					quad(faces, sm,
						cx0 * prevR, prevY, sz0 * prevR + prevZ, c0,
						cx1 * prevR, prevY, sz1 * prevR + prevZ, c0,
						cx1 * nextR, nextY, sz1 * nextR + nextZ, c1,
						cx0 * nextR, nextY, sz0 * nextR + nextZ, c1);
				}
				prevR = nextR; prevY = nextY; prevZ = nextZ;
			}

			// 3) Fluffy white 3D pom-pom cube/octahedron at drooping tip
			float pr = 0.078f;
			float py0 = prevY - pr, py1 = prevY + pr;
			float pz0 = prevZ - pr, pz1 = prevZ + pr;
			quad(faces, sm, -pr, py0, pz0, furShade, pr, py0, pz0, furShade, pr, py1, pz0, furCol, -pr, py1, pz0, furCol);
			quad(faces, sm, -pr, py0, pz1, furShade, -pr, py1, pz1, furCol, pr, py1, pz1, furCol, pr, py0, pz1, furShade);
			quad(faces, sm, -pr, py0, pz0, furShade, -pr, py1, pz0, furCol, -pr, py1, pz1, furCol, -pr, py0, pz1, furShade);
			quad(faces, sm, pr, py0, pz0, furShade, pr, py0, pz1, furShade, pr, py1, pz1, furCol, pr, py1, pz0, furCol);
			quad(faces, sm, -pr, py1, pz0, furCol, pr, py1, pz0, furCol, pr, py1, pz1, furCol, -pr, py1, pz1, furCol);
			quad(faces, sm, -pr, py0, pz0, furShade, -pr, py0, pz1, furShade, pr, py0, pz1, furShade, pr, py0, pz0, furShade);
		} else if ("Halo".equals(style)) {
			float y = 0.22f + 0.03f * (float) Math.sin(phase * 2.5f);
			int bright = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.45f), alpha);
			int clear = CrolDraw.withAlpha(rgb, 0.0f);
			ringAnnulus(glow, mat, y, r * 0.55f, r * 0.78f, 36, phase, clear, bright);
			ringAnnulus(glow, mat, y, r * 0.78f, r * 0.96f, 36, phase, bright, clear);
		} else if ("Crown".equals(style)) {
			int pts = 8;
			float cr = r * 0.62f;
			int baseC = CrolDraw.withAlpha(rgb, alpha);
			int tipC = CrolDraw.withAlpha(0xFFE066, alpha);
			VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
			for (int i = 0; i < pts; i++) {
				double a0 = (Math.PI * 2.0 * i) / pts + phase * 0.6;
				double a1 = (Math.PI * 2.0 * (i + 1)) / pts + phase * 0.6;
				double am = (a0 + a1) * 0.5;
				quad(faces, mat,
					(float) Math.cos(a0) * cr, 0.05f, (float) Math.sin(a0) * cr, baseC,
					(float) Math.cos(a1) * cr, 0.05f, (float) Math.sin(a1) * cr, baseC,
					(float) Math.cos(am) * cr, 0.05f + h, (float) Math.sin(am) * cr, tipC,
					(float) Math.cos(am) * cr, 0.05f + h, (float) Math.sin(am) * cr, tipC);
			}
		} else if ("Horns".equals(style)) {
			pose.mulPose(Axis.YP.rotationDegrees(-mc.player.getYRot()));
			Matrix4f hm = pose.last().pose();
			VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
			int cBase = CrolDraw.withAlpha(rgb, alpha);
			int cTip = CrolDraw.withAlpha(0xFFFFFF, alpha);
			for (float side : new float[]{-1f, 1f}) {
				quad(faces, hm,
					side * 0.22f, -0.02f, 0.05f, cBase,
					side * 0.28f, -0.02f, -0.05f, cBase,
					side * 0.42f, 0.26f, -0.08f, cTip,
					side * 0.42f, 0.26f, -0.08f, cTip);
			}
		} else {
			int segs = 48;
			VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
			int apexCol = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.42f), alpha * 0.85f);
			for (int i = 0; i < segs; i++) {
				float t0 = (float) i / segs;
				float t1 = (float) (i + 1) / segs;
				double a0 = t0 * Math.PI * 2.0 + phase;
				double a1 = t1 * Math.PI * 2.0 + phase;
				int rim0 = CrolDraw.withAlpha(rgb, alpha * 0.68f);
				quad(faces, mat,
					(float) Math.cos(a0) * r, 0f, (float) Math.sin(a0) * r, rim0,
					(float) Math.cos(a1) * r, 0f, (float) Math.sin(a1) * r, rim0,
					0f, h, 0f, apexCol,
					0f, h, 0f, apexCol);
			}
			int rimGlowInner = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.35f), alpha * 0.9f);
			ringAnnulus(glow, mat, 0.002f, Math.max(0.05f, r - 0.055f), r + 0.03f, segs, phase, rimGlowInner, CrolDraw.withAlpha(rgb, 0f));
		}
		pose.popPose();
	}

	private static void renderWings(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Wings wings, Minecraft mc, Vec3 camPos, float partial) {
		if (mc.player.isInvisible()) return;
		if (!wings.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

		double px = mc.player.xo + (mc.player.getX() - mc.player.xo) * partial - camPos.x;
		double py = mc.player.yo + (mc.player.getY() - mc.player.yo) * partial + 1.15 - camPos.y;
		double pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * partial - camPos.z;
		float flap = (float) Math.sin(System.currentTimeMillis() * 0.004 * wings.flapSpeed.get()) * 24f;
		float sc = wings.scale.getFloat();
		int cIn = CrolDraw.withAlpha(wings.color.getRgb(), wings.opacity.getFloat());
		int cOut = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | wings.color.getRgb(), 0xFFFFFFFF, 0.4f), wings.opacity.getFloat() * 0.45f);

		pose.pushPose();
		pose.translate(px, py, pz);
		pose.mulPose(Axis.YP.rotationDegrees(-mc.player.yBodyRot));
		pose.translate(0, 0, -0.22);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		for (float side : new float[]{-1f, 1f}) {
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(side * (22f + flap)));
			Matrix4f m = pose.last().pose();
			quad(faces, m,
				0f, 0.18f * sc, 0f, cIn,
				0f, -0.22f * sc, 0f, cIn,
				side * 0.95f * sc, -0.05f * sc, -0.18f * sc, cOut,
				side * 1.15f * sc, 0.48f * sc, -0.10f * sc, cOut);
			pose.popPose();
		}
		pose.popPose();
	}

	private static void renderAura(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Aura aura, Minecraft mc, Vec3 camPos, float partial) {
		if (mc.player.isInvisible()) return;
		if (!aura.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

		double px = mc.player.xo + (mc.player.getX() - mc.player.xo) * partial - camPos.x;
		double py = mc.player.yo + (mc.player.getY() - mc.player.yo) * partial - camPos.y;
		double pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * partial - camPos.z;
		float t = (float) (System.currentTimeMillis() * 0.0015 * aura.speed.get());
		float r = aura.radius.getFloat();
		int rgb = aura.color.getRgb();
		int bright = CrolDraw.withAlpha(rgb, aura.opacity.getFloat());
		int clear = CrolDraw.withAlpha(rgb, 0f);

		pose.pushPose();
		pose.translate(px, py, pz);
		Matrix4f m = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		ringAnnulus(glow, m, 0.18f + 0.12f * (float) Math.sin(t * 2f), r * 0.72f, r, 36, t, clear, bright);
		ringAnnulus(glow, m, 1.05f - 0.12f * (float) Math.sin(t * 2f), r * 0.65f, r * 0.92f, 36, -t * 1.3f, clear, bright);
		pose.popPose();
	}

	private static void renderBackSword(PoseStack pose, MultiBufferSource.BufferSource buffers,
			BackSword sword, Minecraft mc, Vec3 camPos, float partial) {
		if (mc.player.isInvisible()) return;
		if (!sword.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

		double px = mc.player.xo + (mc.player.getX() - mc.player.xo) * partial - camPos.x;
		double py = mc.player.yo + (mc.player.getY() - mc.player.yo) * partial + 1.1 - camPos.y;
		double pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * partial - camPos.z;
		float sc = sword.scale.getFloat();
		int col = CrolDraw.withAlpha(sword.color.getRgb(), 0.92f);
		int edge = CrolDraw.withAlpha(0xFFFFFF, 0.85f);
		int hilt = 0xFF2B2D2C;

		pose.pushPose();
		pose.translate(px, py, pz);
		pose.mulPose(Axis.YP.rotationDegrees(-mc.player.yBodyRot));
		pose.translate(0, 0, -0.24);
		pose.mulPose(Axis.ZP.rotationDegrees(sword.angle.getFloat()));
		Matrix4f m = pose.last().pose();
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		// Stylized 3D blade + guard + hilt
		quad(faces, m, -0.045f * sc, -0.55f * sc, 0f, col, 0.045f * sc, -0.55f * sc, 0f, col, 0.025f * sc, 0.55f * sc, 0f, edge, -0.025f * sc, 0.55f * sc, 0f, edge);
		quad(faces, m, -0.16f * sc, -0.55f * sc, 0f, hilt, 0.16f * sc, -0.55f * sc, 0f, hilt, 0.16f * sc, -0.49f * sc, 0f, hilt, -0.16f * sc, -0.49f * sc, 0f, hilt);
		quad(faces, m, -0.03f * sc, -0.82f * sc, 0f, hilt, 0.03f * sc, -0.82f * sc, 0f, hilt, 0.03f * sc, -0.55f * sc, 0f, hilt, -0.03f * sc, -0.55f * sc, 0f, hilt);
		pose.popPose();
	}

	private static void renderWaypointBeacon(PoseStack pose, MultiBufferSource.BufferSource buffers,
			WaypointManager.Waypoint wp, Vec3 camPos) {
		double dx = wp.x - camPos.x;
		double dy = wp.y - camPos.y;
		double dz = wp.z - camPos.z;
		Matrix4f m = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		int bot = CrolDraw.withAlpha(wp.color, 0.65f);
		int top = CrolDraw.withAlpha(wp.color, 0.0f);
		float r = 0.22f;
		quad(glow, m, (float) dx - r, (float) dy, (float) dz, bot, (float) dx + r, (float) dy, (float) dz, bot, (float) dx + r, (float) dy + 60f, (float) dz, top, (float) dx - r, (float) dy + 60f, (float) dz, top);
		quad(glow, m, (float) dx, (float) dy, (float) dz - r, bot, (float) dx, (float) dy, (float) dz + r, bot, (float) dx, (float) dy + 60f, (float) dz + r, top, (float) dx, (float) dy + 60f, (float) dz - r, top);
	}

	private static void renderJumpCircles(PoseStack pose, MultiBufferSource.BufferSource buffers,
			JumpCircle jc, Vec3 camPos) {
		long now = System.currentTimeMillis();
		long lifeMs = (long) (950.0 / Math.max(0.25, jc.speed.get()));
		int rgb = jc.color.getRgb();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		int segs = 40;
		for (JumpCircle.Circle c : JumpCircle.circles()) {
			float t = Math.min(1f, (now - c.bornMs()) / (float) lifeMs);
			if (t >= 1f) continue;
			float eased = 1f - (1f - t) * (1f - t) * (1f - t);
			float r = c.maxRadius() * (0.18f + 0.82f * eased);
			float alpha = (1f - t) * (1f - t) * 0.92f;
			if (alpha <= 0.01f) continue;
			pose.pushPose();
			pose.translate(c.pos().x - camPos.x, c.pos().y + 0.035 - camPos.y, c.pos().z - camPos.z);
			Matrix4f mat = pose.last().pose();
			float thick = Math.max(0.08f, r * 0.24f);
			int bright = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.30f), alpha);
			int clear = CrolDraw.withAlpha(rgb, 0.0f);
			ringAnnulus(glow, mat, 0f, Math.max(0.02f, r - thick), r, segs, t * 1.6f, clear, bright);
			ringAnnulus(glow, mat, 0f, r, r + thick * 0.65f, segs, t * 1.6f, bright, clear);
			pose.popPose();
		}
	}

	private static void renderTrails(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Trails tr, Camera cam, Vec3 camPos) {
		List<Trails.Point> pts = new ArrayList<>(Trails.points());
		int total = pts.size();
		if (total < 2) return;
		int rgb = tr.color.getRgb();
		boolean ribbon = tr.mode.is("Ribbon");
		float baseW = Math.max(0.04f, tr.width.getFloat() * 0.14f);
		Matrix4f mat = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		double yawRad = Math.toRadians(cam.yRot());
		Vector3f right = new Vector3f((float) -Math.cos(yawRad), 0f, (float) -Math.sin(yawRad));
		for (int i = 0; i < total - 1; i++) {
			float t0 = (float) i / (total - 1);
			float t1 = (float) (i + 1) / (total - 1);
			Vec3 p0 = pts.get(i).pos();
			Vec3 p1 = pts.get(i + 1).pos();
			float x0 = (float) (p0.x - camPos.x), y0 = (float) (p0.y - camPos.y), z0 = (float) (p0.z - camPos.z);
			float x1 = (float) (p1.x - camPos.x), y1 = (float) (p1.y - camPos.y), z1 = (float) (p1.z - camPos.z);
			if (ribbon) {
				float w0 = baseW * (0.25f + 0.75f * t0);
				float w1 = baseW * (0.25f + 0.75f * t1);
				int c0 = CrolDraw.withAlpha(rgb, t0 * 0.78f);
				int c1 = CrolDraw.withAlpha(rgb, t1 * 0.78f);
				quad(glow, mat, x0, y0 - w0, z0, c0, x1, y1 - w1, z1, c1, x1, y1 + w1, z1, c1, x0, y0 + w0, z0, c0);
			} else {
				float s = Math.max(0.04f, baseW * 0.85f * t1);
				int c = CrolDraw.withAlpha(rgb, t1 * 0.85f);
				quad(glow, mat, x1 - right.x * s, y1 - s, z1 - right.z * s, c, x1 + right.x * s, y1 - s, z1 + right.z * s, c, x1 + right.x * s, y1 + s, z1 + right.z * s, c, x1 - right.x * s, y1 + s, z1 - right.z * s, c);
			}
		}
	}

	private static void renderBreadcrumbs(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Breadcrumbs bc, Vec3 camPos) {
		List<Vec3> pts = Breadcrumbs.points();
		int total = pts.size();
		if (total == 0) return;
		Matrix4f mat = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		int rgb = bc.color.getRgb();
		for (int i = 0; i < total; i++) {
			float t = (float) (i + 1) / total;
			Vec3 p = pts.get(i);
			float x = (float) (p.x - camPos.x), y = (float) (p.y - camPos.y), z = (float) (p.z - camPos.z);
			float s = 0.08f + 0.08f * t;
			int c = CrolDraw.withAlpha(rgb, t * 0.72f);
			quad(glow, mat, x - s, y, z - s, c, x + s, y, z - s, c, x + s, y, z + s, c, x - s, y, z + s, c);
		}
	}

	private static void renderHitBubbles(PoseStack pose, MultiBufferSource.BufferSource buffers,
			HitBubbles hb, Vec3 camPos) {
		long now = System.currentTimeMillis();
		int rgb = hb.color.getRgb();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		for (HitBubbles.Bubble b : HitBubbles.bubbles()) {
			float t = Math.min(1f, (now - b.bornMs()) / 650f);
			float r = hb.radius.getFloat() * (0.25f + 0.75f * t);
			float a = (1f - t) * 0.9f;
			pose.pushPose();
			pose.translate(b.pos().x - camPos.x, b.pos().y - camPos.y, b.pos().z - camPos.z);
			ringAnnulus(glow, pose.last().pose(), 0f, Math.max(0.02f, r - 0.12f), r, 24, t * 2f, CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(rgb, a));
			pose.popPose();
		}
	}

	private static void renderPredictions(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Predictions pred, Minecraft mc, Vec3 camPos, float partial) {
		Item held = mc.player.getMainHandItem().getItem();
		boolean isPearl = held instanceof EnderpearlItem;
		boolean isSnow = held instanceof SnowballItem;
		boolean isPotion = held instanceof SplashPotionItem;
		boolean isBow = held instanceof BowItem;
		if (!isPearl && !isSnow && !isPotion && !isBow) return;

		double speed = isBow ? 3.0 : (isPotion ? 0.5 : 1.5);
		double gravity = isBow ? 0.05 : (isPotion ? 0.05 : 0.03);
		Vec3 look = mc.player.getViewVector(partial).scale(speed);
		Vec3 cur = mc.player.getEyePosition(partial).add(0, -0.1, 0);
		Matrix4f mat = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		float w = pred.width.getFloat();
		int col = CrolDraw.withAlpha(pred.color.getRgb(), 0.80f);

		for (int i = 0; i < 45; i++) {
			Vec3 next = cur.add(look);
			look = new Vec3(look.x * 0.99, look.y * 0.99 - gravity, look.z * 0.99);
			quad(glow, mat,
				(float) (cur.x - camPos.x), (float) (cur.y - camPos.y - w), (float) (cur.z - camPos.z), col,
				(float) (next.x - camPos.x), (float) (next.y - camPos.y - w), (float) (next.z - camPos.z), col,
				(float) (next.x - camPos.x), (float) (next.y - camPos.y + w), (float) (next.z - camPos.z), col,
				(float) (cur.x - camPos.x), (float) (cur.y - camPos.y + w), (float) (cur.z - camPos.z), col);
			cur = next;
		}
	}

	private static void renderTargetEsp(PoseStack pose, MultiBufferSource.BufferSource buffers,
			TargetESP esp, Vec3 camPos, float partial) {
		Entity target = TargetESP.activeTarget();
		if (target == null) return;
		double tx = target.xo + (target.getX() - target.xo) * partial - camPos.x;
		double ty = target.yo + (target.getY() - target.yo) * partial - camPos.y;
		double tz = target.zo + (target.getZ() - target.zo) * partial - camPos.z;
		double tSec = System.currentTimeMillis() * 0.001 * esp.speed.get();
		float wave = (float) (Math.sin(tSec * 2.8) * 0.5 + 0.5);
		float h = target.getBbHeight();
		float rad = esp.radius.getFloat() * (esp.style.is("Pulse") ? (0.88f + 0.24f * wave) : 1.0f);
		float yOff = h * (esp.style.is("Ring") ? 0.5f : (0.12f + 0.78f * wave));
		int rgb = esp.color.getRgb();
		pose.pushPose();
		pose.translate(tx, ty, tz);
		Matrix4f mat = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		int bright = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.30f), 0.90f);
		int clear = CrolDraw.withAlpha(rgb, 0.0f);
		ringAnnulus(glow, mat, yOff, Math.max(0.05f, rad - 0.14f), rad, 36, (float) (tSec * 1.8), clear, bright);
		ringAnnulus(glow, mat, yOff, rad, rad + 0.08f, 36, (float) (tSec * 1.8), bright, clear);
		pose.popPose();
	}

	private static void renderBlockOutline(PoseStack pose, MultiBufferSource.BufferSource buffers,
			BlockOutline bo, Minecraft mc, Vec3 camPos) {
		HitResult hit = mc.hitResult;
		if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK) return;
		BlockPos bp = bhr.getBlockPos();
		BlockState state = mc.level.getBlockState(bp);
		if (state.isAir()) return;
		VoxelShape shape = state.getShape(mc.level, bp);
		if (shape.isEmpty()) return;
		AABB box = shape.bounds().move(bp).inflate(0.004);
		float x0 = (float) (box.minX - camPos.x), y0 = (float) (box.minY - camPos.y), z0 = (float) (box.minZ - camPos.z);
		float x1 = (float) (box.maxX - camPos.x), y1 = (float) (box.maxY - camPos.y), z1 = (float) (box.maxZ - camPos.z);
		int rgb = bo.color.getRgb();
		float pulse = bo.pulse.isEnabled() ? (0.78f + 0.22f * (float) Math.sin(System.currentTimeMillis() * 0.005)) : 1.0f;
		int fill = CrolDraw.withAlpha(rgb, bo.fillAlpha.getFloat() * pulse);
		int edge = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.35f), Math.min(1f, bo.fillAlpha.getFloat() * 2.4f + 0.28f) * pulse);
		float e = 0.012f;
		Matrix4f mat = pose.last().pose();
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		quad(faces, mat, x0, y0, z0, fill, x1, y0, z0, fill, x1, y0, z1, fill, x0, y0, z1, fill);
		quad(faces, mat, x0, y1, z0, fill, x0, y1, z1, fill, x1, y1, z1, fill, x1, y1, z0, fill);
		quad(faces, mat, x0, y0, z0, fill, x0, y1, z0, fill, x1, y1, z0, fill, x1, y0, z0, fill);
		quad(faces, mat, x0, y0, z1, fill, x1, y0, z1, fill, x1, y1, z1, fill, x0, y1, z1, fill);
		quad(faces, mat, x0, y0, z0, fill, x0, y0, z1, fill, x0, y1, z1, fill, x0, y1, z0, fill);
		quad(faces, mat, x1, y0, z0, fill, x1, y1, z0, fill, x1, y1, z1, fill, x1, y0, z1, fill);
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		for (float y : new float[]{y0, y1}) {
			quad(glow, mat, x0, y, z0, edge, x1, y, z0, edge, x1, y, z0 + e, edge, x0, y, z0 + e, edge);
			quad(glow, mat, x0, y, z1 - e, edge, x1, y, z1 - e, edge, x1, y, z1, edge, x0, y, z1, edge);
			quad(glow, mat, x0, y, z0, edge, x0 + e, y, z0, edge, x0 + e, y, z1, edge, x0, y, z1, edge);
			quad(glow, mat, x1 - e, y, z0, edge, x1, y, z0, edge, x1, y, z1, edge, x1 - e, y, z1, edge);
		}
	}

	private static void renderSnowfall(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Snowfall snow, Camera cam, Vec3 camPos) {
		int count = Math.max(20, Math.min(240, (int) Math.round(snow.density.get())));
		float speed = snow.speed.getFloat();
		float sz = snow.size.getFloat();
		float wind = snow.wind.getFloat();
		int rgb = snow.color.getRgb();
		double t = System.currentTimeMillis() * 0.001;

		double yawRad = Math.toRadians(cam.yRot());
		float rx = (float) Math.cos(yawRad);
		float rz = (float) Math.sin(yawRad);

		double spanXZ = 18.0;
		double spanY = 14.0;
		Matrix4f mat = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);

		for (int i = 0; i < count; i++) {
			double seed = i * 12.9898;
			double h1 = frac(Math.sin(seed + 1.23) * 43758.5453);
			double h2 = frac(Math.sin(seed + 4.56) * 43758.5453);
			double h3 = frac(Math.sin(seed + 7.89) * 43758.5453);

			double worldX = camPos.x + (h1 - 0.5) * spanXZ + Math.sin(t * (0.8 + h3) + i) * wind * 2.2;
			double worldZ = camPos.z + (h2 - 0.5) * spanXZ + Math.cos(t * (0.7 + h1) + i) * wind * 1.6;
			double fallOffset = ((t * speed * (0.85 + h3 * 0.55) + h2 * spanY) % spanY);
			double worldY = camPos.y + spanY * 0.5 - fallOffset;

			// Wrap cleanly around player camera box
			double dx = wrap(worldX - camPos.x, spanXZ);
			double dy = worldY - camPos.y;
			double dz = wrap(worldZ - camPos.z, spanXZ);

			float fadeY = (float) Math.max(0.0, Math.min(1.0, (spanY * 0.5 - Math.abs(dy)) / 2.2));
			int col = CrolDraw.withAlpha(rgb, (0.48f + (float) h3 * 0.38f) * fadeY);
			float s = sz * (0.75f + (float) h1 * 0.65f);

			float cx = (float) dx, cy = (float) dy, cz = (float) dz;
			float ux = rx * s, uz = rz * s;
			quad(glow, mat,
				cx - ux, cy - s, cz - uz, col,
				cx + ux, cy - s, cz + uz, col,
				cx + ux, cy + s, cz + uz, col,
				cx - ux, cy + s, cz - uz, col);
		}
	}

	private static double frac(double v) { return v - Math.floor(v); }
	private static double wrap(double v, double span) {
		double half = span * 0.5;
		while (v > half) v -= span;
		while (v < -half) v += span;
		return v;
	}
}
