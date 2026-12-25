package crolclient.client.render.font;

import crolclient.client.render.ttf.TtfFont;
import crolclient.client.render.ttf.TtfFonts;
import crolclient.client.render.ttf.TtfTextRenderState;
import crolclient.client.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2f;

/**
 * Single text facade for all CrolClient UI/HUD/screens. Vanilla Font is never used.
 * Font Family: Poppins MSDF (latin, with SF fallback for Cyrillic), SF Pro or Inter (pure-Java TTF).
 */
public final class Text {
	private Text() {
	}

	private static float guiScale() {
		try {
			return Math.max(1f, (float) Minecraft.getInstance().getWindow().getGuiScale());
		} catch (Throwable ignored) {
			return 2f;
		}
	}

	private static boolean asciiOnly(String s) {
		for (int i = 0; i < s.length(); i++) {
			if (s.charAt(i) > 126) {
				return false;
			}
		}
		return true;
	}

	private static TtfFont ttfFor(boolean bold, String text) {
		return switch (Theme.fontFamily) {
			case SF_PRO -> bold ? TtfFonts.sfSemibold() : TtfFonts.sfRegular();
			case INTER -> bold ? TtfFonts.interSemibold() : TtfFonts.interRegular();
			default -> bold ? TtfFonts.sfSemibold() : TtfFonts.sfRegular();
		};
	}

	public static float width(String text, float size) {
		if (text == null || text.isEmpty()) {
			return 0f;
		}
		if (Theme.fontFamily == Theme.FontFamily.POPPINS && asciiOnly(text)) {
			return MsdfText.width(text, size);
		}
		try {
			return ttfFor(false, text).width(text, size, guiScale());
		} catch (Throwable ignored) {
			return MsdfText.width(text, size);
		}
	}

	public static float height(float size) {
		return size * 0.95f;
	}

	/** Draw text. y is the top of the text line. */
	public static void draw(GuiGraphics g, String text, float x, float y, float size, int color) {
		draw(g, text, x, y, size, color, false);
	}

	public static void drawBold(GuiGraphics g, String text, float x, float y, float size, int color) {
		draw(g, text, x, y, size, color, true);
	}

	public static void draw(GuiGraphics g, String text, float x, float y, float size, int color, boolean bold) {
		if (text == null || text.isEmpty() || g == null || color >>> 24 == 0) {
			return;
		}
		if (Theme.fontFamily == Theme.FontFamily.POPPINS && asciiOnly(text) && !bold) {
			MsdfText.draw(g, text, x, y, size, color);
			return;
		}
		try {
			TtfFont font = ttfFor(bold, text);
			g.guiRenderState.submitGuiElement(TtfTextRenderState.of(new Matrix3x2f(g.pose()), font, text, x, y, size, color, guiScale(), g.scissorStack.peek()));
		} catch (Throwable ignored) {
			MsdfText.draw(g, text, x, y, size, color);
		}
	}

	/** Draw text centered horizontally around cx and vertically around cy. */
	public static void drawCentered(GuiGraphics g, String text, float cx, float cy, float size, int color) {
		drawCentered(g, text, cx, cy, size, color, false);
	}

	public static void drawCenteredBold(GuiGraphics g, String text, float cx, float cy, float size, int color) {
		drawCentered(g, text, cx, cy, size, color, true);
	}

	public static void drawCentered(GuiGraphics g, String text, float cx, float cy, float size, int color, boolean bold) {
		if (text == null || text.isEmpty()) {
			return;
		}
		float w = width(text, size);
		draw(g, text, cx - w * 0.5f, cy - 0.45f * size, size, color, bold);
	}

	/** Right aligned text ending at rightX, vertically centered on cy. */
	public static void drawRight(GuiGraphics g, String text, float rightX, float cy, float size, int color) {
		if (text == null || text.isEmpty()) {
			return;
		}
		float w = width(text, size);
		draw(g, text, rightX - w, cy - 0.45f * size, size, color);
	}

	public static void drawRightBold(GuiGraphics g, String text, float rightX, float cy, float size, int color) {
		if (text == null || text.isEmpty()) {
			return;
		}
		float w = width(text, size);
		draw(g, text, rightX - w, cy - 0.45f * size, size, color, true);
	}

	/** Lucide icon glyph from MSDF icon font (16px grid, private use area). */
	public static void icon(GuiGraphics g, String icon, float x, float y, float size, int color) {
		MsdfText.icon(g, icon, x, y, size, color);
	}

	public static void iconCentered(GuiGraphics g, String icon, float cx, float cy, float size, int color) {
		MsdfText.icon(g, icon, cx - size * 0.42f, cy - size * 0.42f, size, color);
	}

	/** CrolClient logo glyph (MSDF logo atlas) - fallback to real icon.png in screens. */
	public static void logo(GuiGraphics g, float x, float y, float size, int color) {
		MsdfText.logo(g, x, y, size, color);
	}

	public static String trim(String text, float size, float maxWidth) {
		if (text == null || text.isEmpty() || maxWidth <= 0f) {
			return "";
		}
		if (width(text, size) <= maxWidth) {
			return text;
		}
		String dots = "...";
		float dotsW = width(dots, size);
		int end = text.length();
		while (end > 0 && width(text.substring(0, end), size) + dotsW > maxWidth) {
			end--;
		}
		return text.substring(0, end).stripTrailing() + dots;
	}

	public static List<String> wrap(String text, float size, float maxWidth) {
		List<String> lines = new ArrayList<>();
		if (text == null || text.isEmpty()) {
			return lines;
		}
		for (String paragraph : text.split("\n")) {
			StringBuilder line = new StringBuilder();
			for (String word : paragraph.split(" ")) {
				String candidate = line.isEmpty() ? word : line + " " + word;
				if (width(candidate, size) <= maxWidth || line.isEmpty()) {
					line.setLength(0);
					line.append(candidate);
				} else {
					lines.add(line.toString());
					line.setLength(0);
					line.append(word);
				}
			}
			if (!line.isEmpty()) {
				lines.add(line.toString());
			}
		}
		return lines;
	}

	public static int alpha(int argb, float mul) {
		return Theme.alpha(argb, mul);
	}
}
