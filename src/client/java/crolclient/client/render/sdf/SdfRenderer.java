package crolclient.client.render.sdf;

import crolclient.client.render.GuiBlur;
import crolclient.client.theme.Theme;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/**
 * SDF rounded-rect renderer for the 1.21.11 GUI render pipeline.
 * Every panel, button, pill and card in CrolClient goes through this class - never flat fill().
 */
public final class SdfRenderer {
	private SdfRenderer() {
	}

	public static void rect(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		rect(graphics, x, y, width, height, CornerRadii.all(radius), color);
	}

	public static void rect(GuiGraphics graphics, float x, float y, float width, float height, CornerRadii radii, int color) {
		submit(graphics, x, y, width, height, radii, color, 1f, SdfRectRenderState.RECT);
	}

	public static void glass(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		float fade = Math.min(1f, ((color >>> 24) & 0xFF) / 64f);
		glass(graphics, x, y, width, height, radius, color, fade);
	}

	public static void glass(GuiGraphics graphics, float x, float y, float width, float height, float radius, int tintColor, float fade) {
		if (width <= 0f || height <= 0f || fade <= 0.002f) {
			return;
		}
		if (Theme.quality == Theme.Quality.LITE || Theme.blurStrength <= 0.001f || !GuiBlur.available()) {
			// Fallback when blur is off / Lite mode: tinted rounded rect, still SDF, never flat fill().
			int tint = Theme.withAlpha(tintColor, Theme.glassAlpha() * fade);
			rect(graphics, x, y, width, height, radius, tint);
			return;
		}
		GuiBlur.request();
		submit(graphics, x, y, width, height, CornerRadii.all(radius), tintColor, fade, SdfRectRenderState.GLASS);
	}

	public static void outline(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		submit(graphics, x, y, width, height, CornerRadii.all(radius), color, 1f, SdfRectRenderState.OUTLINE);
	}

	public static void outline(GuiGraphics graphics, float x, float y, float width, float height, CornerRadii radii, int color) {
		submit(graphics, x, y, width, height, radii, color, 1f, SdfRectRenderState.OUTLINE);
	}

	public static void shadow(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		submit(graphics, x, y, width, height, CornerRadii.all(radius), color, 1f, SdfRectRenderState.SHADOW);
	}

	public static void wheel(GuiGraphics graphics, float x, float y, float size, int color) {
		submit(graphics, x, y, size, size, CornerRadii.all(size / 2f), color, 1f, SdfRectRenderState.WHEEL);
	}

	public static void gradient(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		submit(graphics, x, y, width, height, CornerRadii.all(radius), color, 1f, SdfRectRenderState.GRADIENT);
	}

	public static void head(GuiGraphics graphics, Identifier skinTexture, float x, float y, float size, float radius, int color) {
		if (size <= 0f || color >>> 24 == 0 || skinTexture == null) {
			return;
		}
		GpuTextureView view = Minecraft.getInstance().getTextureManager().getTexture(skinTexture).getTextureView();
		graphics.guiRenderState.submitGuiElement(SdfHeadRenderState.of(new Matrix3x2f(graphics.pose()), x, y, size, radius, color, view, graphics.scissorStack.peek()));
	}

	/** Rounded PNG icon / particle. */
	public static void image(GuiGraphics graphics, Identifier texture, float x, float y, float width, float height, float radius, int color) {
		if (texture == null || width <= 0f || height <= 0f || color >>> 24 == 0) {
			return;
		}
		GpuTextureView view;
		try {
			view = Minecraft.getInstance().getTextureManager().getTexture(texture).getTextureView();
		} catch (Throwable ignored) {
			return;
		}
		if (view == null) {
			return;
		}
		graphics.guiRenderState.submitGuiElement(TexRenderState.of(new Matrix3x2f(graphics.pose()), x, y, width, height, radius, color, view, graphics.scissorStack.peek()));
	}

	public static void circle(GuiGraphics graphics, float cx, float cy, float radius, int color) {
		rect(graphics, cx - radius, cy - radius, radius * 2f, radius * 2f, radius, color);
	}

	public static void ring(GuiGraphics graphics, float cx, float cy, float outerRadius, float thickness, int color) {
		outline(graphics, cx - outerRadius, cy - outerRadius, outerRadius * 2f, outerRadius * 2f, outerRadius, color);
	}

	private static void submit(GuiGraphics graphics, float x, float y, float width, float height, CornerRadii radii, int color, float fade, int kind) {
		if (width <= 0f || height <= 0f) {
			return;
		}
		if (kind == SdfRectRenderState.GLASS) {
			if (fade <= 0.002f) {
				return;
			}
		} else if (color >>> 24 == 0) {
			return;
		}
		graphics.guiRenderState.submitGuiElement(SdfRectRenderState.of(new Matrix3x2f(graphics.pose()), x, y, width, height, radii, color, fade, graphics.scissorStack.peek(), kind));
	}
}
