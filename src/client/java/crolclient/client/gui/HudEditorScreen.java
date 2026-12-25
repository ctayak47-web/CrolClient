package crolclient.client.gui;

import crolclient.client.audio.SoundManager;
import crolclient.client.hud.HudManager;
import crolclient.client.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Full HUD editor: drag any HUD element with mouse or touch, snap to grid/margins/edges. */
public final class HudEditorScreen extends Screen {
	private final Screen parent;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("CrolClient HUD Editor"));
		this.parent = parent;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		HudManager.setEditing(true);
	}

	@Override
	public void removed() {
		HudManager.setEditing(false);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// keep the world visible; HUD editor draws its own glass overlay
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// dim the world with a soft SDF vignette instead of flat fill
		crolclient.client.render.sdf.SdfRenderer.rect(g, 0f, 0f, width, height, 0f, Theme.withAlpha(0x000000, 0.42f));
		HudManager.renderEditor(g, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (HudManager.editorClick(event.x(), event.y())) {
			SoundManager.click();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		HudManager.editorMove(event.x(), event.y());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (HudManager.editorRelease()) {
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_ENTER) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		HudManager.endDrag();
		if (minecraft != null) {
			minecraft.setScreen(parent);
		}
	}
}
