package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.CombatState;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/** TargetESP: rotating ring / halo / orbit around the attacked entity (2D projected). */
public final class TargetESPModule extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Ring", "Ring", "Halo", "Orbit"));
	public final ColorSetting color = add(new ColorSetting("Color", 0x3D6E56));

	public TargetESPModule() {
		super("TargetESP", "Rotating ring and glow around your target", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public void renderWorld(GuiGraphics g, float dt) {
		LivingEntity target = CombatState.target();
		if (target == null) {
			return;
		}
		double height = target.getBoundingBox().getYsize();
		float[] p = WorldFx.project(target.getX(), target.getY() + height * 0.55, target.getZ());
		if (p == null || p[2] > 40f) {
			return;
		}
		float radius = (float) Math.min(120f, 0.78f * 46f / Math.max(0.6f, p[2]) + target.getBoundingBox().getXsize() * 16f);
		float time = (System.nanoTime() % 10_000_000_000L) / 1_000_000_000f;
		int rgb = color.getRgb();
		int accent = Theme.mix(rgb, Theme.accentEnd(), 0.35f);
		String mode = style.get();
		if (mode.equals("Halo")) {
			Draw.glow(g, p[0] - radius, p[1] - radius, radius * 2f, radius * 2f, radius, accent, 0.35f);
			Draw.ring(g, p[0], p[1], radius, 1.6f, Theme.withAlpha(accent, 0.8f));
			Draw.ring(g, p[0], p[1], radius * 0.72f, 1.2f, Theme.withAlpha(accent, 0.35f));
		} else if (mode.equals("Orbit")) {
			for (int i = 0; i < 3; i++) {
				double a = time * 1.8 + i * (Math.PI * 2.0 / 3.0);
				float ox = p[0] + (float) Math.cos(a) * radius;
				float oy = p[1] + (float) Math.sin(a) * radius * 0.55f;
				float size = 14f + 4f * (float) Math.sin(time * 4.0 + i);
				WorldFx.drawRotatedImage(g, Ids.id("textures/particles/star.png"), ox, oy, size, time * 90f + i * 40f, Theme.withAlpha(accent, 0.9f));
			}
			Draw.ring(g, p[0], p[1], radius * 0.85f, 1.2f, Theme.withAlpha(accent, 0.4f));
		} else {
			float rot = time * 70f;
			float size = radius * 2.15f;
			WorldFx.drawRotatedImage(g, Ids.id("textures/particles/circle.png"), p[0], p[1], size, rot, Theme.withAlpha(rgb, 0.55f));
			Draw.ring(g, p[0], p[1], radius, 1.4f, Theme.withAlpha(accent, 0.55f + 0.35f * (float) Math.sin(time * 3.0)));
			float pulse = Easing.easeOutCubic((float) ((Math.sin(time * 2.2) + 1.0) * 0.5));
			Draw.ring(g, p[0], p[1], radius * (0.8f + 0.25f * pulse), 0.9f, Theme.withAlpha(accent, 0.25f * (1f - pulse)));
		}
	}
}
