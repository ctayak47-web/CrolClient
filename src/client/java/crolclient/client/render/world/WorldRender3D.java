package crolclient.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import crolclient.client.modules.cosmetics.Aura;
import crolclient.client.modules.cosmetics.BackSword;
import crolclient.client.modules.cosmetics.Wings;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.gui.Font;
import crolclient.client.theme.ThemeManager;
import crolclient.client.media.LyricsManager;
import crolclient.client.modules.media.SkyLyricsModule;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import crolclient.client.modules.world.Fireflies;
import crolclient.client.modules.world.ShootingStars;
import crolclient.client.modules.world.Aurora;
import crolclient.client.modules.render.SpeedLines;
import crolclient.client.modules.render.LandingImpact;
import crolclient.client.modules.render.ProjectileWarning;
import crolclient.client.modules.render.HitboxVisualizer;
import crolclient.client.modules.render.Footprints;
import crolclient.client.modules.cosmetics.Orbitals;
import crolclient.client.modules.cosmetics.Halo;
import crolclient.client.modules.cosmetics.Cape3D;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.util.Mth;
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
import crolclient.client.modules.cosmetics.BackBlades;
import crolclient.client.modules.cosmetics.Companion;
import crolclient.client.modules.cosmetics.DemonHorns;
import crolclient.client.modules.cosmetics.ShieldAura;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Quaternionf;
import crolclient.client.modules.render.KillEffect;
import crolclient.client.modules.render.TotemEffect;
import crolclient.client.render.world.CrolRenderTypes;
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
		Halo halo = Halo.instance();
		Cape3D cape = Cape3D.instance();
		Orbitals orbs = Orbitals.instance();
		BackBlades blades = BackBlades.INSTANCE;
		DemonHorns horns = DemonHorns.INSTANCE;
		Companion pet = Companion.INSTANCE;
		ShieldAura shield = ShieldAura.INSTANCE;
		Footprints fp = Footprints.instance();
		Fireflies ff = Fireflies.instance();
		HitboxVisualizer hbv = HitboxVisualizer.instance();
		ProjectileWarning pw = ProjectileWarning.instance();
		SkyLyricsModule sl = SkyLyricsModule.instance();
		LandingImpact li = LandingImpact.instance();
		SpeedLines spdLines = SpeedLines.instance();
		Aurora aurora = Aurora.instance();
		ShootingStars stars = ShootingStars.instance();
		KillEffect killFx = KillEffect.instance();
		TotemEffect totemFx = TotemEffect.instance();
		List<WaypointManager.Waypoint> allWps = WaypointManager.all();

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
			|| (snow != null && snow.enabled)
			|| (halo != null && halo.enabled)
			|| (cape != null && cape.enabled)
			|| (orbs != null && orbs.enabled)
			|| (blades != null && blades.enabled)
			|| (horns != null && horns.enabled)
			|| (pet != null && pet.enabled)
			|| (shield != null && shield.enabled)
			|| (fp != null && fp.enabled)
			|| (ff != null && ff.enabled)
			|| (hbv != null && hbv.enabled)
			|| (pw != null && pw.enabled)
			|| (sl != null && sl.enabled && !"HUD".equals(sl.mode.get()))
			|| (li != null && li.enabled)
			|| (spdLines != null && spdLines.enabled)
			|| (aurora != null && aurora.enabled)
			|| (stars != null && stars.enabled)
			|| (killFx != null && killFx.enabled)
			|| (totemFx != null && totemFx.enabled)
			|| !allWps.isEmpty();
		if (!any) return;

		Camera cam = context.gameRenderer().getMainCamera();
		Vec3 camPos = cam.position();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

		try {
			if (bo != null && bo.enabled) renderBlockOutline(pose, buffers, bo, mc, camPos);
			if (snow != null && snow.enabled) renderSnowfall(pose, buffers, snow, cam, camPos);
			if (jc != null && jc.enabled) renderJumpCircles(pose, buffers, camPos, partial);
			if (tr != null && tr.enabled) renderTrails(pose, buffers, camPos, partial);
			if (bc != null && bc.enabled) renderBreadcrumbs(pose, buffers, bc, camPos);
			if (hb != null && hb.enabled) renderHitBubbles(pose, buffers, camPos, partial);
			if (pred != null && pred.enabled) renderPredictions(pose, buffers, pred, mc, camPos, partial);
			if (esp != null && esp.enabled) renderTargetEsp(pose, buffers, esp, cam, camPos, partial);
			if (hat != null && hat.enabled) renderHats(pose, buffers, hat, mc, camPos, partial);
			if (wings != null && wings.enabled) renderWings(pose, buffers, camPos, partial);
			if (aura != null && aura.enabled) renderAura(pose, buffers, aura, mc, cam, camPos, partial);
			if (sword != null && sword.enabled) renderBackSword(pose, buffers, sword, mc, camPos, partial);
			if (halo != null && halo.enabled) renderHalo(pose, buffers, halo, mc, camPos, partial);
			if (cape != null && cape.enabled) renderCape3D(pose, buffers, camPos, partial);
			if (orbs != null && orbs.enabled) renderOrbitals(pose, buffers, camPos, partial);
			if (blades != null && blades.enabled) renderBackBlades(pose, buffers, cam, partial);
			if (horns != null && horns.enabled) renderDemonHorns(pose, buffers, cam, partial);
			if (pet != null && pet.enabled) renderCompanion(pose, buffers, cam, partial);
			if (shield != null && shield.enabled) renderShieldAura(pose, buffers, cam, partial);
			if (fp != null && fp.enabled) renderFootprints(pose, buffers, camPos, partial);
			if (ff != null && ff.enabled) renderFireflies(pose, buffers, ff, cam, camPos);
			if (hbv != null && hbv.enabled) renderHitboxes(pose, buffers, hbv, mc, camPos, partial);
			if (pw != null && pw.enabled) renderProjectileWarnings(pose, buffers, pw, mc, cam, camPos, partial);
			if (aurora != null && aurora.enabled) renderAurora(pose, buffers, camPos, partial);
			if (stars != null && stars.enabled) renderShootingStars(pose, buffers, camPos, partial);
			if (li != null && li.enabled) renderLandingImpact(pose, buffers, camPos, partial);
			if (killFx != null && killFx.enabled) renderKillEffect(pose, buffers, camPos, partial);
			if (totemFx != null && totemFx.enabled) renderTotemEffect(pose, buffers, camPos, partial);
			if (spdLines != null && spdLines.enabled) renderSpeedLines(pose, buffers, spdLines, mc, cam);
			if (sl != null && sl.enabled && !"HUD".equals(sl.mode.get())) renderSkyLyrics3D(pose, buffers, sl, mc, cam, camPos);
			if (!allWps.isEmpty()) renderWaypointMarkers(pose, buffers, allWps, cam, camPos);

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

	private static void drawShadedBox(VertexConsumer vc, Matrix4f m,
			float x0, float y0, float z0, float x1, float y1, float z1,
			int topCol, int fbCol, int sideCol) {
		// Top (+Y) & Bottom (-Y)
		quad(vc, m, x0, y1, z0, topCol, x0, y1, z1, topCol, x1, y1, z1, topCol, x1, y1, z0, topCol);
		quad(vc, m, x0, y0, z0, sideCol, x1, y0, z0, sideCol, x1, y0, z1, sideCol, x0, y0, z1, sideCol);
		// Front (+Z) & Back (-Z)
		quad(vc, m, x0, y0, z1, fbCol, x1, y0, z1, fbCol, x1, y1, z1, fbCol, x0, y1, z1, fbCol);
		quad(vc, m, x1, y0, z0, fbCol, x0, y0, z0, fbCol, x0, y1, z0, fbCol, x1, y1, z0, fbCol);
		// Left (-X) & Right (+X)
		quad(vc, m, x0, y0, z0, sideCol, x0, y0, z1, sideCol, x0, y1, z1, sideCol, x0, y1, z0, sideCol);
		quad(vc, m, x1, y0, z1, sideCol, x1, y0, z0, sideCol, x1, y1, z0, sideCol, x1, y1, z1, sideCol);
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
			// Exact 5-box voxel geometry ported from user's santahat.zip (santahat/model.cfg)
			pose.mulPose(Axis.YP.rotationDegrees(180f - mc.player.getYRot()));
			// Attach to head top, converting BlockBench/OptiFine CEM pixels (1/16m, Y-down inverted)
			float s = 1f / 16f * Math.max(0.85f, r / 0.56f);
			pose.translate(0f, -0.02f, 0f);
			VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

			int furTop = CrolDraw.withAlpha(0xFFFFFF, Math.min(1f, alpha + 0.14f));
			int furMid = CrolDraw.withAlpha(0xEAEFF5, Math.min(1f, alpha + 0.10f));
			int furSide = CrolDraw.withAlpha(0xCFD8E3, Math.min(1f, alpha + 0.06f));
			int redTop = CrolDraw.withAlpha(0xF03242, alpha);
			int redMid = CrolDraw.withAlpha(0xCE2030, alpha);
			int redDark = CrolDraw.withAlpha(0x9E1522, alpha);

			// Box 1: Fluffy white fur brim [-5, -3, -5, 10, 3, 10]
			drawShadedBox(faces, pose.last().pose(), -5f * s, 0f, -5f * s, 5f * s, 3f * s, 5f * s, furTop, furMid, furSide);

			// Box 2: Lower tilted red cone (rotate [355, 0, 350] => [-5, 0, -10])
			pose.pushPose();
			pose.mulPose(Axis.XP.rotationDegrees(5f));
			pose.mulPose(Axis.ZP.rotationDegrees(10f));
			drawShadedBox(faces, pose.last().pose(), -4.05f * s, 1.77f * s, -4.67f * s, 4.95f * s, 5.77f * s, 4.33f * s, redTop, redMid, redDark);
			pose.popPose();

			// Box 3: Upper tilted red cone (e2_Box3, rotate [340, 0, 345] => [-20, 0, -15])
			pose.pushPose();
			pose.mulPose(Axis.XP.rotationDegrees(20f));
			pose.mulPose(Axis.ZP.rotationDegrees(15f));
			drawShadedBox(faces, pose.last().pose(), -3.16f * s, 4.78f * s, -3.69f * s, 2.84f * s, 7.78f * s, 2.31f * s, redTop, redMid, redDark);
			pose.popPose();

			// Box 4: Hanging red tail (e3_Box5, rotate [15, 0, 0])
			pose.pushPose();
			pose.mulPose(Axis.XP.rotationDegrees(-15f));
			drawShadedBox(faces, pose.last().pose(), -5.5f * s, 0.45f * s, 3.99f * s, -3.5f * s, 5.45f * s, 5.99f * s, redTop, redMid, redDark);
			pose.popPose();

			// Box 5: Fluffy white pom-pom (e4_Box6, rotate [0, 350, 0]) + gentle glow halo
			float pomBob = (float) Math.sin(System.currentTimeMillis() * 0.004) * 0.012f;
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(-10f));
			pose.translate(0f, pomBob, 0f);
			drawShadedBox(faces, pose.last().pose(), -4.85f * s, -1.5f * s, 3.88f * s, -1.85f * s, 1.5f * s, 6.88f * s, furTop, furMid, furSide);
			// Soft pom-pom aura
			pose.translate(-3.35f * s, 0f, 5.38f * s);
			drawOctahedron(glow, pose.last().pose(), 2.6f * s, CrolDraw.withAlpha(0xFFFFFF, 0.24f * alpha), CrolDraw.withAlpha(0xFFE0E4, 0.16f * alpha), CrolDraw.withAlpha(0xFFFFFF, 0f));
			pose.popPose();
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

	private static float wingsSelfBodyYaw;
	private static boolean wingsSelfBodyYawInitialized;

	private static void drawWingFan(VertexConsumer vc, Matrix4f mat, float side, float scale,
			int rootColor, int edgeRgb, float edgeBaseAlpha, Wings.WingPoint[] shape) {
		for (int i = 0; i < shape.length; i++) {
			Wings.WingPoint cur = shape[i];
			Wings.WingPoint next = shape[(i + 1) % shape.length];
			int c1 = CrolDraw.withAlpha(edgeRgb, edgeBaseAlpha * cur.alphaMul);
			int c2 = CrolDraw.withAlpha(edgeRgb, edgeBaseAlpha * next.alphaMul);
			quad(vc, mat,
				0f, 0f, 0f, rootColor,
				side * cur.x * scale, cur.y * scale, 0f, c1,
				side * next.x * scale, next.y * scale, 0f, c2,
				side * next.x * scale, next.y * scale, 0f, c2);
		}
	}

	private static void drawWingRibbon(VertexConsumer vc, Matrix4f mat,
			float x0, float y0, float z0, int c0,
			float x1, float y1, float z1, int c1, float halfWidth) {
		float dx = x1 - x0;
		float dy = y1 - y0;
		float len = (float) Math.sqrt(dx * dx + dy * dy);
		if (len < 1e-4f) return;
		float nx = (-dy / len) * halfWidth;
		float ny = (dx / len) * halfWidth;
		quad(vc, mat,
			x0 - nx, y0 - ny, z0, c0,
			x0 + nx, y0 + ny, z0, c0,
			x1 + nx, y1 + ny, z1, c1,
			x1 - nx, y1 - ny, z1, c1);
	}

	private static void drawGlowOrb(VertexConsumer glow, PoseStack pose, Camera cam,
			float x, float y, float z, float radius, int rgb, float alpha) {
		if (alpha <= 0.01f || radius <= 0.002f) return;
		pose.pushPose();
		pose.translate(x, y, z);
		pose.mulPose(Axis.YP.rotationDegrees(-cam.yRot()));
		pose.mulPose(Axis.XP.rotationDegrees(cam.xRot()));
		Matrix4f m = pose.last().pose();

		int segs = 14;
		float rCore = radius * 0.34f;
		float rMid = radius * 0.68f;
		int colCore = CrolDraw.withAlpha(0xFFFFFF, Math.min(1f, alpha * 0.98f));
		int colMid = CrolDraw.withAlpha(rgb, Math.min(1f, alpha * 0.72f));
		int colZero = CrolDraw.withAlpha(rgb, 0f);

		for (int i = 0; i < segs; i++) {
			double a0 = Math.PI * 2.0 * i / segs;
			double a1 = Math.PI * 2.0 * (i + 1) / segs;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
			float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			// Inner white-hot glowing core disc (degenerate quad triangle fan)
			quad(glow, m,
				0f, 0f, 0f, colCore,
				c0 * rCore, s0 * rCore, 0f, colCore,
				c1 * rCore, s1 * rCore, 0f, colCore,
				0f, 0f, 0f, colCore);
			// Saturated colored mid ring
			quad(glow, m,
				c0 * rCore, s0 * rCore, 0f, colCore,
				c1 * rCore, s1 * rCore, 0f, colCore,
				c1 * rMid, s1 * rMid, 0f, colMid,
				c0 * rMid, s0 * rMid, 0f, colMid);
			// Smooth fading outer bloom halo
			quad(glow, m,
				c0 * rMid, s0 * rMid, 0f, colMid,
				c1 * rMid, s1 * rMid, 0f, colMid,
				c1 * radius, s1 * radius, 0f, colZero,
				c0 * radius, s0 * radius, 0f, colZero);
		}
		pose.popPose();
	}

	private static void renderAura(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Aura aura, Minecraft mc, Camera cam, Vec3 camPos, float partial) {
		if (mc.player == null || mc.player.isInvisible()) return;
		if (!aura.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

		double px = Mth.lerp(partial, mc.player.xo, mc.player.getX()) - camPos.x;
		double py = Mth.lerp(partial, mc.player.yo, mc.player.getY()) - camPos.y;
		double pz = Mth.lerp(partial, mc.player.zo, mc.player.getZ()) - camPos.z;
		float h = mc.player.getBbHeight();
		float t = (float) (System.currentTimeMillis() * 0.0014 * aura.speed.get());
		float baseR = aura.radius.getFloat();
		float pulseMul = aura.pulse.isEnabled() ? (0.86f + 0.14f * (float) Math.sin(t * 2.6f)) : 1.0f;
		float alpha = aura.opacity.getFloat() * (aura.pulse.isEnabled() ? (0.82f + 0.18f * (float) Math.sin(t * 2.2f)) : 1.0f);
		int rgb1 = aura.color.getRgb();
		int rgb2 = aura.color2.getRgb();
		int n = Math.max(4, Math.min(24, (int) Math.round(aura.count.get())));
		String mode = aura.mode.get();

		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

		pose.pushPose();
		pose.translate(px, py, pz);

		// Optional soft radiant ground energy pool beneath feet
		if (aura.groundGlow.isEnabled()) {
			Matrix4f gm = pose.last().pose();
			float gr = baseR * 1.12f * pulseMul;
			int gcIn = CrolDraw.withAlpha(rgb1, alpha * 0.34f);
			int gcOut = CrolDraw.withAlpha(rgb2, 0f);
			ringAnnulus(glow, gm, 0.025f, 0.06f, gr, 32, t * 0.5f, gcIn, gcOut);
			ringAnnulus(glow, gm, 0.03f, gr * 0.80f, gr * 0.88f, 36, -t * 1.1f, CrolDraw.withAlpha(rgb2, 0f), CrolDraw.withAlpha(rgb1, alpha * 0.65f));
			ringAnnulus(glow, gm, 0.03f, gr * 0.88f, gr * 0.94f, 36, -t * 1.1f, CrolDraw.withAlpha(rgb1, alpha * 0.65f), gcOut);
		}

		if ("RealAura".equalsIgnoreCase(mode)) {
			// ===== REAL VOLUMETRIC SURGING AURA =====
			// 1. Translucent pulsing energy sheath wrapping the body
			int sSegs = 22;
			int sLayers = 5;
			float sheathR0 = Math.max(0.42f, baseR * 0.58f) * pulseMul;
			for (int l = 0; l < sLayers; l++) {
				float f0 = l / (float) sLayers;
				float f1 = (l + 1) / (float) sLayers;
				float y0 = f0 * h * 1.18f;
				float y1 = f1 * h * 1.18f;
				float r0 = sheathR0 * (1f + 0.22f * (float) Math.sin(f0 * Math.PI));
				float r1 = sheathR0 * (1f + 0.22f * (float) Math.sin(f1 * Math.PI));
				int c0 = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb1, 0xFF000000 | rgb2, f0) & 0xFFFFFF, alpha * 0.22f * (1f - f0 * 0.85f));
				int c1 = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb1, 0xFF000000 | rgb2, f1) & 0xFFFFFF, alpha * 0.22f * (1f - f1 * 0.92f));
				Matrix4f sm = pose.last().pose();
				for (int i = 0; i < sSegs; i++) {
					double a0 = Math.PI * 2.0 * i / sSegs + t * 0.4;
					double a1 = Math.PI * 2.0 * (i + 1) / sSegs + t * 0.4;
					float cx0 = (float) Math.cos(a0), sz0 = (float) Math.sin(a0);
					float cx1 = (float) Math.cos(a1), sz1 = (float) Math.sin(a1);
					float turb0 = 1f + 0.08f * (float) Math.sin(t * 6.5f + i * 1.9f + f0 * 5f);
					float turb1 = 1f + 0.08f * (float) Math.sin(t * 6.5f + i * 1.9f + f1 * 5f);
					quad(glow, sm,
						cx0 * r0 * turb0, y0, sz0 * r0 * turb0, c0,
						cx1 * r0 * turb0, y0, sz1 * r0 * turb0, c0,
						cx1 * r1 * turb1, y1, sz1 * r1 * turb1, c1,
						cx0 * r1 * turb1, y1, sz0 * r1 * turb1, c1);
				}
			}

			// 2. Flickering rising energy flame tongues around the player
			for (int i = 0; i < n; i++) {
				float frac = i / (float) n;
				float ang = frac * (float) (Math.PI * 2.0) + (float) Math.sin(t * 1.2f + i * 1.7f) * 0.14f;
				float speedSeed = 1.6f + (i % 5) * 0.42f;
				float life = (t * speedSeed * 0.55f + frac * 3.17f) % 1.0f;
				float dist = baseR * (0.58f + 0.28f * (float) Math.sin(frac * 11.3f + t * 1.8f));
				float flameH = h * (0.48f + 0.52f * ((i * 37) % 10) / 10f);
				float baseY = life * h * 0.45f;
				float topY = baseY + flameH;
				float halfW = (0.09f + 0.06f * (1f - life)) * pulseMul;
				float tx = (float) Math.cos(ang), tz = (float) Math.sin(ang);
				// Tangential vector so flame wraps around body
				float wx = -tz * halfW, wz = tx * halfW;
				float cx = tx * dist, cz = tz * dist;
				float flareOut = 0.14f * (float) Math.sin(life * Math.PI);
				float fx = tx * (dist + flareOut), fz = tz * (dist + flareOut);

				int flameRgb = CrolDraw.lerpColor(0xFF000000 | rgb1, 0xFF000000 | rgb2, frac) & 0xFFFFFF;
				float fa = alpha * (float) Math.sin(life * Math.PI) * 0.85f;
				int cBot = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | flameRgb, 0xFFFFFFFF, 0.35f) & 0xFFFFFF, fa);
				int cTop = CrolDraw.withAlpha(flameRgb, 0f);
				Matrix4f fm = pose.last().pose();
				quad(glow, fm,
					cx - wx, baseY, cz - wz, cBot,
					cx + wx, baseY, cz + wz, cBot,
					fx + wx * 0.12f, topY, fz + wz * 0.12f, cTop,
					fx - wx * 0.12f, topY, fz - wz * 0.12f, cTop);
				// Bright white inner core tongue
				quad(faces, fm,
					cx - wx * 0.35f, baseY, cz - wz * 0.35f, CrolDraw.withAlpha(0xFFFFFF, fa * 0.65f),
					cx + wx * 0.35f, baseY, cz + wz * 0.35f, CrolDraw.withAlpha(0xFFFFFF, fa * 0.65f),
					fx, baseY + flameH * 0.58f, fz, CrolDraw.withAlpha(flameRgb, 0f),
					fx, baseY + flameH * 0.58f, fz, CrolDraw.withAlpha(flameRgb, 0f));
			}

			// 3. Rising glowing energy sparks peeling off the aura
			int sparkCount = Math.min(14, Math.max(6, n));
			for (int i = 0; i < sparkCount; i++) {
				float seed = i * 2.39996f;
				float life = (t * (0.42f + (i % 4) * 0.13f) + i * 0.31f) % 1.0f;
				float sa = seed + t * 0.7f + life * 1.4f;
				float sr = baseR * (0.62f + 0.48f * life);
				float sx = (float) Math.cos(sa) * sr;
				float sy = life * (h + 0.38f);
				float sz = (float) Math.sin(sa) * sr;
				float sSize = (0.055f + 0.045f * (1f - life)) * pulseMul;
				float sAlpha = alpha * (float) Math.sin(life * Math.PI);
				int sCol = CrolDraw.lerpColor(0xFF000000 | rgb1, 0xFF000000 | rgb2, life) & 0xFFFFFF;
				drawGlowOrb(glow, pose, cam, sx, sy, sz, sSize, sCol, sAlpha);
			}
		} else if ("Spirals".equalsIgnoreCase(mode)) {
			// ===== TRIPLE LUMINOUS HELIX SPIRALS =====
			int strands = 3;
			int steps = 26;
			double yawRad = Math.toRadians(cam.yRot());
			float rx = (float) Math.cos(yawRad), rz = (float) Math.sin(yawRad);
			Matrix4f sm = pose.last().pose();
			for (int st = 0; st < strands; st++) {
				float strandPhase = st * (float) (Math.PI * 2.0 / strands);
				for (int i = 0; i < steps; i++) {
					float f0 = i / (float) steps;
					float f1 = (i + 1) / (float) steps;
					float a0 = t * 2.2f + strandPhase + f0 * (float) (Math.PI * 3.0);
					float a1 = t * 2.2f + strandPhase + f1 * (float) (Math.PI * 3.0);
					float r0 = baseR * (0.72f + 0.25f * (float) Math.sin(f0 * Math.PI)) * pulseMul;
					float r1 = baseR * (0.72f + 0.25f * (float) Math.sin(f1 * Math.PI)) * pulseMul;
					float x0 = (float) Math.cos(a0) * r0, y0 = f0 * (h + 0.16f), z0 = (float) Math.sin(a0) * r0;
					float x1 = (float) Math.cos(a1) * r1, y1 = f1 * (h + 0.16f), z1 = (float) Math.sin(a1) * r1;
					float w0 = 0.042f * (float) Math.sin(f0 * Math.PI) + 0.008f;
					float w1 = 0.042f * (float) Math.sin(f1 * Math.PI) + 0.008f;
					int c0 = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb1, 0xFF000000 | rgb2, f0) & 0xFFFFFF, alpha * (float) Math.sin(f0 * Math.PI) * 0.9f);
					int c1 = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb1, 0xFF000000 | rgb2, f1) & 0xFFFFFF, alpha * (float) Math.sin(f1 * Math.PI) * 0.9f);
					quad(glow, sm, x0, y0 - w0, z0, c0, x1, y1 - w1, z1, c1, x1, y1 + w1, z1, c1, x0, y0 + w0, z0, c0);
					quad(glow, sm, x0 - rx * w0, y0, z0 - rz * w0, c0, x1 - rx * w1, y1, z1 - rz * w1, c1, x1 + rx * w1, y1, z1 + rz * w1, c1, x0 + rx * w0, y0, z0 + rz * w0, c0);
				}
				// Bright glowing orb riding each spiral crest
				float headF = (t * 0.55f + st / 3f) % 1.0f;
				float ha = t * 2.2f + strandPhase + headF * (float) (Math.PI * 3.0);
				float hr = baseR * (0.72f + 0.25f * (float) Math.sin(headF * Math.PI)) * pulseMul;
				drawGlowOrb(glow, pose, cam, (float) Math.cos(ha) * hr, headF * (h + 0.16f), (float) Math.sin(ha) * hr, 0.14f, st % 2 == 0 ? rgb1 : rgb2, alpha);
			}
		} else if ("Rings".equalsIgnoreCase(mode)) {
			// ===== UPGRADED 3-AXIS TILTED GYRO RINGS + GLOW BEADS =====
			float[] tiltsX = {24f, -32f, 58f};
			float[] tiltsZ = {-18f, 28f, -40f};
			float[] speeds = {1.1f, -1.45f, 0.85f};
			for (int k = 0; k < 3; k++) {
				pose.pushPose();
				pose.translate(0f, h * 0.52f, 0f);
				pose.mulPose(Axis.XP.rotationDegrees(tiltsX[k]));
				pose.mulPose(Axis.ZP.rotationDegrees(tiltsZ[k]));
				pose.mulPose(Axis.YP.rotationDegrees(t * 52f * speeds[k]));
				Matrix4f rm = pose.last().pose();
				float rr = baseR * (0.86f + k * 0.11f) * pulseMul;
				int ringRgb = (k % 2 == 0) ? rgb1 : rgb2;
				int core = CrolDraw.withAlpha(0xFFFFFF, alpha * 0.88f);
				int soft = CrolDraw.withAlpha(ringRgb, alpha * 0.58f);
				int clear = CrolDraw.withAlpha(ringRgb, 0f);
				ringAnnulus(glow, rm, 0f, rr - 0.055f, rr - 0.01f, 40, 0f, clear, soft);
				ringAnnulus(glow, rm, 0f, rr - 0.01f, rr + 0.01f, 40, 0f, core, core);
				ringAnnulus(glow, rm, 0f, rr + 0.01f, rr + 0.055f, 40, 0f, soft, clear);
				// 2 glowing orb beads per ring
				for (int b = 0; b < 2; b++) {
					double ba = t * 2.1 * speeds[k] + b * Math.PI;
					drawGlowOrb(glow, pose, cam, (float) Math.cos(ba) * rr, 0f, (float) Math.sin(ba) * rr, 0.105f, ringRgb, alpha);
				}
				pose.popPose();
			}
		} else {
			// ===== DEFAULT "Orbs": GLOWING CIRCLES ORBITING ALL AROUND THE BODY WITH COMET TRAILS =====
			for (int i = 0; i < n; i++) {
				float frac = i / (float) n;
				// Distribute orbs on varied 3D shells from ankles (0.14m) to above head (h + 0.15m)
				float yLayer = 0.14f + frac * (h + 0.02f);
				float dir = (i % 2 == 0) ? 1f : -1f;
				float orbSpeed = (0.95f + (i % 4) * 0.24f) * dir;
				float baseAng = t * orbSpeed + i * 2.39996f;
				float rLayer = baseR * (0.68f + 0.36f * (float) Math.sin(frac * Math.PI * 1.15f + 0.2f)) * pulseMul;
				float bob = (float) Math.sin(t * 2.1f + i * 1.7f) * 0.14f;
				float ox = (float) Math.cos(baseAng) * rLayer;
				float oy = Math.max(0.10f, yLayer + bob);
				float oz = (float) Math.sin(baseAng) * rLayer;

				int orbRgb = CrolDraw.lerpColor(0xFF000000 | rgb1, 0xFF000000 | rgb2, (float) (Math.sin(t + i * 0.9f) * 0.5 + 0.5)) & 0xFFFFFF;
				float orbSize = (0.075f + 0.055f * (float) Math.sin(t * 3.0f + i * 1.3f) * 0.5f + 0.028f);

				// Smooth comet tail behind each glowing circle
				int tailSegs = 8;
				Matrix4f tm = pose.last().pose();
				for (int s = 0; s < tailSegs; s++) {
					float f0 = s / (float) tailSegs;
					float f1 = (s + 1) / (float) tailSegs;
					float a0 = baseAng - dir * f0 * 0.52f;
					float a1 = baseAng - dir * f1 * 0.52f;
					float x0 = (float) Math.cos(a0) * rLayer;
					float y0 = Math.max(0.10f, yLayer + (float) Math.sin(t * 2.1f + i * 1.7f - f0 * 0.5f) * 0.14f);
					float z0 = (float) Math.sin(a0) * rLayer;
					float x1 = (float) Math.cos(a1) * rLayer;
					float y1 = Math.max(0.10f, yLayer + (float) Math.sin(t * 2.1f + i * 1.7f - f1 * 0.5f) * 0.14f);
					float z1 = (float) Math.sin(a1) * rLayer;
					float w0 = orbSize * 0.34f * (1f - f0);
					float w1 = orbSize * 0.34f * (1f - f1);
					int c0 = CrolDraw.withAlpha(orbRgb, alpha * 0.42f * (1f - f0));
					int c1 = CrolDraw.withAlpha(orbRgb, alpha * 0.42f * (1f - f1));
					quad(glow, tm, x0, y0 - w0, z0, c0, x1, y1 - w1, z1, c1, x1, y1 + w1, z1, c1, x0, y0 + w0, z0, c0);
				}
				// Main smooth glowing circle facing the camera
				drawGlowOrb(glow, pose, cam, ox, oy, oz, orbSize, orbRgb, alpha);
			}
		}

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

	private static void renderWaypointMarkers(PoseStack pose, MultiBufferSource.BufferSource buffers,
			List<WaypointManager.Waypoint> wps, Camera cam, Vec3 camPos) {
		String dim = WaypointManager.currentDimension();
		int gpsIdx = WaypointManager.gpsIndex();
		double yawRad = Math.toRadians(cam.yRot());
		float rx = (float) Math.cos(yawRad);
		float rz = (float) Math.sin(yawRad);
		double t = System.currentTimeMillis() * 0.003;
		Matrix4f m = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

		for (int i = 0; i < wps.size(); i++) {
			WaypointManager.Waypoint wp = wps.get(i);
			if (wp == null || (wp.dimension != null && !wp.dimension.equals(dim))) continue;
			boolean isGps = (i == gpsIdx);
			double dx = wp.x - camPos.x;
			double dy = wp.y + 1.35 + Math.sin(t + i) * 0.14 - camPos.y;
			double dz = wp.z - camPos.z;
			double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
			float s = (float) Math.max(0.24, Math.min(1.6, dist * 0.022));
			int rgb = wp.color != 0 ? (wp.color & 0xFFFFFF) : (isGps ? 0x19E06B : 0x5CE0A0);
			int outerCol = CrolDraw.withAlpha(rgb, isGps ? 0.55f : 0.35f);
			int coreCol = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, isGps ? 0.45f : 0.25f), 0.92f);

			float cx = (float) dx, cy = (float) dy, cz = (float) dz;
			float ux = rx * s, uz = rz * s;
			// Soft halo diamond (NO vertical beam!)
			quad(glow, m,
				cx, cy + s * 1.6f, cz, outerCol,
				cx + ux * 1.6f, cy, cz + uz * 1.6f, outerCol,
				cx, cy - s * 1.6f, cz, outerCol,
				cx - ux * 1.6f, cy, cz - uz * 1.6f, outerCol);
			// Crisp inner marker diamond
			quad(faces, m,
				cx, cy + s * 0.85f, cz, coreCol,
				cx + ux * 0.85f, cy, cz + uz * 0.85f, coreCol,
				cx, cy - s * 0.85f, cz, coreCol,
				cx - ux * 0.85f, cy, cz - uz * 0.85f, coreCol);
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

// ===== TargetESP: состояние кадра (только render thread, без аллокаций) =====
    private static final float TE_TAU = (float) (Math.PI * 2.0);
    private static final Vector3f TE_R = new Vector3f();
    private static final Vector3f TE_U = new Vector3f();
    private static final float[] TE_PX = new float[48], TE_PY = new float[48], TE_PZ = new float[48];
    private static final float[] TE_SX = new float[48], TE_SY = new float[48], TE_SZ = new float[48];
    private static final float[] TE_BOX = new float[24];
    private static final float[] TE_LINK = new float[8 * 4 * 3];
    private static final float[] TE_OCT_U = {1f, .7f, 0f, -.7f, -1f, -.7f, 0f, .7f};
    private static final float[] TE_OCT_V = {0f, .8f, 1f, .8f, 0f, -.8f, -1f, -.8f};

    private static VertexConsumer teVc;
    private static Matrix4f teM;
    private static boolean teGlow;
    private static float teCx, teCy, teCz;          // камера относительно ног цели
    private static float teT, teH, teRad, teS;      // время, высота, радиус, масштаб
    private static float teA, teGi, teHit;          // альфа, сила свечения, вспышка
    private static int teC1, teC2, teCount;

    private static void renderTargetEsp(PoseStack pose, MultiBufferSource.BufferSource buf, TargetESP esp,
                                        Camera cam, Vec3 camPos, float partial) {
        Entity target = TargetESP.activeTarget();
        if (esp == null || target == null) return;

        long now = System.currentTimeMillis();
        long age = now - TargetESP.lastAttackMs();
        float fade = Mth.clamp((now - TargetESP.targetSinceMs()) / 150f, 0f, 1f);
        if (esp.fadeOutOn() && age > TargetESP.LIFE_MS - 600) {
            fade *= Mth.clamp((TargetESP.LIFE_MS - age) / 600f, 0f, 1f);
        }
        if (fade <= 0.01f) return;

        Vec3 p = target.getPosition(partial);
        float w = target.getBbWidth();
        teH = target.getBbHeight();
        teHit = esp.hitFlashOn() && age < 180 ? 1f - age / 180f : 0f;
        teA = fade;
        teGi = esp.glowValue();
        teRad = (w * 0.75f + 0.14f) * Math.max(0.8f, esp.radiusValue()) * (1f + 0.14f * teHit);
        teS = esp.scaleValue() * Mth.clamp(teH / 1.8f, 0.55f, 1.8f);
        teT = (now % 3_600_000L) / 1000f * esp.speedValue();
        teC1 = esp.color1Argb();
        teC2 = esp.color2Argb();
        teCount = esp.countValue();
        teCx = (float) (camPos.x - p.x);
        teCy = (float) (camPos.y - p.y);
        teCz = (float) (camPos.z - p.z);
        TE_R.set(1f, 0f, 0f).rotate(cam.rotation());
        TE_U.set(0f, 1f, 0f).rotate(cam.rotation());

        String style = esp.styleName();
        pose.pushPose();
        pose.translate(p.x - camPos.x, p.y - camPos.y, p.z - camPos.z);
        teM = pose.last().pose();

        teGlow = false;
        teVc = buf.getBuffer(CrolRenderTypes.FACES);
        teDraw(style, now);
        if (teGi > 0.01f) {
            teGlow = true;
            teVc = buf.getBuffer(CrolRenderTypes.GLOW);
            teDraw(style, now);
        }

        pose.popPose();
        teVc = null;
        teM = null;
    }

    private static void teDraw(String style, long now) {
        switch (style) {
            case "Lightning" -> teLightning(now);
            case "Souls" -> teSouls();
            case "Diamond" -> teDiamond();
            case "Brackets" -> teBrackets();
            case "IronDust" -> teIronDust();
            case "Stars" -> teStars();
            case "Chains" -> teChains();
            case "Swifts" -> teSwifts();
            default -> teCharge();
        }
    }

    // ===== 1. Разряд =====
    private static void teCharge() {
        float ph = teT * 2.2f;
        float y = teH * (0.5f - 0.48f * Mth.cos(ph));
        float vel = Mth.sin(ph);
        float r = teRad * 0.9f;
        float band = 0.14f * teS;
        int main = teCol(teC1, 1f);
        int tail = teCol(teC2, 1f);
        if (!teGlow) {
            teBand(y - band, r * 1.02f, teAlpha(main, 0f), y, r, teAlpha(main, 0.45f));
            teBand(y, r, teAlpha(main, 0.45f), y + band, r * 1.02f, teAlpha(main, 0f));
            int core = teCol(teWhite(teC1, 0.75f), 0.95f);
            teBand(y - 0.012f * teS, r * 1.005f, core, y + 0.012f * teS, r * 1.005f, core);
        } else {
            float trail = -vel * 0.55f * teS;
            float yt = Mth.clamp(y + trail, 0f, teH);
            teBand(y, r, teGlowCol(main, 0.45f), yt, r * 0.98f, teAlpha(tail, 0f));
            teBand(y - band * 1.6f, r * 1.16f, teAlpha(main, 0f), y, r * 1.03f, teGlowCol(main, 0.3f));
            teBand(y, r * 1.03f, teGlowCol(main, 0.3f), y + band * 1.6f, r * 1.16f, teAlpha(main, 0f));
        }
        for (int i = 0; i < teCount; i++) {
            float a = i * 2.4f + teT * 1.7f;
            float k = teFrac(teT * 1.3f + i * 0.37f);
            float sy = y - vel * k * 0.3f * teS + teWave(a, y);
            float rr = r * (1.03f + k * 0.18f);
            float x = Mth.cos(a) * rr, z = Mth.sin(a) * rr;
            if (teGlow) teHalo(x, sy, z, 0.05f * teS * (1f - k), teGlowCol(main, 0.8f));
            else teHalo(x, sy, z, 0.016f * teS * (1f - k), teCol(0xFFFFFFFF, 1f - k));
        }
    }

    private static float teWave(float a, float y) {
        return Mth.sin(a * 3f + teT * 5f + y * 4f) * 0.035f * teS;
    }

    private static void teBand(float y0, float r0, int c0, float y1, float r1, int c1) {
        int n = 36;
        float a0 = 0f, w0 = teWave(0f, 0f);
        for (int i = 1; i <= n; i++) {
            float a1 = TE_TAU * i / n;
            float w1 = teWave(a1, 0f);
            float cs0 = Mth.cos(a0), sn0 = Mth.sin(a0), cs1 = Mth.cos(a1), sn1 = Mth.sin(a1);
            teQ(cs0 * r0, y0 + w0, sn0 * r0, c0, cs1 * r0, y0 + w1, sn1 * r0, c0,
                cs1 * r1, y1 + w1, sn1 * r1, c1, cs0 * r1, y1 + w0, sn0 * r1, c1);
            a0 = a1;
            w0 = w1;
        }
    }

    // ===== 2. Молнии =====
    private static void teLightning(long now) {
        long step = now / 85L;
        int bolts = Mth.clamp(teCount / 2, 2, 4);
        for (int b = 0; b < bolts; b++) {
            int seed = (int) (step * 31 + b * 977);
            float flick = 0.7f + 0.3f * teHash(seed + 5);
            float a0 = teHash(seed + 1) * TE_TAU;
            float sweep = (1.8f + teHash(seed + 2) * 2.0f) * ((b & 1) == 0 ? 1f : -1f);
            float y0 = teH * (0.08f + 0.55f * teHash(seed + 3));
            float y1 = Mth.clamp(y0 + teH * (teHash(seed + 4) - 0.3f) * 0.8f, 0.05f, teH);
            int n = 14;
            for (int i = 0; i < n; i++) {
                float k = i / (n - 1f);
                float a = a0 + sweep * k + (teHash(seed + 40 + i) - 0.5f) * 0.22f;
                float r = teRad * 1.02f + (teHash(seed + 60 + i) - 0.35f) * 0.16f * teS;
                TE_PX[i] = Mth.cos(a) * r;
                TE_PY[i] = Mth.lerp(k, y0, y1) + (teHash(seed + 80 + i) - 0.5f) * 0.2f * teS;
                TE_PZ[i] = Mth.sin(a) * r;
            }
            teBolt(n, flick, 1f);
            if (teGlow) {
                for (int i = 0; i < n; i += 6) {
                    teHalo(TE_PX[i], TE_PY[i], TE_PZ[i], 0.12f * teS, teGlowCol(teCol(teC1, flick), 0.55f));
                }
            }
            for (int br = 0; br < 2; br++) {
                // ветка стартует из узла основной дуги (пересчёт того же узла)
                int i = 4 + br * 5;
                float k = i / (n - 1f);
                float a = a0 + sweep * k + (teHash(seed + 40 + i) - 0.5f) * 0.22f;
                float r = teRad * 1.02f + (teHash(seed + 60 + i) - 0.35f) * 0.16f * teS;
                float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
                float y = Mth.lerp(k, y0, y1) + (teHash(seed + 80 + i) - 0.5f) * 0.2f * teS;
                float dy = (teHash(seed + 120 + br) - 0.5f) * 0.14f * teS;
                for (int j = 0; j < 5; j++) {
                    float jit = j == 0 ? 0f : (teHash(seed + 140 + br * 8 + j) - 0.5f) * 0.09f * teS;
                    float out = 1f + j * 0.07f;
                    TE_PX[j] = x * out + jit;
                    TE_PY[j] = y + dy * j + jit;
                    TE_PZ[j] = z * out - jit;
                }
                teBolt(5, flick * 0.8f, 0.6f);
            }
        }
    }

    private static void teBolt(int n, float alpha, float width) {
        if (teGlow) {
            teRibbon(n, 0.085f * teS * width, teGlowCol(teCol(teC1, alpha), 0.75f),
                    teGlowCol(teCol(teC2, alpha), 0.35f), 0.35f, true);
        } else {
            int core = teCol(teWhite(teC1, 0.9f), alpha);
            teRibbon(n, 0.013f * teS * width, core, core, 0.4f, false);
        }
    }

    // ===== 3. Души =====
    private static void teSouls() {
        int n = Mth.clamp(teCount / 2, 3, 4);
        for (int i = 0; i < n; i++) {
            float off = i * TE_TAU / n;
            for (int j = 0; j < 26; j++) {
                float t = teT - j * 0.035f;
                float a = t * 2.3f + off;
                float r = teRad * (1.08f + 0.1f * Mth.sin(t * 1.7f + i));
                TE_PX[j] = Mth.cos(a) * r;
                TE_PY[j] = teH * 0.52f + Mth.sin(t * 1.6f + i * 2.1f) * teH * 0.33f;
                TE_PZ[j] = Mth.sin(a) * r;
            }
            int c = teCol(teMix(teC1, teC2, (float) i / n), 1f);
            float x = TE_PX[0], y = TE_PY[0], z = TE_PZ[0];
            if (teGlow) {
                teRibbon(26, 0.09f * teS, teGlowCol(c, 0.7f), teAlpha(c, 0f), 0f, true);
                teHalo(x, y, z, 0.28f * teS, teGlowCol(c, 0.35f));
                teHalo(x, y, z, 0.13f * teS, teGlowCol(c, 0.85f));
            } else {
                teRibbon(26, 0.035f * teS, teAlpha(c, 0.7f), teAlpha(c, 0f), 0f, true);
                teHalo(x, y, z, 0.085f * teS, c);
                teHalo(x, y, z, 0.05f * teS, teCol(0xFFFFFFFF, 1f));
            }
        }
    }

    // ===== 4. Ромб: четыре дуги (форма target.png) + октаэдры на волновой орбите =====
    private static void teDiamond() {
        float pulse = 1f + 0.08f * Mth.sin(teT * 4f);
        float half = (teRad * 0.62f + 0.06f) * pulse * Math.min(teS, 1.4f);
        // центр вынесен к камере, чтобы маркер не прятался внутри модели
        float cy = teH * 0.55f;
        float dx = teCx, dy = teCy - cy, dz = teCz;
        float len = Math.max(0.001f, Mth.sqrt(dx * dx + dy * dy + dz * dz));
        float push = Math.min(teRad, len * 0.5f) / len;
        float ox = dx * push, oy = cy + dy * push, oz = dz * push;
        float rot = teT * 1.4f;
        float cr = Mth.cos(rot), sr = Mth.sin(rot);
        for (int k = 0; k < 4; k++) {
            float mid = TE_TAU * (k + 0.5f) / 4f;
            for (int i = 0; i < 12; i++) {
                float a = mid - 0.62f + 1.24f * i / 11f;
                float cs = Mth.cos(a), sn = Mth.sin(a);
                float u = Math.signum(cs) * (float) Math.pow(Math.abs(cs), 0.6) * half;
                float v = Math.signum(sn) * (float) Math.pow(Math.abs(sn), 0.6) * half;
                float ru = u * cr - v * sr, rv = u * sr + v * cr;
                TE_PX[i] = ox + TE_R.x * ru + TE_U.x * rv;
                TE_PY[i] = oy + TE_R.y * ru + TE_U.y * rv;
                TE_PZ[i] = oz + TE_R.z * ru + TE_U.z * rv;
            }
            int c = teCol(teMix(teC1, teC2, (k & 1) * 1f), 1f);
            if (teGlow) {
                teRibbon(12, half * 0.3f, teGlowCol(c, 0.6f), teGlowCol(c, 0.6f), 0.55f, true);
            } else {
                int core = teCol(teWhite(teC1, 0.8f), 0.95f);
                teRibbon(12, half * 0.075f, core, core, 0.55f, false);
            }
        }
        int n = Mth.clamp(teCount, 4, 6);
        for (int i = 0; i < n; i++) {
            float a = teT * 1.2f + TE_TAU * i / n;
            float x = Mth.cos(a) * teRad * 1.2f, z = Mth.sin(a) * teRad * 1.2f;
            float y = teH * 0.5f + Mth.sin(a * 3f + teT * 2f) * teH * 0.14f;
            float s = 0.055f * teS * (1f + 0.2f * Mth.sin(teT * 5f + i * 1.7f));
            int c = teCol(teMix(teC1, teC2, (i & 1) * 1f), 1f);
            if (teGlow) {
                teHalo(x, y, z, s * 3.6f, teGlowCol(c, 0.3f));
                teHalo(x, y, z, s * 1.9f, teGlowCol(c, 0.6f));
            } else {
                teOcta(x, y, z, s, s * 1.7f, teAlpha(c, 0.9f));
            }
        }
    }

    // ===== 5. Скобы =====
    private static void teBrackets() {
        for (int ring = 0; ring < 2; ring++) {
            float k = 0.5f - 0.5f * Mth.cos(teT * 1.5f + ring * 2.0f);
            float y = teH * (0.1f + 0.72f * k);
            float breathe = 1f + 0.08f * Mth.sin(teT * 3.2f + ring * 3.1f);
            float rot = teT * (ring == 0 ? 1.3f : -1.3f) + ring * 0.78f;
            int c = teCol(teMix(teC1, teC2, ring), 1f);
            for (int i = 0; i < 4; i++) {
                float a = rot + i * TE_TAU / 4f;
                float cs = Mth.cos(a), sn = Mth.sin(a);
                float r = teRad * 1.2f * breathe;
                float x = cs * r, z = sn * r;
                for (int side = -1; side <= 1; side += 2) {
                    float ax = -sn * side * 0.87f - cs * 0.5f;
                    float az = cs * side * 0.87f - sn * 0.5f;
                    float half = 0.12f * teS;
                    float mx = x + ax * half, mz = z + az * half;
                    if (teGlow) {
                        TE_PX[0] = x; TE_PY[0] = y; TE_PZ[0] = z;
                        TE_PX[1] = mx; TE_PY[1] = y; TE_PZ[1] = mz;
                        TE_PX[2] = x + ax * half * 2f; TE_PY[2] = y; TE_PZ[2] = z + az * half * 2f;
                        teRibbon(3, 0.085f * teS, teGlowCol(c, 0.5f), teGlowCol(c, 0.2f), 0f, true);
                    } else {
                        float t = 0.018f * teS;
                        teBox(mx, y, mz,
                                ax * half, 0f, az * half,
                                0f, 0.028f * teS, 0f,
                                -az * t, 0f, ax * t, teAlpha(c, 0.92f));
                    }
                }
            }
        }
    }

    // ===== 6. Железная пыль =====
    private static void teIronDust() {
        int n = Mth.clamp(teCount * 10, 24, 96);
        for (int i = 0; i < n; i++) {
            int orbit = i % 3;
            float dir = orbit == 1 ? -1f : 1f;
            float a = dir * teT * (1.5f + orbit * 0.35f) + teHash(i * 13 + 1) * TE_TAU;
            float r = teRad * (1.02f + teHash(i * 13 + 2) * 0.22f);
            float tilt = teH * 0.13f;
            float phase = orbit * 2.1f + teT * 0.3f;
            float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
            float y = teH * (0.3f + orbit * 0.22f) + Mth.sin(a + phase) * tilt
                    + (teHash(i * 13 + 3) - 0.5f) * 0.1f * teS;
            // направление осколка — касательная орбиты
            float tx = -Mth.sin(a) * dir, tz = Mth.cos(a) * dir;
            float ty = Mth.cos(a + phase) * tilt / r * dir;
            float size = (0.022f + teHash(i * 13 + 4) * 0.026f) * teS;
            int c = teCol((i & 3) == 0 ? teC1 : (i & 1) == 0 ? 0xFFDCE3EC : 0xFF7F8896, 1f);
            float tw = Mth.sin(teT * 3f + i * 7.3f);
            boolean glint = i % 6 == 0 && tw > 0.8f;
            if (!teGlow) {
                float fx = tx * size * 1.8f, fy = ty * size * 1.8f, fz = tz * size * 1.8f;
                float ux = 0f, uy = size * 0.6f, uz = 0f;
                float ox = Mth.cos(a) * size * 0.5f, oz = Mth.sin(a) * size * 0.5f;
                teQ(x + fx, y + fy, z + fz, teShade(c, 1.15f), x + ux, y + uy, z + uz, c,
                    x - fx, y - fy, z - fz, teShade(c, 0.7f), x - ux, y - uy, z - uz, c);
                teQ(x + fx, y + fy, z + fz, teShade(c, 0.9f), x + ox, y, z + oz, teShade(c, 0.6f),
                    x - fx, y - fy, z - fz, teShade(c, 0.6f), x - ox, y, z - oz, teShade(c, 0.6f));
            } else {
                if ((i & 3) == 0) teHalo(x, y, z, size * 2.4f, teGlowCol(c, 0.35f));
                if (glint) {
                    float k = (tw - 0.8f) * 5f;
                    teStar(x, y, z, 0.14f * teS * k, teGlowCol(teCol(0xFFFFFFFF, k), 0.9f));
                }
            }
        }
    }

    // ===== 7. Звёзды =====
    private static void teStars() {
        int n = Mth.clamp(teCount, 3, 12);
        for (int i = 0; i < n; i++) {
            float a = i * 2.39996f + teT * 0.7f;
            float r = teRad * (1.1f + 0.22f * teHash(i * 7 + 2));
            float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
            float y = teH * (0.12f + 0.82f * teFrac(i * 0.618f + 0.2f))
                    + Mth.sin(teT * 1.3f + i) * 0.09f * teS;
            float tw = 0.5f + 0.5f * Mth.sin(teT * 4f + i * 2.7f);
            float s = (0.1f + 0.07f * tw) * teS;
            int c = teCol(teMix(teC1, teC2, (i % 3) / 2f), 0.6f + 0.4f * tw);
            if (teGlow) {
                teStar(x, y, z, s * 1.7f, teGlowCol(c, 0.75f));
                teHalo(x, y, z, s * 0.9f, teGlowCol(c, 0.4f));
            } else {
                teStar(x, y, z, s, teCol(teWhite(teC1, 0.85f), 0.65f + 0.35f * tw));
                teOcta(x, y, z, s * 0.13f, s * 0.13f, c);
            }
        }
    }

    /** Четырёхлучевая звезда лицом к камере, вертикальные лучи длиннее. */
    private static void teStar(float x, float y, float z, float s, int color) {
        int tip = teAlpha(color, 0.15f);
        float in = s * 0.14f;
        for (int k = 0; k < 4; k++) {
            float du = k == 0 ? 1f : k == 2 ? -1f : 0f;
            float dv = k == 1 ? 1f : k == 3 ? -1f : 0f;
            float len = (k & 1) == 1 ? s : s * 0.68f;
            float au = (du - dv) * in, av = (dv + du) * in;
            float bu = (du + dv) * in, bv = (dv - du) * in;
            teQ(x, y, z, color,
                x + TE_R.x * au + TE_U.x * av, y + TE_R.y * au + TE_U.y * av, z + TE_R.z * au + TE_U.z * av, color,
                x + (TE_R.x * du + TE_U.x * dv) * len, y + (TE_R.y * du + TE_U.y * dv) * len,
                z + (TE_R.z * du + TE_U.z * dv) * len, tip,
                x + TE_R.x * bu + TE_U.x * bv, y + TE_R.y * bu + TE_U.y * bv, z + TE_R.z * bu + TE_U.z * bv, color);
        }
    }

    // ===== 8. Цепи =====
    private static void teChains() {
        int rings = Mth.clamp(teCount / 3, 2, 3);
        float r = teRad * 1.12f;
        float linkHalf = 0.072f * teS;
        int links = Mth.clamp((int) (TE_TAU * r / (linkHalf * 1.5f)) & ~1, 16, 44);
        for (int g = 0; g < rings; g++) {
            float yaw = teT * (0.55f + g * 0.12f) * (g == 1 ? -1f : 1f) + g * TE_TAU / rings;
            float tilt = 0.3f + 0.06f * Mth.sin(teT + g);
            float ct = Mth.cos(tilt), st = Mth.sin(tilt);
            // ортонормированный базис наклонного кольца: A, B (в плоскости), N (нормаль)
            float ax = Mth.cos(yaw) * ct, ay = st, az = Mth.sin(yaw) * ct;
            float bx = -Mth.sin(yaw), bz = Mth.cos(yaw);
            float nx = -Mth.cos(yaw) * st, ny = ct, nz = -Mth.sin(yaw) * st;
            float cy = teH * (0.5f + (g - (rings - 1) * 0.5f) * 0.11f);
            float spin = teT * (g == 1 ? -0.9f : 0.9f);
            int c = teCol(teMix(0xFFD9DEE6, g == 1 ? teC2 : teC1, 0.3f), 1f);
            if (teGlow) {
                for (int i = 0; i < 41; i++) {
                    float a = TE_TAU * i / 40f;
                    float cs = Mth.cos(a) * r, sn = Mth.sin(a) * r;
                    TE_PX[i] = ax * cs + bx * sn;
                    TE_PY[i] = cy + ay * cs;
                    TE_PZ[i] = az * cs + bz * sn;
                }
                int gc = teGlowCol(teCol(g == 1 ? teC2 : teC1, 1f), 0.22f);
                teRibbon(41, 0.11f * teS, gc, gc, 0f, true);
                continue;
            }
            for (int i = 0; i < links; i++) {
                float a = TE_TAU * i / links + spin;
                float cs = Mth.cos(a), sn = Mth.sin(a);
                float rx = ax * cs + bx * sn, ry = ay * cs, rz = az * cs + bz * sn;
                float tx = -ax * sn + bx * cs, ty = -ay * sn, tz = -az * sn + bz * cs;
                boolean flat = (i & 1) == 0;
                teLink(rx * r, cy + ry * r, rz * r,
                        tx * linkHalf, ty * linkHalf, tz * linkHalf,
                        flat ? rx : nx, flat ? ry : ny, flat ? rz : nz,
                        flat ? nx : rx, flat ? ny : ry, flat ? nz : rz,
                        linkHalf * 0.58f, teShade(c, flat ? 1f : 0.82f));
            }
        }
    }

    /** Замкнутое восьмигранное звено: u — вдоль цепи, v — ширина, n — толщина. */
    private static void teLink(float x, float y, float z, float ux, float uy, float uz,
                               float vx, float vy, float vz, float nx, float ny, float nz,
                               float width, int color) {
        float thick = width * 0.24f;
        for (int i = 0; i < 8; i++) {
            for (int k = 0; k < 4; k++) {
                float su = k < 2 ? 1f : 0.64f;   // 0,1 — внешний контур; 2,3 — внутренний
                float sv = k < 2 ? 1f : 0.46f;
                float side = (k & 1) == 0 ? thick : -thick;
                float u = TE_OCT_U[i] * su, v = TE_OCT_V[i] * sv * width;
                int o = (i * 4 + k) * 3;
                TE_LINK[o] = x + ux * u + vx * v + nx * side;
                TE_LINK[o + 1] = y + uy * u + vy * v + ny * side;
                TE_LINK[o + 2] = z + uz * u + vz * v + nz * side;
            }
        }
        int lit = teShade(color, 1.15f), mid = teShade(color, 0.8f), dark = teShade(color, 0.55f);
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) & 7;
            teLinkFace(i, 0, j, 0, j, 2, i, 2, lit);
            teLinkFace(i, 1, j, 1, j, 3, i, 3, dark);
            teLinkFace(i, 0, j, 0, j, 1, i, 1, mid);
            teLinkFace(i, 2, j, 2, j, 3, i, 3, dark);
        }
    }

    private static void teLinkFace(int i0, int k0, int i1, int k1, int i2, int k2, int i3, int k3, int c) {
        int a = (i0 * 4 + k0) * 3, b = (i1 * 4 + k1) * 3, d = (i2 * 4 + k2) * 3, e = (i3 * 4 + k3) * 3;
        float[] l = TE_LINK;
        teQ(l[a], l[a + 1], l[a + 2], c, l[b], l[b + 1], l[b + 2], c,
            l[d], l[d + 1], l[d + 2], c, l[e], l[e + 1], l[e + 2], c);
    }

    // ===== 9. Стрижи =====
    private static void teSwifts() {
        int n = Mth.clamp(teCount / 2, 2, 3);
        float r = teRad * 1.35f;
        for (int i = 0; i < n; i++) {
            float off = i * TE_TAU / n;
            float dir = i == 1 ? -1f : 1f;
            for (int j = 0; j < 24; j++) {
                float a = (teT - j * 0.028f) * 2.4f * dir + off;
                TE_PX[j] = Mth.cos(a) * r;
                TE_PY[j] = teH * 0.56f + Mth.sin(a * 2f + i) * teH * 0.24f;
                TE_PZ[j] = Mth.sin(a) * r;
            }
            float x = TE_PX[0], y = TE_PY[0], z = TE_PZ[0];
            // базис птицы: F — вперёд, S — вправо, U — вверх
            float a = teT * 2.4f * dir + off;
            float fx = -Mth.sin(a) * r * dir, fz = Mth.cos(a) * r * dir;
            float fy = Mth.cos(a * 2f + i) * 2f * teH * 0.24f * dir;
            float fl = Mth.sqrt(fx * fx + fy * fy + fz * fz);
            fx /= fl; fy /= fl; fz /= fl;
            float hl = Math.max(0.001f, Mth.sqrt(fx * fx + fz * fz));
            float sx = -fz / hl, sz = fx / hl;
            float ux = -sz * fy, uy = sz * fx - sx * fz, uz = sx * fy;
            int c = teCol(teMix(0xFFE6EBF2, i == 1 ? teC2 : teC1, 0.4f), 1f);
            if (teGlow) {
                int trail = teCol(i == 1 ? teC2 : teC1, 1f);
                teRibbon(24, 0.045f * teS, teGlowCol(trail, 0.7f), teAlpha(trail, 0f), 0f, true);
                teHalo(x, y, z, 0.17f * teS, teGlowCol(trail, 0.4f));
                continue;
            }
            teRibbon(24, 0.007f * teS, teAlpha(c, 0.75f), teAlpha(c, 0f), 0f, false);
            float s = 0.2f * teS;
            float flap = Mth.sin(teT * 15f + i * 2f);
            // клиновидное тело
            for (int side = -1; side <= 1; side += 2) {
                for (int vert = -1; vert <= 1; vert += 2) {
                    int face = teShade(c, vert > 0 ? (side > 0 ? 1.1f : 0.95f) : 0.65f);
                    float nX = x + fx * s * 0.75f, nY = y + fy * s * 0.75f, nZ = z + fz * s * 0.75f;
                    float wX = x + sx * s * 0.13f * side, wZ = z + sz * s * 0.13f * side;
                    float tX = x - fx * s * 0.45f, tY = y - fy * s * 0.45f, tZ = z - fz * s * 0.45f;
                    float hX = x + ux * s * 0.13f * vert, hY = y + uy * s * 0.13f * vert, hZ = z + uz * s * 0.13f * vert;
                    teQ(nX, nY, nZ, face, wX, y, wZ, face, tX, tY, tZ, face, hX, hY, hZ, face);
                }
                // крыло: локальные координаты (вперёд, вбок, вверх)
                int wing = teShade(c, side > 0 ? 0.95f : 0.8f);
                float m = flap * 0.3f, t = flap * 0.75f;
                teQ(x + (fx * 0.28f) * s, y + (fy * 0.28f) * s, z + (fz * 0.28f) * s, wing,
                    x + (fx * 0.14f + sx * side * 0.7f + ux * m) * s, y + (fy * 0.14f + uy * m) * s,
                    z + (fz * 0.14f + sz * side * 0.7f + uz * m) * s, wing,
                    x + (-fx * 0.62f + sx * side * 1.35f + ux * t) * s, y + (-fy * 0.62f + uy * t) * s,
                    z + (-fz * 0.62f + sz * side * 1.35f + uz * t) * s, teAlpha(wing, 0.55f),
                    x + (-fx * 0.16f) * s, y + (-fy * 0.16f) * s, z + (-fz * 0.16f) * s, wing);
                // половина раздвоенного хвоста
                float bX = x - fx * s * 0.4f, bY = y - fy * s * 0.4f, bZ = z - fz * s * 0.4f;
                float eX = x + (-fx * 0.98f + sx * side * 0.3f) * s, eY = y - fy * 0.98f * s;
                float eZ = z + (-fz * 0.98f + sz * side * 0.3f) * s;
                teQ(bX, bY, bZ, wing, bX + sx * side * s * 0.09f, bY, bZ + sz * side * s * 0.09f, wing,
                    eX, eY, eZ, wing, x - fx * s * 0.62f, y - fy * s * 0.62f, z - fz * s * 0.62f, wing);
            }
        }
    }

    // ===== Геометрия =====
    private static void teQ(float x0, float y0, float z0, int c0, float x1, float y1, float z1, int c1,
                            float x2, float y2, float z2, int c2, float x3, float y3, float z3, int c3) {
        teVc.addVertex(teM, x0, y0, z0).setColor(c0);
        teVc.addVertex(teM, x1, y1, z1).setColor(c1);
        teVc.addVertex(teM, x2, y2, z2).setColor(c2);
        teVc.addVertex(teM, x3, y3, z3).setColor(c3);
    }

    /**
     * Camera-facing лента по точкам TE_P*. taper: доля ширины на концах при симметричном
     * сужении; 0 — хвост кометы (широкая голова, острый конец). soft — прозрачные края.
     */
    private static void teRibbon(int n, float width, int head, int tail, float taper, boolean soft) {
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            float dx = TE_PX[b] - TE_PX[a], dy = TE_PY[b] - TE_PY[a], dz = TE_PZ[b] - TE_PZ[a];
            float vx = teCx - TE_PX[i], vy = teCy - TE_PY[i], vz = teCz - TE_PZ[i];
            float sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx;
            float len = Mth.sqrt(sx * sx + sy * sy + sz * sz);
            float k = i / (n - 1f);
            float w = width * (taper > 0f ? taper + (1f - taper) * Mth.sin(k * (float) Math.PI) : 1f - k);
            float m = len > 1e-6f ? w / len : 0f;
            TE_SX[i] = sx * m;
            TE_SY[i] = sy * m;
            TE_SZ[i] = sz * m;
        }
        for (int i = 0; i < n - 1; i++) {
            int j = i + 1;
            int c0 = teLerpArgb(head, tail, i / (n - 1f));
            int c1 = teLerpArgb(head, tail, j / (n - 1f));
            if (!soft) {
                teQ(TE_PX[i] - TE_SX[i], TE_PY[i] - TE_SY[i], TE_PZ[i] - TE_SZ[i], c0,
                    TE_PX[i] + TE_SX[i], TE_PY[i] + TE_SY[i], TE_PZ[i] + TE_SZ[i], c0,
                    TE_PX[j] + TE_SX[j], TE_PY[j] + TE_SY[j], TE_PZ[j] + TE_SZ[j], c1,
                    TE_PX[j] - TE_SX[j], TE_PY[j] - TE_SY[j], TE_PZ[j] - TE_SZ[j], c1);
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                teQ(TE_PX[i], TE_PY[i], TE_PZ[i], c0,
                    TE_PX[i] + TE_SX[i] * side, TE_PY[i] + TE_SY[i] * side, TE_PZ[i] + TE_SZ[i] * side, c0 & 0xFFFFFF,
                    TE_PX[j] + TE_SX[j] * side, TE_PY[j] + TE_SY[j] * side, TE_PZ[j] + TE_SZ[j] * side, c1 & 0xFFFFFF,
                    TE_PX[j], TE_PY[j], TE_PZ[j], c1);
            }
        }
    }

    /** Радиальный ореол лицом к камере (аналог glow_circle.png): два кольца мягкого спада. */
    private static void teHalo(float x, float y, float z, float r, int color) {
        int mid = teAlpha(color, 0.38f), edge = color & 0xFFFFFF;
        float pc = 1f, ps = 0f;
        for (int i = 1; i <= 12; i++) {
            float a = TE_TAU * i / 12f;
            float c = Mth.cos(a), s = Mth.sin(a);
            float ax = TE_R.x * pc + TE_U.x * ps, ay = TE_R.y * pc + TE_U.y * ps, az = TE_R.z * pc + TE_U.z * ps;
            float bx = TE_R.x * c + TE_U.x * s, by = TE_R.y * c + TE_U.y * s, bz = TE_R.z * c + TE_U.z * s;
            float h = r * 0.48f;
            teQ(x, y, z, color, x + ax * h, y + ay * h, z + az * h, mid,
                x + bx * h, y + by * h, z + bz * h, mid, x, y, z, color);
            teQ(x + ax * h, y + ay * h, z + az * h, mid, x + ax * r, y + ay * r, z + az * r, edge,
                x + bx * r, y + by * r, z + bz * r, edge, x + bx * h, y + by * h, z + bz * h, mid);
            pc = c;
            ps = s;
        }
    }

    private static void teOcta(float x, float y, float z, float r, float h, int color) {
        for (int i = 0; i < 4; i++) {
            float a0 = teT * 2f + i * TE_TAU / 4f, a1 = a0 + TE_TAU / 4f;
            float x0 = x + Mth.cos(a0) * r, z0 = z + Mth.sin(a0) * r;
            float x1 = x + Mth.cos(a1) * r, z1 = z + Mth.sin(a1) * r;
            int top = teShade(color, 0.85f + 0.12f * i), bot = teShade(color, 0.5f + 0.08f * i);
            teQ(x, y + h, z, teShade(top, 1.2f), x0, y, z0, top, x1, y, z1, top, x, y + h, z, top);
            teQ(x, y - h, z, bot, x1, y, z1, bot, x0, y, z0, bot, x, y - h, z, bot);
        }
    }

    /** Ориентированный брусок: центр и три полуоси. */
    private static void teBox(float x, float y, float z, float ax, float ay, float az,
                              float bx, float by, float bz, float cx, float cy, float cz, int color) {
        for (int i = 0; i < 8; i++) {
            float sa = (i & 1) == 0 ? -1f : 1f, sb = (i & 2) == 0 ? -1f : 1f, sc = (i & 4) == 0 ? -1f : 1f;
            TE_BOX[i * 3] = x + ax * sa + bx * sb + cx * sc;
            TE_BOX[i * 3 + 1] = y + ay * sa + by * sb + cy * sc;
            TE_BOX[i * 3 + 2] = z + az * sa + bz * sb + cz * sc;
        }
        teFace(0, 1, 3, 2, teShade(color, 0.85f));
        teFace(4, 5, 7, 6, teShade(color, 0.85f));
        teFace(2, 3, 7, 6, teShade(color, 1.2f));
        teFace(0, 1, 5, 4, teShade(color, 0.55f));
        teFace(0, 2, 6, 4, teShade(color, 0.7f));
        teFace(1, 3, 7, 5, teShade(color, 0.7f));
    }

    private static void teFace(int a, int b, int c, int d, int col) {
        float[] p = TE_BOX;
        a *= 3; b *= 3; c *= 3; d *= 3;
        teQ(p[a], p[a + 1], p[a + 2], col, p[b], p[b + 1], p[b + 2], col,
            p[c], p[c + 1], p[c + 2], col, p[d], p[d + 1], p[d + 2], col);
    }

    // ===== Цвет и математика =====
    /** Цвет настройки с учётом общей прозрачности и вспышки удара. */
    private static int teCol(int argb, float alpha) {
        int rgb = teWhite(argb, teHit * 0.85f) & 0xFFFFFF;
        int base = argb >>> 24 == 0 ? 255 : argb >>> 24;   // RGB без альфы тоже допустим
        int a = (int) (Mth.clamp(alpha * teA, 0f, 1f) * base);
        return a << 24 | rgb;
    }

    private static int teGlowCol(int color, float mul) {
        return teAlpha(color, mul * teGi * (1f + teHit * 0.6f));
    }

    private static int teAlpha(int color, float mul) {
        int a = Mth.clamp((int) ((color >>> 24) * mul), 0, 255);
        return a << 24 | (color & 0xFFFFFF);
    }

    private static int teShade(int c, float mul) {
        int r = Math.min(255, (int) ((c >> 16 & 255) * mul));
        int g = Math.min(255, (int) ((c >> 8 & 255) * mul));
        int b = Math.min(255, (int) ((c & 255) * mul));
        return (c & 0xFF000000) | r << 16 | g << 8 | b;
    }

    private static int teLerpArgb(int x, int y, float t) {
        int a = (int) Mth.lerp(t, x >>> 24, y >>> 24);
        int r = (int) Mth.lerp(t, x >> 16 & 255, y >> 16 & 255);
        int g = (int) Mth.lerp(t, x >> 8 & 255, y >> 8 & 255);
        int b = (int) Mth.lerp(t, x & 255, y & 255);
        return a << 24 | r << 16 | g << 8 | b;
    }

    /** Смешивает RGB, альфа берётся из первого цвета. */
    private static int teMix(int x, int y, float t) {
        return (x & 0xFF000000) | (teLerpArgb(x, y, t) & 0xFFFFFF);
    }

    private static int teWhite(int c, float t) {
        return teMix(c, 0xFFFFFFFF, t);
    }

    private static float teFrac(float v) {
        return v - Mth.floor(v);
    }

    private static float teHash(int n) {
        n = (n << 13) ^ n;
        return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7FFFFFFF) / 2147483647f;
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
			float alpha = (0.55f + (float) h3 * 0.40f) * fadeY;
			int coreCol = CrolDraw.withAlpha(0xFFFFFF, alpha);
			int tipCol = CrolDraw.withAlpha(rgb, alpha * 0.22f);
			int haloCol = CrolDraw.withAlpha(rgb, alpha * 0.14f);
			float rot = (float) (t * (0.65 + h2 * 1.1) + i * 1.37);

			// Rotating 6-pointed crystalline snowflake (3 tapered arms + side crystal barbs + soft glow core)
			float armLen = s * 1.55f;
			float armW = s * 0.20f;
			float barbLen = s * 0.56f;
			float barbPos = s * 0.88f;
			for (int a = 0; a < 3; a++) {
				double ang = rot + a * (Math.PI / 3.0);
				float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
				// Right/up basis vectors in camera-facing billboard plane
				float ax = rx * ca, ay = sa, az = rz * ca;
				float px = -rx * sa, py = ca, pz = -rz * sa;

				// Main crystal arm (tapered diamond strip through center)
				quad(glow, mat,
					cx - ax * armLen, cy - ay * armLen, cz - az * armLen, tipCol,
					cx + px * armW, cy + py * armW, cz + pz * armW, coreCol,
					cx + ax * armLen, cy + ay * armLen, cz + az * armLen, tipCol,
					cx - px * armW, cy - py * armW, cz - pz * armW, coreCol);

				// Side crystalline barbs on both ends of each arm (for larger flakes)
				if (s >= 0.035f) {
					float bw = armW * 0.72f;
					for (float dir : new float[]{-1f, 1f}) {
						float bx = cx + ax * (barbPos * dir);
						float by = cy + ay * (barbPos * dir);
						float bz = cz + az * (barbPos * dir);
						// Diagonal chevron barb
						float tip1x = bx + (ax * 0.55f + px * 0.85f) * barbLen * dir;
						float tip1y = by + (ay * 0.55f + py * 0.85f) * barbLen * dir;
						float tip1z = bz + (az * 0.55f + pz * 0.85f) * barbLen * dir;
						float tip2x = bx + (ax * 0.55f - px * 0.85f) * barbLen * dir;
						float tip2y = by + (ay * 0.55f - py * 0.85f) * barbLen * dir;
						float tip2z = bz + (az * 0.55f - pz * 0.85f) * barbLen * dir;
						quad(glow, mat,
							bx - px * bw, by - py * bw, bz - pz * bw, coreCol,
							bx + px * bw, by + py * bw, bz + pz * bw, coreCol,
							tip1x, tip1y, tip1z, tipCol,
							tip1x, tip1y, tip1z, tipCol);
						quad(glow, mat,
							bx + px * bw, by + py * bw, bz + pz * bw, coreCol,
							bx - px * bw, by - py * bw, bz - pz * bw, coreCol,
							tip2x, tip2y, tip2z, tipCol,
							tip2x, tip2y, tip2z, tipCol);
					}
				}
			}
			// Soft center star halo diamond
			float hs = s * 0.72f;
			quad(glow, mat,
				cx - rx * hs, cy, cz - rz * hs, haloCol,
				cx, cy - hs, cz, haloCol,
				cx + rx * hs, cy, cz + rz * hs, haloCol,
				cx, cy + hs, cz, coreCol);
		}
	}

	private static double frac(double v) { return v - Math.floor(v); }
	private static double wrap(double v, double span) {
		double half = span * 0.5;
		while (v > half) v -= span;
		while (v < -half) v += span;
		return v;
	}

	// =========================================================================
	// NEW SCULPTED 3D MODULES (QUADS-ONLY, MOBILEGLUES-SAFE)
	// =========================================================================

	private static void drawOctahedron(VertexConsumer vc, Matrix4f m, float r, int topCol, int midCol, int botCol) {
		// 4 upper faces (degenerate quad = triangle)
		float[][] ring = {{r, 0f}, {0f, r}, {-r, 0f}, {0f, -r}};
		for (int i = 0; i < 4; i++) {
			float[] a = ring[i];
			float[] b = ring[(i + 1) % 4];
			int sideTop = (i % 2 == 0) ? topCol : CrolDraw.lerpColor(topCol, midCol, 0.35f);
			quad(vc, m, 0f, r * 1.25f, 0f, sideTop, a[0], 0f, a[1], midCol, b[0], 0f, b[1], midCol, b[0], 0f, b[1], midCol);
			quad(vc, m, 0f, -r * 1.25f, 0f, botCol, b[0], 0f, b[1], midCol, a[0], 0f, a[1], midCol, a[0], 0f, a[1], midCol);
		}
	}

	private static void drawBoxPrism(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int c) {
		// Bottom & Top
		quad(vc, m, x0, y0, z0, c, x1, y0, z0, c, x1, y0, z1, c, x0, y0, z1, c);
		quad(vc, m, x0, y1, z0, c, x0, y1, z1, c, x1, y1, z1, c, x1, y1, z0, c);
		// 4 sides
		quad(vc, m, x0, y0, z0, c, x0, y1, z0, c, x1, y1, z0, c, x1, y0, z0, c);
		quad(vc, m, x1, y0, z1, c, x1, y1, z1, c, x0, y1, z1, c, x0, y0, z1, c);
		quad(vc, m, x0, y0, z1, c, x0, y1, z1, c, x0, y1, z0, c, x0, y0, z0, c);
		quad(vc, m, x1, y0, z0, c, x1, y1, z0, c, x1, y1, z1, c, x1, y0, z1, c);
	}

	private static void renderHalo(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Halo halo, Minecraft mc, Vec3 camPos, float partial) {
		Player p = mc.player;
		if (p == null || p.isInvisible()) return;
		if (!halo.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

		double px = Mth.lerp(partial, p.xo, p.getX()) - camPos.x;
		double py = Mth.lerp(partial, p.yo, p.getY()) + p.getBbHeight() + halo.height.getFloat() - camPos.y;
		double pz = Mth.lerp(partial, p.zo, p.getZ()) - camPos.z;
		float bob = (float) Math.sin(System.currentTimeMillis() * 0.0024) * 0.025f;
		float t = (float) (System.currentTimeMillis() * 0.0012 * halo.speed.get());
		float r = halo.radius.getFloat();
		float alpha = halo.opacity.getFloat();
		int rgb = halo.color.getRgb();
		int accRgb = halo.accent.getRgb();

		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);

		pose.pushPose();
		pose.translate(px, py + bob, pz);
		pose.mulPose(Axis.YP.rotationDegrees(t * 48f));
		Matrix4f m = pose.last().pose();

		String style = halo.style.get();
		if (style.equalsIgnoreCase("Crown")) {
			// Sculpted 8-point royal crown with beveled base band, tapered spikes & glowing tip gems
			int segs = 24;
			float bandH = 0.055f;
			float innerR = r * 0.88f;
			int cBase = CrolDraw.withAlpha(rgb, alpha * 0.92f);
			int cShade = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFF000000, 0.35f) & 0x00FFFFFF, alpha * 0.88f);
			int cTip = CrolDraw.withAlpha(accRgb, alpha);
			for (int i = 0; i < segs; i++) {
				double a0 = Math.PI * 2.0 * i / segs;
				double a1 = Math.PI * 2.0 * (i + 1) / segs;
				float x0 = (float) Math.cos(a0), z0 = (float) Math.sin(a0);
				float x1 = (float) Math.cos(a1), z1 = (float) Math.sin(a1);
				// Outer wall, inner wall, bottom bevel, top bevel
				quad(faces, m, x0 * r, 0f, z0 * r, cShade, x1 * r, 0f, z1 * r, cShade, x1 * r, bandH, z1 * r, cBase, x0 * r, bandH, z0 * r, cBase);
				quad(faces, m, x1 * innerR, 0f, z1 * innerR, cShade, x0 * innerR, 0f, z0 * innerR, cShade, x0 * innerR, bandH, z0 * innerR, cShade, x1 * innerR, bandH, z1 * innerR, cShade);
				quad(faces, m, x0 * innerR, 0f, z0 * innerR, cShade, x1 * innerR, 0f, z1 * innerR, cShade, x1 * r, 0f, z1 * r, cBase, x0 * r, 0f, z0 * r, cBase);
				quad(faces, m, x0 * r, bandH, z0 * r, cBase, x1 * r, bandH, z1 * r, cBase, x1 * innerR, bandH, z1 * innerR, cShade, x0 * innerR, bandH, z0 * innerR, cShade);
			}
			// 8 tapered spikes + tip gem octahedra
			for (int i = 0; i < 8; i++) {
				double mid = Math.PI * 2.0 * i / 8.0;
				double left = mid - 0.19;
				double right = mid + 0.19;
				float spikeH = (i % 2 == 0) ? 0.175f : 0.115f;
				float tx = (float) Math.cos(mid) * (r * 1.04f);
				float tz = (float) Math.sin(mid) * (r * 1.04f);
				float lx = (float) Math.cos(left) * r, lz = (float) Math.sin(left) * r;
				float rx = (float) Math.cos(right) * r, rz = (float) Math.sin(right) * r;
				// Outer + inner spike facets
				quad(faces, m, lx, bandH, lz, cBase, rx, bandH, rz, cBase, tx, bandH + spikeH, tz, cTip, tx, bandH + spikeH, tz, cTip);
				quad(faces, m, rx * 0.90f, bandH, rz * 0.90f, cShade, lx * 0.90f, bandH, lz * 0.90f, cShade, tx * 0.96f, bandH + spikeH, tz * 0.96f, cBase, tx * 0.96f, bandH + spikeH, tz * 0.96f, cBase);
				// Tip gem
				pose.pushPose();
				pose.translate(tx, bandH + spikeH + 0.028f, tz);
				drawOctahedron(glow, pose.last().pose(), 0.026f, cTip, CrolDraw.withAlpha(rgb, alpha * 0.7f), CrolDraw.withAlpha(rgb, 0.25f * alpha));
				pose.popPose();
			}
			ringAnnulus(glow, m, 0.01f, r * 0.78f, r * 1.28f, 28, 0f, CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(rgb, alpha * 0.16f));
		} else if (style.equalsIgnoreCase("Cyber")) {
			// Twin counter-rotating segmented tech rings + 4 angular floating brackets
			for (int i = 0; i < 4; i++) {
				double start = Math.PI * 0.5 * i;
				int sub = 6;
				float arcLen = (float) (Math.PI * 0.32);
				for (int j = 0; j < sub; j++) {
					double a0 = start + arcLen * j / sub;
					double a1 = start + arcLen * (j + 1) / sub;
					float x0 = (float) Math.cos(a0), z0 = (float) Math.sin(a0);
					float x1 = (float) Math.cos(a1), z1 = (float) Math.sin(a1);
					int c = CrolDraw.withAlpha(rgb, alpha * 0.90f);
					quad(faces, m, x0 * r, -0.016f, z0 * r, c, x1 * r, -0.016f, z1 * r, c, x1 * r, 0.016f, z1 * r, c, x0 * r, 0.016f, z0 * r, c);
					quad(glow, m, x0 * (r - 0.04f), 0f, z0 * (r - 0.04f), CrolDraw.withAlpha(rgb, 0f),
						x1 * (r - 0.04f), 0f, z1 * (r - 0.04f), CrolDraw.withAlpha(rgb, 0f),
						x1 * (r + 0.04f), 0f, z1 * (r + 0.04f), CrolDraw.withAlpha(accRgb, alpha * 0.45f),
						x0 * (r + 0.04f), 0f, z0 * (r + 0.04f), CrolDraw.withAlpha(accRgb, alpha * 0.45f));
				}
				// Node diamond at bracket midpoint
				double mid = start + arcLen * 0.5;
				pose.pushPose();
				pose.translate((float) Math.cos(mid) * r, 0f, (float) Math.sin(mid) * r);
				drawOctahedron(glow, pose.last().pose(), 0.032f, CrolDraw.withAlpha(accRgb, alpha), CrolDraw.withAlpha(rgb, alpha * 0.8f), CrolDraw.withAlpha(rgb, 0.25f));
				pose.popPose();
			}
			// Inner counter-rotating ring
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(-t * 96f));
			pose.mulPose(Axis.XP.rotationDegrees(14f));
			ringAnnulus(glow, pose.last().pose(), 0.02f, r * 0.64f, r * 0.72f, 24, 0f, CrolDraw.withAlpha(accRgb, alpha * 0.65f), CrolDraw.withAlpha(rgb, 0f));
			pose.popPose();
		} else {
			// Beveled 32-segment 3D Halo torus band + soft glow aura + 6 orbiting star sparks
			int segs = 32;
			float innerR = r * 0.84f;
			float halfH = 0.018f;
			int cTop = CrolDraw.withAlpha(accRgb, alpha * 0.96f);
			int cBot = CrolDraw.withAlpha(rgb, alpha * 0.80f);
			for (int i = 0; i < segs; i++) {
				double a0 = Math.PI * 2.0 * i / segs;
				double a1 = Math.PI * 2.0 * (i + 1) / segs;
				float x0 = (float) Math.cos(a0), z0 = (float) Math.sin(a0);
				float x1 = (float) Math.cos(a1), z1 = (float) Math.sin(a1);
				quad(faces, m, x0 * r, -halfH, z0 * r, cBot, x1 * r, -halfH, z1 * r, cBot, x1 * r, halfH, z1 * r, cTop, x0 * r, halfH, z0 * r, cTop);
				quad(faces, m, x1 * innerR, -halfH, z1 * innerR, cBot, x0 * innerR, -halfH, z0 * innerR, cBot, x0 * innerR, halfH, z0 * innerR, cTop, x1 * innerR, halfH, z1 * innerR, cTop);
				quad(faces, m, x0 * innerR, halfH, z0 * innerR, cTop, x1 * innerR, halfH, z1 * innerR, cTop, x1 * r, halfH, z1 * r, cBot, x0 * r, halfH, z0 * r, cBot);
				quad(faces, m, x0 * r, -halfH, z0 * r, cBot, x1 * r, -halfH, z1 * r, cBot, x1 * innerR, -halfH, z1 * innerR, cBot, x0 * innerR, -halfH, z0 * innerR, cBot);
			}
			ringAnnulus(glow, m, 0f, r * 0.65f, r * 1.28f, 36, 0f, CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(rgb, alpha * 0.28f));
			// Counter-tilted delicate inner shimmer ring
			pose.pushPose();
			pose.mulPose(Axis.XP.rotationDegrees(10f));
			pose.mulPose(Axis.YP.rotationDegrees(-t * 72f));
			ringAnnulus(glow, pose.last().pose(), 0.01f, r * 0.62f, r * 0.68f, 28, 0f, CrolDraw.withAlpha(0xFFFFFF, alpha * 0.72f), CrolDraw.withAlpha(accRgb, 0f));
			pose.popPose();
			for (int i = 0; i < 6; i++) {
				double a = t * 1.4 + Math.PI * 2.0 * i / 6.0;
				pose.pushPose();
				pose.translate((float) Math.cos(a) * r * 1.12f, (float) Math.sin(t * 3.0 + i) * 0.04f, (float) Math.sin(a) * r * 1.12f);
				drawOctahedron(glow, pose.last().pose(), 0.018f, cTop, cBot, CrolDraw.withAlpha(rgb, 0f));
				pose.popPose();
			}
		}
		pose.popPose();
	}

	private static void renderFireflies(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Fireflies ff, Camera cam, Vec3 camPos) {
		int count = Math.max(8, Math.min(110, (int) Math.round(ff.count.get())));
		float radius = ff.radius.getFloat();
		float spd = ff.speed.getFloat();
		float sc = ff.scale.getFloat();
		double t = System.currentTimeMillis() * 0.0005 * spd;
		int rgb = ff.color.getRgb();
		String style = ff.style.get();

		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

		for (int i = 0; i < count; i++) {
			float seed1 = ((i * 73.13f) % 100f) / 100f;
			float seed2 = ((i * 37.91f) % 100f) / 100f;
			float seed3 = ((i * 19.47f) % 100f) / 100f;
			double rx, ry, rz;

			if (style.equalsIgnoreCase("Embers")) {
				rx = (seed1 - 0.5) * radius * 2.0 + Math.sin(t * 1.6 + i) * 0.8;
				ry = ((t * 2.6 + seed2 * 10.0) % 10.0) - 3.5;
				rz = (seed3 - 0.5) * radius * 2.0 + Math.cos(t * 1.4 + i) * 0.8;
				float emberR = 0.032f * sc;
				int cCore = CrolDraw.withAlpha(0xFFF0A6, 0.92f);
				int cOut = CrolDraw.withAlpha(rgb, 0.45f);
				pose.pushPose();
				pose.translate(rx, ry, rz);
				drawOctahedron(glow, pose.last().pose(), emberR * 1.6f, cOut, cCore, CrolDraw.withAlpha(rgb, 0f));
				pose.popPose();
			} else if (style.equalsIgnoreCase("Leaves")) {
				rx = (seed1 - 0.5) * radius * 2.0 + Math.sin(t * 1.2 + i * 0.8) * 1.6;
				ry = 6.5 - ((t * 1.15 + seed2 * 12.0) % 12.0);
				rz = (seed3 - 0.5) * radius * 2.0 + Math.cos(t * 0.9 + i * 1.1) * 1.6;
				float leafR = 0.075f * sc;
				pose.pushPose();
				pose.translate(rx, ry, rz);
				pose.mulPose(Axis.YP.rotationDegrees((float) (t * 85.0 + i * 47)));
				pose.mulPose(Axis.XP.rotationDegrees((float) Math.sin(t * 2.5 + i) * 52f));
				int cLeaf = CrolDraw.withAlpha(rgb, 0.85f);
				int cDark = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFF000000, 0.35f) & 0x00FFFFFF, 0.80f);
				quad(faces, pose.last().pose(), 0f, 0f, -leafR, cLeaf, leafR * 0.55f, 0.01f, 0f, cDark, 0f, 0f, leafR, cLeaf, -leafR * 0.55f, -0.01f, 0f, cDark);
				pose.popPose();
			} else {
				// Volumetric pulsing firefly: outer soft halo + core octahedron
				rx = (seed1 - 0.5) * radius * 2.0 + Math.sin(t * 1.1 + i * 1.3) * 1.5;
				ry = (seed2 - 0.5) * 6.5 + Math.sin(t * 1.9 + i * 2.1) * 0.65;
				rz = (seed3 - 0.5) * radius * 2.0 + Math.cos(t * 0.95 + i * 1.7) * 1.5;
				float pulse = 0.45f + 0.55f * (float) Math.sin(t * 4.2 + i * 2.3);
				float rCore = 0.032f * sc;
				pose.pushPose();
				pose.translate(rx, ry, rz);
				drawOctahedron(glow, pose.last().pose(), rCore * 2.4f, CrolDraw.withAlpha(rgb, 0.25f * pulse), CrolDraw.withAlpha(rgb, 0.14f * pulse), CrolDraw.withAlpha(rgb, 0f));
				drawOctahedron(faces, pose.last().pose(), rCore, CrolDraw.withAlpha(0xFFFFFF, 0.95f * pulse), CrolDraw.withAlpha(rgb, 0.90f * pulse), CrolDraw.withAlpha(rgb, 0.40f * pulse));
				pose.popPose();
			}
		}
	}

	private static void renderHitboxes(PoseStack pose, MultiBufferSource.BufferSource buffers,
			HitboxVisualizer hbv, Minecraft mc, Vec3 camPos, float partial) {
		double maxR2 = hbv.range.get() * hbv.range.get();
		float ew = hbv.edgeWidth.getFloat();
		float fillA = hbv.fillAlpha.getFloat();
		int rgb = hbv.color.getRgb();
		int edgeCol = CrolDraw.withAlpha(rgb, 0.88f);
		int fillCol = CrolDraw.withAlpha(rgb, fillA);

		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		Matrix4f m = pose.last().pose();

		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e.isInvisible()) continue;
			if (e.distanceToSqr(mc.player) > maxR2) continue;

			boolean match = (e instanceof Player && hbv.players.isEnabled())
				|| (e instanceof Enemy && hbv.hostile.isEnabled())
				|| (e instanceof Animal && hbv.passive.isEnabled())
				|| (e instanceof ItemEntity && hbv.items.isEnabled());
			if (!match) continue;

			AABB bb = e.getBoundingBox();
			float x0 = (float) (bb.minX - camPos.x);
			float y0 = (float) (bb.minY - camPos.y);
			float z0 = (float) (bb.minZ - camPos.z);
			float x1 = (float) (bb.maxX - camPos.x);
			float y1 = (float) (bb.maxY - camPos.y);
			float z1 = (float) (bb.maxZ - camPos.z);

			if (fillA > 0.01f) {
				drawBoxPrism(faces, m, x0, y0, z0, x1, y1, z1, fillCol);
			}
			// 12 thin QUADS edge prisms (zero line primitives!)
			drawBoxPrism(glow, m, x0, y0, z0, x1, y0 + ew, z0 + ew, edgeCol);
			drawBoxPrism(glow, m, x0, y0, z1 - ew, x1, y0 + ew, z1, edgeCol);
			drawBoxPrism(glow, m, x0, y1 - ew, z0, x1, y1, z0 + ew, edgeCol);
			drawBoxPrism(glow, m, x0, y1 - ew, z1 - ew, x1, y1, z1, edgeCol);
			drawBoxPrism(glow, m, x0, y0, z0, x0 + ew, y0 + ew, z1, edgeCol);
			drawBoxPrism(glow, m, x1 - ew, y0, z0, x1, y0 + ew, z1, edgeCol);
			drawBoxPrism(glow, m, x0, y1 - ew, z0, x0 + ew, y1, z1, edgeCol);
			drawBoxPrism(glow, m, x1 - ew, y1 - ew, z0, x1, y1, z1, edgeCol);
			drawBoxPrism(glow, m, x0, y0, z0, x0 + ew, y1, z0 + ew, edgeCol);
			drawBoxPrism(glow, m, x1 - ew, y0, z0, x1, y1, z0 + ew, edgeCol);
			drawBoxPrism(glow, m, x0, y0, z1 - ew, x0 + ew, y1, z1, edgeCol);
			drawBoxPrism(glow, m, x1 - ew, y0, z1 - ew, x1, y1, z1, edgeCol);

			if (hbv.eyeLine.isEnabled() && e instanceof LivingEntity) {
				Vec3 eye = e.getEyePosition(partial).subtract(camPos);
				Vec3 look = e.getViewVector(partial);
				float ex = (float) eye.x, ey = (float) eye.y, ez = (float) eye.z;
				float lx = (float) (eye.x + look.x * 1.15), ly = (float) (eye.y + look.y * 1.15), lz = (float) (eye.z + look.z * 1.15);
				int lc = CrolDraw.withAlpha(0xFFFFFF, 0.85f);
				quad(glow, m, ex, ey - 0.008f, ez, lc, ex, ey + 0.008f, ez, lc, lx, ly + 0.008f, lz, CrolDraw.withAlpha(rgb, 0.25f), lx, ly - 0.008f, lz, CrolDraw.withAlpha(rgb, 0.25f));
			}
		}
	}

	private static void renderProjectileWarnings(PoseStack pose, MultiBufferSource.BufferSource buffers,
			ProjectileWarning pw, Minecraft mc, Camera cam, Vec3 camPos, float partial) {
		if (!pw.worldRing.isEnabled()) return;
		double maxR2 = pw.range.get() * pw.range.get();
		int rgb = pw.color.getRgb();
		float pulse = 0.72f + 0.28f * (float) Math.sin(System.currentTimeMillis() * 0.015);
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);

		for (Entity e : mc.level.entitiesForRendering()) {
			if (!pw.isThreat(e)) continue;
			if (e.distanceToSqr(mc.player) > maxR2) continue;

			double px = Mth.lerp(partial, e.xo, e.getX()) - camPos.x;
			double py = Mth.lerp(partial, e.yo, e.getY()) - camPos.y;
			double pz = Mth.lerp(partial, e.zo, e.getZ()) - camPos.z;
			float r = 0.42f * (0.85f + 0.25f * pulse);

			pose.pushPose();
			pose.translate(px, py + 0.05, pz);
			ringAnnulus(glow, pose.last().pose(), 0f, r * 0.65f, r, 18, 0f, CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(rgb, 0.90f * pulse));
			pose.translate(0, 0.35, 0);
			drawOctahedron(glow, pose.last().pose(), 0.085f, CrolDraw.withAlpha(0xFFFFFF, 0.95f * pulse), CrolDraw.withAlpha(rgb, 0.90f * pulse), CrolDraw.withAlpha(rgb, 0.3f));
			pose.popPose();
		}
	}

	private static void renderSkyLyrics3D(PoseStack pose, MultiBufferSource.BufferSource buffers,
			SkyLyricsModule sl, Minecraft mc, Camera cam, Vec3 camPos) {
		String mode = sl.mode.get();
		if ("HUD".equals(mode)) return;
		String line = LyricsManager.currentLine();
		if (line.isEmpty()) return;
		String next = LyricsManager.nextLine();

		Font font = mc.font;
		if (font == null || mc.player == null) return;
		float opacity = sl.opacity.getFloat();
		int rgb = sl.color.getRgb();
		float sizeScale = sl.fontSize.getFloat() / 16.0f;
		float prog = SkyLyricsModule.lineProgress();

		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

		double tx, ty, tz;
		float textScale;
		boolean flat = "Flat Block".equals(mode);
		boolean above = "Above Block".equals(mode);

		if (flat || above) {
			BlockPos targetPos = null;
			if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
				targetPos = bhr.getBlockPos();
			} else {
				targetPos = mc.player.blockPosition().below();
			}
			tx = targetPos.getX() + 0.5 - camPos.x;
			ty = targetPos.getY() + (flat ? 1.028 : 1.78) - camPos.y;
			tz = targetPos.getZ() + 0.5 - camPos.z;
			textScale = (flat ? 0.022f : 0.026f) * sizeScale;
		} else {
			// True 3D SKY placement: high above and forward of the player along their horizontal yaw
			double yawRad = Math.toRadians(mc.player.getYRot());
			double dist = 16.0;
			tx = mc.player.getX() - Math.sin(yawRad) * dist - camPos.x;
			ty = mc.player.getY() + 10.0 + sl.heightPct.getFloat() * 24.0 - camPos.y;
			tz = mc.player.getZ() + Math.cos(yawRad) * dist - camPos.z;
			textScale = 0.088f * sizeScale;
		}

		float lineW = font.width(line);

		pose.pushPose();
		pose.translate(tx, ty, tz);

		if (flat) {
			// Lie flat on top surface of the block, oriented toward player
			pose.mulPose(Axis.YP.rotationDegrees(-mc.player.getYRot()));
			pose.mulPose(Axis.XP.rotationDegrees(90f));
			float bw = (lineW * 0.5f + 8f) * textScale;
			float bh = 9f * textScale;
			quad(faces, pose.last().pose(),
				-bw, -bh, -0.004f, CrolDraw.withAlpha(0x050C08, 0.56f * opacity),
				bw, -bh, -0.004f, CrolDraw.withAlpha(0x050C08, 0.56f * opacity),
				bw, bh, -0.004f, CrolDraw.withAlpha(0x050C08, 0.56f * opacity),
				-bw, bh, -0.004f, CrolDraw.withAlpha(0x050C08, 0.56f * opacity));
		} else if (above) {
			// Upright floating text above the targeted block facing camera
			pose.mulPose(cam.rotation());
			float bw = (lineW * 0.5f + 8f) * textScale;
			float bh = 9f * textScale;
			quad(faces, pose.last().pose(),
				-bw, -bh, -0.006f, CrolDraw.withAlpha(0x07120D, 0.58f * opacity),
				bw, -bh, -0.006f, CrolDraw.withAlpha(0x07120D, 0.58f * opacity),
				bw, bh, -0.006f, CrolDraw.withAlpha(0x07120D, 0.58f * opacity),
				-bw, bh, -0.006f, CrolDraw.withAlpha(0x07120D, 0.58f * opacity));
			quad(glow, pose.last().pose(),
				-bw * 1.15f, -bh * 1.3f, -0.008f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.22f * opacity),
				bw * 1.15f, -bh * 1.3f, -0.008f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.22f * opacity),
				bw * 1.15f, bh * 1.3f, -0.008f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0f),
				-bw * 1.15f, bh * 1.3f, -0.008f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0f));
		} else {
			// SKY: billboard facing camera high up in the sky with wide soft halo
			pose.mulPose(cam.rotation());
			float bw = (lineW * 0.5f + 14f) * textScale;
			float bh = 11f * textScale;
			quad(glow, pose.last().pose(),
				-bw, -bh, -0.01f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.20f * opacity),
				bw, -bh, -0.01f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.20f * opacity),
				bw, bh, -0.01f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0f),
				-bw, bh, -0.01f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0f));
		}

		// Flip Y/X for Minecraft font coordinate space
		pose.scale(-textScale, -textScale, textScale);
		Matrix4f textMat = pose.last().pose();

		if (sl.wordFade.isEnabled()) {
			drawDisappearingWords3D(font, buffers, textMat, line, -4f, rgb, opacity, prog, !flat);
		} else {
			int col = CrolDraw.withAlpha(rgb, opacity);
			font.drawInBatch(line, -lineW * 0.5f, -4f, col, false, textMat, buffers,
				flat ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
		}

		if (!next.isEmpty() && !above) {
			float nw = font.width(next);
			pose.pushPose();
			pose.scale(0.68f, 0.68f, 0.68f);
			int nextCol = CrolDraw.withAlpha(rgb, opacity * 0.42f);
			font.drawInBatch(next, -nw * 0.5f, 12f, nextCol, false, pose.last().pose(), buffers,
				flat ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
			pose.popPose();
		}

		pose.popPose();
		buffers.endBatch();
	}

	private static void drawDisappearingWords3D(Font font, MultiBufferSource.BufferSource buffers,
			Matrix4f mat, String line, float y, int rgb, float baseAlpha, float p, boolean seeThrough) {
		String[] words = line.split("\\s+");
		if (words.length == 0) return;
		float spaceW = font.width(" ");
		float totalW = 0f;
		float[] widths = new float[words.length];
		for (int i = 0; i < words.length; i++) {
			widths[i] = font.width(words[i]);
			totalW += widths[i] + (i + 1 < words.length ? spaceW : 0f);
		}

		float x = -totalW * 0.5f;
		float endFade = p > 0.84f ? Math.max(0f, Math.min(1f, 1f - (p - 0.84f) / 0.16f)) : 1f;
		Font.DisplayMode dm = seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;

		for (int i = 0; i < words.length; i++) {
			float start = (i / (float) words.length) * 0.72f;
			float local = (p - start) / 0.22f;
			float wordIn = Math.max(0f, Math.min(1f, local));
			float wordAlpha = (0.18f + 0.82f * wordIn) * endFade * baseAlpha;
			float dy = (1f - wordIn) * 3.0f - (1f - endFade) * 4.5f;
			boolean isCurrent = (local >= 0f && local <= 1.15f);
			int col = isCurrent
				? CrolDraw.lerpColor(0xFF000000 | rgb, 0xFF000000 | ThemeManager.accentHoverRgb(), 0.45f)
				: (0xFF000000 | rgb);
			font.drawInBatch(words[i], x, y + dy, CrolDraw.withAlpha(col, wordAlpha), false, mat, buffers,
				dm, 0, LightTexture.FULL_BRIGHT);
			x += widths[i] + spaceW;
		}
	}

	private static void renderSpeedLines(PoseStack pose, MultiBufferSource.BufferSource buffers,
			SpeedLines sl, Minecraft mc, Camera cam) {
		if (mc.player == null) return;
		String trig = sl.trigger.get();
		boolean active = "Always".equalsIgnoreCase(trig)
			|| mc.player.isFallFlying()
			|| ("Sprint+Elytra".equalsIgnoreCase(trig) && mc.player.isSprinting());
		if (!active) return;

		int count = Math.max(12, Math.min(48, (int) Math.round(sl.density.get())));
		float len = sl.length.getFloat();
		float baseAlpha = sl.opacity.getFloat() * (mc.player.isFallFlying() ? 1.0f : 0.72f);
		int rgb = sl.color.getRgb();
		double t = System.currentTimeMillis() * 0.008;

		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		pose.pushPose();
		// Near-camera billboard plane facing player directly
		pose.mulPose(cam.rotation());
		pose.translate(0f, 0f, -0.78f);
		Matrix4f m = pose.last().pose();

		for (int i = 0; i < count; i++) {
			double ang = Math.PI * 2.0 * i / count + Math.sin(t * 0.35 + i * 1.9) * 0.06;
			float jitter = (float) ((Math.sin(t * 1.7 + i * 7.13) + 1.0) * 0.5);
			float rOuter = 0.78f + jitter * 0.14f;
			float rInner = rOuter - len * (0.65f + jitter * 0.55f);
			float halfW = 0.006f + jitter * 0.008f;

			float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
			float px = -sa * halfW, py = ca * halfW;
			float ox = ca * rOuter, oy = sa * rOuter;
			float ix = ca * rInner, iy = sa * rInner;

			int cOut = CrolDraw.withAlpha(rgb, baseAlpha * (0.45f + 0.55f * jitter));
			int cIn = CrolDraw.withAlpha(rgb, 0f);
			quad(glow, m, ox - px, oy - py, 0f, cOut, ox + px, oy + py, 0f, cOut, ix, iy, 0f, cIn, ix, iy, 0f, cIn);
		}
		pose.popPose();
	}

    private record CosCtx(PoseStack pose, VertexConsumer vc, boolean glow, Matrix4f base, Quaternionf camRot) {}

    @FunctionalInterface
    private interface CosModel { void draw(CosCtx c); }

    private static LocalPlayer cosPlayer(boolean allowFirstPerson) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || p.isInvisible() || p.isSpectator() || p.isSleeping()) return null;
        if (mc.options.getCameraType().isFirstPerson() && !allowFirstPerson) return null;
        return p;
    }

    /** Два прохода подряд: сначала все FACES, потом все GLOW (BufferSource нельзя чередовать по старой ссылке). */
    private static void cosRender(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, Vec3 origin, CosModel model) {
        Vec3 cp = cam.position();
        pose.pushPose();
        pose.translate(origin.x - cp.x, origin.y - cp.y, origin.z - cp.z);
        Matrix4f base = new Matrix4f(pose.last().pose());
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1;
            VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
            model.draw(new CosCtx(pose, vc, glow, base, cam.rotation()));
        }
        pose.popPose();
    }

    private static boolean cosSneak(LocalPlayer p) {
        return p.isShiftKeyDown() && !p.getAbilities().flying;
    }

    /** Начало координат на линии плеч: +Z вперёд, +X влево от игрока. */
    private static void cosTorso(PoseStack pose, LocalPlayer p, float pt) {
        boolean sneak = cosSneak(p);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot)));
        pose.translate(0.0, sneak ? 1.10 : 1.40, 0.0);
        if (sneak) pose.mulPose(Axis.XP.rotation(0.5f));
    }

    /** Начало координат в шее, с поворотом и наклоном головы. */
    private static void cosHead(PoseStack pose, LocalPlayer p, float pt) {
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, p.yHeadRotO, p.yHeadRot)));
        pose.translate(0.0, cosSneak(p) ? 1.04 : 1.40, 0.0);
        pose.mulPose(Axis.XP.rotationDegrees(p.getViewXRot(pt)));
    }

    private static int cosArgb(int rgb, float a) {
        return (Mth.clamp((int) (a * 255f), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static int cosMix(int a, int b, float t) {
        t = Mth.clamp(t, 0f, 1f);
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int cosLit(int rgb, float k) {
        if (k > 1f) return cosMix(rgb, 0xFFFFFF, k - 1f);
        return cosMix(0x000000, rgb, k);
    }

    private static Vector3f v3(float x, float y, float z) { return new Vector3f(x, y, z); }

    private static Vector3f cosCenter(Vector3f[] ring) {
        Vector3f s = new Vector3f();
        for (Vector3f v : ring) s.add(v);
        return s.div(ring.length);
    }

    /** Грань: обход разворачивается наружу от inside (не страшен culling), свет по нормали. */
    private static void cosFace(CosCtx c, Vector3f a, Vector3f b, Vector3f d, Vector3f e,
                                Vector3f inside, int rgbAB, int rgbDE, float alpha) {
        Vector3f n = new Vector3f(d).sub(a).cross(new Vector3f(e).sub(b));
        Vector3f out = new Vector3f(a).add(b).add(d).add(e).mul(0.25f).sub(inside);
        boolean flip = n.dot(out) < 0;
        if (flip) n.negate();
        if (n.lengthSquared() > 1.0e-12f) n.normalize();
        float k = c.glow ? 1f : n.y > 0.6f ? 1.18f : n.y < -0.6f ? 0.5f
                : Math.abs(n.z) >= Math.abs(n.x) ? 0.9f : 0.64f;
        int c1 = cosArgb(cosLit(rgbAB, k), alpha);
        int c2 = cosArgb(cosLit(rgbDE, k), alpha);
        Matrix4f m = c.pose.last().pose();
        if (!flip) {
            quad(c.vc, m, a.x, a.y, a.z, c1, b.x, b.y, b.z, c1, d.x, d.y, d.z, c2, e.x, e.y, e.z, c2);
        } else {
            quad(c.vc, m, a.x, a.y, a.z, c1, e.x, e.y, e.z, c2, d.x, d.y, d.z, c2, b.x, b.y, b.z, c1);
        }
    }

    /** Объёмное тело из сечений (в каждом кольце чётное число точек, сечение выпуклое). */
    private static void cosLoft(CosCtx c, Vector3f[][] rings, int[] rgb, float alpha, boolean caps) {
        for (int i = 0; i < rings.length - 1; i++) {
            Vector3f[] r0 = rings[i], r1 = rings[i + 1];
            Vector3f inside = cosCenter(r0).add(cosCenter(r1)).mul(0.5f);
            for (int k = 0; k < r0.length; k++) {
                int j = (k + 1) % r0.length;
                cosFace(c, r0[k], r0[j], r1[j], r1[k], inside, rgb[i], rgb[i + 1], alpha);
            }
        }
        if (!caps) return;
        int last = rings.length - 1;
        for (int end = 0; end < 2; end++) {
            Vector3f[] r = rings[end == 0 ? 0 : last];
            Vector3f mid = cosCenter(r);
            Vector3f inside = cosCenter(rings[end == 0 ? 1 : last - 1]);
            int col = rgb[end == 0 ? 0 : last];
            for (int k = 0; k < r.length; k += 2) {
                cosFace(c, mid, r[k], r[(k + 1) % r.length], r[(k + 2) % r.length], inside, col, col, alpha);
            }
        }
    }

    private static float[][] cosPoly(int n, float radius) {
        float[][] p = new float[n][];
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n + Mth.HALF_PI;
            p[i] = new float[]{Mth.cos(a) * radius, Mth.sin(a) * radius};
        }
        return p;
    }

    /** Объёмная рамка по замкнутому контуру в плоскости XY. */
    private static void cosFrame(CosCtx c, float[][] o, float inner, float z0, float z1, int rgbA, int rgbB, float alpha) {
        for (int i = 0; i < o.length; i++) {
            float[] p = o[i], q = o[(i + 1) % o.length];
            Vector3f[] a = {v3(p[0], p[1], z0), v3(p[0], p[1], z1),
                    v3(p[0] * inner, p[1] * inner, z1), v3(p[0] * inner, p[1] * inner, z0)};
            Vector3f[] b = {v3(q[0], q[1], z0), v3(q[0], q[1], z1),
                    v3(q[0] * inner, q[1] * inner, z1), v3(q[0] * inner, q[1] * inner, z0)};
            int col = (i & 1) == 0 ? rgbA : rgbB;
            cosLoft(c, new Vector3f[][]{a, b}, new int[]{col, col}, alpha, false);
        }
    }

    private static void cosBox(CosCtx c, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, float alpha) {
        drawShadedBox(c.vc, c.pose.last().pose(), x0, y0, z0, x1, y1, z1,
                cosArgb(cosLit(rgb, 1.18f), alpha), cosArgb(cosLit(rgb, 0.9f), alpha), cosArgb(cosLit(rgb, 0.64f), alpha));
    }

    private static void cosGem(CosCtx c, float x, float y, float z, float size, int rgb, float alpha) {
        c.pose.pushPose();
        c.pose.translate(x, y, z);
        drawOctahedron(c.vc, c.pose.last().pose(), size,
                cosArgb(cosLit(rgb, 1.35f), alpha), cosArgb(rgb, alpha), cosArgb(cosLit(rgb, 0.55f), alpha));
        c.pose.popPose();
    }

    /** Мягкий billboard-ореол (только в GLOW-проходе): центр яркий, край прозрачный. */
    private static void cosGlow(CosCtx c, float x, float y, float z, float radius, int rgb, float alpha) {
        if (!c.glow) return;
        Vector3f p = new Matrix4f(c.base).invert().mul(c.pose.last().pose()).transformPosition(x, y, z, new Vector3f());
        Matrix4f m = new Matrix4f(c.base).translate(p.x, p.y, p.z).rotate(c.camRot);
        int in = cosArgb(rgb, alpha), out = cosArgb(rgb, 0f);
        for (int i = 0; i < 6; i++) {
            float a0 = Mth.TWO_PI * i / 6f, a1 = a0 + Mth.TWO_PI / 12f, a2 = a0 + Mth.TWO_PI / 6f;
            quad(c.vc, m, 0f, 0f, 0f, in,
                    Mth.cos(a0) * radius, Mth.sin(a0) * radius, 0f, out,
                    Mth.cos(a1) * radius, Mth.sin(a1) * radius, 0f, out,
                    Mth.cos(a2) * radius, Mth.sin(a2) * radius, 0f, out);
        }
    }

    // ================= BackBlades =================

    public static void renderBackBlades(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        BackBlades mod = BackBlades.INSTANCE;
        if (mod == null || !mod.enabled) return;
        LocalPlayer p = cosPlayer(mod.firstPerson());
        if (p == null || p.isVisuallySwimming() || p.isFallFlying()) return;

        float t = (p.tickCount + pt) / 20f;
        float breath = 0.5f + 0.5f * Mth.sin(t * 2.2f * mod.speed());
        int col = mod.color(), acc = mod.accent();
        float size = mod.size();
        String mode = mod.mode();

        cosRender(pose, buf, cam, p.getPosition(pt), c -> {
            c.pose.pushPose();
            cosTorso(c.pose, p, pt);
            c.pose.translate(0.0, -0.35, -0.29);
            c.pose.mulPose(Axis.XP.rotationDegrees(2f));
            c.pose.scale(size, size, 1f);
            switch (mode) {
                case "Single" -> cosKatana(c, 40f, 0f, col, acc, breath);
                case "DualScythe" -> {
                    cosScythe(c, 36f, 0f, col, acc, breath);
                    cosScythe(c, -36f, -0.07f, col, acc, breath);
                }
                default -> {
                    cosKatana(c, 40f, 0f, col, acc, breath);
                    cosKatana(c, -40f, -0.07f, col, acc, breath);
                }
            }
            c.pose.popPose();
        });
    }

    private static Vector3f[] cosBladeRing(float x, float y, float w, float th, float s) {
        return new Vector3f[]{v3(x - s * w, y, 0), v3(x - s * w * 0.4f, y, th), v3(x + s * w * 0.7f, y, th),
                v3(x + s * w, y, 0), v3(x + s * w * 0.7f, y, -th), v3(x - s * w * 0.4f, y, -th)};
    }

    private static Vector3f[] cosDiamondXZ(float x, float y, float rx, float rz) {
        return new Vector3f[]{v3(x - rx, y, 0), v3(x, y, rz), v3(x + rx, y, 0), v3(x, y, -rz)};
    }

    private static void cosKatana(CosCtx c, float roll, float z, int col, int acc, float breath) {
        float s = roll > 0 ? 1f : -1f;
        float[] us = {0f, 0.2f, 0.4f, 0.6f, 0.8f, 0.91f, 1f};
        float[] ws = {0.048f, 0.047f, 0.045f, 0.043f, 0.040f, 0.028f, 0.002f};
        int n = us.length;
        Vector3f[][] blade = new Vector3f[n][], core = new Vector3f[n - 1][], edge = new Vector3f[n][];
        int[] bladeCol = new int[n], coreCol = new int[n - 1], edgeCol = new int[n];
        for (int i = 0; i < n; i++) {
            float u = us[i], w = ws[i];
            float y = 0.33f - u * 0.93f;
            float x = s * (0.07f * u * u + (0.048f - w) * 0.8f);
            float th = i == n - 1 ? 0.002f : 0.017f;
            blade[i] = cosBladeRing(x, y, w, th, s);
            bladeCol[i] = cosMix(0x3A4258, col, 0.2f + 0.2f * u);
            float ex = x - s * w;
            float er = i == n - 1 ? 0.002f : 1f;
            edge[i] = cosDiamondXZ(ex, y, c.glow ? 0.034f * er + 0.002f : 0.011f * er + 0.001f,
                    c.glow ? 0.03f * er + 0.002f : 0.012f * er + 0.001f);
            edgeCol[i] = c.glow ? col : cosMix(col, 0xFFFFFF, 0.45f + 0.25f * breath);
            if (i < n - 1) {
                float cx = x + s * w * 0.15f;
                core[i] = cosDiamondXZ(cx, y, 0.009f, th + 0.006f);
                coreCol[i] = cosMix(col, acc, u);
            }
        }
        c.pose.pushPose();
        c.pose.translate(0f, 0f, z);
        c.pose.mulPose(Axis.ZP.rotationDegrees(roll));
        if (!c.glow) {
            cosLoft(c, blade, bladeCol, 1f, true);
            cosLoft(c, core, coreCol, 1f, true);
            cosLoft(c, edge, edgeCol, 1f, true);
            // гарда
            cosBox(c, -0.085f, 0.33f, -0.034f, 0.085f, 0.362f, 0.034f, acc, 1f);
            cosBox(c, -0.045f, 0.318f, -0.028f, 0.045f, 0.374f, 0.028f, 0x2A2D3A, 1f);
            cosGem(c, 0f, 0.346f, 0.042f, 0.022f, col, 1f);
            cosGem(c, 0f, 0.346f, -0.042f, 0.022f, col, 1f);
            // рукоять и ромбовидная оплётка
            cosBox(c, -0.022f, 0.362f, -0.018f, 0.022f, 0.62f, 0.018f, 0x17171F, 1f);
            for (int i = 0; i < 6; i++) {
                c.pose.pushPose();
                c.pose.translate(0f, 0.39f + i * 0.04f, 0f);
                c.pose.mulPose(Axis.ZP.rotationDegrees((i & 1) == 0 ? 24f : -24f));
                cosBox(c, -0.027f, -0.006f, -0.023f, 0.027f, 0.006f, 0.023f, acc, 1f);
                c.pose.popPose();
            }
            cosGem(c, 0f, 0.648f, 0f, 0.034f, acc, 1f);
        } else {
            cosLoft(c, edge, edgeCol, 0.18f + 0.2f * breath, false);
            for (int i = 1; i < n - 1; i += 2) {
                cosGlow(c, edge[i][0].x + s * 0.011f, edge[i][0].y, 0f, 0.14f, col, 0.08f + 0.1f * breath);
            }
            cosGlow(c, 0f, 0.346f, 0f, 0.1f, acc, 0.15f + 0.15f * breath);
        }
        c.pose.popPose();
    }

    private static void cosScythe(CosCtx c, float roll, float z, int col, int acc, float breath) {
        float s = roll > 0 ? -1f : 1f; // лезвие загнуто наружу, от головы
        int n = 8;
        Vector3f[][] blade = new Vector3f[n][], edge = new Vector3f[n][];
        int[] bladeCol = new int[n], edgeCol = new int[n];
        for (int i = 0; i < n; i++) {
            float u = i / (float) (n - 1);
            float x = s * 0.44f * u;
            float y = 0.62f + 0.09f * Mth.sin(Mth.PI * u) - 0.28f * u * u;
            float w = 0.085f * (1f - u) + 0.003f;
            float th = 0.022f * (1f - u) + 0.002f;
            blade[i] = new Vector3f[]{v3(x, y + 0.45f * w, 0), v3(x, y + 0.2f * w, th), v3(x, y - 0.6f * w, th * 0.6f),
                    v3(x, y - w, 0), v3(x, y - 0.6f * w, -th * 0.6f), v3(x, y + 0.2f * w, -th)};
            bladeCol[i] = cosMix(0x343A52, acc, 0.25f + 0.4f * u);
            float e = (c.glow ? 0.03f : 0.01f) * (1f - u * 0.8f);
            float ey = y - w;
            edge[i] = new Vector3f[]{v3(x, ey + e, 0), v3(x, ey, e), v3(x, ey - e, 0), v3(x, ey, -e)};
            edgeCol[i] = c.glow ? col : cosMix(col, 0xFFFFFF, 0.4f + 0.3f * breath);
        }
        c.pose.pushPose();
        c.pose.translate(0f, 0f, z);
        c.pose.mulPose(Axis.ZP.rotationDegrees(roll));
        if (!c.glow) {
            cosBox(c, -0.019f, -0.6f, -0.019f, 0.019f, 0.64f, 0.019f, 0x22222E, 1f);
            for (int i = 0; i < 4; i++) {
                float y = -0.3f + i * 0.055f;
                cosBox(c, -0.025f, y, -0.025f, 0.025f, y + 0.022f, 0.025f, acc, 1f);
            }
            cosBox(c, -0.034f, 0.57f, -0.032f, 0.034f, 0.66f, 0.032f, acc, 1f);
            cosGem(c, 0f, 0.615f, 0.042f, 0.022f, col, 1f);
            cosGem(c, 0f, 0.615f, -0.042f, 0.022f, col, 1f);
            cosGem(c, 0f, -0.63f, 0f, 0.038f, col, 1f);
            cosLoft(c, blade, bladeCol, 1f, true);
            cosLoft(c, edge, edgeCol, 1f, true);
        } else {
            cosLoft(c, edge, edgeCol, 0.18f + 0.2f * breath, false);
            for (int i = 1; i < n; i += 2) {
                cosGlow(c, edge[i][1].x, edge[i][1].y, 0f, 0.13f, col, 0.08f + 0.1f * breath);
            }
        }
        c.pose.popPose();
    }

    // ================= DemonHorns =================

    public static void renderDemonHorns(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        DemonHorns mod = DemonHorns.INSTANCE;
        if (mod == null || !mod.enabled) return;
        LocalPlayer p = cosPlayer(mod.firstPerson());
        if (p == null || p.isVisuallySwimming() || p.isFallFlying()) return;

        float t = (p.tickCount + pt) / 20f;
        int col = mod.color(), tip = mod.tip(), inner = mod.inner();
        float size = mod.size();
        boolean glow = mod.glow();
        String mode = mod.mode();

        cosRender(pose, buf, cam, p.getPosition(pt), c -> {
            c.pose.pushPose();
            cosHead(c.pose, p, pt);
            for (int i = 0; i < 2; i++) {
                float s = i == 0 ? 1f : -1f;
                switch (mode) {
                    case "CatEars" -> cosEar(c, s, t, size, 0.11f, 0.055f, 0.21f, col, col, inner, tip, glow);
                    case "Kitsune" -> cosEar(c, s, t, size, 0.105f, 0.055f, 0.37f, col, tip, inner, tip, glow);
                    default -> cosHorn(c, s, t, size, col, tip, glow);
                }
            }
            c.pose.popPose();
        });
    }

    private static void cosHorn(CosCtx c, float s, float t, float size, int col, int tip, boolean glow) {
        int n = 9;
        Vector3f p1 = v3(s * 0.27f, 0.11f, -0.06f), p2 = v3(s * 0.13f, 0.37f, 0.07f);
        Vector3f[][] rings = new Vector3f[n][];
        int[] rgb = new int[n];
        Vector3f[] path = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float u = i / (float) (n - 1);
            float a = 2f * (1f - u) * u, b = u * u;
            path[i] = v3(p1.x * a + p2.x * b, p1.y * a + p2.y * b, p1.z * a + p2.z * b);
            Vector3f tan = v3(2f * (1 - u) * p1.x + 2f * u * (p2.x - p1.x),
                    2f * (1 - u) * p1.y + 2f * u * (p2.y - p1.y),
                    2f * (1 - u) * p1.z + 2f * u * (p2.z - p1.z)).normalize();
            Vector3f side = new Vector3f(tan).cross(0f, 0f, 1f).normalize();
            Vector3f up = new Vector3f(tan).cross(side).normalize();
            float r = (0.064f * (1f - u) + 0.004f) * ((i & 1) == 1 ? 0.84f : 1f);
            rings[i] = new Vector3f[6];
            for (int k = 0; k < 6; k++) {
                float ang = Mth.TWO_PI * k / 6f;
                rings[i][k] = new Vector3f(path[i])
                        .add(new Vector3f(side).mul(Mth.cos(ang) * r))
                        .add(new Vector3f(up).mul(Mth.sin(ang) * r));
            }
            rgb[i] = cosMix(col, tip, u * u);
            if ((i & 1) == 1) rgb[i] = cosMix(rgb[i], 0x000000, 0.2f);
        }
        float pulse = 0.5f + 0.5f * Mth.sin(t * 3f);
        c.pose.pushPose();
        c.pose.translate(s * 0.14f, 0.505f, 0.03f);
        c.pose.scale(size, size, size);
        if (!c.glow) {
            cosLoft(c, rings, rgb, 1f, true);
        } else if (glow) {
            for (int i = 5; i < n; i++) {
                cosGlow(c, path[i].x, path[i].y, path[i].z, 0.07f, tip, 0.06f * (i - 4) * (0.6f + 0.4f * pulse));
            }
        }
        c.pose.popPose();
    }

    private static void cosEar(CosCtx c, float s, float t, float size, float w, float d, float h,
                               int col, int topCol, int inner, int accent, boolean glow) {
        float[] us = {0f, 0.35f, 0.64f, 0.72f, 1f};
        Vector3f[][] ear = new Vector3f[us.length][];
        int[] rgb = new int[us.length];
        for (int i = 0; i < us.length; i++) {
            float u = us[i];
            float rw = w * (1f - u) * (1f + 0.35f * u) + 0.003f;
            float rd = d * (1f - u) + 0.003f;
            float y = h * u;
            ear[i] = new Vector3f[]{v3(-rw, y, -rd * 0.6f), v3(rw, y, -rd * 0.6f), v3(rw * 0.85f, y, rd), v3(-rw * 0.85f, y, rd)};
            rgb[i] = u < 0.7f ? col : topCol;
        }
        float[] iu = {0.06f, 0.4f, 0.78f};
        Vector3f[][] in = new Vector3f[iu.length][];
        int[] inCol = new int[iu.length];
        for (int i = 0; i < iu.length; i++) {
            float u = iu[i];
            float rw = i == 2 ? 0.003f : (w * (1f - u) * (1f + 0.35f * u)) * 0.6f;
            float z = d * (1f - u) + 0.008f;
            float y = h * u;
            in[i] = new Vector3f[]{v3(-rw, y, z - 0.008f), v3(rw, y, z - 0.008f), v3(rw, y, z + 0.006f), v3(-rw, y, z + 0.006f)};
            inCol[i] = cosMix(inner, 0xFFFFFF, u * 0.25f);
        }
        float cyc = (t + (s > 0 ? 0f : 0.23f)) % 4.2f;
        float twitch = cyc < 0.3f ? Mth.sin(cyc / 0.3f * Mth.TWO_PI) * 9f : 0f;
        c.pose.pushPose();
        c.pose.translate(s * 0.155f, 0.495f, 0.01f);
        c.pose.mulPose(Axis.ZP.rotationDegrees(-s * (16f + twitch)));
        c.pose.mulPose(Axis.YP.rotationDegrees(s * 12f));
        c.pose.scale(size, size, size);
        if (!c.glow) {
            cosLoft(c, ear, rgb, 1f, true);
            cosLoft(c, in, inCol, 1f, true);
        } else if (glow) {
            cosGlow(c, 0f, h * 0.92f, 0f, 0.07f, accent, 0.18f);
        }
        c.pose.popPose();
    }

    // ================= Companion =================

    private static Vec3 cosPetPos;
    private static float cosPetYaw;
    private static long cosPetNanos;
    private static Object cosPetLevel;

    public static void renderCompanion(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        Companion mod = Companion.INSTANCE;
        if (mod == null || !mod.enabled) return;
        LocalPlayer p = cosPlayer(mod.firstPerson());
        if (p == null) return;

        float t = (p.tickCount + pt) / 20f;
        float speed = mod.speed();
        float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        float rad = yaw * Mth.DEG_TO_RAD;
        double side = mod.rightShoulder() ? -0.8 : 0.8;
        Vec3 base = p.getPosition(pt);
        Vec3 target = base.add(Mth.cos(rad) * side + Mth.sin(rad) * 0.1,
                cosSneak(p) ? 1.35 : 1.62,
                Mth.sin(rad) * side - Mth.cos(rad) * 0.1);

        long now = System.nanoTime();
        float dt = Mth.clamp((now - cosPetNanos) / 1.0e9f, 0f, 0.1f);
        cosPetNanos = now;
        Object level = Minecraft.getInstance().level;
        if (cosPetPos == null || cosPetLevel != level || cosPetPos.distanceToSqr(target) > 16.0) {
            cosPetPos = target;
            cosPetYaw = yaw;
            cosPetLevel = level;
        } else {
            float k = 1f - (float) Math.exp(-dt * 8f * speed);
            cosPetPos = cosPetPos.lerp(target, k);
            cosPetYaw = Mth.rotLerp(k, cosPetYaw, yaw);
        }
        // не даём питомцу пролетать сквозь игрока при разворотах
        double dx = cosPetPos.x - base.x, dz = cosPetPos.z - base.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 0.65 && dist > 1.0e-4) {
            cosPetPos = new Vec3(base.x + dx / dist * 0.65, cosPetPos.y, base.z + dz / dist * 0.65);
        }

        int col = mod.color(), acc = mod.accent();
        float size = mod.size();
        float anim = t * speed;
        String mode = mod.mode();
        float petYaw = cosPetYaw;

        cosRender(pose, buf, cam, cosPetPos, c -> {
            c.pose.pushPose();
            c.pose.translate(0.0, Mth.sin(anim * 2.4f) * 0.06, 0.0);
            c.pose.mulPose(Axis.YP.rotationDegrees(-petYaw));
            c.pose.scale(size, size, size);
            switch (mode) {
                case "MiniAngel" -> cosAngel(c, anim, col, acc);
                case "CrystalSpirit" -> cosSpirit(c, anim, col, acc);
                default -> cosDrone(c, anim, col, acc);
            }
            c.pose.popPose();
        });
    }

    /** Восьмигранное тело вращения вокруг Y. */
    private static void cosRound(CosCtx c, float[] ys, float[] rs, int rgb) {
        Vector3f[][] rings = new Vector3f[ys.length][8];
        int[] cols = new int[ys.length];
        for (int i = 0; i < ys.length; i++) {
            for (int k = 0; k < 8; k++) {
                float a = Mth.TWO_PI * (k + 0.5f) / 8f;
                rings[i][k] = v3(Mth.cos(a) * rs[i], ys[i], Mth.sin(a) * rs[i]);
            }
            cols[i] = rgb;
        }
        cosLoft(c, rings, cols, 1f, true);
    }

    /** Горизонтальное объёмное кольцо. */
    private static void cosRingFlat(CosCtx c, int segs, float outer, float inner, float half, int a, int b, float alpha) {
        c.pose.pushPose();
        c.pose.mulPose(Axis.XP.rotationDegrees(90f));
        cosFrame(c, cosPoly(segs, outer), inner / outer, -half, half, a, b, alpha);
        c.pose.popPose();
    }

    private static void cosDrone(CosCtx c, float t, int col, int acc) {
        if (!c.glow) {
            cosRound(c, new float[]{-0.11f, -0.065f, 0.055f, 0.105f}, new float[]{0.065f, 0.135f, 0.135f, 0.075f}, 0x39415A);
            cosRingFlat(c, 8, 0.15f, 0.12f, 0.014f, col, col, 1f);
            cosBox(c, -0.065f, -0.052f, 0.11f, 0.065f, 0.048f, 0.138f, 0x10121A, 1f);
            cosBox(c, -0.042f, -0.022f, 0.134f, 0.042f, 0.02f, 0.152f, cosMix(col, 0xFFFFFF, 0.35f), 1f);
            cosBox(c, -0.007f, 0.1f, -0.007f, 0.007f, 0.215f, 0.007f, 0x8A93A8, 1f);
            cosGem(c, 0f, 0.235f, 0f, 0.028f, ((int) (t * 2f) & 1) == 0 ? acc : col, 1f);
        }
        cosGlow(c, 0f, 0f, 0.18f, 0.11f, col, 0.45f);
        cosGlow(c, 0f, 0.235f, 0f, 0.08f, acc, 0.35f);
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1f : -1f;
            c.pose.pushPose();
            c.pose.translate(s * 0.265f, 0.01f, 0f);
            if (!c.glow) {
                cosBox(c, s > 0 ? -0.135f : 0.09f, -0.012f, -0.014f, s > 0 ? -0.09f : 0.135f, 0.012f, 0.014f, 0x8A93A8, 1f);
            }
            c.pose.mulPose(Axis.ZP.rotationDegrees(-s * 10f + Mth.sin(t * 3f) * 4f));
            c.pose.mulPose(Axis.YP.rotationDegrees(s * t * 140f));
            if (!c.glow) cosRingFlat(c, 8, 0.1f, 0.075f, 0.022f, acc, 0x39415A, 1f);
            c.pose.mulPose(Axis.YP.rotationDegrees(s * t * 760f));
            if (!c.glow) {
                for (int k = 0; k < 3; k++) {
                    c.pose.pushPose();
                    c.pose.mulPose(Axis.YP.rotationDegrees(k * 120f));
                    cosBox(c, 0.01f, -0.005f, -0.012f, 0.076f, 0.005f, 0.012f, 0xC8D0E0, 1f);
                    c.pose.popPose();
                }
                cosBox(c, -0.015f, -0.018f, -0.015f, 0.015f, 0.018f, 0.015f, col, 1f);
            } else {
                ringAnnulus(c.vc, c.pose.last().pose(), -0.05f, 0.02f, 0.085f, 16, 0f, cosArgb(col, 0.5f), cosArgb(col, 0f));
                cosGlow(c, 0f, -0.05f, 0f, 0.09f, col, 0.3f);
            }
            c.pose.popPose();
        }
    }

    private static void cosAngel(CosCtx c, float t, int col, int acc) {
        float flap = 22f + 30f * Mth.sin(t * 9f);
        if (!c.glow) {
            cosRound(c, new float[]{-0.115f, -0.082f, -0.03f, 0.03f, 0.082f, 0.115f},
                    new float[]{0.045f, 0.094f, 0.12f, 0.12f, 0.094f, 0.045f}, 0xF4F6FF);
            cosBox(c, -0.052f, -0.012f, 0.106f, -0.022f, 0.028f, 0.122f, 0x25304A, 1f);
            cosBox(c, 0.022f, -0.012f, 0.106f, 0.052f, 0.028f, 0.122f, 0x25304A, 1f);
        }
        cosGlow(c, 0f, 0f, 0f, 0.3f, col, 0.22f);
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1f : -1f;
            c.pose.pushPose();
            c.pose.translate(s * 0.085f, 0.015f, -0.085f);
            c.pose.mulPose(Axis.YP.rotationDegrees(s * flap));
            for (int k = 0; k < 4; k++) {
                float len = 0.31f - k * 0.045f;
                c.pose.pushPose();
                c.pose.translate(0f, -k * 0.012f, -k * 0.006f);
                c.pose.mulPose(Axis.ZP.rotationDegrees(s * (38f - k * 22f)));
                float[] xs = {0f, len * 0.6f, len};
                float[] ws = {0.018f, 0.038f, 0.004f};
                Vector3f[][] f = new Vector3f[3][];
                for (int j = 0; j < 3; j++) {
                    float x = s * xs[j], w = ws[j];
                    f[j] = new Vector3f[]{v3(x, w, 0), v3(x, 0, 0.012f), v3(x, -w, 0), v3(x, 0, -0.012f)};
                }
                if (!c.glow) cosLoft(c, f, new int[]{0xFFFFFF, cosMix(0xFFFFFF, col, 0.25f), col}, 1f, true);
                else cosGlow(c, s * len * 0.8f, 0f, 0f, 0.07f, col, 0.18f);
                c.pose.popPose();
            }
            c.pose.popPose();
        }
        c.pose.pushPose();
        c.pose.translate(0f, 0.2f + Mth.sin(t * 3f) * 0.012f, 0f);
        c.pose.mulPose(Axis.XP.rotationDegrees(-8f));
        if (!c.glow) cosRingFlat(c, 14, 0.095f, 0.066f, 0.012f, acc, acc, 1f);
        else cosRingFlat(c, 14, 0.125f, 0.045f, 0.022f, acc, acc, 0.22f);
        c.pose.popPose();
    }

    private static void cosSpirit(CosCtx c, float t, int col, int acc) {
        float pulse = 0.5f + 0.5f * Mth.sin(t * 3f);
        if (!c.glow) {
            c.pose.pushPose();
            c.pose.mulPose(Axis.YP.rotationDegrees(-t * 140f));
            cosGem(c, 0f, 0f, 0f, 0.075f, acc, 1f);
            c.pose.popPose();
        }
        c.pose.pushPose();
        c.pose.mulPose(Axis.YP.rotationDegrees(t * 60f));
        c.pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 1.3f) * 12f));
        c.pose.scale(1f, 1.35f, 1f);
        if (!c.glow) cosGem(c, 0f, 0f, 0f, 0.15f, col, 0.42f);
        else cosGem(c, 0f, 0f, 0f, 0.175f, col, 0.1f + 0.08f * pulse);
        c.pose.popPose();
        cosGlow(c, 0f, 0f, 0f, 0.34f, col, 0.22f + 0.18f * pulse);
        for (int i = 0; i < 5; i++) {
            float a = t * 1.6f + Mth.TWO_PI * i / 5f;
            c.pose.pushPose();
            c.pose.translate(Mth.cos(a) * 0.29f, Mth.sin(a + i) * 0.1f, Mth.sin(a) * 0.29f);
            c.pose.mulPose(Axis.YP.rotationDegrees(t * 200f + i * 40f));
            c.pose.scale(1f, 1.9f, 1f);
            if (!c.glow) cosGem(c, 0f, 0f, 0f, 0.033f, (i & 1) == 0 ? col : acc, 1f);
            else cosGlow(c, 0f, 0f, 0f, 0.07f, (i & 1) == 0 ? col : acc, 0.3f);
            c.pose.popPose();
        }
    }

    // ================= ShieldAura =================

    public static void renderShieldAura(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        ShieldAura mod = ShieldAura.INSTANCE;
        if (mod == null || !mod.enabled) return;
        LocalPlayer p = cosPlayer(mod.firstPerson());
        if (p == null) return;
        boolean back = "BackShield".equals(mod.mode());
        if (back && (p.isVisuallySwimming() || p.isFallFlying())) return;

        float t = (p.tickCount + pt) / 20f;
        float speed = mod.speed(), op = mod.opacity(), radius = mod.radius();
        int col = mod.color(), col2 = mod.color2();
        int count = Mth.clamp(mod.panels(), 4, 6);
        boolean blades = BackBlades.INSTANCE != null && BackBlades.INSTANCE.enabled;

        cosRender(pose, buf, cam, p.getPosition(pt), c -> {
            if (back) {
                c.pose.pushPose();
                cosTorso(c.pose, p, pt);
                c.pose.translate(0.0, -0.38, blades ? -0.43 : -0.24);
                float s = Mth.clamp(radius / 1.1f, 0.8f, 1.3f);
                c.pose.scale(s, s, 1f);
                cosBackShield(c, 0.5f + 0.5f * Mth.sin(t * 2.5f * speed), col, col2, op);
                c.pose.popPose();
                return;
            }
            for (int i = 0; i < count; i++) {
                float phase = Mth.TWO_PI * i / count;
                float pulse = 0.5f + 0.5f * Mth.sin(t * 3f * speed + phase);
                c.pose.pushPose();
                c.pose.mulPose(Axis.YP.rotation(t * 0.8f * speed + phase));
                c.pose.translate(0.0, 0.95 + Mth.sin(t * 1.8f * speed + i * 1.7f) * 0.12, radius);
                cosHexPanel(c, pulse, col, col2, op);
                c.pose.popPose();
            }
        });
    }

    private static void cosPlate(CosCtx c, float[][] o, float[] zs, float[] scales, int[] rgb, float alpha) {
        Vector3f[][] rings = new Vector3f[zs.length][o.length];
        for (int i = 0; i < zs.length; i++) {
            for (int k = 0; k < o.length; k++) rings[i][k] = v3(o[k][0] * scales[i], o[k][1] * scales[i], zs[i]);
        }
        cosLoft(c, rings, rgb, alpha, true);
    }

    private static void cosHexPanel(CosCtx c, float pulse, int col, int col2, float op) {
        float[][] hex = cosPoly(6, 1f);
        if (!c.glow) {
            cosPlate(c, hex, new float[]{-0.006f, 0.006f}, new float[]{0.2f, 0.2f}, new int[]{col, col}, op * (0.22f + 0.14f * pulse));
            cosFrame(c, cosPoly(6, 0.245f), 0.82f, -0.024f, 0.024f, col, cosMix(col, col2, 0.3f), op);
            cosFrame(c, cosPoly(6, 0.135f), 0.86f, -0.016f, 0.016f, col2, col2, op);
            cosGem(c, 0f, 0f, 0f, 0.048f, cosMix(col2, 0xFFFFFF, 0.3f * pulse), op);
        } else {
            cosFrame(c, cosPoly(6, 0.285f), 0.66f, -0.034f, 0.034f, col, col, op * (0.07f + 0.13f * pulse));
            cosGlow(c, 0f, 0f, 0f, 0.3f, col2, op * (0.1f + 0.18f * pulse));
        }
    }

    private static void cosBackShield(CosCtx c, float pulse, int col, int col2, float op) {
        float[][] o = {{-0.24f, 0.29f}, {0f, 0.34f}, {0.24f, 0.29f}, {0.255f, 0.07f},
                {0.17f, -0.19f}, {0f, -0.36f}, {-0.17f, -0.19f}, {-0.255f, 0.07f}};
        if (!c.glow) {
            // выпуклый корпус (смотрит назад, в -Z)
            cosPlate(c, o, new float[]{0f, -0.035f, -0.062f}, new float[]{0.96f, 0.9f, 0.52f},
                    new int[]{0x1C2236, cosMix(0x2A3252, col, 0.25f), cosMix(0x343E66, col, 0.4f)}, op);
            cosFrame(c, o, 0.86f, 0.016f, -0.056f, col, cosMix(col, col2, 0.5f), op);
            // эмблема
            c.pose.pushPose();
            c.pose.translate(0f, 0.02f, -0.08f);
            c.pose.scale(1f, 1.5f, 0.55f);
            cosGem(c, 0f, 0f, 0f, 0.075f, col2, op);
            c.pose.popPose();
            for (int i = 0; i < 2; i++) {
                float s = i == 0 ? 1f : -1f;
                c.pose.pushPose();
                c.pose.translate(s * 0.09f, 0.04f, -0.066f);
                c.pose.mulPose(Axis.ZP.rotationDegrees(s * 32f));
                cosBox(c, -0.07f, -0.014f, -0.012f, 0.07f, 0.014f, 0.012f, col, op);
                cosBox(c, -0.05f, -0.07f, -0.012f, 0.05f, -0.048f, 0.012f, col2, op);
                c.pose.popPose();
            }
        } else {
            c.pose.pushPose();
            c.pose.translate(0f, 0f, -0.02f);
            cosFrame(c, o, 0.78f, 0.03f, -0.07f, col, col, op * (0.06f + 0.14f * pulse));
            c.pose.popPose();
            cosGlow(c, 0f, 0.02f, -0.12f, 0.22f, col2, op * (0.18f + 0.22f * pulse));
        }
    }

    // >>>>>>>> WorldRender3D_common.java <<<<<<<<
// ===== ОБЩИЕ ХЕЛПЕРЫ: вставить ОДИН раз, нужны всем пакам =====
// Импорты (в шапку WorldRender3D):
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
// Используется существующий quad(vc, mat, x,y,z,color ×4).

// ===== вставить внутрь класса =====
private static final float FX_PI = (float) Math.PI;
private static final float FX_TAU = FX_PI * 2f;
private static final Vector3f FX_V = new Vector3f();
private static final Quaternionf FX_Q = new Quaternionf();
private static final float[] FX_P = new float[18];
private static final float[] FX_R = new float[3];
private static final float[] FX_U = new float[3];

/** Заменяет альфу (a = 0..1). */
private static int fxA(int c, float a) {
    return ((int) (Mth.clamp(a, 0f, 1f) * 255f) << 24) | (c & 0xFFFFFF);
}

private static int fxMix(int a, int b, float t) {
    t = Mth.clamp(t, 0f, 1f);
    int al = (int) (((a >>> 24) & 255) + (((b >>> 24) & 255) - ((a >>> 24) & 255)) * t);
    int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
    int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
    int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
    return (al << 24) | (r << 16) | (g << 8) | bl;
}

private static int fxMul(int c, float k) {
    int r = Math.min(255, (int) (((c >> 16) & 255) * k));
    int g = Math.min(255, (int) (((c >> 8) & 255) * k));
    int b = Math.min(255, (int) ((c & 255) * k));
    return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
}

/** Детерминированный псевдослучай 0..1 без объектов. */
private static float fxRand(int seed, int i) {
    int h = seed + i * 0x9E3779B9;
    h ^= h >>> 16;
    h *= 0x85EBCA6B;
    h ^= h >>> 13;
    h *= 0xC2B2AE35;
    h ^= h >>> 16;
    return (h >>> 8) / 16777216f;
}

private static float fxOut(float t) {
    float u = 1f - Mth.clamp(t, 0f, 1f);
    return 1f - u * u * u;
}

/** Плавное появление до in и затухание после out (t = 0..1). */
private static float fxEnv(float t, float in, float out) {
    if (t < in) return Math.max(0f, t / in);
    if (t > out) return Math.max(0f, (1f - t) / (1f - out));
    return 1f;
}

private static float fxSec() {
    return (float) ((System.currentTimeMillis() % 3_600_000L) / 1000.0);
}

private static void fxTri(VertexConsumer vc, Matrix4f m,
                          float ax, float ay, float az, int ac,
                          float bx, float by, float bz, int bc,
                          float cx, float cy, float cz, int cc) {
    quad(vc, m, ax, ay, az, ac, bx, by, bz, bc, cx, cy, cz, cc, cx, cy, cz, cc);
}

/** Лента с мягкими краями, развёрнутая к камере (e = камера в тех же координатах). */
private static void fxBeam(VertexConsumer vc, Matrix4f m, float ex, float ey, float ez,
                           float x0, float y0, float z0, float w0, int c0,
                           float x1, float y1, float z1, float w1, int c1) {
    float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
    float vx = (x0 + x1) * 0.5f - ex, vy = (y0 + y1) * 0.5f - ey, vz = (z0 + z1) * 0.5f - ez;
    float sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx;
    float len = Mth.sqrt(sx * sx + sy * sy + sz * sz);
    if (len < 1.0e-6f) return;
    sx /= len;
    sy /= len;
    sz /= len;
    int e0 = c0 & 0xFFFFFF, e1 = c1 & 0xFFFFFF;
    quad(vc, m, x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, e0, x0, y0, z0, c0,
            x1, y1, z1, c1, x1 - sx * w1, y1 - sy * w1, z1 - sz * w1, e1);
    quad(vc, m, x0, y0, z0, c0, x0 + sx * w0, y0 + sy * w0, z0 + sz * w0, e0,
            x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, e1, x1, y1, z1, c1);
}

/** Считает базис «лицом к камере» для точки c: результат в FX_R и FX_U. */
private static void fxBasis(float ex, float ey, float ez, float cx, float cy, float cz) {
    float fx = ex - cx, fy = ey - cy, fz = ez - cz;
    float l = Mth.sqrt(fx * fx + fy * fy + fz * fz);
    if (l < 1.0e-5f) {
        fx = 0f;
        fy = 0f;
        fz = 1f;
    } else {
        fx /= l;
        fy /= l;
        fz /= l;
    }
    float rx = fz, rz = -fx;
    float rl = Mth.sqrt(rx * rx + rz * rz);
    if (rl < 1.0e-4f) {
        rx = 1f;
        rz = 0f;
    } else {
        rx /= rl;
        rz /= rl;
    }
    FX_R[0] = rx;
    FX_R[1] = 0f;
    FX_R[2] = rz;
    FX_U[0] = fy * rz;
    FX_U[1] = fz * rx - fx * rz;
    FX_U[2] = -fy * rx;
}

/** Мягкая дуга в плоскости камеры (нужен fxBasis). */
private static void fxBillArc(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz,
                              float r, float half, float a0, float a1, int segs, int c0, int c1) {
    for (int i = 0; i < segs; i++) {
        float u0 = i / (float) segs, u1 = (i + 1) / (float) segs;
        float b0 = a0 + (a1 - a0) * u0, b1 = a0 + (a1 - a0) * u1;
        float cs0 = Mth.cos(b0), sn0 = Mth.sin(b0), cs1 = Mth.cos(b1), sn1 = Mth.sin(b1);
        float ax = FX_R[0] * cs0 + FX_U[0] * sn0, ay = FX_U[1] * sn0, az = FX_R[2] * cs0 + FX_U[2] * sn0;
        float bx = FX_R[0] * cs1 + FX_U[0] * sn1, by = FX_U[1] * sn1, bz = FX_R[2] * cs1 + FX_U[2] * sn1;
        int k0 = fxMix(c0, c1, u0), k1 = fxMix(c0, c1, u1);
        float in = r - half, out = r + half;
        quad(vc, m, cx + ax * in, cy + ay * in, cz + az * in, k0 & 0xFFFFFF,
                cx + ax * r, cy + ay * r, cz + az * r, k0,
                cx + bx * r, cy + by * r, cz + bz * r, k1,
                cx + bx * in, cy + by * in, cz + bz * in, k1 & 0xFFFFFF);
        quad(vc, m, cx + ax * r, cy + ay * r, cz + az * r, k0,
                cx + ax * out, cy + ay * out, cz + az * out, k0 & 0xFFFFFF,
                cx + bx * out, cy + by * out, cz + bz * out, k1 & 0xFFFFFF,
                cx + bx * r, cy + by * r, cz + bz * r, k1);
    }
}

private static void fxBillDisc(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float r, int c) {
    int e = c & 0xFFFFFF;
    for (int i = 0; i < 16; i++) {
        float a = FX_TAU * i / 16f, b = FX_TAU * (i + 1) / 16f;
        float ca = Mth.cos(a) * r, sa = Mth.sin(a) * r, cb = Mth.cos(b) * r, sb = Mth.sin(b) * r;
        fxTri(vc, m, cx, cy, cz, c,
                cx + FX_R[0] * ca + FX_U[0] * sa, cy + FX_U[1] * sa, cz + FX_R[2] * ca + FX_U[2] * sa, e,
                cx + FX_R[0] * cb + FX_U[0] * sb, cy + FX_U[1] * sb, cz + FX_R[2] * cb + FX_U[2] * sb, e);
    }
}

/** Мягкая горизонтальная дуга. */
private static void fxArc(VertexConsumer vc, Matrix4f m, float y, float r, float half,
                          float a0, float a1, int segs, int c0, int c1) {
    float in = Math.max(0f, r - half), out = r + half;
    for (int i = 0; i < segs; i++) {
        float u0 = i / (float) segs, u1 = (i + 1) / (float) segs;
        float b0 = a0 + (a1 - a0) * u0, b1 = a0 + (a1 - a0) * u1;
        float cs0 = Mth.cos(b0), sn0 = Mth.sin(b0), cs1 = Mth.cos(b1), sn1 = Mth.sin(b1);
        int k0 = fxMix(c0, c1, u0), k1 = fxMix(c0, c1, u1);
        quad(vc, m, cs0 * in, y, sn0 * in, k0 & 0xFFFFFF, cs0 * r, y, sn0 * r, k0,
                cs1 * r, y, sn1 * r, k1, cs1 * in, y, sn1 * in, k1 & 0xFFFFFF);
        quad(vc, m, cs0 * r, y, sn0 * r, k0, cs0 * out, y, sn0 * out, k0 & 0xFFFFFF,
                cs1 * out, y, sn1 * out, k1 & 0xFFFFFF, cs1 * r, y, sn1 * r, k1);
    }
}

/** Мягкий горизонтальный эллипс. */
private static void fxFloorEllipse(VertexConsumer vc, Matrix4f m, float cx, float y, float cz,
                                   float rx, float rz, int c) {
    int e = c & 0xFFFFFF;
    for (int i = 0; i < 16; i++) {
        float a = FX_TAU * i / 16f, b = FX_TAU * (i + 1) / 16f;
        fxTri(vc, m, cx, y, cz, c,
                cx + Mth.cos(a) * rx, y, cz + Mth.sin(a) * rz, e,
                cx + Mth.cos(b) * rx, y, cz + Mth.sin(b) * rz, e);
    }
}

/** Вертикальная цилиндрическая стенка. */
private static void fxBand(VertexConsumer vc, Matrix4f m, float r, float y0, float y1, int bottom, int top) {
    for (int i = 0; i < 24; i++) {
        float a = FX_TAU * i / 24f, b = FX_TAU * (i + 1) / 24f;
        float ax = Mth.cos(a) * r, az = Mth.sin(a) * r, bx = Mth.cos(b) * r, bz = Mth.sin(b) * r;
        quad(vc, m, ax, y0, az, bottom, bx, y0, bz, bottom, bx, y1, bz, top, ax, y1, az, top);
    }
}

private static void fxDome(VertexConsumer vc, Matrix4f m, float r, int low, int high) {
    for (int j = 0; j < 6; j++) {
        float p0 = FX_PI * 0.5f * j / 6f, p1 = FX_PI * 0.5f * (j + 1) / 6f;
        float r0 = Mth.cos(p0) * r, y0 = Mth.sin(p0) * r, r1 = Mth.cos(p1) * r, y1 = Mth.sin(p1) * r;
        int c0 = fxMix(low, high, j / 6f), c1 = fxMix(low, high, (j + 1) / 6f);
        for (int i = 0; i < 24; i++) {
            float a = FX_TAU * i / 24f, b = FX_TAU * (i + 1) / 24f;
            quad(vc, m, Mth.cos(a) * r0, y0, Mth.sin(a) * r0, c0, Mth.cos(b) * r0, y0, Mth.sin(b) * r0, c0,
                    Mth.cos(b) * r1, y1, Mth.sin(b) * r1, c1, Mth.cos(a) * r1, y1, Mth.sin(a) * r1, c1);
        }
    }
}

private static void fxPut(int i, float x, float y, float z, float cx, float cy, float cz) {
    FX_Q.transform(FX_V.set(x, y, z));
    FX_P[i * 3] = cx + FX_V.x;
    FX_P[i * 3 + 1] = cy + FX_V.y;
    FX_P[i * 3 + 2] = cz + FX_V.z;
}

/** Объёмный вращающийся кристалл: w = полуширина, h = полувысота. */
private static void fxCrystal(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz,
                              float w, float h, float rx, float ry, float rz, int c) {
    FX_Q.rotationXYZ(rx, ry, rz);
    fxPut(0, 0f, h, 0f, cx, cy, cz);
    fxPut(1, 0f, -h, 0f, cx, cy, cz);
    fxPut(2, w, 0f, 0f, cx, cy, cz);
    fxPut(3, 0f, 0f, w, cx, cy, cz);
    fxPut(4, -w, 0f, 0f, cx, cy, cz);
    fxPut(5, 0f, 0f, -w, cx, cy, cz);
    for (int k = 0; k < 4; k++) {
        int a = (2 + k) * 3, b = (2 + (k + 1) % 4) * 3;
        float shade = k == 0 ? 1.15f : k == 1 ? 0.9f : k == 2 ? 0.65f : 0.8f;
        int top = fxMul(c, shade), bot = fxMul(c, shade * 0.7f);
        fxTri(vc, m, FX_P[0], FX_P[1], FX_P[2], top, FX_P[a], FX_P[a + 1], FX_P[a + 2], top,
                FX_P[b], FX_P[b + 1], FX_P[b + 2], top);
        fxTri(vc, m, FX_P[3], FX_P[4], FX_P[5], bot, FX_P[a], FX_P[a + 1], FX_P[a + 2], bot,
                FX_P[b], FX_P[b + 1], FX_P[b + 2], bot);
    }
}

/** Объёмный сужающийся стержень (аналог loft из двух сечений). */
private static void fxLimb(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float r0,
                           float x1, float y1, float z1, float r1, int c0, int c1) {
    float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
    float l = Mth.sqrt(dx * dx + dy * dy + dz * dz);
    if (l < 1.0e-5f) return;
    dx /= l;
    dy /= l;
    dz /= l;
    boolean steep = Math.abs(dy) > 0.9f;
    float ax = steep ? 1f : 0f, ay = steep ? 0f : 1f;
    float ux = -dz * ay, uy = dz * ax, uz = dx * ay - dy * ax;
    float ul = Mth.sqrt(ux * ux + uy * uy + uz * uz);
    ux /= ul;
    uy /= ul;
    uz /= ul;
    float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
    for (int k = 0; k < 4; k++) {
        float s0 = k == 0 ? 1f : k == 2 ? -1f : 0f, t0 = k == 1 ? 1f : k == 3 ? -1f : 0f;
        float s1 = -t0, t1 = s0;
        float px = ux * s0 + vx * t0, py = uy * s0 + vy * t0, pz = uz * s0 + vz * t0;
        float qx = ux * s1 + vx * t1, qy = uy * s1 + vy * t1, qz = uz * s1 + vz * t1;
        float shade = k == 0 ? 1.1f : k == 1 ? 0.9f : k == 2 ? 0.65f : 0.8f;
        int a = fxMul(c0, shade), b = fxMul(c1, shade);
        quad(vc, m, x0 + px * r0, y0 + py * r0, z0 + pz * r0, a, x0 + qx * r0, y0 + qy * r0, z0 + qz * r0, a,
                x1 + qx * r1, y1 + qy * r1, z1 + qz * r1, b, x1 + px * r1, y1 + py * r1, z1 + pz * r1, b);
    }
}

/** Перо с толщиной: d = направление, n = нормаль плоскости (оба единичные, перпендикулярные). */
private static void fxFeather(VertexConsumer vc, Matrix4f m, float bx, float by, float bz,
                              float dx, float dy, float dz, float nx, float ny, float nz,
                              float len, float wid, float thick, int cb, int ct) {
    float sx = ny * dz - nz * dy, sy = nz * dx - nx * dz, sz = nx * dy - ny * dx;
    float h = wid * 0.5f;
    float mx = bx + dx * len * 0.55f, my = by + dy * len * 0.55f, mz = bz + dz * len * 0.55f;
    float lx = mx + sx * h, ly = my + sy * h, lz = mz + sz * h;
    float rx = mx - sx * h, ry = my - sy * h, rz = mz - sz * h;
    float tx = bx + dx * len, ty = by + dy * len, tz = bz + dz * len;
    int cm = fxMix(cb, ct, 0.45f);
    for (int side = -1; side <= 1; side += 2) {
        float fx = mx + nx * thick * side, fy = my + ny * thick * side, fz = mz + nz * thick * side;
        float k = side < 0 ? 1f : 0.75f;
        fxTri(vc, m, bx, by, bz, fxMul(cb, k), lx, ly, lz, fxMul(cm, k), fx, fy, fz, fxMul(cm, k * 1.12f));
        fxTri(vc, m, lx, ly, lz, fxMul(cm, k), tx, ty, tz, fxMul(ct, k), fx, fy, fz, fxMul(cm, k * 1.12f));
        fxTri(vc, m, tx, ty, tz, fxMul(ct, k * 0.88f), rx, ry, rz, fxMul(cm, k * 0.8f), fx, fy, fz, fxMul(cm, k));
        fxTri(vc, m, rx, ry, rz, fxMul(cm, k * 0.8f), bx, by, bz, fxMul(cb, k * 0.8f), fx, fy, fz, fxMul(cm, k));
    }
}


    // >>>>>>>> WorldRender3D_pack1_effects.java <<<<<<<<
// ===== ПАК 1: KillEffect + TotemEffect (нужен WorldRender3D_common) =====
// Импорты:
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import crolclient.client.modules.render.KillEffect;
import crolclient.client.modules.render.TotemEffect;
import crolclient.client.render.world.CrolRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
// Сигнатуры:
//   renderKillEffect(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
//   renderTotemEffect(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
// Используется существующий drawShadedBox(vc, m, x0,y0,z0, x1,y1,z1, top, frontBack, side).

// ===== вставить внутрь класса =====
private static final float[] FX_BOLT = new float[45];

private static void renderKillEffect(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    KillEffect mod = KillEffect.instance();
    if (!mod.enabled) return;
    var list = mod.effects();
    if (list.isEmpty()) return;
    int c1 = mod.color(), c2 = mod.color2();
    long now = System.currentTimeMillis();
    for (int pass = 0; pass < 2; pass++) {
        VertexConsumer vc = buf.getBuffer(pass == 0 ? CrolRenderTypes.FACES : CrolRenderTypes.GLOW);
        for (int i = 0; i < list.size(); i++) {
            KillEffect.Effect e = list.get(i);
            float t = Mth.clamp((now - e.born) / (float) e.life, 0f, 1f);
            pose.pushPose();
            pose.translate((float) (e.pos.x - cam.x), (float) (e.pos.y - cam.y), (float) (e.pos.z - cam.z));
            float ex = (float) (cam.x - e.pos.x), ey = (float) (cam.y - e.pos.y), ez = (float) (cam.z - e.pos.z);
            boolean glow = pass == 1;
            switch (e.mode) {
                case "Lightning" -> fxLightning(vc, pose.last().pose(), e, t, glow, c1, c2, ex, ey, ez);
                case "Shatter" -> fxShatter(vc, pose.last().pose(), e, t, glow, c1, c2, ex, ey, ez);
                case "Shockwave" -> fxShockwave(vc, pose.last().pose(), t, glow, c1, c2);
                case "Ascension" -> fxAscension(vc, pose, e, t, glow, c1, c2);
                default -> fxSoulPillar(vc, pose.last().pose(), e, t, glow, c1, c2, ex, ey, ez);
            }
            pose.popPose();
        }
    }
}

private static void fxSoulPillar(VertexConsumer vc, Matrix4f m, KillEffect.Effect e, float t, boolean glow,
                                 int c1, int c2, float ex, float ey, float ez) {
    float env = fxEnv(t, 0.12f, 0.6f);
    float r = Math.max(0.35f, e.width * 0.8f);
    float h = e.height * 1.8f * fxOut(t * 2.5f);
    if (!glow) {
        fxBand(vc, m, r * 0.65f, 0f, h, fxA(c1, 0.32f * env), fxA(c2, 0f));
        fxFloorEllipse(vc, m, 0f, 0.02f, 0f, r * 1.8f, r * 1.8f, fxA(c1, 0.4f * env));
        return;
    }
    fxBand(vc, m, r * 0.32f, 0f, h * 1.25f, fxA(c2, 0.42f * env), fxA(c1, 0f));
    fxArc(vc, m, 0.04f, r * (1.1f + 0.9f * fxOut(t)), 0.2f, 0f, FX_TAU, 32, fxA(c1, 0.7f * env), fxA(c1, 0.7f * env));
    for (int s = 0; s < 3; s++) {
        float px = 0f, py = 0f, pz = 0f;
        for (int i = 0; i <= 16; i++) {
            float u = i / 16f;
            float a = t * 9f + s * FX_TAU / 3f + u * 5.5f;
            float rr = r * (1f - u * 0.45f);
            float x = Mth.cos(a) * rr, y = u * h, z = Mth.sin(a) * rr;
            if (i > 0) {
                fxBeam(vc, m, ex, ey, ez, px, py, pz, 0.06f * (1f - u) + 0.015f, fxA(c1, env * (1f - u * 0.6f)),
                        x, y, z, 0.06f * (1f - u) + 0.01f, fxA(c2, env * (1f - u)));
            }
            px = x;
            py = y;
            pz = z;
        }
    }
    for (int k = 0; k < 14; k++) {
        float a = fxRand(e.seed, k) * FX_TAU + t * 3f;
        float u = fxRand(e.seed, k + 40) + t * 1.3f;
        u -= (int) u;
        float rr = r * (0.4f + fxRand(e.seed, k + 80) * 0.8f);
        fxCrystal(vc, m, Mth.cos(a) * rr, u * h * 1.15f, Mth.sin(a) * rr, 0.028f, 0.055f, 0f, a, 0f,
                fxA(c1, env * (1f - u)));
    }
}

private static void fxLightning(VertexConsumer vc, Matrix4f m, KillEffect.Effect e, float t, boolean glow,
                                int c1, int c2, float ex, float ey, float ez) {
    float sec = t * e.life / 1000f;
    float fade = fxEnv(t, 0.02f, 0.35f);
    if (!glow) {
        fxFloorEllipse(vc, m, 0f, 0.02f, 0f, 1.4f, 1.4f, fxA(c2, 0.35f * fade));
    } else {
        float bolt = Math.max(0f, 1f - t / 0.45f);
        if (bolt > 0f) {
            int seed = e.seed + (int) (sec * 16f) * 7919;
            for (int i = 0; i <= 14; i++) {
                float u = i / 14f, spread = Mth.sin(FX_PI * u) * 1.6f;
                FX_BOLT[i * 3] = (fxRand(seed, i * 2) - 0.5f) * spread;
                FX_BOLT[i * 3 + 1] = 14f * (1f - u);
                FX_BOLT[i * 3 + 2] = (fxRand(seed, i * 2 + 1) - 0.5f) * spread;
            }
            int white = fxA(0xFFFFFFFF, bolt), aura = fxA(c1, 0.55f * bolt);
            for (int i = 0; i < 14; i++) {
                int a = i * 3, b = a + 3;
                fxBeam(vc, m, ex, ey, ez, FX_BOLT[a], FX_BOLT[a + 1], FX_BOLT[a + 2], 0.28f, aura,
                        FX_BOLT[b], FX_BOLT[b + 1], FX_BOLT[b + 2], 0.28f, aura);
                fxBeam(vc, m, ex, ey, ez, FX_BOLT[a], FX_BOLT[a + 1], FX_BOLT[a + 2], 0.07f, white,
                        FX_BOLT[b], FX_BOLT[b + 1], FX_BOLT[b + 2], 0.07f, white);
                if (i % 3 == 2) {
                    float px = FX_BOLT[a], py = FX_BOLT[a + 1], pz = FX_BOLT[a + 2];
                    float ang = fxRand(seed, 200 + i) * FX_TAU;
                    for (int j = 1; j <= 4; j++) {
                        float x = px + Mth.cos(ang) * 0.45f + (fxRand(seed, i * 10 + j) - 0.5f) * 0.5f;
                        float y = py - 0.35f - fxRand(seed, i * 10 + j + 5) * 0.4f;
                        float z = pz + Mth.sin(ang) * 0.45f;
                        fxBeam(vc, m, ex, ey, ez, px, py, pz, 0.09f * (1f - (j - 1) / 4f), aura,
                                x, y, z, 0.09f * (1f - j / 4f), aura);
                        px = x;
                        py = y;
                        pz = z;
                    }
                }
            }
        }
        float flash = Math.max(0f, 1f - t * 4f);
        if (flash > 0f) {
            fxBasis(ex, ey, ez, 0f, e.height * 0.5f, 0f);
            fxBillDisc(vc, m, 0f, e.height * 0.5f, 0f, 2.2f, fxA(fxMix(c1, 0xFFFFFFFF, 0.6f), flash));
        }
        float rr = 0.3f + 2.8f * fxOut(t * 1.8f);
        fxArc(vc, m, 0.05f, rr, 0.25f, 0f, FX_TAU, 32, fxA(c1, fade), fxA(c1, fade));
    }
    for (int k = 0; k < 20; k++) {
        float a = fxRand(e.seed, k) * FX_TAU, v = 1.5f + fxRand(e.seed, k + 30) * 3f;
        float vy = 1.5f + fxRand(e.seed, k + 60) * 3.5f;
        float old = Math.max(0f, sec - 0.05f);
        float y = Math.max(0.03f, 0.2f + vy * sec - 4.9f * sec * sec);
        float oy = Math.max(0.03f, 0.2f + vy * old - 4.9f * old * old);
        float al = (1f - t) * (glow ? 1f : 0.6f);
        fxBeam(vc, m, ex, ey, ez, Mth.cos(a) * v * old, oy, Mth.sin(a) * v * old, 0.01f, fxA(c2, 0f),
                Mth.cos(a) * v * sec, y, Mth.sin(a) * v * sec, glow ? 0.035f : 0.05f, fxA(c1, al));
    }
}

private static void fxShatter(VertexConsumer vc, Matrix4f m, KillEffect.Effect e, float t, boolean glow,
                              int c1, int c2, float ex, float ey, float ez) {
    float sec = t * e.life / 1000f;
    float env = fxEnv(t, 0.03f, 0.65f);
    for (int k = 0; k < 28; k++) {
        float a = fxRand(e.seed, k) * FX_TAU, v = 0.8f + fxRand(e.seed, k + 40) * 2.6f;
        float vy = 1f + fxRand(e.seed, k + 80) * 3.6f;
        float y0 = e.height * (0.2f + fxRand(e.seed, k + 120) * 0.7f);
        float landing = (vy + Mth.sqrt(vy * vy + 18f * Math.max(0f, y0 - 0.06f))) / 9f;
        float tm = Math.min(sec, landing);
        float y = Math.max(0.06f, y0 + vy * tm - 4.5f * tm * tm);
        float spin = tm * (4f + fxRand(e.seed, k + 160) * 8f);
        float size = 0.045f + fxRand(e.seed, k + 200) * 0.06f;
        float s = glow ? 0.65f : 1f;
        fxCrystal(vc, m, Mth.cos(a) * v * tm, y, Mth.sin(a) * v * tm, size * s, size * 2f * s,
                spin, a, spin * 0.6f, fxA(fxMix(c1, c2, fxRand(e.seed, k + 240)), env * (glow ? 0.55f : 0.85f)));
    }
    float flash = Math.max(0f, 1f - t * 5f);
    if (glow && flash > 0f) {
        fxBasis(ex, ey, ez, 0f, e.height * 0.55f, 0f);
        fxBillDisc(vc, m, 0f, e.height * 0.55f, 0f, 1.6f, fxA(c1, flash));
    }
}

private static void fxShockwave(VertexConsumer vc, Matrix4f m, float t, boolean glow, int c1, int c2) {
    float r = 0.3f + 3.6f * fxOut(t);
    float al = 1f - t;
    if (!glow) {
        fxDome(vc, m, r, fxA(c1, 0.26f * al), fxA(c2, 0.04f * al));
        fxArc(vc, m, 0.03f, r * 1.12f, 0.45f, 0f, FX_TAU, 40, fxA(c2, 0.55f * al), fxA(c2, 0.55f * al));
    } else {
        fxDome(vc, m, r * 0.99f, fxA(c1, 0.16f * al), fxA(c2, 0f));
        fxArc(vc, m, 0.05f, r, 0.14f, 0f, FX_TAU, 40, fxA(c1, al), fxA(c1, al));
        fxArc(vc, m, 0.06f, r * 1.25f, 0.09f, 0f, FX_TAU, 40, fxA(c2, 0.6f * al), fxA(c2, 0.6f * al));
        fxBand(vc, m, r, 0f, 0.45f * al, fxA(c1, 0.6f * al), fxA(c1, 0f));
    }
}

private static void fxPhantom(VertexConsumer vc, Matrix4f m, float g, int col) {
    int top = fxMul(col, 1.15f), side = fxMul(col, 0.75f);
    drawShadedBox(vc, m, -0.23f - g, -g, -0.11f - g, -0.02f + g, 0.74f, 0.11f + g, top, col, side);
    drawShadedBox(vc, m, 0.02f - g, -g, -0.11f - g, 0.23f + g, 0.74f, 0.11f + g, top, col, side);
    drawShadedBox(vc, m, -0.24f - g, 0.75f, -0.12f - g, 0.24f + g, 1.42f, 0.12f + g, top, col, side);
    drawShadedBox(vc, m, -0.46f - g, 0.70f, -0.10f - g, -0.26f + g, 1.40f, 0.10f + g, top, col, side);
    drawShadedBox(vc, m, 0.26f - g, 0.70f, -0.10f - g, 0.46f + g, 1.40f, 0.10f + g, top, col, side);
    drawShadedBox(vc, m, -0.22f - g, 1.45f, -0.22f - g, 0.22f + g, 1.89f + g, 0.22f + g, top, col, side);
}

private static void fxAscension(VertexConsumer vc, PoseStack pose, KillEffect.Effect e, float t, boolean glow,
                                int c1, int c2) {
    float env = fxEnv(t, 0.15f, 0.45f);
    float rise = fxOut(t) * 2.4f;
    float scale = Math.max(0.4f, e.height / 1.89f);
    pose.pushPose();
    pose.translate(0f, rise, 0f);
    pose.mulPose(Axis.YP.rotationDegrees(t * 110f));
    pose.scale(scale, scale, scale);
    Matrix4f m = pose.last().pose();
    if (!glow) {
        fxPhantom(vc, m, 0f, fxA(c1, 0.3f * env));
    } else {
        fxPhantom(vc, m, 0.045f, fxA(c2, 0.14f * env));
        fxArc(vc, m, 2.08f, 0.3f, 0.07f, 0f, FX_TAU, 24, fxA(c1, env), fxA(c1, env));
        for (int k = 0; k < 10; k++) {
            float a = fxRand(e.seed, k) * FX_TAU + t * 4f;
            float y = fxRand(e.seed, k + 20) * 1.6f - t * 0.9f;
            fxCrystal(vc, m, Mth.cos(a) * 0.55f, y, Mth.sin(a) * 0.55f, 0.025f, 0.09f, 0f, a, 0f, fxA(c1, env * 0.7f));
        }
    }
    pose.popPose();
}

private static void renderTotemEffect(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    TotemEffect mod = TotemEffect.instance();
    if (!mod.enabled) return;
    var list = mod.bursts();
    if (list.isEmpty()) return;
    int c1 = mod.color(), c2 = mod.color2();
    long now = System.currentTimeMillis();
    for (int pass = 0; pass < 2; pass++) {
        VertexConsumer vc = buf.getBuffer(pass == 0 ? CrolRenderTypes.FACES : CrolRenderTypes.GLOW);
        for (int i = 0; i < list.size(); i++) {
            TotemEffect.Burst b = list.get(i);
            float t = Mth.clamp((now - b.born) / (float) b.life, 0f, 1f);
            Vec3 p = b.entity.getPosition(partial);
            pose.pushPose();
            pose.translate((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
            fxTotem(vc, pose.last().pose(), b.seed, t, pass == 1, c1, c2);
            pose.popPose();
        }
    }
}

private static void fxTotem(VertexConsumer vc, Matrix4f m, int seed, float t, boolean glow, int c1, int c2) {
    float env = fxEnv(t, 0.06f, 0.6f);
    float domeR = 0.5f + 2.2f * fxOut(t * 2f);
    float domeA = Math.max(0f, 1f - t * 1.7f);
    if (domeA > 0f) {
        fxDome(vc, m, domeR, fxA(c1, (glow ? 0.2f : 0.28f) * domeA), fxA(c2, 0.03f * domeA));
    }
    if (glow) {
        for (int k = 0; k < 3; k++) {
            float lt = (t - k * 0.14f) / 0.7f;
            if (lt <= 0f || lt >= 1f) continue;
            float r = 0.5f + 2.6f * fxOut(lt), y = 0.05f + k * 0.55f, al = 1f - lt;
            float spin = lt * 2.5f * (k % 2 == 0 ? 1f : -1f);
            fxArc(vc, m, y, r, 0.07f, 0f, FX_TAU, 40, fxA(c1, al), fxA(c1, al));
            for (int s = 0; s < 6; s++) {
                float a = spin + s * FX_TAU / 6f;
                fxArc(vc, m, y, r * 0.82f, 0.045f, a, a + 0.65f, 6, fxA(c2, al), fxA(c1, al));
                float cs = Mth.cos(a + 0.85f), sn = Mth.sin(a + 0.85f);
                fxLimb(vc, m, cs * r * 0.83f, y, sn * r * 0.83f, 0.022f, cs * r * 0.97f, y, sn * r * 0.97f, 0.006f,
                        fxA(c1, al), fxA(c2, al));
            }
        }
    }
    for (int k = 0; k < 18; k++) {
        float delay = fxRand(seed, k) * 0.28f;
        float lt = (t - delay) / (1f - delay);
        if (lt <= 0f) continue;
        float a = k * FX_TAU / 9f + lt * 6.5f;
        float r = 0.95f - 0.35f * Mth.sin(lt * FX_PI);
        float x = Mth.cos(a) * r, z = Mth.sin(a) * r, y = 0.15f + fxOut(lt) * 3.1f;
        float al = env * (1f - lt * lt);
        if (!glow) {
            float tx = -Mth.sin(a), tz = Mth.cos(a);
            fxFeather(vc, m, x, y, z, tx * 0.6f, 0.8f, tz * 0.6f, Mth.cos(a), 0f, Mth.sin(a),
                    0.3f, 0.1f, 0.012f, fxA(c1, al), fxA(c2, al * 0.7f));
        } else {
            fxCrystal(vc, m, x, y, z, 0.03f, 0.06f, 0f, a, 0f, fxA(c1, al));
        }
    }
}


    // >>>>>>>> WorldRender3D_pack2_hit.java <<<<<<<<
// ===== ПАК 2: HitBubbles (нужен WorldRender3D_common) =====
// Импорты:
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import crolclient.client.modules.render.HitBubbles;
import crolclient.client.render.world.CrolRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
// Сигнатура:
//   renderHitBubbles(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)

// ===== вставить внутрь класса =====
private static void renderHitBubbles(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    HitBubbles mod = HitBubbles.instance();
    if (!mod.enabled) return;
    var list = mod.bubbles();
    if (list.isEmpty()) return;
    int c1 = mod.color(), c2 = mod.color2();
    float size = mod.size();
    long now = System.currentTimeMillis();
    for (int pass = 0; pass < 2; pass++) {
        VertexConsumer vc = buf.getBuffer(pass == 0 ? CrolRenderTypes.FACES : CrolRenderTypes.GLOW);
        boolean glow = pass == 1;
        for (int i = 0; i < list.size(); i++) {
            HitBubbles.Bubble b = list.get(i);
            float t = Mth.clamp((now - b.born) / (float) b.life, 0f, 1f);
            float ex = (float) (cam.x - b.pos.x), ey = (float) (cam.y - b.pos.y), ez = (float) (cam.z - b.pos.z);
            pose.pushPose();
            pose.translate(-ex, -ey, -ez);
            Matrix4f m = pose.last().pose();
            fxBasis(ex, ey, ez, 0f, 0f, 0f);
            switch (b.mode) {
                case "Sparks" -> fxHitSparks(vc, m, b.seed, t, size, glow, c1, c2, ex, ey, ez);
                case "Slash" -> fxHitSlash(vc, m, b.seed, t, size, glow, c1, c2);
                case "CrystalPop" -> fxHitPop(vc, m, b.seed, t, size, glow, c1, c2);
                default -> fxHitRipple(vc, m, t, size, glow, c1, c2);
            }
            pose.popPose();
        }
    }
}

private static void fxHitRipple(VertexConsumer vc, Matrix4f m, float t, float size, boolean glow, int c1, int c2) {
    for (int k = 0; k < 3; k++) {
        float delay = k * 0.17f;
        float lt = (t - delay) / (1f - delay);
        if (lt <= 0f) continue;
        float r = size * (0.08f + (0.75f - k * 0.1f) * fxOut(lt));
        float al = (1f - lt) * (1f - lt);
        int col = fxA(fxMix(c1, c2, k / 2f), al * (glow ? 0.9f : 0.6f));
        float half = size * (glow ? 0.03f : 0.09f) * (1f - lt * 0.6f);
        fxBillArc(vc, m, 0f, 0f, 0f, r, half, 0f, FX_TAU, 32, col, col);
    }
    if (glow) {
        fxBillDisc(vc, m, 0f, 0f, 0f, size * 0.3f, fxA(c1, Math.max(0f, 1f - t * 3f)));
    }
}

private static void fxHitSparks(VertexConsumer vc, Matrix4f m, int seed, float t, float size, boolean glow,
                                int c1, int c2, float ex, float ey, float ez) {
    float al = 1f - t * t;
    for (int k = 0; k < 16; k++) {
        float dy = fxRand(seed, k) * 2f - 1f, a = fxRand(seed, k + 20) * FX_TAU;
        float h = Mth.sqrt(1f - dy * dy);
        float dx = Mth.cos(a) * h, dz = Mth.sin(a) * h;
        float d = size * (0.55f + fxRand(seed, k + 40) * 0.8f) * fxOut(t);
        float len = size * 0.28f * (1f - t);
        float tail = Math.max(0f, d - len);
        float drop = t * t * 0.45f;
        int col = fxA(fxMix(c1, c2, fxRand(seed, k + 60)), al);
        if (glow) {
            fxBeam(vc, m, ex, ey, ez, dx * tail, dy * tail - drop, dz * tail, 0.008f, col & 0xFFFFFF,
                    dx * d, dy * d - drop, dz * d, 0.035f * size, col);
        } else {
            fxLimb(vc, m, dx * tail, dy * tail - drop, dz * tail, 0.001f,
                    dx * d, dy * d - drop, dz * d, 0.018f * size * (1f - t), col, col);
        }
    }
}

private static void fxSlashArc(VertexConsumer vc, Matrix4f m, float radius, float width, float start,
                               float sweep, float reveal, int c0, int c1) {
    for (int i = 0; i < 24; i++) {
        float u0 = reveal * i / 24f, u1 = reveal * (i + 1) / 24f;
        float a0 = start + sweep * u0, a1 = start + sweep * u1;
        float w0 = width * Mth.sin(FX_PI * u0), w1 = width * Mth.sin(FX_PI * u1);
        int k0 = fxMix(c0, c1, u0), k1 = fxMix(c0, c1, u1);
        float cs0 = Mth.cos(a0), sn0 = Mth.sin(a0), cs1 = Mth.cos(a1), sn1 = Mth.sin(a1);
        float ax = FX_R[0] * cs0 + FX_U[0] * sn0, ay = FX_U[1] * sn0, az = FX_R[2] * cs0 + FX_U[2] * sn0;
        float bx = FX_R[0] * cs1 + FX_U[0] * sn1, by = FX_U[1] * sn1, bz = FX_R[2] * cs1 + FX_U[2] * sn1;
        // центр дуги смещён, чтобы середина разреза проходила через точку удара
        float mid = start + sweep * 0.5f;
        float ox = -(FX_R[0] * Mth.cos(mid) + FX_U[0] * Mth.sin(mid)) * radius;
        float oy = -(FX_U[1] * Mth.sin(mid)) * radius;
        float oz = -(FX_R[2] * Mth.cos(mid) + FX_U[2] * Mth.sin(mid)) * radius;
        float in0 = radius - w0, in1 = radius - w1, out0 = radius + w0 * 0.45f, out1 = radius + w1 * 0.45f;
        quad(vc, m, ox + ax * in0, oy + ay * in0, oz + az * in0, k0 & 0xFFFFFF,
                ox + ax * radius, oy + ay * radius, oz + az * radius, k0,
                ox + bx * radius, oy + by * radius, oz + bz * radius, k1,
                ox + bx * in1, oy + by * in1, oz + bz * in1, k1 & 0xFFFFFF);
        quad(vc, m, ox + ax * radius, oy + ay * radius, oz + az * radius, k0,
                ox + ax * out0, oy + ay * out0, oz + az * out0, k0 & 0xFFFFFF,
                ox + bx * out1, oy + by * out1, oz + bz * out1, k1 & 0xFFFFFF,
                ox + bx * radius, oy + by * radius, oz + bz * radius, k1);
    }
}

private static void fxHitSlash(VertexConsumer vc, Matrix4f m, int seed, float t, float size, boolean glow,
                               int c1, int c2) {
    float start = fxRand(seed, 1) * FX_TAU;
    float reveal = fxOut(t * 3f);
    float al = fxEnv(t, 0.05f, 0.35f);
    float r = size * 0.62f;
    if (!glow) {
        fxSlashArc(vc, m, r, size * 0.2f * al, start, 2.5f, reveal, fxA(c1, 0.75f * al), fxA(c2, 0.75f * al));
    } else {
        fxSlashArc(vc, m, r, size * 0.07f * al, start, 2.5f, reveal, fxA(0xFFFFFFFF, al), fxA(c1, al));
        fxSlashArc(vc, m, r * 1.18f, size * 0.04f * al, start + 0.3f, 1.9f, reveal, fxA(c1, al * 0.7f), fxA(c2, al * 0.7f));
    }
}

private static void fxHitPop(VertexConsumer vc, Matrix4f m, int seed, float t, float size, boolean glow,
                             int c1, int c2) {
    float al = 1f - t * t;
    for (int k = 0; k < 14; k++) {
        float dy = fxRand(seed, k) * 2f - 1f, a = fxRand(seed, k + 20) * FX_TAU;
        float h = Mth.sqrt(1f - dy * dy);
        float d = size * (0.35f + fxRand(seed, k + 40) * 0.6f) * fxOut(t);
        float w = size * (0.03f + fxRand(seed, k + 60) * 0.035f) * (1f - t * 0.7f) * (glow ? 0.6f : 1f);
        fxCrystal(vc, m, Mth.cos(a) * h * d, dy * d - t * t * 0.35f, Mth.sin(a) * h * d, w, w * 1.6f,
                t * 7f + k, t * 5f, k, fxA(fxMix(c1, c2, fxRand(seed, k + 80)), al * (glow ? 0.6f : 0.9f)));
    }
    if (glow) {
        fxBillDisc(vc, m, 0f, 0f, 0f, size * 0.45f, fxA(c1, Math.max(0f, 1f - t * 3.5f)));
    }
}


    // >>>>>>>> WorldRender3D_pack3_move.java <<<<<<<<
// ===== ПАК 3: Trails + Footprints + JumpCircle + LandingImpact (нужен WorldRender3D_common) =====
// Импорты:
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import crolclient.client.modules.render.Footprints;
import crolclient.client.modules.render.JumpCircle;
import crolclient.client.modules.render.LandingImpact;
import crolclient.client.modules.render.Trails;
import crolclient.client.render.world.CrolRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
// Сигнатуры:
//   renderTrails(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
//   renderFootprints(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
//   renderJumpCircles(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
//   renderLandingImpact(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)

// ===== вставить внутрь класса =====
private static final int FXT_MAX = 256;
private static final float[] FXT_X = new float[FXT_MAX], FXT_Y = new float[FXT_MAX], FXT_Z = new float[FXT_MAX];
private static final float[] FXT_K = new float[FXT_MAX];

private static float fxCatmull(float a, float b, float c, float d, float t) {
    return 0.5f * (2f * b + (c - a) * t + (2f * a - 5f * b + 4f * c - d) * t * t
            + (3f * b - a - 3f * c + d) * t * t * t);
}

/** Сглаженный путь в координатах относительно камеры; возвращает число точек. */
private static int fxTrailPath(Trails mod, Vec3 cam, float partial) {
    LocalPlayer p = Minecraft.getInstance().player;
    if (p == null) return 0;
    var pts = mod.points();
    int n = pts.size();
    if (n == 0) return 0;
    Vec3 head = p.getPosition(partial);
    long now = System.currentTimeMillis();
    float life = mod.life();
    boolean first = Minecraft.getInstance().options.getCameraType().isFirstPerson();
    int out = 0;
    for (int i = 0; i < n; i++) {
        var a = pts.get(Math.max(0, i - 1));
        var b = pts.get(i);
        boolean cHead = i + 1 >= n, dHead = i + 2 >= n;
        var c = cHead ? null : pts.get(i + 1);
        var d = dHead ? null : pts.get(i + 2);
        float ax = (float) (a.x - cam.x), ay = (float) (a.y - cam.y), az = (float) (a.z - cam.z);
        float bx = (float) (b.x - cam.x), by = (float) (b.y - cam.y), bz = (float) (b.z - cam.z);
        float cx = (float) ((cHead ? head.x : c.x) - cam.x), cy = (float) ((cHead ? head.y : c.y) - cam.y),
                cz = (float) ((cHead ? head.z : c.z) - cam.z);
        float dx = (float) ((dHead ? head.x : d.x) - cam.x), dy = (float) ((dHead ? head.y : d.y) - cam.y),
                dz = (float) ((dHead ? head.z : d.z) - cam.z);
        float kb = 1f - (now - b.born) / life, kc = cHead ? 1f : 1f - (now - c.born) / life;
        for (int s = 0; s < 3 && out < FXT_MAX - 1; s++) {
            float t = s / 3f;
            FXT_X[out] = fxCatmull(ax, bx, cx, dx, t);
            FXT_Y[out] = fxCatmull(ay, by, cy, dy, t);
            FXT_Z[out] = fxCatmull(az, bz, cz, dz, t);
            FXT_K[out] = Mth.clamp(Mth.lerp(t, kb, kc), 0f, 1f);
            out++;
        }
    }
    FXT_X[out] = (float) (head.x - cam.x);
    FXT_Y[out] = (float) (head.y - cam.y);
    FXT_Z[out] = (float) (head.z - cam.z);
    FXT_K[out] = 1f;
    out++;
    if (first) {
        for (int i = 0; i < out; i++) {
            float hd = Mth.sqrt(FXT_X[i] * FXT_X[i] + FXT_Z[i] * FXT_Z[i]);
            FXT_K[i] *= Mth.clamp((hd - 0.4f) / 1.4f, 0f, 1f);
        }
    }
    return out;
}

/** Вертикальная полоса между точками i и i+1: прозрачна на краях, плотная внутри. */
private static void fxRibbon(VertexConsumer vc, Matrix4f m, int i, float lo, float hi, int cLo, int cHi,
                             float a0, float a1) {
    float k0 = FXT_K[i], k1 = FXT_K[i + 1];
    float mid = (lo + hi) * 0.5f, hh = (hi - lo) * 0.5f;
    float h0 = hh * (0.3f + 0.7f * k0), h1 = hh * (0.3f + 0.7f * k1);
    for (int r = 0; r < 3; r++) {
        float f0 = r == 0 ? -1f : r == 1 ? -0.6f : 0.6f;
        float f1 = r == 0 ? -0.6f : r == 1 ? 0.6f : 1f;
        int c00 = fxA(fxMix(cLo, cHi, (f0 + 1f) / 2f), r == 0 ? 0f : a0 * k0);
        int c01 = fxA(fxMix(cLo, cHi, (f0 + 1f) / 2f), r == 0 ? 0f : a1 * k1);
        int c10 = fxA(fxMix(cLo, cHi, (f1 + 1f) / 2f), r == 2 ? 0f : a0 * k0);
        int c11 = fxA(fxMix(cLo, cHi, (f1 + 1f) / 2f), r == 2 ? 0f : a1 * k1);
        quad(vc, m, FXT_X[i], FXT_Y[i] + mid + h0 * f0, FXT_Z[i], c00,
                FXT_X[i + 1], FXT_Y[i + 1] + mid + h1 * f0, FXT_Z[i + 1], c01,
                FXT_X[i + 1], FXT_Y[i + 1] + mid + h1 * f1, FXT_Z[i + 1], c11,
                FXT_X[i], FXT_Y[i] + mid + h0 * f1, FXT_Z[i], c10);
    }
}

private static void renderTrails(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    Trails mod = Trails.instance();
    if (!mod.enabled) return;
    int n = fxTrailPath(mod, cam, partial);
    if (n < 2) return;
    int c1 = mod.color(), c2 = mod.color2();
    float h = mod.height(), time = fxSec();
    String mode = mod.mode();
    Matrix4f m = pose.last().pose();
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        for (int i = 0; i < n - 1; i++) {
            float k0 = FXT_K[i], k1 = FXT_K[i + 1];
            if (k0 <= 0f && k1 <= 0f) continue;
            float x0 = FXT_X[i], y0 = FXT_Y[i], z0 = FXT_Z[i];
            float x1 = FXT_X[i + 1], y1 = FXT_Y[i + 1], z1 = FXT_Z[i + 1];
            int col0 = fxMix(c2, c1, k0), col1 = fxMix(c2, c1, k1);
            if (mode.equals("Brackets")) {
                if (i % 5 != 0) continue;
                float dx = x1 - x0, dz = z1 - z0;
                float l = Mth.sqrt(dx * dx + dz * dz);
                if (l < 1.0e-4f) continue;
                dx /= l;
                dz /= l;
                float px = -dz, pz = dx, w = (0.16f + 0.2f * k0) * h;
                float y = y0 + 0.35f + h * 0.35f;
                float th = (glow ? 0.012f : 0.032f) * k0;
                int col = fxA(col0, k0 * (glow ? 1f : 0.7f));
                for (int s = -1; s <= 1; s += 2) {
                    fxLimb(vc, m, x0 + dx * 0.16f, y, z0 + dz * 0.16f, th,
                            x0 - dx * 0.08f + px * w * s, y, z0 - dz * 0.08f + pz * w * s, th * 0.35f, col, col);
                }
                continue;
            }
            if (mode.equals("SoulStream")) {
                float mid = 0.85f;
                if (!glow) {
                    fxRibbon(vc, m, i, mid - h * 0.22f, mid + h * 0.22f, col0, col0, 0.45f, 0.45f);
                } else {
                    fxRibbon(vc, m, i, mid - h * 0.05f, mid + h * 0.05f, col0, col0, 0.8f, 0.8f);
                    if (i % 3 == 0) {
                        float ph = time * 4f + i * 0.9f;
                        float dx = x1 - x0, dz = z1 - z0;
                        float l = Math.max(1.0e-4f, Mth.sqrt(dx * dx + dz * dz));
                        float side = Mth.cos(ph) * h * 0.35f;
                        fxCrystal(vc, m, x0 - dz / l * side, y0 + mid + Mth.sin(ph) * h * 0.4f,
                                z0 + dx / l * side, 0.04f * k0, 0.07f * k0, ph, ph * 0.7f, 0f, fxA(c1, k0));
                    }
                }
                continue;
            }
            if (!glow) {
                fxRibbon(vc, m, i, 0.08f, 0.08f + h, c2, col0, 0.55f, 0.55f);
                fxRibbon(vc, m, i, 0.08f + h * 0.25f, 0.08f + h * 0.75f, col0, fxMix(col0, 0xFFFFFFFF, 0.25f), 0.3f, 0.3f);
            } else {
                fxRibbon(vc, m, i, 0.08f + h * 0.88f, 0.08f + h * 1.04f, col0, col1, 0.8f, 0.8f);
                fxRibbon(vc, m, i, 0.04f, 0.04f + h * 0.14f, c2, c2, 0.5f, 0.5f);
            }
        }
    }
}

private static void renderFootprints(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    Footprints mod = Footprints.instance();
    if (!mod.enabled) return;
    var list = mod.steps();
    if (list.isEmpty()) return;
    int c1 = mod.color(), c2 = mod.color2();
    String mode = mod.mode();
    float life = mod.life();
    long now = System.currentTimeMillis();
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        for (int i = 0; i < list.size(); i++) {
            Footprints.Step s = list.get(i);
            float age = (now - s.born) / 1000f;
            float t = Mth.clamp((now - s.born) / life, 0f, 1f);
            float al = fxEnv(t, 0.05f, 0.4f);
            int col = fxMix(c1, c2, t);
            pose.pushPose();
            pose.translate((float) (s.x - cam.x), (float) (s.y - cam.y), (float) (s.z - cam.z));
            pose.mulPose(Axis.YP.rotation(-s.yaw));
            Matrix4f m = pose.last().pose();
            if (mode.equals("Rune")) {
                float spin = age * (s.left ? 2f : -2f);
                int c = fxA(col, al * (glow ? 0.8f : 0.6f));
                fxArc(vc, m, 0f, 0.17f, glow ? 0.018f : 0.035f, 0f, FX_TAU, 20, c, c);
                for (int k = 0; k < 3; k++) {
                    float a = spin + k * FX_TAU / 3f, b = a + FX_TAU / 3f;
                    fxLimb(vc, m, Mth.cos(a) * 0.15f, 0.004f, Mth.sin(a) * 0.15f, glow ? 0.006f : 0.012f,
                            Mth.cos(b) * 0.15f, 0.004f, Mth.sin(b) * 0.15f, glow ? 0.006f : 0.012f, c, c);
                }
            } else if (mode.equals("Crystal")) {
                float pop = Mth.sin(Math.min(1f, age / 0.45f) * FX_PI * 0.5f);
                float flash = Math.max(0f, 1f - age * 3f);
                for (int k = 0; k < 4; k++) {
                    int seed = (int) s.born + k;
                    float x = (fxRand(seed, 1) - 0.5f) * 0.28f, z = (fxRand(seed, 2) - 0.5f) * 0.34f;
                    float sc = (0.7f + fxRand(seed, 3) * 0.6f) * (glow ? 1f + flash : 1f);
                    fxCrystal(vc, m, x, 0.03f + 0.09f * pop, z, 0.028f * sc, 0.065f * sc * pop,
                            0f, age * 2f + k, 0f, fxA(col, al * (glow ? 0.35f + flash * 0.6f : 0.85f)));
                }
            } else {
                float sc = glow ? 0.65f : 1f;
                int c = fxA(col, al * (glow ? 0.6f : 0.75f));
                fxFloorEllipse(vc, m, 0f, 0f, 0.06f, 0.105f * sc, 0.165f * sc, c);
                fxFloorEllipse(vc, m, 0f, 0.001f, -0.135f, 0.08f * sc, 0.09f * sc, c);
            }
            pose.popPose();
        }
    }
}

private static void renderJumpCircles(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    JumpCircle mod = JumpCircle.instance();
    if (!mod.enabled) return;
    var list = mod.circles();
    if (list.isEmpty()) return;
    int c1 = mod.color(), c2 = mod.color2();
    String mode = mod.mode();
    float life = mod.life(), radius = mod.radius();
    long now = System.currentTimeMillis();
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        for (int i = 0; i < list.size(); i++) {
            JumpCircle.Circle c = list.get(i);
            float t = Mth.clamp((now - c.born) / life, 0f, 1f);
            pose.pushPose();
            pose.translate((float) (c.x - cam.x), (float) (c.y - cam.y), (float) (c.z - cam.z));
            Matrix4f m = pose.last().pose();
            switch (mode) {
                case "Wave" -> fxJumpWave(vc, m, t, radius, glow, c1, c2);
                case "Hex" -> fxJumpHex(vc, m, t, radius, glow, c1, c2);
                default -> fxJumpRunic(vc, m, t, radius, glow, c1, c2);
            }
            pose.popPose();
        }
    }
}

private static void fxJumpRunic(VertexConsumer vc, Matrix4f m, float t, float radius, boolean glow, int c1, int c2) {
    float r = radius * fxOut(t * 1.7f), al = fxEnv(t, 0.05f, 0.5f), spin = t * 2.4f;
    float w = glow ? 0.03f : 0.065f;
    int a = fxA(c1, al * (glow ? 0.9f : 0.65f)), b = fxA(c2, al * (glow ? 0.9f : 0.65f));
    fxArc(vc, m, 0f, r, w, 0f, FX_TAU, 48, a, a);
    fxArc(vc, m, 0.002f, r * 0.72f, w * 0.7f, 0f, FX_TAU, 40, b, b);
    for (int s = 0; s < 4; s++) {
        float p = -spin * 1.3f + s * FX_TAU / 4f;
        fxArc(vc, m, 0.004f, r * 1.14f, w, p, p + 0.9f, 10, a, fxA(c2, 0f));
    }
    for (int s = 0; s < 12; s++) {
        float p = spin + s * FX_TAU / 12f, len = s % 3 == 0 ? 0.95f : 0.86f;
        fxLimb(vc, m, Mth.cos(p) * r * 0.76f, 0.004f, Mth.sin(p) * r * 0.76f, w * 0.35f,
                Mth.cos(p) * r * len, 0.004f, Mth.sin(p) * r * len, w * 0.12f, a, b);
    }
    for (int s = 0; s < 6; s++) {
        float p = spin * 0.7f + s * FX_TAU / 6f, q = p + FX_TAU / 3f;
        fxLimb(vc, m, Mth.cos(p) * r * 0.7f, 0.006f, Mth.sin(p) * r * 0.7f, w * 0.18f,
                Mth.cos(q) * r * 0.7f, 0.006f, Mth.sin(q) * r * 0.7f, w * 0.18f, b, b);
    }
}

private static void fxJumpWave(VertexConsumer vc, Matrix4f m, float t, float radius, boolean glow, int c1, int c2) {
    float r = radius * 1.3f * fxOut(t), al = 1f - t;
    int a = fxA(c1, al * (glow ? 1f : 0.8f));
    fxArc(vc, m, 0f, r, glow ? 0.04f : 0.1f, 0f, FX_TAU, 48, a, a);
    float et = (t - 0.18f) / 0.82f;
    if (et > 0f) {
        int b = fxA(c2, (1f - et) * (glow ? 0.35f : 0.45f));
        fxArc(vc, m, 0.002f, radius * 1.05f * fxOut(et), 0.22f, 0f, FX_TAU, 40, b, b);
    }
    if (glow) fxBand(vc, m, r, 0f, 0.22f * al, fxA(c1, 0.5f * al), fxA(c1, 0f));
}

private static void fxJumpHex(VertexConsumer vc, Matrix4f m, float t, float radius, boolean glow, int c1, int c2) {
    float r = radius * fxOut(t * 1.3f), al = fxEnv(t, 0.05f, 0.45f);
    float hgt = 0.6f * (1f - t * 0.6f), spin = t * 0.8f;
    for (int k = 0; k < 6; k++) {
        float a = spin + k * FX_TAU / 6f, b = spin + (k + 1) * FX_TAU / 6f;
        float ax = Mth.cos(a) * r, az = Mth.sin(a) * r, bx = Mth.cos(b) * r, bz = Mth.sin(b) * r;
        if (!glow) {
            quad(vc, m, ax, 0f, az, fxA(c1, 0.45f * al), bx, 0f, bz, fxA(c1, 0.45f * al),
                    bx, hgt, bz, fxA(c2, 0.04f * al), ax, hgt, az, fxA(c2, 0.04f * al));
        } else {
            fxLimb(vc, m, ax, 0.01f, az, 0.02f, bx, 0.01f, bz, 0.02f, fxA(c1, al), fxA(c1, al));
            fxLimb(vc, m, ax, hgt, az, 0.008f, bx, hgt, bz, 0.008f, fxA(c2, 0.7f * al), fxA(c2, 0.7f * al));
            fxLimb(vc, m, ax, 0f, az, 0.016f, ax, hgt, az, 0.006f, fxA(c1, al), fxA(c2, 0.3f * al));
        }
    }
}

private static void renderLandingImpact(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    LandingImpact mod = LandingImpact.instance();
    if (!mod.enabled) return;
    var list = mod.waves();
    if (list.isEmpty()) return;
    int c1 = mod.color(), c2 = mod.color2();
    long now = System.currentTimeMillis();
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        for (int i = 0; i < list.size(); i++) {
            LandingImpact.Wave w = list.get(i);
            float t = Mth.clamp((now - w.born) / (float) w.life, 0f, 1f);
            float sec = (now - w.born) / 1000f, al = 1f - t;
            float r = (1.1f + 3.4f * w.power) * fxOut(t);
            pose.pushPose();
            pose.translate((float) (w.x - cam.x), (float) (w.y - cam.y), (float) (w.z - cam.z));
            Matrix4f m = pose.last().pose();
            int a = fxA(c1, al * (glow ? 0.9f : 0.6f)), b = fxA(c2, al * (glow ? 0.5f : 0.4f));
            fxArc(vc, m, 0f, r, (glow ? 0.08f : 0.28f) * al + 0.03f, 0f, FX_TAU, 48, a, a);
            fxArc(vc, m, 0.002f, r * 0.62f, glow ? 0.05f : 0.16f, 0f, FX_TAU, 36, b, b);
            if (!glow) fxBand(vc, m, r * 0.95f, 0f, (0.2f + 0.5f * w.power) * al, fxA(c1, 0.3f * al), fxA(c2, 0f));
            int shards = 8 + (int) (18 * w.power);
            for (int k = 0; k < shards; k++) {
                float ang = fxRand(w.seed, k) * FX_TAU;
                float dist = 0.35f + sec * (0.6f + fxRand(w.seed, k + 30) * 2f) * (0.6f + w.power);
                float vy = (2f + fxRand(w.seed, k + 60) * 3f) * (0.55f + w.power * 0.6f);
                float y = vy * sec - 7f * sec * sec;
                if (y < 0f) continue;
                float size = (0.035f + fxRand(w.seed, k + 90) * 0.05f) * (glow ? 0.6f : 1f);
                fxCrystal(vc, m, Mth.cos(ang) * dist, y + 0.05f, Mth.sin(ang) * dist, size, size * 1.8f,
                        sec * 7f + k, ang, sec * 5f, fxA(fxMix(c1, c2, fxRand(w.seed, k + 120)), glow ? 0.6f * al : 0.9f * al));
            }
            pose.popPose();
        }
    }
}


    // >>>>>>>> WorldRender3D_pack4_cosmetics.java <<<<<<<<
// ===== ПАК 4: Wings + Cape3D + Orbitals (нужен WorldRender3D_common) =====
// Импорты:
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import crolclient.client.modules.cosmetics.Cape3D;
import crolclient.client.modules.cosmetics.Orbitals;
import crolclient.client.modules.cosmetics.Wings;
import crolclient.client.render.world.CrolRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
// Сигнатуры:
//   renderWings(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
//   renderCape3D(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
//   renderOrbitals(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)

// ===== вставить внутрь класса =====
private static final float[] FXC_CAM = new float[2];
private static final float[] FXW_W = new float[3];
private static final float[] FXW_UV = new float[2];
private static float fxwAmp = 9f, fxwSweep, fxwBend, fxwSide, fxwScale = 1f;
private static final float[] FXC_X = new float[77], FXC_Y = new float[77], FXC_Z = new float[77];
private static final float[] FXC_NY = new float[11], FXC_NZ = new float[11];
private static final Quaternionf FX_ORB_Q = new Quaternionf();
private static final Vector3f FX_ORB_V = new Vector3f();

/** Переходит в систему торса: начало на уровне плеч, +Z вперёд. false = не рисовать. */
private static boolean fxTorsoPush(PoseStack pose, Vec3 cam, LocalPlayer p, float partial) {
    if (p == null || Minecraft.getInstance().options.getCameraType().isFirstPerson()) return false;
    if (p.isInvisible() || p.isSpectator() || p.isVisuallySwimming() || p.isFallFlying() || p.isSleeping()) return false;
    Vec3 pos = p.getPosition(partial);
    float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
    boolean crouch = p.isCrouching();
    float rad = yaw * (FX_PI / 180f);
    float dx = (float) (cam.x - pos.x), dz = (float) (cam.z - pos.z);
    FXC_CAM[0] = dx * Mth.cos(rad) + dz * Mth.sin(rad);
    FXC_CAM[1] = -dx * Mth.sin(rad) + dz * Mth.cos(rad);
    pose.pushPose();
    pose.translate((float) (pos.x - cam.x), (float) (pos.y - cam.y) + (crouch ? 1.17f : 1.40f), (float) (pos.z - cam.z));
    pose.mulPose(Axis.YP.rotationDegrees(-yaw));
    if (crouch) pose.mulPose(Axis.XP.rotationDegrees(28f));
    return true;
}

/** Точка плоскости крыла (u наружу, v вверх, off вдоль нормали) в FXW_W. */
private static void fxWingPoint(float u, float v, float off) {
    float sw = fxwSweep + fxwBend * u;
    float cs = Mth.cos(sw), sn = Mth.sin(sw);
    float su = u * fxwScale;
    FXW_W[0] = fxwSide * (0.07f + su * cs + off * sn);
    FXW_W[1] = -0.18f + v * fxwScale;
    FXW_W[2] = -0.17f - su * sn + off * cs;
}

private static void fxWingLimb(VertexConsumer vc, Matrix4f m, float u0, float v0, float r0,
                               float u1, float v1, float r1, float off, int c0, int c1) {
    fxWingPoint(u0, v0, off);
    float x = FXW_W[0], y = FXW_W[1], z = FXW_W[2];
    fxWingPoint(u1, v1, off);
    fxLimb(vc, m, x, y, z, r0 * fxwScale, FXW_W[0], FXW_W[1], FXW_W[2], r1 * fxwScale, c0, c1);
}

private static void fxWingTri(VertexConsumer vc, Matrix4f m, float au, float av, int ac,
                              float bu, float bv, int bc, float cu, float cv, int cc, float off) {
    fxWingPoint(au, av, off);
    float ax = FXW_W[0], ay = FXW_W[1], az = FXW_W[2];
    fxWingPoint(bu, bv, off);
    float bx = FXW_W[0], by = FXW_W[1], bz = FXW_W[2];
    fxWingPoint(cu, cv, off);
    fxTri(vc, m, ax, ay, az, ac, bx, by, bz, bc, FXW_W[0], FXW_W[1], FXW_W[2], cc);
}

private static void fxBone(float[][] shape, float t) {
    float s = Mth.clamp(t, 0f, 0.9999f) * (shape.length - 1);
    int i = (int) s;
    float f = s - i;
    FXW_UV[0] = Mth.lerp(f, shape[i][0], shape[i + 1][0]);
    FXW_UV[1] = Mth.lerp(f, shape[i][1], shape[i + 1][1]);
}

private static void fxFeatherLayer(VertexConsumer vc, Matrix4f m, float[][] bone, int count, float lenK,
                                   float off, int cBase, int cTip, float phase, boolean tips, boolean fire) {
    for (int i = 0; i < count; i++) {
        float t = i / (float) (count - 1);
        fxBone(bone, t);
        float u = FXW_UV[0], v = FXW_UV[1];
        float deg = -100f + 112f * t * Mth.sqrt(t) + Mth.sin(phase * 1.3f + i * 0.55f) * 3f;
        float a = deg * (FX_PI / 180f);
        float len = (0.32f + 0.48f * t) * lenK;
        if (fire) len *= 1.05f + 0.12f * Mth.sin(phase * 3.1f + i * 1.7f);
        fxWingPoint(u, v, off + (i % 2) * 0.008f);
        float sw = fxwSweep + fxwBend * u, cs = Mth.cos(sw), sn = Mth.sin(sw);
        float du = Mth.cos(a), dv = Mth.sin(a);
        float dx = fxwSide * du * cs, dy = dv, dz = -du * sn;
        float bx = FXW_W[0], by = FXW_W[1], bz = FXW_W[2];
        float fl = len * fxwScale;
        if (!tips) {
            fxFeather(vc, m, bx, by, bz, dx, dy, dz, fxwSide * sn, 0f, cs,
                    fl, (0.085f + 0.035f * lenK) * fxwScale, 0.014f, cBase, cTip);
        } else {
            float tx = bx + dx * fl, ty = by + dy * fl, tz = bz + dz * fl;
            fxCrystal(vc, m, tx, ty, tz, 0.022f, 0.04f, 0f, phase + i, 0f, fxA(cTip, 0.85f));
            fxCrystal(vc, m, tx, ty, tz, 0.06f, 0.09f, 0f, -phase - i, 0f, fxA(cTip, 0.18f));
        }
    }
}

private static void renderWings(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    Wings mod = Wings.instance();
    if (!mod.enabled) return;
    LocalPlayer p = Minecraft.getInstance().player;
    if (!fxTorsoPush(pose, cam, p, partial)) return;
    String type = mod.type();
    int c1 = mod.color(), c2 = mod.color2();
    float phase = fxSec() * 2.4f * mod.speed();
    fxwAmp += ((p.onGround() ? 9f : 24f) - fxwAmp) * 0.1f;
    float amp = type.equals("Butterfly") ? fxwAmp * 1.8f : fxwAmp;
    fxwSweep = (30f + Mth.sin(phase) * amp) * (FX_PI / 180f);
    fxwBend = Mth.sin(phase - 1.2f) * 0.16f;
    fxwScale = mod.size();
    Matrix4f m = pose.last().pose();
    boolean behind = FXC_CAM[1] < 0f;
    float first = FXC_CAM[0] > 0f ? -1f : 1f; // сначала дальнее крыло
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        for (int w = 0; w < 2; w++) {
            fxwSide = w == 0 ? first : -first;
            switch (type) {
                case "Dragon" -> fxDragonWing(vc, m, glow, c1, c2);
                case "Butterfly" -> fxButterflyWing(vc, m, glow, c1, c2);
                default -> fxFeatherWing(vc, m, glow, c1, c2, phase, behind, type.equals("Phoenix"));
            }
        }
    }
    pose.popPose();
}

private static void fxFeatherWing(VertexConsumer vc, Matrix4f m, boolean glow, int c1, int c2,
                                  float phase, boolean behind, boolean fire) {
    float[][] bone = Wings.getShape(fire ? "Phoenix" : "Angelic");
    float k = fire ? 1.12f : 1f;
    if (glow) {
        fxFeatherLayer(vc, m, bone, 15, k, 0f, c1, c2, phase, true, fire);
        for (int i = 0; i < bone.length - 1; i++) {
            fxWingLimb(vc, m, bone[i][0], bone[i][1], 0.018f, bone[i + 1][0], bone[i + 1][1], 0.01f,
                    -0.075f, fxA(c2, 0.55f), fxA(c2, 0.35f));
        }
        if (fire) {
            for (int e = 0; e < 8; e++) {
                float life = fxSec() * 0.8f + e * 0.125f;
                life -= (int) life;
                fxBone(bone, fxRand(e * 31, 3));
                fxWingPoint(FXW_UV[0], FXW_UV[1] - 0.4f + life * 0.6f, -0.08f);
                fxCrystal(vc, m, FXW_W[0], FXW_W[1], FXW_W[2], 0.018f, 0.03f, life * 6f, e, 0f,
                        fxA(fxMix(c1, c2, life), 1f - life));
            }
        }
        return;
    }
    int base = fxA(c1, 0.95f), tip = fxA(c2, fire ? 0.8f : 0.9f);
    int mid = fxA(fxMix(c1, c2, 0.3f), 0.95f), light = fxA(fxMix(c1, 0xFFFFFFFF, 0.35f), 0.97f);
    for (int order = 0; order < 4; order++) {
        int layer = behind ? order : (order == 3 ? 3 : 2 - order);
        if (layer == 0) fxFeatherLayer(vc, m, bone, 15, k, 0f, base, tip, phase, false, fire);
        if (layer == 1) fxFeatherLayer(vc, m, bone, 12, 0.56f * k, -0.024f, light, mid, phase, false, fire);
        if (layer == 2) fxFeatherLayer(vc, m, bone, 11, 0.3f * k, -0.046f, light, base, phase, false, fire);
        if (layer == 3) {
            for (int i = 0; i < bone.length - 1; i++) {
                float r0 = 0.048f - i * 0.011f;
                fxWingLimb(vc, m, bone[i][0], bone[i][1], r0, bone[i + 1][0], bone[i + 1][1], r0 - 0.012f,
                        -0.052f, light, base);
            }
        }
    }
}

private static void fxDragonWing(VertexConsumer vc, Matrix4f m, boolean glow, int c1, int c2) {
    float[][] bone = Wings.getShape("Dragon");
    float[][] ribs = Wings.RIBS_DEFAULT;
    float wu = bone[2][0], wv = bone[2][1];
    float pu = 0f, pv = 0f;
    int skin = fxA(c2, 0.86f), skinDark = fxA(fxMul(c2, 0.55f), 0.9f);
    int boneCol = fxA(c1, 1f), edge = fxA(c2, 0.9f);
    for (int i = 0; i <= ribs.length; i++) {
        float eu, ev;
        if (i < ribs.length) {
            float a = ribs[i][0] * (FX_PI / 180f);
            eu = wu + Mth.cos(a) * ribs[i][1];
            ev = wv + Mth.sin(a) * ribs[i][1];
        } else {
            eu = 0f;
            ev = -0.32f;
        }
        if (i > 0) {
            // перепонка с зубчатым (вогнутым) краем
            float su = Mth.lerp(0.22f, (pu + eu) * 0.5f, wu), sv = Mth.lerp(0.22f, (pv + ev) * 0.5f, wv);
            if (!glow) {
                for (float off = -0.007f; off <= 0.008f; off += 0.014f) {
                    int near = off < 0f ? skin : skinDark;
                    fxWingTri(vc, m, wu, wv, fxMul(near, 0.6f), pu, pv, near, su, sv, near, off);
                    fxWingTri(vc, m, wu, wv, fxMul(near, 0.6f), su, sv, near, eu, ev, fxMul(near, 1.2f), off);
                }
            } else {
                fxWingLimb(vc, m, pu, pv, 0.007f, su, sv, 0.007f, -0.012f, edge, edge);
                fxWingLimb(vc, m, su, sv, 0.007f, eu, ev, 0.007f, -0.012f, edge, edge);
            }
        }
        pu = eu;
        pv = ev;
    }
    if (!glow) {
        fxWingTri(vc, m, 0f, 0f, skin, wu, wv, fxMul(skin, 0.6f), 0f, -0.32f, skinDark, 0f);
    }
    for (int i = 0; i < ribs.length; i++) {
        float a = ribs[i][0] * (FX_PI / 180f);
        float eu = wu + Mth.cos(a) * ribs[i][1], ev = wv + Mth.sin(a) * ribs[i][1];
        if (!glow) {
            fxWingLimb(vc, m, wu, wv, 0.028f, eu, ev, 0.008f, -0.012f, boneCol, boneCol);
        } else {
            fxWingPoint(eu, ev, -0.012f);
            fxCrystal(vc, m, FXW_W[0], FXW_W[1], FXW_W[2], 0.025f, 0.05f, 0f, i, 0f, fxA(c2, 0.9f));
        }
    }
    if (!glow) {
        fxWingLimb(vc, m, bone[0][0], bone[0][1], 0.06f, bone[1][0], bone[1][1], 0.045f, -0.012f, boneCol, boneCol);
        fxWingLimb(vc, m, bone[1][0], bone[1][1], 0.045f, wu, wv, 0.032f, -0.012f, boneCol, boneCol);
        fxWingLimb(vc, m, wu, wv, 0.03f, wu + 0.03f, wv + 0.17f, 0.002f, -0.012f, boneCol, fxA(0xFFFFFFFF, 1f));
    }
}

private static void fxButterflyWing(VertexConsumer vc, Matrix4f m, boolean glow, int c1, int c2) {
    float[][] s = Wings.getShape("Butterfly");
    int n = s.length;
    int inner = fxA(c1, 0.8f), mid = fxA(fxMix(c1, c2, 0.4f), 0.85f), outer = fxA(c2, 0.9f);
    for (int i = 0; i < n - 1; i++) {
        float au = s[i][0], av = s[i][1], bu = s[i + 1][0], bv = s[i + 1][1];
        float iu = au * 0.62f, iv = av * 0.62f, ju = bu * 0.62f, jv = bv * 0.62f;
        if (!glow) {
            for (float off = -0.006f; off <= 0.007f; off += 0.012f) {
                fxWingTri(vc, m, 0f, 0f, inner, iu, iv, mid, ju, jv, mid, off);
                fxWingTri(vc, m, iu, iv, mid, au, av, outer, bu, bv, outer, off);
                fxWingTri(vc, m, iu, iv, mid, bu, bv, outer, ju, jv, mid, off);
            }
            fxWingLimb(vc, m, au, av, 0.014f, bu, bv, 0.014f, -0.01f, fxA(fxMul(c2, 0.45f), 1f), fxA(fxMul(c2, 0.45f), 1f));
        } else {
            fxWingLimb(vc, m, au, av, 0.008f, bu, bv, 0.008f, -0.022f, fxA(c2, 0.8f), fxA(c1, 0.8f));
            fxWingPoint(au * 0.82f, av * 0.82f, -0.02f);
            fxCrystal(vc, m, FXW_W[0], FXW_W[1], FXW_W[2], 0.022f, 0.028f, 0f, i, 0f, fxA(0xFFFFFFFF, 0.6f));
        }
    }
    if (!glow) {
        for (int i = 0; i < n; i += 2) {
            fxWingLimb(vc, m, 0f, 0f, 0.016f, s[i][0] * 0.9f, s[i][1] * 0.9f, 0.003f, -0.014f,
                    fxA(fxMul(c1, 0.5f), 1f), fxA(c2, 1f));
        }
        fxWingLimb(vc, m, 0f, -0.14f, 0.03f, 0f, 0.1f, 0.03f, -0.01f, fxA(fxMul(c2, 0.35f), 1f), fxA(c1, 1f));
    }
}

private static void fxCapeQuad(VertexConsumer vc, Matrix4f m, int a, int b, int c, int d,
                               float inset, int ca, int cb, int cc, int cd) {
    int ra = a / 7, rb = b / 7, rc = c / 7, rd = d / 7;
    quad(vc, m, FXC_X[a], FXC_Y[a] + FXC_NY[ra] * inset, FXC_Z[a] + FXC_NZ[ra] * inset, ca,
            FXC_X[b], FXC_Y[b] + FXC_NY[rb] * inset, FXC_Z[b] + FXC_NZ[rb] * inset, cb,
            FXC_X[c], FXC_Y[c] + FXC_NY[rc] * inset, FXC_Z[c] + FXC_NZ[rc] * inset, cc,
            FXC_X[d], FXC_Y[d] + FXC_NY[rd] * inset, FXC_Z[d] + FXC_NZ[rd] * inset, cd);
}

private static void fxCapeSide(VertexConsumer vc, Matrix4f m, int a, int b, float t, int col) {
    int ra = a / 7, rb = b / 7;
    quad(vc, m, FXC_X[a], FXC_Y[a], FXC_Z[a], col, FXC_X[b], FXC_Y[b], FXC_Z[b], col,
            FXC_X[b], FXC_Y[b] + FXC_NY[rb] * t, FXC_Z[b] + FXC_NZ[rb] * t, col,
            FXC_X[a], FXC_Y[a] + FXC_NY[ra] * t, FXC_Z[a] + FXC_NZ[ra] * t, col);
}

private static void fxCapeTrim(VertexConsumer vc, Matrix4f m, int a, int b, int col) {
    fxLimb(vc, m, FXC_X[a], FXC_Y[a], FXC_Z[a] - 0.004f, 0.011f, FXC_X[b], FXC_Y[b], FXC_Z[b] - 0.004f, 0.011f, col, col);
}

private static void renderCape3D(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    Cape3D mod = Cape3D.instance();
    if (!mod.enabled) return;
    LocalPlayer p = Minecraft.getInstance().player;
    if (!fxTorsoPush(pose, cam, p, partial)) return;
    float yaw = p.yBodyRot * (FX_PI / 180f);
    float fwd = (float) (-(p.getX() - p.xo) * Mth.sin(yaw) + (p.getZ() - p.zo) * Mth.cos(yaw));
    float target = Mth.clamp(fwd * 3.6f, 0f, 1f) + (!p.onGround() && p.getY() < p.yo ? 0.35f : 0f);
    float lift = mod.smoothLift(Math.min(1.1f, target));
    float time = fxSec(), seg = 1.12f * mod.length() / 10f;
    float y = 0f, z = -0.16f;
    for (int r = 0; r <= 10; r++) {
        float rf = r / 10f;
        float wave = Mth.sin(time * (2.2f + lift * 6f) - r * 0.55f) * (0.035f + 0.11f * lift) * rf;
        float th = 0.1f + lift * 1.08f + wave;
        if (r > 0) {
            y -= Mth.cos(th) * seg;
            z -= Mth.sin(th) * seg;
        }
        // нормаль к внутренней стороне (к телу)
        FXC_NY[r] = -Mth.sin(th);
        FXC_NZ[r] = Mth.cos(th);
        float half = 0.23f + 0.12f * rf;
        for (int c = 0; c <= 6; c++) {
            float u = c / 3f - 1f;
            int i = r * 7 + c;
            float fold = Mth.sin(u * 4.5f + time * 2.4f + r * 0.45f) * 0.022f * rf;
            FXC_X[i] = u * half;
            FXC_Y[i] = y;
            FXC_Z[i] = z - 0.025f * (1f - u * u) * rf + fold;
        }
    }
    Matrix4f m = pose.last().pose();
    int color = mod.color(), trim = mod.trim();
    boolean behind = FXC_CAM[1] < 0f;
    VertexConsumer vc = buf.getBuffer(CrolRenderTypes.FACES);
    // без записи глубины порядок важен: сначала дальняя сторона
    for (int side = 0; side < 2; side++) {
        boolean outerSide = behind == (side == 1);
        float inset = outerSide ? 0f : 0.024f;
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 6; c++) {
                int a = r * 7 + c, b = a + 1, d = a + 7, e = d + 1;
                float k0 = 1.12f - r * 0.035f + Mth.sin(c * 1.6f + time * 2.4f) * 0.09f;
                float k1 = 1.12f - r * 0.035f + Mth.sin((c + 1) * 1.6f + time * 2.4f) * 0.09f;
                float dim = outerSide ? 1f : 0.55f;
                int ca = fxMul(color, k0 * dim), cb = fxMul(color, k1 * dim);
                fxCapeQuad(vc, m, a, b, e, d, inset, ca, cb, fxMul(cb, 0.96f), fxMul(ca, 0.96f));
            }
        }
        if (side == 0) {
            int sideCol = fxMul(color, 0.75f);
            for (int r = 0; r < 10; r++) {
                fxCapeSide(vc, m, r * 7, r * 7 + 7, 0.024f, sideCol);
                fxCapeSide(vc, m, r * 7 + 6, r * 7 + 13, 0.024f, sideCol);
            }
            for (int c = 0; c < 6; c++) fxCapeSide(vc, m, 70 + c, 71 + c, 0.024f, sideCol);
        }
    }
    // застёжки и перемычка
    for (int s = -1; s <= 1; s += 2) {
        fxLimb(vc, m, s * 0.22f, 0.02f, -0.17f, 0.035f, s * 0.22f, 0.02f, 0.13f, 0.02f, fxMul(trim, 0.6f), fxMul(trim, 0.45f));
        fxCrystal(vc, m, s * 0.22f, 0.0f, -0.19f, 0.055f, 0.055f, 0.7854f, 0f, 0f, trim);
    }
    fxLimb(vc, m, -0.22f, 0.0f, -0.18f, 0.012f, 0.22f, 0.0f, -0.18f, 0.012f, trim, trim);
    int crestAt = 4 * 7 + 3;
    float cy = FXC_Y[crestAt] - FXC_NY[4] * 0.03f, cz = FXC_Z[crestAt] - FXC_NZ[4] * 0.03f;
    if (mod.crest() && behind) {
        fxCrystal(vc, m, 0f, cy, cz, 0.055f, 0.1f, 0f, Mth.sin(time) * 0.35f, 0f, trim);
        fxCapeDiamond(vc, m, cy, cz, 0.11f, 0.17f, 0.009f, fxMul(trim, 0.8f));
    }
    vc = buf.getBuffer(CrolRenderTypes.GLOW);
    int tc = fxA(trim, 0.75f);
    for (int r = 0; r < 10; r++) {
        fxCapeTrim(vc, m, r * 7, r * 7 + 7, tc);
        fxCapeTrim(vc, m, r * 7 + 6, r * 7 + 13, tc);
    }
    for (int c = 0; c < 6; c++) fxCapeTrim(vc, m, 70 + c, 71 + c, tc);
    for (int s = -1; s <= 1; s += 2) {
        fxCrystal(vc, m, s * 0.22f, 0f, -0.19f, 0.085f, 0.085f, 0.7854f, time, 0f, fxA(trim, 0.22f));
    }
    if (mod.crest() && behind) {
        float pulse = 0.2f + 0.1f * Mth.sin(time * 3f);
        fxCrystal(vc, m, 0f, cy, cz, 0.095f, 0.15f, 0f, -time, 0f, fxA(trim, pulse));
    }
    pose.popPose();
}

private static void fxCapeDiamond(VertexConsumer vc, Matrix4f m, float y, float z, float w, float h, float r, int col) {
    fxLimb(vc, m, 0f, y + h, z, r, w, y, z, r, col, col);
    fxLimb(vc, m, w, y, z, r, 0f, y - h, z, r, col, col);
    fxLimb(vc, m, 0f, y - h, z, r, -w, y, z, r, col, col);
    fxLimb(vc, m, -w, y, z, r, 0f, y + h, z, r, col, col);
}

private static void renderOrbitals(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    Orbitals mod = Orbitals.instance();
    if (!mod.enabled) return;
    LocalPlayer p = Minecraft.getInstance().player;
    if (p == null || p.isInvisible() || p.isSpectator()) return;
    if (Minecraft.getInstance().options.getCameraType().isFirstPerson() && !mod.firstPerson()) return;
    Vec3 pos = p.getPosition(partial);
    float cy = p.getBbHeight() * 0.55f;
    float ex = (float) (cam.x - pos.x), ey = (float) (cam.y - pos.y) - cy, ez = (float) (cam.z - pos.z);
    String mode = mod.mode();
    int c1 = mod.color(), c2 = mod.color2(), n = mod.count();
    float radius = mod.radius(), time = fxSec() * mod.speed();
    pose.pushPose();
    pose.translate(-ex, -ey, -ez);
    Matrix4f m = pose.last().pose();
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        if (!mode.equals("Crystals")) {
            for (int k = 0; k < 2; k++) {
                float dir = k == 0 ? 1f : -1f;
                FX_ORB_Q.rotationYXZ(time * 0.35f * dir, 0.38f * dir, 0.16f);
                fxRuneRing(vc, m, radius * (k == 0 ? 0.92f : 1.08f), time * 0.9f * dir, glow, k == 0 ? c1 : c2);
            }
        }
        if (mode.equals("Rings")) continue;
        for (int k = 0; k < n; k++) {
            float a = time * 1.5f + k * FX_TAU / n;
            float x = Mth.cos(a) * radius * 1.15f, z = Mth.sin(a) * radius * 1.15f;
            float y = Mth.sin(time * 2f + k * 1.7f) * 0.22f;
            int col = fxMix(c1, c2, n == 1 ? 0f : k / (float) (n - 1));
            if (!glow) {
                fxCrystal(vc, m, x, y, z, 0.07f, 0.13f, 0.25f, time * 2f + k, 0f, fxA(col, 0.92f));
            } else {
                fxCrystal(vc, m, x, y, z, 0.115f, 0.2f, 0.25f, time * 2f + k, 0f, fxA(col, 0.22f));
                float px = x, py = y, pz = z;
                for (int s = 1; s <= 12; s++) {
                    float u = s / 12f, ta = a - u * 1.1f;
                    float nx = Mth.cos(ta) * radius * 1.15f, nz = Mth.sin(ta) * radius * 1.15f;
                    float ny = Mth.sin((time - u * 0.73f) * 2f + k * 1.7f) * 0.22f;
                    fxBeam(vc, m, ex, ey, ez, px, py, pz, 0.065f * (1f - u + 1f / 12f), fxA(col, 0.7f * (1f - u + 1f / 12f)),
                            nx, ny, nz, 0.065f * (1f - u), fxA(col, 0.7f * (1f - u)));
                    px = nx;
                    py = ny;
                    pz = nz;
                }
            }
            // гироскоп вокруг кристалла
            FX_ORB_Q.rotationYXZ(time * 2.6f + k, time * 1.9f, 0f);
            for (int s = 0; s < 16; s++) {
                fxOrbPoint(0.17f, s * FX_TAU / 16f);
                float ax = x + FX_ORB_V.x, ay = y + FX_ORB_V.y, az = z + FX_ORB_V.z;
                fxOrbPoint(0.17f, (s + 1) * FX_TAU / 16f);
                float rad = glow ? 0.004f : 0.009f;
                fxLimb(vc, m, ax, ay, az, rad, x + FX_ORB_V.x, y + FX_ORB_V.y, z + FX_ORB_V.z, rad,
                        fxA(col, 0.9f), fxA(col, 0.9f));
            }
        }
    }
    pose.popPose();
}

private static void fxOrbPoint(float r, float a) {
    FX_ORB_Q.transform(FX_ORB_V.set(Mth.cos(a) * r, 0f, Mth.sin(a) * r));
}

private static void fxOrbLine(VertexConsumer vc, Matrix4f m, float r0, float a0, float r1, float a1,
                              float th, int col) {
    fxOrbPoint(r0, a0);
    float x = FX_ORB_V.x, y = FX_ORB_V.y, z = FX_ORB_V.z;
    fxOrbPoint(r1, a1);
    fxLimb(vc, m, x, y, z, th, FX_ORB_V.x, FX_ORB_V.y, FX_ORB_V.z, th, col, col);
}

private static void fxRuneRing(VertexConsumer vc, Matrix4f m, float r, float spin, boolean glow, int color) {
    float th = glow ? 0.006f : 0.014f;
    int col = fxA(color, glow ? 0.9f : 0.75f);
    for (int seg = 0; seg < 4; seg++) {
        float start = spin + seg * FX_TAU / 4f;
        for (int s = 0; s < 8; s++) {
            float a = start + s * 0.16f;
            fxOrbLine(vc, m, r, a, r, a + 0.16f, th, col);
        }
        // руны в разрывах
        float g = start + 1.43f;
        fxOrbLine(vc, m, r - 0.07f, g, r + 0.07f, g + 0.05f, th, col);
        fxOrbLine(vc, m, r + 0.07f, g + 0.05f, r - 0.02f, g + 0.09f, th, col);
        if (seg % 2 == 0) fxOrbLine(vc, m, r - 0.02f, g - 0.05f, r + 0.06f, g - 0.05f, th, col);
    }
}


    // >>>>>>>> WorldRender3D_pack5_world.java <<<<<<<<
// ===== ПАК 5: Aurora + ShootingStars (нужен WorldRender3D_common) =====
// Импорты:
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import crolclient.client.modules.world.Aurora;
import crolclient.client.modules.world.ShootingStars;
import crolclient.client.render.world.CrolRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
// Сигнатуры:
//   renderAurora(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)
//   renderShootingStars(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial)

// ===== вставить внутрь класса =====
private static final float[] FXA_A = new float[6], FXA_B = new float[6];
private static final int[] FXA_CA = new int[4], FXA_CB = new int[4];

/** Колонка занавеса: out = {x, z, y0..y3}. */
private static void fxAuroraColumn(float[] out, int[] col, float u, int layer, float time, float height,
                                   float alpha, int c1, int c2) {
    float edge = Mth.sin(FX_PI * u);
    float x = -62f + 124f * u;
    float z = -24f + layer * 22f + Mth.sin(u * 7f + time * 1.3f + layer * 2f) * 6f
            + Mth.sin(u * 17f - time * 0.9f + layer) * 2f;
    float low = height + layer * 3f + Mth.sin(u * 5f + time + layer) * 2.2f;
    float top = low + 10f + Mth.sin(u * 23f + time * 2.1f + layer * 3f) * 3f;
    float ray = 0.68f + 0.32f * Mth.sin(u * 61f - time * 2.6f + layer * 4f);
    float a = alpha * edge * ray;
    int hue = fxMix(c1, c2, 0.5f + 0.5f * Mth.sin(u * 4f + time * 0.7f + layer * 1.7f));
    out[0] = x;
    out[1] = z;
    out[2] = low - 1.4f;
    out[3] = low + 0.8f;
    out[4] = low + (top - low) * 0.48f;
    out[5] = top;
    col[0] = fxA(hue, 0f);
    col[1] = fxA(hue, a);
    col[2] = fxA(fxMix(hue, c2, 0.45f), a * 0.45f);
    col[3] = fxA(c2, 0f);
}

private static void renderAurora(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    Aurora mod = Aurora.instance();
    if (!mod.enabled) return;
    int c1 = mod.color(), c2 = mod.color2();
    float time = fxSec() * 0.35f * mod.speed(), height = mod.height(), power = mod.intensity();
    Matrix4f m = pose.last().pose(); // координаты относительно камеры: занавес следует за игроком
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        float alpha = power * (glow ? 0.34f : 0.16f);
        for (int layer = 0; layer < 3; layer++) {
            fxAuroraColumn(FXA_A, FXA_CA, 0f, layer, time, height, alpha, c1, c2);
            for (int i = 1; i <= 56; i++) {
                fxAuroraColumn(FXA_B, FXA_CB, i / 56f, layer, time, height, alpha, c1, c2);
                for (int r = 0; r < 3; r++) {
                    quad(vc, m, FXA_A[0], FXA_A[2 + r], FXA_A[1], FXA_CA[r],
                            FXA_B[0], FXA_B[2 + r], FXA_B[1], FXA_CB[r],
                            FXA_B[0], FXA_B[3 + r], FXA_B[1], FXA_CB[r + 1],
                            FXA_A[0], FXA_A[3 + r], FXA_A[1], FXA_CA[r + 1]);
                }
                System.arraycopy(FXA_B, 0, FXA_A, 0, 6);
                System.arraycopy(FXA_CB, 0, FXA_CA, 0, 4);
            }
        }
    }
}

private static void renderShootingStars(PoseStack pose, MultiBufferSource.BufferSource buf, Vec3 cam, float partial) {
    ShootingStars mod = ShootingStars.instance();
    if (!mod.enabled) return;
    var list = mod.stars(cam);
    if (list.isEmpty()) return;
    int c1 = mod.color(), c2 = mod.color2();
    long now = System.currentTimeMillis();
    Matrix4f m = pose.last().pose();
    for (int pass = 0; pass < 2; pass++) {
        boolean glow = pass == 1;
        VertexConsumer vc = buf.getBuffer(glow ? CrolRenderTypes.GLOW : CrolRenderTypes.FACES);
        for (int i = 0; i < list.size(); i++) {
            ShootingStars.Star s = list.get(i);
            float age = (now - s.born) / 1000f;
            float t = Mth.clamp((now - s.born) / (float) s.life, 0f, 1f);
            float env = fxEnv(t, 0.15f, 0.65f);
            float x = (float) (s.x + s.vx * age - cam.x);
            float y = (float) (s.y + s.vy * age - cam.y);
            float z = (float) (s.z + s.vz * age - cam.z);
            float span = Math.min(age, s.tail);
            float px = x, py = y, pz = z;
            for (int k = 1; k <= 14; k++) {
                float u = k / 14f, u0 = (k - 1) / 14f;
                float nx = x - s.vx * span * u, ny = y - s.vy * span * u, nz = z - s.vz * span * u;
                float w = s.size * (glow ? 0.55f : 1f);
                float al = env * (glow ? 0.95f : 0.45f);
                fxBeam(vc, m, 0f, 0f, 0f, px, py, pz, w * (1f - u0), fxA(fxMix(c1, c2, u0), al * (1f - u0)),
                        nx, ny, nz, w * (1f - u), fxA(fxMix(c1, c2, u), al * (1f - u)));
                px = nx;
                py = ny;
                pz = nz;
            }
            float core = s.size * 0.8f;
            float twinkle = 1f + 0.15f * Mth.sin(age * 18f);
            if (!glow) {
                fxCrystal(vc, m, x, y, z, core, core * 1.3f, age * 3f, age * 4f, 0f, fxA(c1, env));
            } else {
                fxCrystal(vc, m, x, y, z, core * 0.6f, core * 0.8f, age * 3f, age * 4f, 0f, fxA(0xFFFFFFFF, env));
                fxCrystal(vc, m, x, y, z, core * 2f * twinkle, core * 2.6f * twinkle, -age * 2f, age, 0f,
                        fxA(c2, 0.16f * env));
                float flare = s.flare ? Math.max(0f, 1f - Math.abs(t - 0.5f) / 0.14f) : 0f;
                if (flare > 0f) {
                    fxBasis(0f, 0f, 0f, x, y, z);
                    float len = s.size * 9f * flare;
                    int hot = fxA(0xFFFFFFFF, 0.8f * flare), end = fxA(c1, 0f);
                    for (int d = -1; d <= 1; d += 2) {
                        fxBeam(vc, m, 0f, 0f, 0f, x, y, z, s.size * 0.3f, hot,
                                x + FX_R[0] * len * d, y, z + FX_R[2] * len * d, 0f, end);
                        fxBeam(vc, m, 0f, 0f, 0f, x, y, z, s.size * 0.3f, hot,
                                x + FX_U[0] * len * d, y + FX_U[1] * len * d, z + FX_U[2] * len * d, 0f, end);
                    }
                    fxBillDisc(vc, m, x, y, z, s.size * 3.5f * flare, fxA(c1, 0.5f * flare));
                }
            }
        }
    }
}

}
