package crolclient.client.modules.impl.cosmetics;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/**
 * CustomCape: renders any of the 17 bundled custom cape textures behind the player's back
 * in 3rd person via WorldFx.project (MobileGlues / OpenGL ES safe).
 */
public final class CustomCapeModule extends Module {
	public final ModeSetting cape = add(new ModeSetting(
		"Cape", "rainbow",
		"default", "black", "blue", "crimson", "cyan", "green", "ice", "lavender",
		"orange", "pink", "purple", "rainbow", "red", "turquoise", "void", "white", "yellow"
	));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 1.8, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.94, 0.3, 1.0, 0.05));
	public final BooleanSetting onlyThirdPerson = add(new BooleanSetting("Only 3rd Person", true));

	private static final Map<String, Identifier> TEX_CACHE = new HashMap<>();

	public CustomCapeModule() {
		super("CustomCape", "17 custom capes behind your player", Category.COSMETICS);
	}

	public static CustomCapeModule instance() {
		return ModuleManager.get(CustomCapeModule.class);
	}

	private static Identifier tex(String name) {
		return TEX_CACHE.computeIfAbsent(name, n -> Ids.id("textures/customcape/" + n + ".png"));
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
		double yaw = Math.toRadians(Easing.lerp(p.yBodyRotO, p.yBodyRot, pt));

		double speed = Math.hypot(p.getDeltaMovement().x, p.getDeltaMovement().z);
		double sway = 0.24 + Math.min(0.45, speed * 2.2) + Math.sin(System.nanoTime() * 1.0e-9 * 2.5) * 0.05;
		double cx = px + Math.sin(yaw) * sway;
		double cy = py + p.getBbHeight() * (p.isCrouching() ? 0.42 : 0.48);
		double cz = pz - Math.cos(yaw) * sway;

		float[] pr = WorldFx.project(cx, cy, cz);
		if (pr == null || pr[2] > 48f) {
			return;
		}
		float h = Math.max(18f, Math.min(180f, (265f * scale.getFloat()) / Math.max(1f, pr[2])));
		float w = h * 0.625f;
		float tilt = (float) Math.sin(System.nanoTime() * 1.0e-9 * 2.2) * (2.5f + (float) speed * 16f);

		g.pose().pushMatrix();
		g.pose().translate(pr[0], pr[1]);
		g.pose().rotate((float) Math.toRadians(tilt));
		Draw.image(g, tex(cape.get()), -w * 0.5f, -h * 0.5f, w, h, 2f, Theme.withAlpha(0xFFFFFF, opacity.getFloat()));
		g.pose().popMatrix();
	}
}
