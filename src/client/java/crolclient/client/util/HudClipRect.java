package crolclient.client.util;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Small helper around GuiGraphics scissor stack. Idea adapted from the reference dump's
 * HudClipRect: a compact record that clips HUD rows (Scrolling lists, chat lines, lyrics)
 * without leaking the scissor state.
 */
public record HudClipRect(float x, float y, float width, float height) {
	public boolean contains(float px, float py) {
		return px >= x && py >= y && px <= x + width && py <= y + height;
	}

	public HudClipRect inset(float by) {
		return new HudClipRect(x + by, y + by, Math.max(0f, width - by * 2f), Math.max(0f, height - by * 2f));
	}

	/** Clip rendering to this rectangle for the duration of the callback. */
	public void clip(GuiGraphics graphics, Runnable body) {
		if (graphics == null || body == null || width <= 0f || height <= 0f) {
			return;
		}
		int x0 = (int) Math.floor(x);
		int y0 = (int) Math.floor(y);
		int x1 = (int) Math.ceil(x + width);
		int y1 = (int) Math.ceil(y + height);
		graphics.enableScissor(x0, y0, x1, y1);
		try {
			body.run();
		} finally {
			graphics.disableScissor();
		}
	}
}
