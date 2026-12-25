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
		Footprints fp = Footprints.instance();
		Fireflies ff = Fireflies.instance();
		HitboxVisualizer hbv = HitboxVisualizer.instance();
		ProjectileWarning pw = ProjectileWarning.instance();
		SkyLyricsModule sl = SkyLyricsModule.instance();
		LandingImpact li = LandingImpact.instance();
		SpeedLines spdLines = SpeedLines.instance();
		Aurora aurora = Aurora.instance();
		ShootingStars stars = ShootingStars.instance();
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
			|| (fp != null && fp.enabled)
			|| (ff != null && ff.enabled)
			|| (hbv != null && hbv.enabled)
			|| (pw != null && pw.enabled)
			|| (sl != null && sl.enabled && !"HUD".equals(sl.mode.get()))
			|| (li != null && li.enabled)
			|| (spdLines != null && spdLines.enabled)
			|| (aurora != null && aurora.enabled)
			|| (stars != null && stars.enabled)
			|| !allWps.isEmpty();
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
			if (esp != null && esp.enabled) renderTargetEsp(pose, buffers, esp, cam, camPos, partial);
			if (hat != null && hat.enabled) renderHats(pose, buffers, hat, mc, camPos, partial);
			if (wings != null && wings.enabled) renderWings(pose, buffers, wings, mc, camPos, partial);
			if (aura != null && aura.enabled) renderAura(pose, buffers, aura, mc, camPos, partial);
			if (sword != null && sword.enabled) renderBackSword(pose, buffers, sword, mc, camPos, partial);
			if (halo != null && halo.enabled) renderHalo(pose, buffers, halo, mc, camPos, partial);
			if (cape != null && cape.enabled) renderCape3D(pose, buffers, cape, mc, camPos, partial);
			if (orbs != null && orbs.enabled) renderOrbitals(pose, buffers, orbs, mc, cam, camPos, partial);
			if (fp != null && fp.enabled) renderFootprints(pose, buffers, fp, camPos);
			if (ff != null && ff.enabled) renderFireflies(pose, buffers, ff, cam, camPos);
			if (hbv != null && hbv.enabled) renderHitboxes(pose, buffers, hbv, mc, camPos, partial);
			if (pw != null && pw.enabled) renderProjectileWarnings(pose, buffers, pw, mc, cam, camPos, partial);
			if (aurora != null && aurora.enabled) renderAurora(pose, buffers, aurora, mc);
			if (stars != null && stars.enabled) renderShootingStars(pose, buffers, stars, mc);
			if (li != null && li.enabled) renderLandingImpact(pose, buffers, li, camPos);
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

	private static float wingsSelfBodyYaw;
	private static boolean wingsSelfBodyYawInitialized;

	private static void renderWings(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Wings wings, Minecraft mc, Vec3 camPos, float partial) {
		Player player = mc.player;
		if (player == null || !player.isAlive() || player.isInvisible()) return;
		if (!wings.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;
		if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
		if (player.isInWater()) return;

		double x = Mth.lerp(partial, player.xo, player.getX()) - camPos.x;
		double y = Mth.lerp(partial, player.yo, player.getY()) - camPos.y;
		double z = Mth.lerp(partial, player.zo, player.getZ()) - camPos.z;

		float targetYaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
		if (!wingsSelfBodyYawInitialized || player.tickCount < 2) {
			wingsSelfBodyYaw = targetYaw;
			wingsSelfBodyYawInitialized = true;
		} else {
			float delta = Mth.clamp(Mth.wrapDegrees(targetYaw - wingsSelfBodyYaw), -14f, 14f);
			wingsSelfBodyYaw += delta;
		}
		float bodyYaw = wingsSelfBodyYaw;
		float move = Mth.clamp((float) player.getDeltaMovement().horizontalDistance() * 10f, 0f, 1f);

		float pitch = Mth.lerp(partial, player.xRotO, player.getXRot());
		float preTranslateY = 0f, preTranslateZ = 0f;
		float anchorY, anchorZ, pitchRotation = 0f;
		float openMul, scaleMul, motionBoost, flapAmp, sideOffset, sideZOffset, sideRoll, sidePitch, baseFlapSpeed;

		if (player.isFallFlying()) {
			float flightTicks = (float) player.getFallFlyingTicks() + partial;
			float flightProgress = Mth.clamp(flightTicks * flightTicks / 100f, 0f, 1f);
			preTranslateY = 0.34f;
			preTranslateZ = 0.46f;
			anchorY = 0f;
			anchorZ = 0f;
			pitchRotation = flightProgress * (-90f - pitch);
			openMul = 0.76f;
			scaleMul = 0.92f;
			motionBoost = 0.10f;
			flapAmp = 0.58f;
			sideOffset = 0.05f;
			sideZOffset = 0.06f;
			sideRoll = -5f;
			sidePitch = -2f;
			baseFlapSpeed = 0.13f;
		} else if (player.isShiftKeyDown()) {
			anchorY = Math.max(0.5f, wings.height.getFloat() - 0.42f);
			anchorZ = wings.depth.getFloat();
			pitchRotation = 18f;
			openMul = 1f;
			scaleMul = 1f;
			motionBoost = 0.18f;
			flapAmp = 4.5f;
			sideOffset = 0.06f;
			sideZOffset = 0.02f;
			sideRoll = -11f;
			sidePitch = -4f;
			baseFlapSpeed = 0.12f;
		} else {
			anchorY = wings.height.getFloat();
			anchorZ = wings.depth.getFloat();
			openMul = 1f;
			scaleMul = 1f;
			motionBoost = 0.18f;
			flapAmp = 4.5f;
			sideOffset = 0.06f;
			sideZOffset = 0.02f;
			sideRoll = -11f;
			sidePitch = -4f;
			baseFlapSpeed = 0.12f;
		}

		float flap = 0f;
		if (wings.flapping.isEnabled()) {
			float speedMul = wings.flapSpeed.getFloat() / 3.0f;
			float ampMul = wings.flapStrength.getFloat() / 30.0f;
			flap = (float) Math.sin((player.tickCount + partial) * (baseFlapSpeed * speedMul)) * (flapAmp * ampMul);
		}
		float open = (8.0f + flap + move * motionBoost) * openMul;
		float ws = wings.scale.getFloat() * scaleMul;

		Wings.WingPoint[] shape = Wings.getShape(wings.wingType.get());
		int[] ribIndices = Wings.getRibIndices(shape);

		int baseRgb = wings.color.getRgb();
		int glowRgb = CrolDraw.lerpColor(0xFF000000 | baseRgb, 0xFFFFFFFF, 0.28f) & 0x00FFFFFF;
		int coreRgb = CrolDraw.lerpColor(0xFF000000 | baseRgb, 0xFFFFFFFF, 0.55f) & 0x00FFFFFF;
		float baseAlpha = Mth.clamp(wings.opacity.getFloat(), 0.05f, 1.0f);

		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);

		pose.pushPose();
		pose.translate(x, y, z);
		pose.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));
		if (preTranslateY != 0f || preTranslateZ != 0f) {
			pose.translate(0f, preTranslateY, preTranslateZ);
		}
		if (pitchRotation != 0f) {
			pose.mulPose(Axis.XP.rotationDegrees(pitchRotation));
		}
		pose.translate(0f, anchorY, anchorZ);
		pose.scale(ws, ws, ws);

		for (float side : new float[]{-1f, 1f}) {
			pose.pushPose();
			pose.translate(side * sideOffset, 0f, sideZOffset);
			pose.mulPose(Axis.YP.rotationDegrees(side * open));
			pose.mulPose(Axis.ZP.rotationDegrees(side * sideRoll));
			pose.mulPose(Axis.XP.rotationDegrees(sidePitch));
			Matrix4f m = pose.last().pose();

			// Layer 1: Outer glow fan (QUADS, degenerate triangle)
			drawWingFan(glow, m, side, 1.22f,
				CrolDraw.withAlpha(glowRgb, baseAlpha * 0.22f), glowRgb, 0f, shape);
			// Layer 2: Inner core glow fan
			drawWingFan(glow, m, side, 0.84f,
				CrolDraw.withAlpha(coreRgb, baseAlpha * 0.26f), coreRgb, 0f, shape);
			// Layer 3: Filled wing membrane
			drawWingFan(faces, m, side, 1.0f,
				CrolDraw.withAlpha(baseRgb, baseAlpha), baseRgb, baseAlpha * (10f / 255f), shape);
			// Layer 4: Thin ribbon outline & ribs (QUADS, MobileGlues-safe, no line primitives)
			int outlineCol = CrolDraw.withAlpha(baseRgb, baseAlpha * 0.62f);
			for (int i = 0; i < shape.length; i++) {
				Wings.WingPoint cur = shape[i];
				Wings.WingPoint next = shape[(i + 1) % shape.length];
				drawWingRibbon(glow, m,
					side * cur.x, cur.y, 0.002f, outlineCol,
					side * next.x, next.y, 0.002f, outlineCol, 0.011f);
			}
			float ribBaseAlpha = baseAlpha * 0.22f;
			int ribRootCol = CrolDraw.withAlpha(glowRgb, ribBaseAlpha * 0.75f);
			for (int idx : ribIndices) {
				if (idx >= shape.length) continue;
				Wings.WingPoint pt = shape[idx];
				int ribTipCol = CrolDraw.withAlpha(glowRgb, ribBaseAlpha * pt.alphaMul);
				drawWingRibbon(glow, m,
					0f, 0f, 0.001f, ribRootCol,
					side * pt.x * 0.96f, pt.y * 0.96f, 0.001f, ribTipCol, 0.008f);
			}

			pose.popPose();
		}
		pose.popPose();
	}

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
			TargetESP esp, Camera cam, Vec3 camPos, float partial) {
		Entity target = TargetESP.activeTarget();
		if (target == null) return;
		double tx = target.xo + (target.getX() - target.xo) * partial - camPos.x;
		double ty = target.yo + (target.getY() - target.yo) * partial - camPos.y;
		double tz = target.zo + (target.getZ() - target.zo) * partial - camPos.z;
		double tSec = System.currentTimeMillis() * 0.001 * esp.speed.get();
		float wave = (float) (Math.sin(tSec * 2.8) * 0.5 + 0.5);
		float h = target.getBbHeight();
		float rad = esp.radius.getFloat();
		int rgb = esp.color.getRgb();
		int rgb2 = esp.secondaryColor.getRgb();
		String style = esp.style.get();

		if ("Constellation".equals(style)) {
			int stars = Math.max(3, Math.min(16, (int) Math.round(esp.stars.get())));
			float pSize = esp.starSize.getFloat();
			float glowStr = esp.glow.getFloat();
			float spinAngle = (float) (tSec * 1.45);
			double yawRad = Math.toRadians(cam.yRot());
			float rx = (float) Math.cos(yawRad), rz = (float) Math.sin(yawRad);

			float[] sx = new float[stars], sy = new float[stars], sz = new float[stars];
			for (int i = 0; i < stars; i++) {
				float frac = i / (float) stars;
				float base = frac * (float) (Math.PI * 2.0);
				float incl = (float) (Math.PI * 0.35 * Math.sin(frac * Math.PI * 1.5 + 0.5));
				float ang = spinAngle + base;
				float r = rad * target.getBbWidth() * (0.90f + 0.16f * (float) Math.sin(base * 2.3));
				sx[i] = (float) (tx + Math.cos(ang) * r);
				sy[i] = (float) (ty + h * 0.52f + Math.sin(ang) * Math.sin(incl) * r * 0.7f + Math.sin(tSec * 1.2 + base) * 0.18);
				sz[i] = (float) (tz + Math.sin(ang) * Math.cos(incl) * r);
			}

			Matrix4f mat = pose.last().pose();
			VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
			VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

			// Connecting constellation ribbon quads (ZERO GL_LINES!)
			if (esp.lines.isEnabled()) {
				float thick = 0.018f;
				for (int i = 0; i < stars; i++) {
					int next = (i + 1) % stars;
					int lc = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFF000000 | rgb2, i / (float) stars), 0.52f);
					quad(glow, mat,
						sx[i], sy[i] - thick, sz[i], lc,
						sx[next], sy[next] - thick, sz[next], lc,
						sx[next], sy[next] + thick, sz[next], lc,
						sx[i], sy[i] + thick, sz[i], lc);
				}
			}

			// Orbiting diamond stars + outer bloom halo quads
			for (int i = 0; i < stars; i++) {
				float pulse = 0.78f + 0.22f * (float) Math.sin(tSec * 3.2 + i * 1.7);
				float s = pSize * pulse;
				int sc = CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.38f);
				int starCol = CrolDraw.withAlpha(sc, 0.94f);
				float ux = rx * s, uz = rz * s;
				quad(faces, mat,
					sx[i], sy[i] + s, sz[i], starCol,
					sx[i] + ux, sy[i], sz[i] + uz, starCol,
					sx[i], sy[i] - s, sz[i], starCol,
					sx[i] - ux, sy[i], sz[i] - uz, starCol);
				if (glowStr > 0.05f) {
					float gs = s * 2.8f;
					float gux = rx * gs, guz = rz * gs;
					int gc = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFF000000 | rgb2, i / (float) stars), 0.34f * glowStr);
					quad(glow, mat,
						sx[i], sy[i] + gs, sz[i], gc,
						sx[i] + gux, sy[i], sz[i] + guz, gc,
						sx[i], sy[i] - gs, sz[i], gc,
						sx[i] - gux, sy[i], sz[i] - guz, gc);
				}
			}
			return;
		}

		if ("Cards".equals(style)) {
			int count = Math.max(2, Math.min(8, (int) Math.round(esp.cardsCount.get())));
			float hw = 0.24f, hh = 0.34f;
			int borderCol = CrolDraw.withAlpha(rgb, 0.95f);
			int faceCol = CrolDraw.withAlpha(0xF6F3EB, 0.96f);
			int suitRed = CrolDraw.withAlpha(0xD8263A, 0.96f);
			int suitBlk = CrolDraw.withAlpha(0x181820, 0.96f);
			VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
			VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
			for (int i = 0; i < count; i++) {
				double ang = tSec * 1.1 + (Math.PI * 2.0 * i) / count;
				double bob = Math.sin(tSec * 2.2 + i * 1.6) * 0.14;
				double cx = tx + Math.cos(ang) * rad;
				double cy = ty + h * 0.54 + bob;
				double cz = tz + Math.sin(ang) * rad;
				pose.pushPose();
				pose.translate(cx, cy, cz);
				pose.mulPose(Axis.YP.rotationDegrees((float) (-Math.toDegrees(ang) + 90.0)));
				pose.mulPose(Axis.XP.rotationDegrees((float) (Math.sin(tSec * 1.7 + i) * 14.0 - 8.0)));
				Matrix4f cm = pose.last().pose();
				int sc = (i % 2 == 0) ? suitRed : suitBlk;
				// Card halo
				quad(glow, cm, -hw * 1.3f, -hh * 1.3f, -0.01f, CrolDraw.withAlpha(rgb, 0.26f),
					hw * 1.3f, -hh * 1.3f, -0.01f, CrolDraw.withAlpha(rgb, 0.26f),
					hw * 1.3f, hh * 1.3f, -0.01f, CrolDraw.withAlpha(rgb, 0.26f),
					-hw * 1.3f, hh * 1.3f, -0.01f, CrolDraw.withAlpha(rgb, 0.26f));
				// Outer accent border
				quad(faces, cm, -hw, -hh, 0f, borderCol, hw, -hh, 0f, borderCol, hw, hh, 0f, borderCol, -hw, hh, 0f, borderCol);
				// Inner cream face
				float iw = hw - 0.024f, ih = hh - 0.024f;
				quad(faces, cm, -iw, -ih, 0.002f, faceCol, iw, -ih, 0.002f, faceCol, iw, ih, 0.002f, faceCol, -iw, ih, 0.002f, faceCol);
				// Center suit diamond
				float ds = 0.095f;
				quad(faces, cm, 0f, ds, 0.004f, sc, ds * 0.72f, 0f, 0.004f, sc, 0f, -ds, 0.004f, sc, -ds * 0.72f, 0f, 0.004f, sc);
				pose.popPose();
			}
			return;
		}

		// Classic Halo / Ring / Pulse
		float rOut = rad * ("Pulse".equals(style) ? (0.88f + 0.24f * wave) : 1.0f);
		float yOff = h * ("Ring".equals(style) ? 0.5f : (0.12f + 0.78f * wave));
		pose.pushPose();
		pose.translate(tx, ty, tz);
		Matrix4f mat = pose.last().pose();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		int bright = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.30f), 0.90f);
		int clear = CrolDraw.withAlpha(rgb, 0.0f);
		ringAnnulus(glow, mat, yOff, Math.max(0.05f, rOut - 0.14f), rOut, 36, (float) (tSec * 1.8), clear, bright);
		ringAnnulus(glow, mat, yOff, rOut, rOut + 0.08f, 36, (float) (tSec * 1.8), bright, clear);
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
			ringAnnulus(glow, m, 0f, r * 0.65f, r * 1.24f, 32, 0f, CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(rgb, alpha * 0.24f));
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

	private static void renderCape3D(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Cape3D cape, Minecraft mc, Vec3 camPos, float partial) {
		Player p = mc.player;
		if (p == null || !p.isAlive() || p.isInvisible()) return;
		if (!cape.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;
		if (p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) || p.isInWater()) return;

		double px = Mth.lerp(partial, p.xo, p.getX()) - camPos.x;
		double py = Mth.lerp(partial, p.yo, p.getY()) - camPos.y;
		double pz = Mth.lerp(partial, p.zo, p.getZ()) - camPos.z;
		float bodyYaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
		float speed = (float) Math.min(1.4, p.getDeltaMovement().horizontalDistance() * 5.0);
		float fall = (float) Math.max(0.0, Math.min(1.0, -p.getDeltaMovement().y * 1.4));
		float t = (float) (System.currentTimeMillis() * 0.002 * cape.waveSpeed.get());
		float len = cape.length.getFloat();
		float alpha = cape.opacity.getFloat();

		int cTopRgb = cape.topColor.getRgb();
		int cBotRgb = cape.bottomColor.getRgb();
		int trimRgb = cBotRgb;
		String style = cape.style.get();
		if (style.equalsIgnoreCase("Midnight")) {
			cTopRgb = 0x0B192C;
			cBotRgb = 0x1D5B4C;
			trimRgb = 0x62F0B0;
		} else if (style.equalsIgnoreCase("Crimson")) {
			cTopRgb = 0x2B0A10;
			cBotRgb = 0x9E1B2B;
			trimRgb = 0xF5C242;
		} else if (style.equalsIgnoreCase("Frost")) {
			cTopRgb = 0x1B3B5A;
			cBotRgb = 0x7AE5FF;
			trimRgb = 0xE6FAFF;
		}

		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);

		pose.pushPose();
		pose.translate(px, py, pz);
		pose.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));
		pose.translate(0f, p.isShiftKeyDown() ? 1.06f : 1.38f, 0.15f);
		if (p.isShiftKeyDown()) pose.mulPose(Axis.XP.rotationDegrees(18f));
		Matrix4f m = pose.last().pose();

		int segs = 10;
		float halfW = 0.28f;
		float thick = 0.018f;
		float prevY = 0f, prevZ = 0f;

		for (int i = 0; i < segs; i++) {
			float f0 = i / (float) segs;
			float f1 = (i + 1) / (float) segs;
			float curY = -f1 * len;
			float wave = (float) Math.sin(t * 2.2 - f1 * 3.8) * (0.04f + speed * 0.05f) * f1;
			float bendZ = (0.08f + speed * 0.42f + fall * 0.35f) * (f1 * f1) + wave;
			float nextW = halfW * (1f + f1 * 0.12f);
			float curW = halfW * (1f + f0 * 0.12f);

			int col0 = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | cTopRgb, 0xFF000000 | cBotRgb, f0) & 0x00FFFFFF, alpha);
			int col1 = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | cTopRgb, 0xFF000000 | cBotRgb, f1) & 0x00FFFFFF, alpha);
			int trim0 = CrolDraw.withAlpha(trimRgb, alpha * (0.35f + 0.55f * f0));
			int trim1 = CrolDraw.withAlpha(trimRgb, alpha * (0.35f + 0.55f * f1));

			// Outer face
			quad(faces, m, -curW, prevY, prevZ + thick, col0, curW, prevY, prevZ + thick, col0, nextW, curY, bendZ + thick, col1, -nextW, curY, bendZ + thick, col1);
			// Inner face
			quad(faces, m, curW, prevY, prevZ, col0, -curW, prevY, prevZ, col0, -nextW, curY, bendZ, col1, nextW, curY, bendZ, col1);
			// Left & Right glowing side trim slabs
			quad(glow, m, -curW, prevY, prevZ, trim0, -curW, prevY, prevZ + thick, trim0, -nextW, curY, bendZ + thick, trim1, -nextW, curY, bendZ, trim1);
			quad(glow, m, curW, prevY, prevZ + thick, trim0, curW, prevY, prevZ, trim0, nextW, curY, bendZ, trim1, nextW, curY, bendZ + thick, trim1);

			if (i == segs - 1) {
				// Bottom hem glow cap
				quad(glow, m, -nextW, curY, bendZ + thick, trim1, nextW, curY, bendZ + thick, trim1, nextW, curY - 0.025f, bendZ + thick * 0.5f, CrolDraw.withAlpha(trimRgb, 0f), -nextW, curY - 0.025f, bendZ + thick * 0.5f, CrolDraw.withAlpha(trimRgb, 0f));
			}

			prevY = curY;
			prevZ = bendZ;
		}
		pose.popPose();
	}

	private static void renderOrbitals(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Orbitals orbs, Minecraft mc, Camera cam, Vec3 camPos, float partial) {
		Player p = mc.player;
		if (p == null || p.isInvisible()) return;
		if (!orbs.firstPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

		double px = Mth.lerp(partial, p.xo, p.getX()) - camPos.x;
		double py = Mth.lerp(partial, p.yo, p.getY()) + p.getBbHeight() * 0.56 - camPos.y;
		double pz = Mth.lerp(partial, p.zo, p.getZ()) - camPos.z;

		int n = Math.max(2, Math.min(6, (int) Math.round(orbs.count.get())));
		float r = orbs.radius.getFloat();
		float sz = orbs.size.getFloat();
		float t = (float) (System.currentTimeMillis() * 0.0014 * orbs.speed.get());
		int rgb = orbs.color.getRgb();
		int cTop = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFFFFFFFF, 0.55f) & 0x00FFFFFF, 0.96f);
		int cMid = CrolDraw.withAlpha(rgb, 0.88f);
		int cBot = CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF000000 | rgb, 0xFF000000, 0.35f) & 0x00FFFFFF, 0.82f);
		String shape = orbs.shape.get();

		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);

		for (int i = 0; i < n; i++) {
			double baseAngle = t + Math.PI * 2.0 * i / n;
			double tilt = Math.sin(baseAngle * 1.1 + i * 1.7) * 0.32;
			float ox = (float) (px + Math.cos(baseAngle) * r);
			float oy = (float) (py + tilt);
			float oz = (float) (pz + Math.sin(baseAngle) * r);

			// Trailing ribbon behind orbital
			if (orbs.trails.isEnabled()) {
				int segs = 10;
				for (int s = 0; s < segs; s++) {
					float f0 = s / (float) segs;
					float f1 = (s + 1) / (float) segs;
					double a0 = baseAngle - f0 * 0.65;
					double a1 = baseAngle - f1 * 0.65;
					float x0 = (float) (px + Math.cos(a0) * r);
					float y0 = (float) (py + Math.sin(a0 * 1.1 + i * 1.7) * 0.32);
					float z0 = (float) (pz + Math.sin(a0) * r);
					float x1 = (float) (px + Math.cos(a1) * r);
					float y1 = (float) (py + Math.sin(a1 * 1.1 + i * 1.7) * 0.32);
					float z1 = (float) (pz + Math.sin(a1) * r);
					float w0 = sz * 0.38f * (1f - f0);
					float w1 = sz * 0.38f * (1f - f1);
					int col0 = CrolDraw.withAlpha(rgb, 0.42f * (1f - f0));
					int col1 = CrolDraw.withAlpha(rgb, 0.42f * (1f - f1));
					Matrix4f m = pose.last().pose();
					quad(glow, m, x0, y0 - w0, z0, col0, x0, y0 + w0, z0, col0, x1, y1 + w1, z1, col1, x1, y1 - w1, z1, col1);
				}
			}

			pose.pushPose();
			pose.translate(ox, oy, oz);
			pose.mulPose(Axis.YP.rotationDegrees((t * 110f) + i * 60f));
			pose.mulPose(Axis.XP.rotationDegrees((float) Math.sin(t + i) * 28f));
			Matrix4f m = pose.last().pose();

			if (shape.equalsIgnoreCase("Runes")) {
				ringAnnulus(glow, m, 0f, sz * 0.65f, sz * 1.05f, 16, 0f, CrolDraw.withAlpha(rgb, 0.90f), CrolDraw.withAlpha(rgb, 0.08f));
				pose.mulPose(Axis.ZP.rotationDegrees(90f));
				ringAnnulus(glow, pose.last().pose(), 0f, sz * 0.50f, sz * 0.85f, 12, 0f, cTop, CrolDraw.withAlpha(rgb, 0.12f));
			} else if (shape.equalsIgnoreCase("Spheres")) {
				drawOctahedron(faces, m, sz * 0.52f, cTop, cMid, cBot);
				ringAnnulus(glow, m, 0f, sz * 0.68f, sz * 1.02f, 18, 0f, CrolDraw.withAlpha(rgb, 0.72f), CrolDraw.withAlpha(rgb, 0f));
				pose.mulPose(Axis.XP.rotationDegrees(90f));
				ringAnnulus(glow, pose.last().pose(), 0f, sz * 0.68f, sz * 1.02f, 18, 0f, CrolDraw.withAlpha(rgb, 0.55f), CrolDraw.withAlpha(rgb, 0f));
			} else {
				// Crystals: faceted octahedron gem + soft outer glow shell
				drawOctahedron(faces, m, sz, cTop, cMid, cBot);
				drawOctahedron(glow, m, sz * 1.38f, CrolDraw.withAlpha(rgb, 0.22f), CrolDraw.withAlpha(rgb, 0.08f), CrolDraw.withAlpha(rgb, 0f));
			}
			pose.popPose();
		}
	}

	private static void renderFootprints(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Footprints fp, Vec3 camPos) {
		if (fp.steps.isEmpty()) return;
		long now = System.currentTimeMillis();
		long maxAge = (long) (fp.lifetime.get() * 1000.0);
		int rgb = fp.color.getRgb();
		float baseR = fp.size.getFloat();
		float baseA = fp.opacity.getFloat();
		String style = fp.style.get();

		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

		for (Footprints.Step s : fp.steps) {
			float frac = Math.min(1f, (now - s.timeMs) / (float) Math.max(1L, maxAge));
			if (frac >= 1f) continue;
			float alpha = baseA * (1f - frac) * (1f - frac);
			float r = baseR * (0.72f + 0.55f * frac);

			pose.pushPose();
			pose.translate(s.x - camPos.x, s.y - camPos.y, s.z - camPos.z);
			Matrix4f m = pose.last().pose();
			if (style.equalsIgnoreCase("Pads")) {
				pose.mulPose(Axis.YP.rotation(-s.yaw));
				Matrix4f mp = pose.last().pose();
				int c = CrolDraw.withAlpha(rgb, alpha * 0.72f);
				quad(faces, mp, -r * 0.38f, 0f, -r * 0.55f, c, r * 0.38f, 0f, -r * 0.55f, c, r * 0.42f, 0f, r * 0.55f, c, -r * 0.42f, 0f, r * 0.55f, c);
				ringAnnulus(glow, mp, 0.002f, r * 0.45f, r * 0.82f, 12, 0f, CrolDraw.withAlpha(rgb, alpha * 0.45f), CrolDraw.withAlpha(rgb, 0f));
			} else if (style.equalsIgnoreCase("Snowprint")) {
				ringAnnulus(glow, m, 0f, 0.01f, r * 0.75f, 10, 0f, CrolDraw.withAlpha(0xFFFFFF, alpha * 0.6f), CrolDraw.withAlpha(rgb, 0f));
			} else {
				ringAnnulus(glow, m, 0f, r * 0.68f, r, 18, 0f, CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(rgb, alpha));
				ringAnnulus(faces, m, 0.001f, r * 0.82f, r * 0.92f, 18, 0f, CrolDraw.withAlpha(rgb, alpha * 0.75f), CrolDraw.withAlpha(rgb, alpha * 0.75f));
			}
			pose.popPose();
		}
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

	private static void renderLandingImpact(PoseStack pose, MultiBufferSource.BufferSource buffers,
			LandingImpact li, Vec3 camPos) {
		if (li.waves.isEmpty()) return;
		long now = System.currentTimeMillis();
		long maxAge = (long) (li.duration.get() * 1000.0);
		float maxR = li.maxRadius.getFloat();
		int rgb = li.color.getRgb();
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		VertexConsumer faces = buffers.getBuffer(CrolRenderTypes.FACES);

		for (LandingImpact.Wave w : li.waves) {
			float f = (now - w.startMs) / (float) Math.max(1L, maxAge);
			if (f < 0f || f >= 1f) continue;
			float ease = 1f - (1f - f) * (1f - f) * (1f - f);
			float r = (0.35f + maxR * ease) * w.power;
			float alpha = (1f - f) * (1f - f);

			pose.pushPose();
			pose.translate(w.x - camPos.x, w.y - camPos.y, w.z - camPos.z);
			Matrix4f m = pose.last().pose();

			// Primary expanding shockwave annulus + secondary delayed inner ring
			ringAnnulus(glow, m, 0f, Math.max(0.05f, r - 0.52f), r, 32, f * 1.4f,
				CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(0xFFFFFF, alpha * 0.85f));
			ringAnnulus(faces, m, 0.01f, Math.max(0.05f, r - 0.14f), r, 32, 0f,
				CrolDraw.withAlpha(rgb, alpha * 0.65f), CrolDraw.withAlpha(rgb, alpha * 0.65f));
			if (f > 0.12f) {
				float r2 = r * 0.68f;
				ringAnnulus(glow, m, 0.06f, Math.max(0.05f, r2 - 0.34f), r2, 24, -f * 2f,
					CrolDraw.withAlpha(rgb, 0f), CrolDraw.withAlpha(rgb, alpha * 0.55f));
			}

			// Radial flying energy shards
			if (li.shards.isEnabled()) {
				int shardCount = 12;
				for (int i = 0; i < shardCount; i++) {
					double ang = Math.PI * 2.0 * i / shardCount + (w.startMs % 7) * 0.21;
					float dist = r * 0.82f;
					float sy = (float) Math.sin(f * Math.PI) * (0.65f + (i % 3) * 0.22f) * w.power;
					pose.pushPose();
					pose.translate((float) Math.cos(ang) * dist, sy, (float) Math.sin(ang) * dist);
					pose.mulPose(Axis.YP.rotationDegrees(f * 260f + i * 35f));
					drawOctahedron(glow, pose.last().pose(), 0.055f * (1f - f * 0.5f),
						CrolDraw.withAlpha(0xFFFFFF, alpha * 0.9f), CrolDraw.withAlpha(rgb, alpha * 0.7f), CrolDraw.withAlpha(rgb, 0f));
					pose.popPose();
				}
			}
			pose.popPose();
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

	private static void renderAurora(PoseStack pose, MultiBufferSource.BufferSource buffers,
			Aurora aurora, Minecraft mc) {
		if (mc.level == null) return;
		long dayTime = mc.level.getDayTime() % 24000L;
		if (aurora.nightOnly.isEnabled() && dayTime < 12500L && dayTime > 23500L) return;

		int cA = aurora.colorA.getRgb();
		int cB = aurora.colorB.getRgb();
		float baseH = aurora.height.getFloat();
		float spd = aurora.speed.getFloat();
		float alpha = aurora.opacity.getFloat();
		double t = System.currentTimeMillis() * 0.00045 * spd;
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		Matrix4f m = pose.last().pose();

		int segs = 28;
		for (int ribbon = 0; ribbon < 3; ribbon++) {
			float rBase = 52f + ribbon * 14f;
			float yBot = baseH + ribbon * 7f;
			float yMid = yBot + 16f;
			float yTop = yBot + 36f;
			double angleOffset = ribbon * 1.15;

			for (int i = 0; i < segs; i++) {
				float f0 = i / (float) segs;
				float f1 = (i + 1) / (float) segs;
				double a0 = angleOffset + (f0 - 0.5) * 2.4;
				double a1 = angleOffset + (f1 - 0.5) * 2.4;
				float w0 = (float) Math.sin(t * 2.2 + f0 * 7.5 + ribbon * 1.7) * 8.5f;
				float w1 = (float) Math.sin(t * 2.2 + f1 * 7.5 + ribbon * 1.7) * 8.5f;
				float edgeFade0 = (float) Math.sin(f0 * Math.PI);
				float edgeFade1 = (float) Math.sin(f1 * Math.PI);

				float x0 = (float) Math.cos(a0) * (rBase + w0);
				float z0 = (float) Math.sin(a0) * (rBase + w0);
				float x1 = (float) Math.cos(a1) * (rBase + w1);
				float z1 = (float) Math.sin(a1) * (rBase + w1);

				int mix = CrolDraw.lerpColor(0xFF000000 | cA, 0xFF000000 | cB, 0.5f + 0.5f * (float) Math.sin(t + f0 * 4.0 + ribbon)) & 0x00FFFFFF;
				int botCol0 = CrolDraw.withAlpha(cA, 0.04f * alpha * edgeFade0);
				int botCol1 = CrolDraw.withAlpha(cA, 0.04f * alpha * edgeFade1);
				int midCol0 = CrolDraw.withAlpha(mix, alpha * edgeFade0);
				int midCol1 = CrolDraw.withAlpha(mix, alpha * edgeFade1);
				int topCol = CrolDraw.withAlpha(cB, 0f);

				quad(glow, m, x0, yBot, z0, botCol0, x1, yBot, z1, botCol1, x1, yMid, z1, midCol1, x0, yMid, z0, midCol0);
				quad(glow, m, x0, yMid, z0, midCol0, x1, yMid, z1, midCol1, x1, yTop, z1, topCol, x0, yTop, z0, topCol);
			}
		}
	}

	private static void renderShootingStars(PoseStack pose, MultiBufferSource.BufferSource buffers,
			ShootingStars stars, Minecraft mc) {
		if (mc.level == null) return;
		long dayTime = mc.level.getDayTime() % 24000L;
		if (stars.nightOnly.isEnabled() && (dayTime < 12800L || dayTime > 23200L)) return;

		float rate = stars.frequency.getFloat();
		float tailLen = stars.tailLength.getFloat();
		int rgb = stars.color.getRgb();
		double now = System.currentTimeMillis() * 0.001;
		VertexConsumer glow = buffers.getBuffer(CrolRenderTypes.GLOW);
		Matrix4f m = pose.last().pose();

		for (int i = 0; i < 3; i++) {
			double period = 7.5 / Math.max(0.2, rate);
			double phase = (now + i * (period * 0.37)) % period;
			if (phase > 1.35) continue;
			float p = (float) (phase / 1.35);
			long cycle = (long) Math.floor((now + i * (period * 0.37)) / period);
			double seed = cycle * 19.31 + i * 7.77;
			double azim = Math.sin(seed) * Math.PI * 2.0;

			float sx = (float) Math.cos(azim) * 78f;
			float sz = (float) Math.sin(azim) * 78f;
			float dirX = (float) (-Math.sin(azim) * 34f);
			float dirZ = (float) (Math.cos(azim) * 34f);
			float dirY = -22f;

			float hx = sx + dirX * p;
			float hy = 62f + dirY * p;
			float hz = sz + dirZ * p;

			float lenFactor = tailLen / 40f;
			float tx = hx - dirX * lenFactor;
			float ty = hy - dirY * lenFactor;
			float tz = hz - dirZ * lenFactor;

			float fade = (float) Math.sin(p * Math.PI);
			int headCol = CrolDraw.withAlpha(0xFFFFFF, 0.96f * fade);
			int tailCol = CrolDraw.withAlpha(rgb, 0f);

			// Tapered fading tail ribbon
			quad(glow, m, hx, hy - 0.35f, hz, headCol, hx, hy + 0.35f, hz, headCol, tx, ty, tz, tailCol, tx, ty, tz, tailCol);
			// Glowing head star diamond
			pose.pushPose();
			pose.translate(hx, hy, hz);
			drawOctahedron(glow, pose.last().pose(), 0.65f, headCol, CrolDraw.withAlpha(rgb, 0.65f * fade), tailCol);
			pose.popPose();
		}
	}
}
