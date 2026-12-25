package crolclient.client.util;

import crolclient.client.render.font.Text;
import crolclient.client.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;

/**
 * RollingText: digits
 * roll vertically when a numeric value changes. Used by FPS, Ping, Coords, CPS in the HUD.
 */
public final class RollingText {
	private String current = "";
	private String previous = "";
	private float progress = 1f;
	private float duration = 0.22f;
	private float digitHeight;

	public void set(String value) {
		String v = value == null ? "" : value;
		if (v.equals(current)) {
			return;
		}
		previous = current;
		current = v;
		progress = 0f;
	}

	public void snap(String value) {
		current = value == null ? "" : value;
		previous = current;
		progress = 1f;
	}

	public String current() {
		return current;
	}

	public void update(float dt) {
		if (progress < 1f) {
			progress = Easing.clamp01(progress + (dt * Theme.animSpeed) / Math.max(0.01f, duration));
		}
	}

	public float width(float size) {
		float a = Text.width(current, size);
		float b = Text.width(previous, size);
		return Math.max(a, b);
	}

	/** Draw at (x, cy) vertically centered. */
	public void draw(GuiGraphics g, float x, float cy, float size, int color) {
		if (progress >= 1f || previous.isEmpty() || previous.length() != current.length()) {
			Text.draw(g, current, x, cy - 0.45f * size, size, color);
			return;
		}
		float e = Easing.easeOutCubic(progress);
		float off = (1f - e) * size;
		float top = cy - 0.45f * size;
		// clip strip so digits roll inside their own cell
		HudClipRect clip = new HudClipRect(x - 1f, cy - 0.62f * size, Math.max(Text.width(current, size), Text.width(previous, size)) + 2f, 1.24f * size);
		clip.clip(g, () -> {
			Text.draw(g, previous, x, top - off, size, Theme.alpha(color, 1f - e));
			Text.draw(g, current, x, top + off, size, Theme.alpha(color, e));
		});
	}
}
