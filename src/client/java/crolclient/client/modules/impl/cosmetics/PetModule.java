package crolclient.client.modules.impl.cosmetics;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/**
 * Pet: floating glowing companion orb/fairy that smoothly follows beside your shoulder
 * in 3rd person via WorldFx.project (MobileGlues-safe).
 */
public final class PetModule extends Module {
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0x38BDF8), () -> !useTheme.get());
	public final NumberSetting distance = add(new NumberSetting("Distance", 0.85, 0.45, 1.8, 0.05));
	public final BooleanSetting onlyThirdPerson = add(new BooleanSetting("Only 3rd Person", true));

	private static final Identifier GLOW = Ids.id("textures/particles/firefly.png");
	private double px, py, pz;
	private boolean init;

	public PetModule() {
		super("Pet", "Floating companion orb beside your shoulder", Category.COSMETICS);
	}

	public static PetModule instance() {
		return ModuleManager.get(PetModule.class);
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null) {
			init = false;
			return;
		}
		if (onlyThirdPerson.get() && mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		Player p = mc.player;
		double yaw = Math.toRadians(p.getYRot());
		double d = distance.getFloat();
		double bob = Math.sin(System.nanoTime() * 1.0e-9 * 2.8) * 0.14;
		double tx = p.getX() - Math.cos(yaw) * d + Math.sin(yaw) * 0.35;
		double ty = p.getY() + p.getBbHeight() * 0.92 + bob;
		double tz = p.getZ() - Math.sin(yaw) * d - Math.cos(yaw) * 0.35;

		if (!init) {
			px = tx;
			py = ty;
			pz = tz;
			init = true;
		}
		double k = Math.min(1.0, dt * 6.5);
		px = Easing.lerp((float) px, (float) tx, (float) k);
		py = Easing.lerp((float) py, (float) ty, (float) k);
		pz = Easing.lerp((float) pz, (float) tz, (float) k);

		float[] pr = WorldFx.project(px, py, pz);
		if (pr == null || pr[2] > 48f) {
			return;
		}
		int rgb = useTheme.get() ? Theme.accentEnd() : color.getRgb();
		float sz = Math.max(10f, Math.min(36f, 52f / Math.max(1f, pr[2])));
		Draw.image(g, GLOW, pr[0] - sz * 0.5f, pr[1] - sz * 0.5f, sz, sz, 0f, Theme.withAlpha(rgb, 0.85f));
		SdfRenderer.circle(g, pr[0], pr[1], Math.max(2.0f, sz * 0.18f), Theme.withAlpha(0xFFFFFF, 0.95f));
	}
}
