package crolclient.client.anim;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Clean scissor clipping helper inspired by Phobia's HudClipRect.
 */
public final class HudClipRect {
	private HudClipRect() {
	}

	public static void push(GuiGraphics g, float x, float y, float w, float h) {
		g.enableScissor(Math.round(x), Math.round(y), Math.round(x + Math.max(0f, w)), Math.round(y + Math.max(0f, h)));
	}

	public static void pop(GuiGraphics g) {
		g.disableScissor();
	}
}
