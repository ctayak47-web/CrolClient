package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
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
 * Aura: cosmetic orbiting ring / halo / helix dots around the player in 3rd person,
 * rendered through WorldFx.project (MobileGlues / OpenGL ES safe).
 */
public final class AuraModule extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Ring", "Ring", "Halo", "Helix"));
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));
	public final ColorSetting color = add(new ColorSetting("Color", 0xA78BFA), () -> !useTheme.get());
	public final NumberSetting radius = add(new NumberSetting("Radius", 0.72, 0.4, 1.5, 0.04));
	public final NumberSetting count = add(new NumberSetting("Points", 10.0, 4.0, 24.0, 1.0));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.2, 0.2, 3.5, 0.1));
	public final BooleanSetting onlyThirdPerson = add(new BooleanSetting("Only 3rd Person", true));

	private static final Identifier GLOW_TEX = Ids.id("textures/particles/firefly.png");

	public AuraModule() {
		super("Aura", "Cosmetic orbiting ring around your player", Category.COSMETICS);
	}

	public static AuraModule instance() {
		return ModuleManager.get(AuraModule.class);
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
		double py = Easing.lerp((float) p.yo, (float) p.getY(), pt);
		double pz = Easing.lerp((float) p.zo, (float) p.getZ(), pt);
		double r = radius.getFloat();
		int n = Math.max(4, Math.min(24, count.getInt()));
		double t = System.nanoTime() * 1.0e-9 * speed.getFloat();
		int rgb = useTheme.get() ? Theme.accentEnd() : color.getRgb();
		String st = style.get();

		for (int i = 0; i < n; i++) {
			double frac = i / (double) n;
			double angle = frac * Math.PI * 2.0 + t;
			double wy;
			double cr = r;
			if (st.equals("Halo")) {
				wy = py + p.getBbHeight() + 0.18 + Math.sin(t * 2.0 + frac * Math.PI * 2.0) * 0.04;
				cr = r * 0.65;
			} else if (st.equals("Helix")) {
				wy = py + 0.15 + ((frac + t * 0.25) % 1.0) * (p.getBbHeight() + 0.15);
				angle = frac * Math.PI * 4.0 + t * 1.6;
			} else {
				wy = py + 0.25 + Math.sin(t * 1.5 + frac * Math.PI * 2.0) * 0.08;
			}
			float[] pr = WorldFx.project(px + Math.cos(angle) * cr, wy, pz + Math.sin(angle) * cr);
			if (pr == null || pr[2] > 48f) {
				continue;
			}
			float sz = Math.max(6f, Math.min(28f, 34f / Math.max(1f, pr[2])));
			int col = Theme.withAlpha(Theme.mix(rgb, 0xFFFFFF, 0.2f * (float) frac), 0.72f);
			Draw.image(g, GLOW_TEX, pr[0] - sz * 0.5f, pr[1] - sz * 0.5f, sz, sz, 0f, col);
			SdfRenderer.circle(g, pr[0], pr[1], Math.max(1.1f, sz * 0.14f), Theme.withAlpha(0xFFFFFF, 0.75f));
		}
	}
}
