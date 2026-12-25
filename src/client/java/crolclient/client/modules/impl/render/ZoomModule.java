package crolclient.client.modules.impl.render;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Anim;
import crolclient.client.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

/** Zoom: smooth FOV zoom bound to a key (default V) and a draggable touch button for Zalith. */
public final class ZoomModule extends Module {
	public final NumberSetting level = add(new NumberSetting("Level", 3.0, 1.5, 6.0, 0.1));
	public final BooleanSetting smooth = add(new BooleanSetting("Smooth", true));
	private final Anim anim = new Anim(1f, 14f);
	private final ZoomButton button;
	private boolean liteMode;

	public ZoomModule() {
		super("Zoom", "Smooth FOV zoom with key and touch button", Category.RENDER);
		bind.setKeyboard(GLFW.GLFW_KEY_V);
		bind.setMode(crolclient.client.bind.Bind.Mode.HOLD);
		this.button = new ZoomButton(this);
		HudManager.register(button);
	}

	public static ZoomModule instance() {
		return crolclient.client.modules.ModuleManager.get(ZoomModule.class);
	}

	public float currentZoom() {
		return Math.max(1f, anim.get());
	}

	public void setPressed(boolean pressed) {
		liteMode = pressed;
	}

	@Override
	protected void onTick() {
		float target = (enabled || liteMode) ? level.getFloat() : 1f;
		anim.to(target);
		anim.update(HudManager.dt());
		if (liteMode && !enabled) {
			// touch button uses lite flag until released
		}
	}

	@Override
	protected void onDisable() {
		liteMode = false;
	}

	public void touchTick(boolean down) {
		liteMode = down;
	}

	public static final class ZoomButton extends HudElement {
		private static final float SIZE = 30f;
		private boolean down;

		public ZoomButton(ZoomModule module) {
			super("zoom_button", module, 14f, 176f);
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
		public void render(GuiGraphics g, float alpha) {
			ZoomModule m = (ZoomModule) module;
			float r = SIZE * 0.5f;
			boolean active = m.enabled || m.liteMode;
			if (active) {
				Draw.glow(g, 0f, 0f, SIZE, SIZE, r, Theme.accentEnd(), 0.45f * alpha);
			}
			Draw.panel(g, 0f, 0f, SIZE, SIZE, corner(SIZE), alpha);
			if (active) {
				Draw.ring(g, r, r, r - 1.6f, 1.6f, Theme.withAlpha(Theme.accentEnd(), 0.75f * alpha));
			}
			Text.drawCenteredBold(g, "\uE001", r, r, 10f, Theme.withAlpha(active ? 0xFFFFFF : Theme.textRgb(), alpha));
		}

		public boolean isDown() {
			return down;
		}

		public boolean onPress(double mx, double my) {
			ZoomModule m = (ZoomModule) module;
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.player == null || mc.screen != null || mc.options.hideGui) {
				return false;
			}
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			float s = scale.getFloat();
			float ex = clampedX(sw);
			float ey = clampedY(sh);
			if (mx >= ex - 4 && mx <= ex + SIZE * s + 4 && my >= ey - 4 && my <= ey + SIZE * s + 4) {
				down = true;
				m.setPressed(true);
				return true;
			}
			return false;
		}

		public void onRelease() {
			if (down) {
				down = false;
				((ZoomModule) module).setPressed(false);
			}
		}
	}

	/** Keeps the touch button visible even when the module itself is off (its bind toggles zoom). */
	public static boolean onHudPress(double mx, double my) {
		ZoomModule m = instance();
		if (m == null) {
			return false;
		}
		// element opacity/visibility follows the module; allow always when module exists
		return m.button.onPress(mx, my);
	}

	public static void onHudRelease() {
		ZoomModule m = instance();
		if (m != null) {
			m.button.onRelease();
		}
	}
}
