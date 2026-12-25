package crolclient.client.hud;

import crolclient.client.config.ConfigManager;
import crolclient.client.media.MediaManager;
import crolclient.client.media.SkyLyrics;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders all HUD elements (in their own pose/scale), sky lyrics and the HUD editor overlay.
 */
public final class HudManager {
	private static final float GRID_STEP = 24f;
	private static final float MARGIN = 8f;
	private static final float SNAP_DIST = 5f;

	private static final List<HudElement> ELEMENTS = new ArrayList<>();
	private static final List<HudElement> VIEW = Collections.unmodifiableList(ELEMENTS);

	public static HudElement dragging;
	private static float dragOffsetX;
	private static float dragOffsetY;
	private static Float snapLineX;
	private static Float snapLineY;
	private static long lastNanos = System.nanoTime();
	private static boolean registered;
	private static boolean editing;

	private HudManager() {
	}

	public static void init() {
		if (registered) {
			return;
		}
		registered = true;
		HudElementRegistry.addLast(Ids.id("hud"), (graphics, deltaTracker) -> renderHud(graphics));
	}

	public static void register(HudElement element) {
		if (element != null) {
			ELEMENTS.add(element);
		}
	}

	public static void clear() {
		ELEMENTS.clear();
		dragging = null;
	}

	public static List<HudElement> all() {
		return VIEW;
	}

	public static HudElement get(String id) {
		for (HudElement e : ELEMENTS) {
			if (e.id.equalsIgnoreCase(id)) {
				return e;
			}
		}
		return null;
	}

	public static boolean isEditing() {
		return editing;
	}

	public static void setEditing(boolean value) {
		editing = value;
		if (!value) {
			endDrag();
		}
	}

	public static boolean isDragging() {
		return dragging != null;
	}

	public static void endDrag() {
		if (dragging != null) {
			dragging = null;
			snapLineX = null;
			snapLineY = null;
			ConfigManager.markDirty();
			ConfigManager.saveIfDirty();
		}
	}

	public static float dt() {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		return dt;
	}

	public static void renderHud(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (g == null || mc == null || mc.player == null || mc.level == null || mc.options.hideGui) {
			return;
		}
		if (editing) {
			return;
		}
		float dt = dt();
		MediaManager.tick(dt);
		SkyLyrics.render(g, dt);
		crolclient.client.render.WorldFx.render(g, dt);
		float k = 1f - (float) Math.exp(-Math.max(0.001f, 14f * Theme.animSpeed) * dt);
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		for (HudElement element : ELEMENTS) {
			element.anim += ((element.isVisible() ? 1f : 0f) - element.anim) * k;
			if (element.anim <= 0.01f) {
				continue;
			}
			float px = element.autoCenterX() ? Math.max(0f, (sw - element.scaledWidth()) * 0.5f) : element.clampedX(sw);
			renderElement(g, element, px, element.clampedY(sh), element.anim);
		}
	}

	public static void renderElement(GuiGraphics g, HudElement element, float px, float py, float alpha) {
		float s = element.scale.getFloat();
		float a = Easing.clamp01(alpha * element.opacity.getFloat());
		g.pose().pushMatrix();
		g.pose().translate(px, py);
		g.pose().scale(s, s);
		try {
			element.render(g, a);
		} catch (Throwable ignored) {
		}
		g.pose().popMatrix();
	}

	/** HUD editor overlay (snap grid, outlines, labels and hint chip). */
	public static void renderEditor(GuiGraphics g, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (g == null || mc == null) {
			return;
		}
		float dt = dt();
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		float k = 1f - (float) Math.exp(-dt * 14f);
		if (dragging != null) {
			updateDrag(mouseX, mouseY, sw, sh);
		}
		drawGrid(g, sw, sh);

		HudElement hovered = dragging != null ? dragging : elementAt(mouseX, mouseY);
		for (HudElement element : ELEMENTS) {
			element.anim += (1f - element.anim) * k;
			float s = element.scale.getFloat();
			float ex = element.clampedX(sw);
			float ey = element.clampedY(sh);
			float a = Math.max(0.35f, element.anim) * element.opacity.getFloat();
			renderElement(g, element, ex, ey, a);
			boolean hot = element == hovered;
			float ew = element.scaledWidth();
			float eh = element.scaledHeight();
			SdfRenderer.outline(g, ex - 3f, ey - 3f, ew + 6f, eh + 6f, 7f, hot ? Theme.withAlpha(Theme.accent(0.4f), 0.9f) : Theme.withAlpha(0xFFFFFF, 0.22f));
			if (hot) {
				String label = element.module.name + "  " + Math.round(element.scale.getFloat() * 100f) + "%";
				float tw = Text.width(label, 6f) + 12f;
				float lx = ex;
				float ly = ey - 15f;
				if (ly < 2f) {
					ly = ey + eh + 5f;
				}
				lx = Math.max(2f, Math.min(sw - tw - 2f, lx));
				Draw.surface(g, lx, ly, tw, 12f, 5f, Theme.accent(0.3f), 0.85f, 1f);
				Text.drawCentered(g, label, lx + tw * 0.5f, ly + 6f, 6f, Theme.text());
			}
		}

		// bottom action bar
		float barW = 220f;
		float barH = 24f;
		float bx = (sw - barW) * 0.5f;
		float by = sh - barH - 8f;
		Draw.panel(g, bx, by, barW, barH, 12f);
		Text.drawCentered(g, "Drag elements to move  -  snap grid 24px  -  Esc / Done to finish", bx + barW * 0.5f, by + barH * 0.5f, 6.2f, Theme.textDim());
	}

	private static void drawGrid(GuiGraphics g, int sw, int sh) {
		int minor = Theme.withAlpha(0xFFFFFF, 0.06f);
		int center = Theme.withAlpha(0xFFFFFF, 0.14f);
		for (float x = (sw * 0.5f) % GRID_STEP; x < sw; x += GRID_STEP) {
			boolean isCenter = Math.abs(x - sw * 0.5f) < 0.6f;
			SdfRenderer.rect(g, x - 0.25f, 0f, 0.5f, sh, 0f, isCenter ? center : minor);
		}
		for (float y = (sh * 0.5f) % GRID_STEP; y < sh; y += GRID_STEP) {
			boolean isCenter = Math.abs(y - sh * 0.5f) < 0.6f;
			SdfRenderer.rect(g, 0f, y - 0.25f, sw, 0.5f, 0f, isCenter ? center : minor);
		}
		SdfRenderer.rect(g, MARGIN - 0.3f, 0f, 0.6f, sh, 0f, Theme.withAlpha(Theme.accent(0.4f), 0.35f));
		SdfRenderer.rect(g, sw - MARGIN - 0.3f, 0f, 0.6f, sh, 0f, Theme.withAlpha(Theme.accent(0.4f), 0.35f));
		SdfRenderer.rect(g, 0f, MARGIN - 0.3f, sw, 0.6f, 0f, Theme.withAlpha(Theme.accent(0.4f), 0.35f));
		SdfRenderer.rect(g, 0f, sh - MARGIN - 0.3f, sw, 0.6f, 0f, Theme.withAlpha(Theme.accent(0.4f), 0.35f));
		if (snapLineX != null) {
			SdfRenderer.rect(g, snapLineX - 0.5f, 0f, 1f, sh, 0f, Theme.withAlpha(Theme.accent(0.5f), 0.8f));
		}
		if (snapLineY != null) {
			SdfRenderer.rect(g, 0f, snapLineY - 0.5f, sw, 1f, 0f, Theme.withAlpha(Theme.accent(0.5f), 0.8f));
		}
	}

	public static HudElement elementAt(double mx, double my) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return null;
		}
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		for (int i = ELEMENTS.size() - 1; i >= 0; i--) {
			HudElement e = ELEMENTS.get(i);
			if (!e.isEditable()) {
				continue;
			}
			float ex = e.clampedX(sw);
			float ey = e.clampedY(sh);
			float ew = Math.max(20f, e.scaledWidth());
			float eh = Math.max(20f, e.scaledHeight());
			if (mx >= ex - 3f && mx <= ex + ew + 3f && my >= ey - 3f && my <= ey + eh + 3f) {
				return e;
			}
		}
		return null;
	}

	public static boolean editorClick(double mx, double my) {
		HudElement hit = elementAt(mx, my);
		if (hit == null) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		dragging = hit;
		dragOffsetX = (float) mx - hit.clampedX(sw);
		dragOffsetY = (float) my - hit.clampedY(sh);
		return true;
	}

	public static void editorMove(double mx, double my) {
		if (dragging == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return;
		}
		updateDrag(mx, my, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
	}

	public static boolean editorRelease() {
		if (dragging == null) {
			return false;
		}
		endDrag();
		return true;
	}

	private static void updateDrag(double mx, double my, int sw, int sh) {
		if (dragging == null) {
			return;
		}
		float w = dragging.scaledWidth();
		float h = dragging.scaledHeight();
		float rawX = Easing.clamp((float) mx - dragOffsetX, 0f, Math.max(0f, sw - w));
		float rawY = Easing.clamp((float) my - dragOffsetY, 0f, Math.max(0f, sh - h));
		snapLineX = null;
		snapLineY = null;
		float[] sx = snap(rawX, w, sw, true);
		float[] sy = snap(rawY, h, sh, false);
		if (sx != null) {
			rawX = sx[0];
			snapLineX = sx[1];
		}
		if (sy != null) {
			rawY = sy[0];
			snapLineY = sy[1];
		}
		dragging.setPosition(Easing.clamp(rawX, 0f, Math.max(0f, sw - w)), Easing.clamp(rawY, 0f, Math.max(0f, sh - h)));
	}

	private static float[] snap(float pos, float size, float screen, boolean horizontal) {
		float bestDist = SNAP_DIST;
		float[] best = null;
		float limit = horizontal ? screen : screen;
		// margins
		if (Math.abs(pos - MARGIN) < bestDist) {
			bestDist = Math.abs(pos - MARGIN);
			best = new float[]{MARGIN, MARGIN};
		}
		float end = limit - MARGIN - size;
		if (Math.abs(pos - end) < bestDist) {
			bestDist = Math.abs(pos - end);
			best = new float[]{end, limit - MARGIN};
		}
		float center = (limit - size) * 0.5f;
		if (Math.abs(pos - center) < bestDist) {
			bestDist = Math.abs(pos - center);
			best = new float[]{center, limit * 0.5f};
		}
		// snap to other elements' edges
		Minecraft mc = Minecraft.getInstance();
		if (mc != null) {
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			for (HudElement other : ELEMENTS) {
				if (other == dragging) {
					continue;
				}
				float o = horizontal ? other.clampedX(sw) : other.clampedY(sh);
				float os = horizontal ? other.scaledWidth() : other.scaledHeight();
				float[] candidates = {o, o + os - size, o + os + 4f, o - size - 4f};
				float[] lines = {o, o + os, o + os + 2f, o - 2f};
				for (int i = 0; i < candidates.length; i++) {
					float d = Math.abs(pos - candidates[i]);
					if (d < bestDist) {
						bestDist = d;
						best = new float[]{candidates[i], lines[i]};
					}
				}
			}
		}
		// grid
		float grid = (limit * 0.5f) % GRID_STEP;
		for (float g = grid; g < limit; g += GRID_STEP) {
			float d = Math.abs(pos - g);
			if (d < bestDist) {
				bestDist = d;
				best = new float[]{g, g};
			}
		}
		return best;
	}
}
