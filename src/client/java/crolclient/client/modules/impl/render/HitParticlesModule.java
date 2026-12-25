package crolclient.client.modules.impl.render;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/**
 * HitParticles: Firefly / Star / Bubble / Heart / Snowflake / Drop / Dollar textures from
 * assets/crolclient/textures/particles + HeadParticle (flying head of the victim).
 */
public final class HitParticlesModule extends Module {
	public final ModeSetting particle = add(new ModeSetting("Particle", "Star", "Firefly", "Star", "Bubble", "Heart", "Snowflake", "Drop", "Dollar"));
	public final BooleanSetting headParticle = add(new BooleanSetting("HeadParticle", true));
	public final NumberSetting count = add(new NumberSetting("Count", 8.0, 2.0, 24.0, 1.0));

	private static final class HeadParticle {
		double x;
		double y;
		double z;
		double vy;
		float life;
		float maxLife;
		Identifier skin;
	}

	private final List<HeadParticle> heads = new ArrayList<>();

	public HitParticlesModule() {
		super("HitParticles", "Particles and flying heads on hit", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	@Override
	protected void onDisable() {
		heads.clear();
	}

	public void onHit(LivingEntity target) {
		if (!enabled || target == null) {
			return;
		}
		double x = target.getX();
		double y = target.getY() + target.getBoundingBox().getYsize() * 0.6;
		double z = target.getZ();
		String mode = particle.get();
		Identifier tex = switch (mode) {
			case "Firefly" -> Ids.id("textures/particles/firefly.png");
			case "Bubble" -> Ids.id("textures/particles/hitbubble.png");
			case "Heart" -> Ids.id("textures/particles/heart.png");
			case "Snowflake" -> Ids.id("textures/particles/snowflake.png");
			case "Drop" -> Ids.id("textures/particles/drop.png");
			case "Dollar" -> Ids.id("textures/particles/dollar.png");
			default -> Ids.id("textures/particles/star.png");
		};
		int rgb = mode.equals("Firefly") ? 0xB6F29A : (mode.equals("Heart") ? 0xF28A9A : (mode.equals("Snowflake") ? 0xCFF1FF : (mode.equals("Dollar") ? 0x9CE0A0 : Theme.accentEnd())));
		WorldFx.burst(x, y, z, count.getInt(), tex, 0.34f, 1.2, rgb);
		if (particle.get().equals("Firefly")) {
			WorldFx.burst(x, y, z, Math.max(2, count.getInt() / 3), Ids.id("textures/particles/firefly_alt.png"), 0.28f, 0.9, 0xE8F2A0);
		}
		if (headParticle.get()) {
			try {
				Identifier skin = null;
				if (target instanceof net.minecraft.client.player.AbstractClientPlayer pl) {
					skin = pl.getSkin().body().texturePath();
				}
				if (skin != null) {
					HeadParticle hp = new HeadParticle();
					hp.x = x;
					hp.y = target.getY() + target.getBoundingBox().getYsize();
					hp.z = z;
					hp.vy = 1.6;
					hp.life = 0.95f;
					hp.maxLife = 0.95f;
					hp.skin = skin;
					heads.add(hp);
					if (heads.size() > 24) {
						heads.remove(0);
					}
				}
			} catch (Throwable ignored) {
			}
		}
	}

	public void renderWorld(GuiGraphics g, float dt) {
		if (heads.isEmpty()) {
			return;
		}
		for (Iterator<HeadParticle> it = heads.iterator(); it.hasNext(); ) {
			HeadParticle hp = it.next();
			hp.life -= dt;
			if (hp.life <= 0f) {
				it.remove();
				continue;
			}
			hp.y += hp.vy * dt;
			hp.vy -= 3.2 * dt;
			float[] p = WorldFx.project(hp.x, hp.y, hp.z);
			if (p == null || p[2] > 40f) {
				continue;
			}
			float k = Easing.clamp01(hp.life / hp.maxLife);
			float size = Math.min(64f, 0.55f * 62f / Math.max(0.6f, p[2]) + 6f);
			Draw.head(g, hp.skin, p[0] - size * 0.5f, p[1] - size * 0.5f, size, size * 0.22f, Theme.withAlpha(0xFFFFFF, k));
		}
	}
}
