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
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/**
 * HitParticles: uses all bundled textures from assets/crolclient/textures/particles/
 * (firefly, firefly_alt, star, hitbubble, circle, heart, snowflake, drop, dollar)
 * plus optional HeadParticle (flying head of the victim).
 */
public final class HitParticlesModule extends Module {
	public final ModeSetting particle = add(new ModeSetting("Particle", "Mixed", "Mixed", "Star", "Firefly", "Bubble", "Circle", "Heart", "Snowflake", "Drop", "Dollar"));
	public final BooleanSetting useThemeColor = add(new BooleanSetting("Theme Color", true));
	public final BooleanSetting headParticle = add(new BooleanSetting("HeadParticle", false));
	public final NumberSetting count = add(new NumberSetting("Count", 10.0, 2.0, 24.0, 1.0));
	public final NumberSetting size = add(new NumberSetting("Size", 0.36, 0.15, 0.80, 0.05));
	public final NumberSetting speed = add(new NumberSetting("Speed", 1.25, 0.4, 2.5, 0.05));

	private static final Random RNG = new Random();
	private static final Identifier[] MIX_TEXTURES = {
		Ids.id("textures/particles/star.png"),
		Ids.id("textures/particles/firefly.png"),
		Ids.id("textures/particles/firefly_alt.png"),
		Ids.id("textures/particles/circle.png"),
		Ids.id("textures/particles/heart.png"),
		Ids.id("textures/particles/hitbubble.png")
	};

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
		super("HitParticles", "Asset particles and optional flying heads on hit", Category.RENDER);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	@Override
	protected void onDisable() {
		heads.clear();
	}

	public static Identifier textureFor(String mode) {
		return switch (mode) {
			case "Firefly" -> Ids.id("textures/particles/firefly.png");
			case "Bubble" -> Ids.id("textures/particles/hitbubble.png");
			case "Circle" -> Ids.id("textures/particles/circle.png");
			case "Heart" -> Ids.id("textures/particles/heart.png");
			case "Snowflake" -> Ids.id("textures/particles/snowflake.png");
			case "Drop" -> Ids.id("textures/particles/drop.png");
			case "Dollar" -> Ids.id("textures/particles/dollar.png");
			default -> Ids.id("textures/particles/star.png");
		};
	}

	public int colorFor(String mode) {
		if (useThemeColor.get()) {
			return Theme.accentEnd();
		}
		return switch (mode) {
			case "Firefly" -> 0xB6F29A;
			case "Heart" -> 0xF28A9A;
			case "Snowflake" -> 0xCFF1FF;
			case "Drop" -> 0x7CC8FF;
			case "Dollar" -> 0x9CE0A0;
			case "Circle" -> 0x5FD3A2;
			default -> Theme.accentEnd();
		};
	}

	public void onHit(LivingEntity target) {
		if (!enabled || target == null) {
			return;
		}
		double x = target.getX();
		double y = target.getY() + target.getBoundingBox().getYsize() * 0.6;
		double z = target.getZ();
		burstAt(x, y, z);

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
					if (heads.size() > 16) {
						heads.remove(0);
					}
				}
			} catch (Throwable ignored) {
			}
		}
	}

	public void burstAt(double x, double y, double z) {
		String mode = particle.get();
		int total = count.getInt();
		float sz = size.getFloat();
		double sp = speed.getFloat();

		if (mode.equals("Mixed")) {
			int perTex = Math.max(1, total / 3);
			for (int i = 0; i < 3; i++) {
				Identifier tex = MIX_TEXTURES[RNG.nextInt(MIX_TEXTURES.length)];
				int rgb = i == 0 ? Theme.accentEnd() : (i == 1 ? Theme.accentStart() : 0xFFFFFF);
				WorldFx.burst(x, y, z, perTex, tex, sz, sp, useThemeColor.get() ? rgb : Theme.accentEnd());
			}
			return;
		}

		Identifier tex = textureFor(mode);
		int rgb = colorFor(mode);
		WorldFx.burst(x, y, z, total, tex, sz, sp, rgb);
		if (mode.equals("Firefly")) {
			WorldFx.burst(x, y, z, Math.max(2, total / 3), Ids.id("textures/particles/firefly_alt.png"), sz * 0.85f, sp * 0.75, 0xE8F2A0);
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
			float sz = Math.min(64f, 0.55f * 62f / Math.max(0.6f, p[2]) + 6f);
			Draw.head(g, hp.skin, p[0] - sz * 0.5f, p[1] - sz * 0.5f, sz, sz * 0.22f, Theme.withAlpha(0xFFFFFF, k));
		}
	}
}
