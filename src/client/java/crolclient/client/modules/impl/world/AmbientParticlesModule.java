package crolclient.client.modules.impl.world;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Ids;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * AmbientParticles: lightweight floating world particles (Snow, Fireflies, Stars, Dust)
 * rendered around the player via WorldFx.project using bundled textures (MobileGlues-safe).
 */
public final class AmbientParticlesModule extends Module {
	private static final int MAX = 80;

	public final ModeSetting style = add(new ModeSetting("Style", "Fireflies", "Fireflies", "Snow", "Stars", "Dust"));
	public final NumberSetting density = add(new NumberSetting("Density", 36.0, 10.0, 80.0, 2.0));
	public final NumberSetting range = add(new NumberSetting("Range", 12.0, 6.0, 24.0, 1.0));
	public final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.4, 2.0, 0.1));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.2, 2.5, 0.1));
	public final BooleanSetting useTheme = add(new BooleanSetting("Theme Color", true));

	private final float[] rx = new float[MAX];
	private final float[] ry = new float[MAX];
	private final float[] rz = new float[MAX];
	private final float[] phase = new float[MAX];
	private final float[] scale = new float[MAX];
	private final Random rng = new Random();
	private boolean seeded;

	private static final Identifier TEX_FIREFLY = Ids.id("textures/particles/firefly.png");
	private static final Identifier TEX_SNOW = Ids.id("textures/particles/snowflake.png");
	private static final Identifier TEX_STAR = Ids.id("textures/particles/star.png");
	private static final Identifier TEX_DUST = Ids.id("textures/particles/circle.png");

	public AmbientParticlesModule() {
		super("AmbientParticles", "Floating ambient particles around you", Category.WORLD);
	}

	public static AmbientParticlesModule instance() {
		return ModuleManager.get(AmbientParticlesModule.class);
	}

	private void seed(float r) {
		for (int i = 0; i < MAX; i++) {
			rx[i] = (rng.nextFloat() - 0.5f) * r * 2f;
			ry[i] = (rng.nextFloat() - 0.25f) * r * 0.9f;
			rz[i] = (rng.nextFloat() - 0.5f) * r * 2f;
			phase[i] = rng.nextFloat() * 6.28318f;
			scale[i] = 0.65f + rng.nextFloat() * 0.7f;
		}
		seeded = true;
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null) {
			return;
		}
		float r = range.getFloat();
		if (!seeded) {
			seed(r);
		}
		int n = Math.max(10, Math.min(MAX, density.getInt()));
		float sp = speed.getFloat();
		float szMul = size.getFloat();
		String st = style.get();
		boolean snow = st.equals("Snow");
		Identifier tex = switch (st) {
			case "Snow" -> TEX_SNOW;
			case "Stars" -> TEX_STAR;
			case "Dust" -> TEX_DUST;
			default -> TEX_FIREFLY;
		};
		int defaultRgb = switch (st) {
			case "Snow" -> 0xE8F4FF;
			case "Stars" -> 0xFFE58F;
			case "Dust" -> 0xD8D4CC;
			default -> 0x86EFAC;
		};
		int rgb = useTheme.get() ? Theme.accentEnd() : defaultRgb;
		double px = mc.player.getX();
		double py = mc.player.getY() + 1.0;
		double pz = mc.player.getZ();
		float time = (float) (System.nanoTime() * 1.0e-9);

		for (int i = 0; i < n; i++) {
			if (snow) {
				ry[i] -= dt * 1.1f * sp * scale[i];
				rx[i] += (float) Math.sin(time * 0.8 + phase[i]) * dt * 0.35f;
				if (ry[i] < -2.5f) {
					ry[i] = r * 0.65f;
					rx[i] = (rng.nextFloat() - 0.5f) * r * 2f;
					rz[i] = (rng.nextFloat() - 0.5f) * r * 2f;
				}
			} else {
				ry[i] += (float) Math.sin(time * 1.1 * sp + phase[i]) * dt * 0.28f;
				rx[i] += (float) Math.cos(time * 0.7 * sp + phase[i]) * dt * 0.24f;
				rz[i] += (float) Math.sin(time * 0.6 * sp + phase[i] * 1.7f) * dt * 0.24f;
				if (Math.abs(rx[i]) > r) rx[i] = -Math.signum(rx[i]) * r * 0.85f;
				if (Math.abs(rz[i]) > r) rz[i] = -Math.signum(rz[i]) * r * 0.85f;
				if (ry[i] > r * 0.7f || ry[i] < -2.0f) ry[i] = (rng.nextFloat() - 0.1f) * r * 0.5f;
			}
			float[] pr = WorldFx.project(px + rx[i], py + ry[i], pz + rz[i]);
			if (pr == null || pr[2] > r * 1.6f) {
				continue;
			}
			float distFade = 1f - Math.min(1f, pr[2] / (r * 1.6f));
			float twinkle = 0.55f + 0.45f * (float) Math.sin(time * 2.4 + phase[i] * 2.0);
			float pxSize = Math.max(3f, Math.min(24f, 44f * szMul * scale[i] / Math.max(1f, pr[2])));
			Draw.image(g, tex, pr[0] - pxSize * 0.5f, pr[1] - pxSize * 0.5f, pxSize, pxSize, 0f, Theme.withAlpha(rgb, distFade * twinkle * 0.85f));
		}
	}
}
