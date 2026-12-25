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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * BlockOutline: clean projected wireframe around the targeted block using WorldFx.project
 * (MobileGlues / OpenGL ES safe — no custom 3D line shaders).
 */
public final class BlockOutlineModule extends Module {
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0x60A5FA), () -> !useTheme.get());
	public final NumberSetting width = add(new NumberSetting("Width", 1.8, 0.8, 4.0, 0.2));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.85, 0.2, 1.0, 0.05));
	public final BooleanSetting pulse = add(new BooleanSetting("Pulse", true));

	private static final int[][] EDGES = {
		{0, 1}, {1, 2}, {2, 3}, {3, 0},
		{4, 5}, {5, 6}, {6, 7}, {7, 4},
		{0, 4}, {1, 5}, {2, 6}, {3, 7}
	};

	private final float[][] corners = new float[8][];

	public BlockOutlineModule() {
		super("BlockOutline", "Clean wireframe around the targeted block", Category.RENDER);
	}

	public static BlockOutlineModule instance() {
		return ModuleManager.get(BlockOutlineModule.class);
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null) {
			return;
		}
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos bp = hit.getBlockPos();
		double pad = 0.004;
		double x0 = bp.getX() - pad;
		double y0 = bp.getY() - pad;
		double z0 = bp.getZ() - pad;
		double x1 = bp.getX() + 1.0 + pad;
		double y1 = bp.getY() + 1.0 + pad;
		double z1 = bp.getZ() + 1.0 + pad;

		corners[0] = WorldFx.project(x0, y0, z0);
		corners[1] = WorldFx.project(x1, y0, z0);
		corners[2] = WorldFx.project(x1, y0, z1);
		corners[3] = WorldFx.project(x0, y0, z1);
		corners[4] = WorldFx.project(x0, y1, z0);
		corners[5] = WorldFx.project(x1, y1, z0);
		corners[6] = WorldFx.project(x1, y1, z1);
		corners[7] = WorldFx.project(x0, y1, z1);

		float alpha = opacity.getFloat();
		if (pulse.get()) {
			alpha *= 0.72f + 0.28f * (float) Math.sin(System.nanoTime() * 1.0e-9 * 3.4);
		}
		int rgb = useTheme.get() ? Theme.accentEnd() : color.getRgb();
		int col = Theme.withAlpha(rgb, alpha);
		float th = width.getFloat();

		for (int[] e : EDGES) {
			float[] a = corners[e[0]];
			float[] b = corners[e[1]];
			if (a == null || b == null || a[2] > 64f || b[2] > 64f) {
				continue;
			}
			float dx = b[0] - a[0];
			float dy = b[1] - a[1];
			float len = (float) Math.hypot(dx, dy);
			if (len < 0.4f || len > 900f) {
				continue;
			}
			float cx = (a[0] + b[0]) * 0.5f;
			float cy = (a[1] + b[1]) * 0.5f;
			float angle = (float) Math.atan2(dy, dx);
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(angle);
			SdfRenderer.rect(g, -len * 0.5f, -th * 0.5f, len, th, th * 0.5f, col);
			g.pose().popMatrix();
		}
	}
}
