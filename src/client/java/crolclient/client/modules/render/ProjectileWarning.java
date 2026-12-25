package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;

public final class ProjectileWarning extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", 0xFF5C5C));
	public final NumberSetting range = add(new NumberSetting("Range", 24, 8, 48, 2));
	public final BooleanSetting arrows = add(new BooleanSetting("Arrows", true));
	public final BooleanSetting pearls = add(new BooleanSetting("Pearls", true));
	public final BooleanSetting tnt = add(new BooleanSetting("TNT", true));
	public final BooleanSetting worldRing = add(new BooleanSetting("3D Ring", true));
	public final BooleanSetting hudArrows = add(new BooleanSetting("HUD Arrows", true));

	public ProjectileWarning() {
		super("ProjWarn", "3D ring & HUD indicator for incoming arrows, pearls, TNT", Category.RENDER, false);
	}

	public static ProjectileWarning instance() {
		return ModuleManager.get(ProjectileWarning.class);
	}

	public boolean isThreat(Entity e) {
		if (e instanceof AbstractArrow a) {
			return arrows.isEnabled() && a.getDeltaMovement().lengthSqr() > 0.02;
		}
		if (e instanceof ThrownEnderpearl) return pearls.isEnabled();
		if (e instanceof PrimedTnt) return tnt.isEnabled();
		return false;
	}

	public static void renderHud(GuiGraphics g, int sw, int sh) {
		ProjectileWarning pw = instance();
		if (pw == null || !pw.enabled || !pw.hudArrows.isEnabled()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return;

		double maxR = pw.range.get();
		double maxR2 = maxR * maxR;
		float cx = sw * 0.5f;
		float cy = sh * 0.5f;
		float orbit = Math.min(sw, sh) * 0.22f;
		float yawRad = (float) Math.toRadians(mc.player.getYRot());
		int rgb = pw.color.getRgb();
		int shown = 0;

		for (Entity e : mc.level.entitiesForRendering()) {
			if (shown >= 6) break;
			if (!pw.isThreat(e)) continue;
			double d2 = e.distanceToSqr(mc.player);
			if (d2 > maxR2 || d2 < 0.25) continue;

			double dx = e.getX() - mc.player.getX();
			double dz = e.getZ() - mc.player.getZ();
			double angle = Math.atan2(dz, dx) - yawRad - Math.PI * 0.5;
			float ix = cx + (float) Math.cos(angle) * orbit;
			float iy = cy + (float) Math.sin(angle) * orbit;
			float pulse = 0.72f + 0.28f * (float) Math.sin(System.currentTimeMillis() * 0.014);

			String tag = (e instanceof PrimedTnt ? "TNT " : e instanceof ThrownEnderpearl ? "PEARL " : "ARROW ")
				+ (int) Math.sqrt(d2) + "m";
			float tw = MsdfText.width(tag, 7.6f) + 10f;
			SdfRenderer.rect(g, ix - tw * 0.5f, iy - 7f, tw, 14f, 4f, CrolDraw.withAlpha(0x160A0A, 0.82f * pulse));
			SdfRenderer.outline(g, ix - tw * 0.5f, iy - 7f, tw, 14f, 4f, CrolDraw.withAlpha(rgb, 0.90f * pulse));
			MsdfText.drawBold(g, tag, ix - (tw - 10f) * 0.5f, iy - 3.8f, 7.6f, CrolDraw.withAlpha(rgb, 0.98f));
			shown++;
		}
	}
}
