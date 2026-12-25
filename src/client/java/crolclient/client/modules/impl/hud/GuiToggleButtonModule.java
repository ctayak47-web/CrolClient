package crolclient.client.modules.impl.hud;

import crolclient.client.gui.ClickGuiScreen;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Draggable round glass "C" button that opens the ClickGUI (for touch devices). */
public final class GuiToggleButtonModule extends Module {
	public final BooleanSetting showButton = add(new BooleanSetting("Show Button", true));
	public final ButtonHud button;

	public GuiToggleButtonModule() {
		super("Gui Toggle Button", "Floating glass button that opens the CrolClient menu", Category.HUD);
		this.button = new ButtonHud(this);
		HudManager.register(button);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static GuiToggleButtonModule instance() {
		return crolclient.client.modules.ModuleManager.get(GuiToggleButtonModule.class);
	}

	public static boolean isShown() {
		GuiToggleButtonModule m = instance();
		return m != null && m.enabled && m.showButton.get();
	}

	public static final class ButtonHud extends HudElement {
		private static final float SIZE = 30f;

		public ButtonHud(GuiToggleButtonModule module) {
			super("toggle_button", module, 14f, 110f);
		}

		@Override
		public float width() {
			return SIZE;
		}

		@Override
		public float height() {
			return SIZE;
		}

		@Override
		public boolean isVisible() {
			GuiToggleButtonModule m = (GuiToggleButtonModule) module;
			return m.enabled && m.showButton.get();
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			float r = SIZE * 0.5f;
			Draw.glow(g, 0f, 0f, SIZE, SIZE, r, Theme.accent(0.4f), 0.35f * alpha);
			Draw.panel(g, 0f, 0f, SIZE, SIZE, corner(SIZE), alpha);
			Draw.ring(g, r, r, r - 1.6f, 1.4f, Theme.withAlpha(Theme.accentEnd(), 0.55f * alpha));
			Text.drawCenteredBold(g, "C", r, r + 0.5f, 11.5f, Theme.withAlpha(Theme.textRgb(), alpha));
			Draw.circle(g, SIZE - 7.5f, 7.5f, 2.2f, Theme.withAlpha(Theme.accentEnd(), 0.9f * alpha));
		}

		public boolean hitTest(double mx, double my) {
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.player == null || mc.screen != null || mc.options.hideGui) {
				return false;
			}
			if (!isVisible() || anim <= 0.3f) {
				return false;
			}
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			float s = scale.getFloat();
			float ex = clampedX(sw);
			float ey = clampedY(sh);
			float pad = 6f;
			return mx >= ex - pad && mx <= ex + SIZE * s + pad && my >= ey - pad && my <= ey + SIZE * s + pad;
		}
	}
}
