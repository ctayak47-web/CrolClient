package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.BackgroundManager;
import crolclient.client.theme.LockBgManager;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Rockstar-inspired swipe-up lock screen shown on game launch before CrolTitleScreen.
 * Supports touch/mouse drag upward, keyboard Space/Enter/Up fallback, and 4 lock-screen wallpapers.
 */
public class CrolLockScreen extends Screen {
	private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH);

	private static boolean unlocked = false;

	private boolean dragging = false;
	private boolean unlocking = false;
	private double dragStartY = 0.0;
	private float dragOffsetY = 0.0f;
	private float targetOffsetY = 0.0f;
	private float openAnim = 0.0f;
	private long startNs = System.nanoTime();

	public CrolLockScreen() {
		super(Component.literal("CrolClient Lock"));
	}

	public static boolean isUnlocked() {
		return unlocked;
	}

	public static void lock() {
		unlocked = false;
	}

	@Override
	protected void init() {
		openAnim = 0.0f;
		dragOffsetY = 0.0f;
		targetOffsetY = 0.0f;
		unlocking = false;
		dragging = false;
		SoundManager.playStartupOnce();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 12f);

		if (unlocking) {
			targetOffsetY = -this.height * 1.12f;
			dragOffsetY = AnimUtil.approach(dragOffsetY, targetOffsetY, 13f);
			if (dragOffsetY <= -this.height * 0.98f) {
				unlocked = true;
				if (this.minecraft != null) {
					this.minecraft.setScreen(new CrolTitleScreen());
				}
				return;
			}
		} else if (!dragging) {
			dragOffsetY = AnimUtil.approach(dragOffsetY, 0f, 14f);
		}

		// Render main menu wallpaper underneath so swiping up reveals it smoothly
		BackgroundManager.renderBackground(g, this.width, this.height);

		float progress = Math.max(0f, Math.min(1f, -dragOffsetY / Math.max(1f, this.height * 0.95f)));
		float lockAlpha = Math.max(0f, (1f - progress * 0.9f) * openAnim);
		int offY = Math.round(dragOffsetY);

		LockBgManager.renderBackground(g, this.width, this.height, offY, Math.max(0f, 1f - progress * 0.85f));

		float t = (System.nanoTime() - startNs) * 1.0e-9f;
		float cx = this.width * 0.5f;

		// Top-right 4-background quick switcher pill
		float swW = 78f;
		float swH = 22f;
		float swX = this.width - swW - 14f;
		float swY = 14f + offY;
		CrolDraw.glassPanel(g, swX, swY, swW, swH, 11f, lockAlpha);
		for (int i = 0; i < LockBgManager.COUNT; i++) {
			boolean active = LockBgManager.selected() == i;
			float dx = swX + 10f + i * 16f;
			float dy = swY + 6f;
			int col = active ? ThemeManager.accentHoverRgb() : 0xFFFFFF;
			SdfRenderer.rect(g, dx, dy, 10f, 10f, 5f, CrolDraw.withAlpha(col, (active ? 0.95f : 0.35f) * lockAlpha));
			if (active) {
				SdfRenderer.outline(g, dx - 2f, dy - 2f, 14f, 14f, 7f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.75f * lockAlpha));
			}
		}

		// Current time & date centerpiece
		LocalDateTime now = LocalDateTime.now();
		String timeStr = now.format(TIME_FMT);
		String dateStr = now.format(DATE_FMT);

		float timeY = this.height * 0.24f + offY;
		float timeSize = Math.min(44f, Math.max(28f, this.height * 0.14f));
		// Soft shadow behind clock for high readability over any wallpaper
		MsdfText.drawBoldCentered(g, timeStr, cx, timeY + 2f, timeSize, CrolDraw.withAlpha(0x000000, 0.45f * lockAlpha));
		MsdfText.drawBoldCentered(g, timeStr, cx, timeY, timeSize, CrolDraw.withAlpha(0xF5FBF7, lockAlpha));

		float dateY = timeY + timeSize + 6f;
		MsdfText.drawCentered(g, dateStr, cx, dateY, 10.0f, CrolDraw.withAlpha(0xC6DDD0, 0.88f * lockAlpha));

		// Player nickname glass card
		String nick = (this.minecraft != null && this.minecraft.getUser() != null)
			? this.minecraft.getUser().getName()
			: "Player";
		float nickW = Math.max(128f, MsdfText.widthBold(nick, 10f) + 52f);
		float nickH = 30f;
		float nickX = cx - nickW * 0.5f;
		float nickY = dateY + 24f;
		CrolDraw.glassPanel(g, nickX, nickY, nickW, nickH, 15f, lockAlpha);
		// Emerald avatar circle with first initial
		String initial = nick.isEmpty() ? "C" : nick.substring(0, 1).toUpperCase(Locale.ROOT);
		SdfRenderer.rect(g, nickX + 5f, nickY + 5f, 20f, 20f, 10f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.88f * lockAlpha));
		MsdfText.drawBoldCentered(g, initial, nickX + 15f, nickY + 10.5f, 9.0f, CrolDraw.withAlpha(0xFFFFFF, lockAlpha));
		MsdfText.drawBold(g, nick, nickX + 31f, nickY + 10.5f, 9.5f, CrolDraw.withAlpha(0xF2F7F4, lockAlpha));

		// Bottom swipe-up indicator
		float bounce = (float) Math.sin(t * 3.2f) * 3.5f;
		float hintY = this.height - 46f + offY + bounce;
		String hint = "Swipe up to unlock";
		float pillW = Math.max(134f, MsdfText.widthBold(hint, 8.2f) + 28f);
		float pillH = 22f;
		CrolDraw.glassPanel(g, cx - pillW * 0.5f, hintY, pillW, pillH, 11f, lockAlpha);
		SdfRenderer.outline(g, cx - pillW * 0.5f, hintY, pillW, pillH, 11f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.42f * lockAlpha));
		MsdfText.drawBoldCentered(g, "^", cx, hintY - 11f + bounce * 0.5f, 10f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.9f * lockAlpha));
		MsdfText.drawBoldCentered(g, hint, cx, hintY + 7f, 8.0f, CrolDraw.withAlpha(0xE8F3EC, lockAlpha));

		// Subtle bottom home bar line
		float barW = 92f;
		SdfRenderer.rect(g, cx - barW * 0.5f, this.height - 10f + offY, barW, 3f, 1.5f, CrolDraw.withAlpha(0xFFFFFF, 0.55f * lockAlpha));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		// Check top-right 4-background dots
		float swW = 78f;
		float swH = 22f;
		float swX = this.width - swW - 14f;
		float swY = 14f + dragOffsetY;
		if (mx >= swX && mx <= swX + swW && my >= swY && my <= swY + swH) {
			for (int i = 0; i < LockBgManager.COUNT; i++) {
				float dx = swX + 10f + i * 16f;
				if (mx >= dx - 3f && mx <= dx + 13f) {
					LockBgManager.select(i);
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					return true;
				}
			}
			return true;
		}

		dragging = true;
		dragStartY = my;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (!dragging || unlocking) return super.mouseDragged(event, dragX, dragY);
		double dy = event.y() - dragStartY;
		dragOffsetY = (float) Math.min(0.0, dy);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (!dragging) return super.mouseReleased(event);
		dragging = false;
		if (-dragOffsetY >= this.height * 0.25f) {
			unlocking = true;
			SoundManager.play(SoundManager.SETTINGS_OPEN);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_UP) {
			unlocking = true;
			SoundManager.play(SoundManager.SETTINGS_OPEN);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
