package crolclient.client.modules.impl.cosmetics;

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
 * Wings: translucent animated cosmetic wings behind the player's back in 3rd person,
 * rendered through WorldFx.project (MobileGlues / OpenGL ES safe).
 */
public final class WingsModule extends Module {
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xC4B5FD), () -> !useTheme.get());
	public final NumberSetting span = add(new NumberSetting("Wingspan", 0.95, 0.5, 1.6, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.62, 0.2, 0.95, 0.05));
	public final BooleanSetting onlyThirdPerson = add(new BooleanSetting("Only 3rd Person", true));

	public WingsModule() {
		super("Wings", "Animated cosmetic wings on your back", Category.COSMETICS);
	}

	public static WingsModule instance() {
		return ModuleManager.get(WingsModule.class);
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null) {
			return;
		}
		if (onlyThirdPerson.get() && mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		Player p = mc.player;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double px = Easing.lerp((float) p.xo, (float) p.getX(), pt);
		double py = Easing.lerp((float) p.yo, (float) p.getY(), pt) + p.getBbHeight() * 0.68;
		double pz = Easing.lerp((float) p.zo, (float) p.getZ(), pt);

		double yaw = Math.toRadians(Easing.lerp(p.yBodyRotO, p.yBodyRot, pt));
		double backX = Math.sin(yaw) * 0.22;
		double backZ = -Math.cos(yaw) * 0.22;
		double sideX = Math.cos(yaw);
		double sideZ = Math.sin(yaw);

		double t = System.nanoTime() * 1.0e-9;
		double flapSpeed = p.onGround() ? 2.4 : 6.0;
		double flap = Math.sin(t * flapSpeed) * 0.16;
		double wSpan = span.getFloat();
		int rgb = useTheme.get() ? Theme.accentEnd() : color.getRgb();
		int col = Theme.withAlpha(rgb, opacity.getFloat());
		int edgeCol = Theme.withAlpha(Theme.mix(rgb, 0xFFFFFF, 0.35f), Math.min(1f, opacity.getFloat() * 1.15f));

		float[] root = WorldFx.project(px + backX, py, pz + backZ);
		if (root == null || root[2] > 48f) {
			return;
		}
		float thick = Math.max(1.8f, 16f / Math.max(1f, root[2]));

		for (int side = -1; side <= 1; side += 2) {
			double s = side * wSpan;
			double offBack = 0.25 + flap;
			float[] mid = WorldFx.project(
				px + backX + sideX * s * 0.55 + Math.sin(yaw) * offBack,
				py + 0.36 + flap * 0.5,
				pz + backZ + sideZ * s * 0.55 - Math.cos(yaw) * offBack
			);
			float[] tip = WorldFx.project(
				px + backX + sideX * s + Math.sin(yaw) * (offBack + 0.15),
				py + 0.10 - flap * 0.4,
				pz + backZ + sideZ * s - Math.cos(yaw) * (offBack + 0.15)
			);
			float[] low = WorldFx.project(
				px + backX + sideX * s * 0.65 + Math.sin(yaw) * (offBack + 0.08),
				py - 0.34,
				pz + backZ + sideZ * s * 0.65 - Math.cos(yaw) * (offBack + 0.08)
			);
			drawSeg(g, root, mid, thick * 1.2f, edgeCol);
			drawSeg(g, mid, tip, thick, edgeCol);
			drawSeg(g, tip, low, thick * 0.9f, col);
			drawSeg(g, low, root, thick * 0.9f, col);
			drawSeg(g, mid, low, thick * 1.6f, Theme.withAlpha(rgb, opacity.getFloat() * 0.45f));
		}
	}

	private static void drawSeg(GuiGraphics g, float[] a, float[] b, float th, int argb) {
		if (a == null || b == null || a[2] > 48f || b[2] > 48f) {
			return;
		}
		float dx = b[0] - a[0];
		float dy = b[1] - a[1];
		float len = (float) Math.hypot(dx, dy);
		if (len < 0.4f || len > 320f) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate((a[0] + b[0]) * 0.5f, (a[1] + b[1]) * 0.5f);
		g.pose().rotate((float) Math.atan2(dy, dx));
		SdfRenderer.rect(g, -len * 0.5f, -th * 0.5f, len, th, th * 0.5f, argb);
		g.pose().popMatrix();
	}
}
