package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Lightweight SDF Dark-Green Glass replacements for vanilla Minecraft widgets.
 * Avoids heavy Kawase blur per widget so MobileGlues stays fast on Android.
 */
public final class CrolWidgets {
	private static final Map<AbstractWidget, Float> HOVER_ANIM = new WeakHashMap<>();

	private CrolWidgets() {
	}

	private static boolean active() {
		Screen screen = Minecraft.getInstance().screen;
		if (screen == null) return false;
		if (screen instanceof ClickGuiScreen || screen instanceof CrolTitleScreen || screen instanceof CrolPauseScreen || screen instanceof HudEditorScreen) {
			return false;
		}
		return !(screen instanceof AbstractContainerScreen<?>);
	}

	private static float hoverOf(AbstractWidget widget, boolean targetActive) {
		float cur = HOVER_ANIM.getOrDefault(widget, 0f);
		float next = AnimUtil.approach(cur, targetActive ? 1f : 0f, 16f);
		HOVER_ANIM.put(widget, next);
		return next;
	}

	public static boolean renderButton(AbstractButton button, GuiGraphics g) {
		if (!active()) return false;
		boolean supported = button instanceof Button || button instanceof CycleButton<?> || button instanceof SpriteIconButton;
		if (!supported) return false;

		float x = button.getX();
		float y = button.getY();
		float w = button.getWidth();
		float h = button.getHeight();
		float r = Math.min(8f, h * 0.42f);
		boolean enabled = button.active;
		float hov = hoverOf(button, enabled && (button.isHoveredOrFocused()));
		float alpha = enabled ? 1.0f : 0.55f;

		int bg = CrolDraw.lerpColor(0x0B1510, ThemeManager.accentStartRgb(), hov * 0.30f);
		SdfRenderer.rect(g, x, y, w, h, r, CrolDraw.withAlpha(bg, (0.72f + hov * 0.14f) * alpha));
		int borderCol = hov > 0.05f
			? CrolDraw.lerpColor(0xFFFFFF, ThemeManager.accentHoverRgb(), hov * 0.85f)
			: 0xFFFFFF;
		SdfRenderer.outline(g, x, y, w, h, r, CrolDraw.withAlpha(borderCol, (0.14f + hov * 0.32f) * alpha));

		if (button instanceof SpriteIconButton) {
			return false; // let vanilla icon draw over our glass backdrop if needed
		}

		String text = button.getMessage().getString();
		if (text == null || text.isEmpty()) return true;
		float size = Math.max(7.2f, Math.min(9.0f, h * 0.42f));
		float maxW = Math.max(12f, w - 10f);
		float tw = MsdfText.widthBold(text, size);
		if (tw > maxW && tw > 0.1f) {
			size = Math.max(6.4f, size * (maxW / tw));
		}
		int txtColor = CrolDraw.withAlpha(enabled ? ThemeManager.textPrimary() : ThemeManager.textSecondary(), alpha);
		MsdfText.drawBoldCentered(g, text, x + w * 0.5f, y + (h - size) * 0.5f - 0.3f, size, txtColor);
		return true;
	}

	public static boolean renderSlider(AbstractSliderButton slider, GuiGraphics g, double value) {
		if (!active()) return false;
		float x = slider.getX();
		float y = slider.getY();
		float w = slider.getWidth();
		float h = slider.getHeight();
		float r = Math.min(8f, h * 0.42f);
		boolean enabled = slider.active;
		float hov = hoverOf(slider, enabled && slider.isHoveredOrFocused());
		float alpha = enabled ? 1.0f : 0.55f;
		float clampedVal = (float) Math.max(0.0, Math.min(1.0, value));

		SdfRenderer.rect(g, x, y, w, h, r, CrolDraw.withAlpha(0x0B1510, 0.76f * alpha));

		float fillW = Math.max(r * 2f, w * clampedVal);
		if (clampedVal > 0.01f) {
			int fillCol = CrolDraw.lerpColor(ThemeManager.accentStartRgb(), ThemeManager.accentHoverRgb(), hov);
			SdfRenderer.rect(g, x, y, Math.min(w, fillW), h, r, CrolDraw.withAlpha(fillCol, (0.34f + hov * 0.14f) * alpha));
		}

		float knobW = 6f;
		float knobX = x + 2f + clampedVal * Math.max(0f, w - knobW - 4f);
		SdfRenderer.rect(g, knobX, y + 2f, knobW, h - 4f, knobW * 0.5f, CrolDraw.withAlpha(0xF2F7F4, (0.85f + hov * 0.15f) * alpha));

		int borderCol = hov > 0.05f ? CrolDraw.lerpColor(0xFFFFFF, ThemeManager.accentHoverRgb(), hov * 0.7f) : 0xFFFFFF;
		SdfRenderer.outline(g, x, y, w, h, r, CrolDraw.withAlpha(borderCol, (0.14f + hov * 0.28f) * alpha));

		String text = slider.getMessage().getString();
		if (text != null && !text.isEmpty()) {
			float size = Math.max(7.0f, Math.min(8.6f, h * 0.40f));
			float maxW = Math.max(12f, w - 12f);
			float tw = MsdfText.widthBold(text, size);
			if (tw > maxW && tw > 0.1f) {
				size = Math.max(6.2f, size * (maxW / tw));
			}
			MsdfText.drawBoldCentered(g, text, x + w * 0.5f, y + (h - size) * 0.5f - 0.3f, size, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		}
		return true;
	}

	public static boolean renderCheckbox(Checkbox checkbox, GuiGraphics g, boolean checked, int x, int y, int size) {
		if (!active()) return false;
		float r = Math.min(5f, size * 0.32f);
		float hov = hoverOf(checkbox, checkbox.active && checkbox.isHoveredOrFocused());
		float alpha = checkbox.active ? 1.0f : 0.55f;

		int bg = checked
			? CrolDraw.lerpColor(ThemeManager.accentStartRgb(), ThemeManager.accentHoverRgb(), hov)
			: CrolDraw.lerpColor(0x0B1510, 0x162920, hov);
		SdfRenderer.rect(g, x, y, size, size, r, CrolDraw.withAlpha(bg, (checked ? 0.92f : 0.78f) * alpha));
		SdfRenderer.outline(g, x, y, size, size, r, CrolDraw.withAlpha(checked ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (checked ? 0.65f : 0.20f + hov * 0.25f) * alpha));

		if (checked) {
			MsdfText.drawBoldCentered(g, "v", x + size * 0.5f, y + size * 0.14f, size * 0.62f, CrolDraw.withAlpha(0xFFFFFF, alpha));
		}
		return true;
	}

	public static void renderTooltip(GuiGraphics g, int x, int y, int width, int height) {
		float pad = 4f;
		float rx = x - pad;
		float ry = y - pad;
		float rw = width + pad * 2f;
		float rh = height + pad * 2f;
		float r = 7f;
		SdfRenderer.shadow(g, rx, ry + 1f, rw, rh, r, CrolDraw.withAlpha(0x000000, 0.42f));
		SdfRenderer.rect(g, rx, ry, rw, rh, r, CrolDraw.withAlpha(0x08100C, 0.90f));
		SdfRenderer.outline(g, rx, ry, rw, rh, r, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.42f));
	}
}
