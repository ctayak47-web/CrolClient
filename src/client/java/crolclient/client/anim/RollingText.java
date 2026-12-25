package crolclient.client.anim;

import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Clean rewrite of rolling digit/text transition inspired by Phobia's RollingText.
 */
public final class RollingText {
	private String current = "";
	private String previous = "";
	private float progress = 1f;
	private int direction = 1;

	public void set(String next) {
		if (next == null) {
			next = "";
		}
		if (!next.equals(current)) {
			previous = current;
			direction = compareNumeric(current, next);
			current = next;
			progress = previous.isEmpty() ? 1f : 0f;
		}
	}

	public String get() {
		return current;
	}

	public float width(float size) {
		return MsdfText.width(current, size);
	}

	public void update() {
		if (progress < 1f) {
			progress = AnimUtil.approach(progress, 1f, 24f);
		}
	}

	public void draw(GuiGraphics g, float x, float y, float size, int color) {
		update();
		if (progress >= 0.99f || previous.isEmpty()) {
			MsdfText.draw(g, current, x, y, size, color);
			return;
		}
		float e = AnimUtil.easeOutCubic(progress);
		float baseAlpha = ((color >>> 24) & 0xFF) / 255f;
		float travel = size * 0.65f * direction;

		HudClipRect.push(g, x - 2f, y - 2f, Math.max(MsdfText.width(current, size), MsdfText.width(previous, size)) + 6f, size + 5f);
		MsdfText.draw(g, previous, x, y - travel * e, size, CrolDraw.withAlpha(color, baseAlpha * (1f - e)));
		MsdfText.draw(g, current, x, y + travel * (1f - e), size, CrolDraw.withAlpha(color, baseAlpha * e));
		HudClipRect.pop(g);
	}

	private static int compareNumeric(String a, String b) {
		try {
			double da = Double.parseDouble(a.replaceAll("[^0-9.-]", ""));
			double db = Double.parseDouble(b.replaceAll("[^0-9.-]", ""));
			return db >= da ? 1 : -1;
		} catch (NumberFormatException ignored) {
			return 1;
		}
	}
}
