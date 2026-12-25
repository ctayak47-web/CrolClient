package crolclient.client.render.font;

import crolclient.client.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2f;

public final class MsdfText {
	private MsdfText() {
	}

	public static MsdfFont activeFont(String text) {
		MsdfFont selected = MsdfFonts.byFamily(ThemeManager.fontFamily());
		if (selected == MsdfFonts.POPPINS && text != null && MsdfFonts.hasCyrillic(text)) {
			return MsdfFonts.SF_REGULAR;
		}
		return selected;
	}

	public static void draw(GuiGraphics graphics, String text, float x, float y, float size, int color) {
		if (text == null || text.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		drawWith(graphics, activeFont(text), text, x, y, size, color);
	}

	public static void drawBold(GuiGraphics graphics, String text, float x, float y, float size, int color) {
		if (text == null || text.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		drawWith(graphics, MsdfFonts.SF_MEDIUM, text, x, y, size, color);
	}

	public static void drawCentered(GuiGraphics graphics, String text, float cx, float y, float size, int color) {
		if (text == null || text.isEmpty()) {
			return;
		}
		float w = width(text, size);
		draw(graphics, text, cx - w * 0.5f, y, size, color);
	}

	public static void drawBoldCentered(GuiGraphics graphics, String text, float cx, float y, float size, int color) {
		if (text == null || text.isEmpty()) {
			return;
		}
		float w = MsdfFonts.SF_MEDIUM.width(text, size);
		drawBold(graphics, text, cx - w * 0.5f, y, size, color);
	}

	public static void icon(GuiGraphics graphics, String icon, float x, float y, float size, int color) {
		if (icon == null || icon.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		float scale = (float) Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale());
		float k = 7f / 6f;
		float left = -1f / 12f;
		float top = MsdfFont.BASELINE - 0.8833333f;
		float cx = x + (left + k / 2f) * size;
		float cy = y + (top + k / 2f) * size;
		float box = Math.max(1f, Math.round(k * size * scale));
		float bx = Math.round(cx * scale - box / 2f);
		float by = Math.round(cy * scale - box / 2f);
		float s = box / scale / k;
		drawWith(graphics, MsdfFonts.ICONS, icon, bx / scale - left * s, by / scale - top * s, s, color);
	}

	public static void logo(GuiGraphics graphics, float x, float y, float size, int color) {
		drawWith(graphics, MsdfFonts.LOGO, "\uE000", x, y, size, color);
	}

	public static void drawWith(GuiGraphics graphics, MsdfFont font, String text, float x, float y, float size, int color) {
		if (text == null || text.isEmpty() || (color >>> 24) == 0) {
			return;
		}
		graphics.guiRenderState.submitGuiElement(
			MsdfTextRenderState.of(new Matrix3x2f(graphics.pose()), font, text, x, y, size, color, graphics.scissorStack.peek())
		);
	}

	public static float width(String text, float size) {
		if (text == null || text.isEmpty()) {
			return 0f;
		}
		return activeFont(text).width(text, size);
	}

	public static float widthBold(String text, float size) {
		if (text == null || text.isEmpty()) {
			return 0f;
		}
		return MsdfFonts.SF_MEDIUM.width(text, size);
	}
}
