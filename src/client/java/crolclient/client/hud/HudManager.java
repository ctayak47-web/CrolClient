package crolclient.client.hud;

import crolclient.CrolClientMod;
import crolclient.client.anim.AnimUtil;
import crolclient.client.config.ConfigManager;
import crolclient.client.gui.ClickGuiScreen;
import crolclient.client.modules.hud.CommandBind;
import crolclient.client.modules.hud.GuiToggleButtonHud;
import crolclient.client.modules.media.SkyLyricsModule;
import crolclient.client.modules.world.ColorGrading;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.modules.hud.Crosshair;
import crolclient.client.modules.utility.FastSwap;
import crolclient.client.modules.utility.AutoGG;
import crolclient.client.modules.render.ProjectileWarning;
import crolclient.client.modules.render.HitColor;
import crolclient.client.modules.render.DamageNumbers;
import crolclient.client.waypoints.WaypointManager;
import crolclient.client.theme.ThemeManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

public final class HudManager {
	private static final float GRID_STEP = 16f;
	private static final float SNAP_DIST = 5f;

	private static final List<HudElement> ELEMENTS = new ArrayList<>();
	private static final List<HudElement> VIEW = Collections.unmodifiableList(ELEMENTS);

	private static HudElement dragging;
	private static float dragOffsetX;
	private static float dragOffsetY;
	private static Float snapLineX;
	private static Float snapLineY;
	private static boolean registered;

	private HudManager() {
	}

	public static void init() {
		if (registered) return;
		registered = true;
		HudElementRegistry.addLast(CrolClientMod.id("hud"), (graphics, deltaTracker) -> renderHud(graphics));
	}

	public static void register(HudElement element) {
		ELEMENTS.add(element);
	}

	public static List<HudElement> all() {
		return VIEW;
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
		}
	}

	public static void resetAll() {
		for (HudElement el : ELEMENTS) {
			el.resetPosition();
		}
		ConfigManager.saveWithToast();
	}

	public static void renderHud(GuiGraphics graphics) {
		AnimUtil.tickFrame();
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) {
			return;
		}
		if (mc.options.hideGui) {
			return;
		}

		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();

		// Custom SDF Crosshair overlay
		Crosshair ch = Crosshair.instance();
		if (ch != null && ch.enabled) ch.render(graphics, sw, sh);
		WaypointManager.renderGpsHud(graphics, sw, sh);
		DamageNumbers.render(graphics, sw, sh);

		// Color grading overlay (world visual tint + vignette)
		ColorGrading.renderOverlay(graphics, sw, sh);
		HitColor.renderOverlay(graphics, sw, sh);
		ProjectileWarning.renderHud(graphics, sw, sh);

		// Sky Lyrics upper-arc overlay
		SkyLyricsModule.renderOverlay(graphics, sw, sh);

		for (HudElement el : ELEMENTS) {
			el.anim = AnimUtil.approach(el.anim, el.isVisible() ? 1f : 0f, 24f);
			if (el.anim <= 0.01f) continue;
			float dx = el.clampedX(sw);
			float dy = el.clampedY(sh);
			el.render(graphics, dx, dy, el.anim);
		}

		// Draggable command touch buttons
		CommandBind.renderTouchButtons(graphics, sw, sh);
		FastSwap.renderTouchButton(graphics, sw, sh);
		AutoGG.renderTouchButton(graphics, sw, sh);
	}

	public static void renderEditorOverlay(GuiGraphics graphics, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) return;
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();

		// Subtle snap grid
		int gridCol = CrolDraw.withAlpha(0xFFFFFF, 0.05f);
		for (float x = 0; x < sw; x += GRID_STEP) {
			SdfRenderer.rect(graphics, x, 0, 1f, sh, 0f, gridCol);
		}
		for (float y = 0; y < sh; y += GRID_STEP) {
			SdfRenderer.rect(graphics, 0, y, sw, 1f, 0f, gridCol);
		}

		// Active snap guides
		int guideCol = CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.75f);
		if (snapLineX != null) {
			SdfRenderer.rect(graphics, snapLineX, 0, 1f, sh, 0f, guideCol);
		}
		if (snapLineY != null) {
			SdfRenderer.rect(graphics, 0, snapLineY, sw, 1f, 0f, guideCol);
		}

		// Element outlines
		for (HudElement el : ELEMENTS) {
			if (!el.isVisible()) continue;
			float dx = el.clampedX(sw);
			float dy = el.clampedY(sh);
			boolean hovered = mouseX >= dx && mouseX <= dx + el.width() && mouseY >= dy && mouseY <= dy + el.height();
			int border = el == dragging
				? CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.95f)
				: CrolDraw.withAlpha(0xFFFFFF, hovered ? 0.45f : 0.20f);
			SdfRenderer.outline(graphics, dx - 2f, dy - 2f, el.width() + 4f, el.height() + 4f, 6f, border);
			if (hovered || el == dragging) {
				MsdfText.draw(graphics, el.id, dx, dy - 11f, 8.5f, ThemeManager.textPrimary());
			}
		}
	}

	public static boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) return false;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) return false;
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();

		// Direct tap on GuiToggleButtonHud when in game/chat
		if (!(mc.screen instanceof crolclient.client.gui.HudEditorScreen)) {
			GuiToggleButtonHud btn = GuiToggleButtonHud.instance();
			if (btn != null && btn.hitTest(mx, my, sw, sh) && !(mc.screen instanceof ChatScreen)) {
				mc.setScreen(new ClickGuiScreen());
				return true;
			}
			if (FastSwap.handleTouchClick(mx, my, sw, sh) || AutoGG.handleTouchClick(mx, my, sw, sh) || CommandBind.handleTouchClick(mx, my, sw, sh)) {
				return true;
			}
		}

		// Dragging HUD elements
		for (int i = ELEMENTS.size() - 1; i >= 0; i--) {
			HudElement el = ELEMENTS.get(i);
			if (!el.isVisible()) continue;
			float dx = el.clampedX(sw);
			float dy = el.clampedY(sh);
			if (mx >= dx && mx <= dx + el.width() && my >= dy && my <= dy + el.height()) {
				dragging = el;
				dragOffsetX = (float) mx - dx;
				dragOffsetY = (float) my - dy;
				return true;
			}
		}
		return false;
	}

	public static void mouseMoved(double mx, double my) {
		if (dragging == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) return;
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();

		float nx = (float) mx - dragOffsetX;
		float ny = (float) my - dragOffsetY;

		snapLineX = null;
		snapLineY = null;

		// Snap to screen center
		float cx = sw * 0.5f;
		float elCx = nx + dragging.width() * 0.5f;
		if (Math.abs(elCx - cx) <= SNAP_DIST) {
			nx = cx - dragging.width() * 0.5f;
			snapLineX = cx;
		} else {
			float gx = Math.round(nx / GRID_STEP) * GRID_STEP;
			if (Math.abs(nx - gx) <= SNAP_DIST) {
				nx = gx;
				snapLineX = gx;
			}
		}

		float cy = sh * 0.5f;
		float elCy = ny + dragging.height() * 0.5f;
		if (Math.abs(elCy - cy) <= SNAP_DIST) {
			ny = cy - dragging.height() * 0.5f;
			snapLineY = cy;
		} else {
			float gy = Math.round(ny / GRID_STEP) * GRID_STEP;
			if (Math.abs(ny - gy) <= SNAP_DIST) {
				ny = gy;
				snapLineY = gy;
			}
		}

		dragging.setPosition(
			Math.max(0f, Math.min(Math.max(0f, sw - dragging.width()), nx)),
			Math.max(0f, Math.min(Math.max(0f, sh - dragging.height()), ny))
		);
	}

	public static boolean mouseReleased(double mx, double my, int button) {
		if (button == 0 && dragging != null) {
			endDrag();
			return true;
		}
		return false;
	}
}
