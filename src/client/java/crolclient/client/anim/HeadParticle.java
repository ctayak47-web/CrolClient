package crolclient.client.anim;

import crolclient.client.render.CrolDraw;
import crolclient.client.render.sdf.SdfRenderer;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Clean rewrite of 2D UI particle burst inspired by Phobia's HeadParticle.
 */
public final class HeadParticle {
	private float x, y;
	private final float vx, vy;
	private float age;
	private final float lifetime;
	private final float size;
	private final int rgb;

	public HeadParticle(float x, float y, float vx, float vy, float lifetime, float size, int rgb) {
		this.x = x;
		this.y = y;
		this.vx = vx;
		this.vy = vy;
		this.lifetime = Math.max(0.1f, lifetime);
		this.size = size;
		this.rgb = rgb;
	}

	public boolean updateAndDraw(GuiGraphics g, float dt) {
		age += dt;
		if (age >= lifetime) {
			return false;
		}
		x += vx * dt;
		y += vy * dt;
		float life = 1f - age / lifetime;
		float s = size * (0.4f + 0.6f * life);
		SdfRenderer.rect(g, x - s * 0.5f, y - s * 0.5f, s, s, s * 0.5f, CrolDraw.withAlpha(rgb, life * 0.85f));
		return true;
	}
}
