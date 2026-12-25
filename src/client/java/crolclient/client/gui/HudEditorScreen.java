package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.config.ConfigManager;
import crolclient.client.hud.HudManager;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditorScreen extends Screen {
	private final Screen parent;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("CrolClient HUD Editor"));
		this.parent = parent;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		HudManager.renderHud(g);
		HudManager.renderEditorOverlay(g, mouseX, mouseY);

		// Bottom toolbar pill
		float barW = 240f;
		float barH = 34f;
		float bx = (this.width - barW) * 0.5f;
		float by = this.height - barH - 12f;
		CrolDraw.glassPanel(g, bx, by, barW, barH, barH * 0.5f, 1f);

		float bw = 72f;
		drawBtn(g, bx + 8f, by + 5f, bw, 24f, "Reset", mouseX, mouseY, false);
		drawBtn(g, bx + 84f, by + 5f, bw, 24f, "Save", mouseX, mouseY, true);
		drawBtn(g, bx + 160f, by + 5f, bw, 24f, "Done", mouseX, mouseY, false);
	}

	private void drawBtn(GuiGraphics g, float x, float y, float w, float h, String label, int mx, int my, boolean primary) {
		boolean hov = mx >= x && mx <= x + w && my >= y && my <= y + h;
		CrolDraw.button(g, x, y, w, h, h * 0.5f, primary, hov ? 1f : 0f, 1f);
		MsdfText.drawBoldCentered(g, label, x + w * 0.5f, y + (h - 8.5f) * 0.5f, 8.5f, ThemeManager.textPrimary());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		float barW = 240f;
		float barH = 34f;
		float bx = (this.width - barW) * 0.5f;
		float by = this.height - barH - 12f;

		if (my >= by + 5f && my <= by + 29f) {
			if (mx >= bx + 8f && mx <= bx + 80f) {
				HudManager.resetAll();
				return true;
			}
			if (mx >= bx + 84f && mx <= bx + 156f) {
				ConfigManager.saveWithToast();
				return true;
			}
			if (mx >= bx + 160f && mx <= bx + 232f) {
				this.onClose();
				return true;
			}
		}
		if (HudManager.mouseClicked(mx, my, event.button())) {
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (HudManager.isDragging()) {
			HudManager.mouseMoved(event.x(), event.y());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (HudManager.mouseReleased(event.x(), event.y(), event.button())) {
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		HudManager.endDrag();
		ConfigManager.saveAsync();
		if (this.minecraft != null) {
			this.minecraft.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
