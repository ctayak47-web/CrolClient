package crolclient.client.hud;

import crolclient.client.config.ConfigManager;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Base class for every HUD element. Each element owns its own Style, Scale, Corner Radius
 * ("Theme" = -1) and Opacity settings, plus x/y stored in the config JSON.
 */
public abstract class HudElement {
	public final String id;
	public final Module module;
	public final float defaultX;
	public final float defaultY;
	public final NumberSetting scale;
	public final NumberSetting opacity;
	public final NumberSetting radius;
	public final ModeSetting style;

	protected float x;
	protected float y;
	protected float anim;

	protected HudElement(String id, Module module, float defaultX, float defaultY) {
		this.id = id;
		this.module = module;
		this.defaultX = defaultX;
		this.defaultY = defaultY;
		this.x = defaultX;
		this.y = defaultY;
		this.anim = module.enabled ? 1f : 0f;
		this.scale = module.add(new NumberSetting("Scale", 1.0, 0.6, 1.6, 0.05));
		this.opacity = module.add(new NumberSetting("Opacity", 1.0, 0.2, 1.0, 0.05));
		this.radius = module.add(new NumberSetting("Corner Radius", -1.0, -1.0, 22.0, 1.0));
		this.style = module.add(new ModeSetting("Style", "Theme", "Theme", "Frosted", "Tinted", "Minimal"));
	}

	public float x() {
		return x;
	}

	public float y() {
		return y;
	}

	public void setPosition(float nx, float ny) {
		if (Float.compare(this.x, nx) != 0 || Float.compare(this.y, ny) != 0) {
			this.x = nx;
			this.y = ny;
			ConfigManager.markDirty();
		}
	}

	public void setPositionSilent(float nx, float ny) {
		this.x = Math.max(0f, nx);
		this.y = Math.max(0f, ny);
	}

	public void resetPosition() {
		setPositionSilent(defaultX, defaultY);
	}

	public void snapAnim() {
		this.anim = module.enabled ? 1f : 0f;
	}

	public boolean isVisible() {
		return module.enabled;
	}

	/** Show in the HUD editor even when disabled (so it can be positioned first). */
	public boolean isEditable() {
		return true;
	}

	/** Keeps the element horizontally centered on screen (e.g. Dynamic Island). */
	public boolean autoCenterX() {
		return false;
	}

	public float width() {
		return 0f;
	}

	public float height() {
		return 0f;
	}

	public float scaledWidth() {
		return width() * scale.getFloat();
	}

	public float scaledHeight() {
		return height() * scale.getFloat();
	}

	public float clampedX(int screenWidth) {
		return Math.max(0f, Math.min(Math.max(0f, screenWidth - scaledWidth()), x));
	}

	public float clampedY(int screenHeight) {
		return Math.max(0f, Math.min(Math.max(0f, screenHeight - scaledHeight()), y));
	}

	/** Element corner radius: custom slider or "as in theme" when -1. */
	protected float corner(float h) {
		float custom = radius.getFloat();
		if (custom < 0f) {
			return Theme.radius(h);
		}
		if (Theme.pillRadius) {
			return h * 0.5f;
		}
		return Math.min(custom, h * 0.5f);
	}

	protected void panel(GuiGraphics g, float px, float py, float w, float h, float r, float alpha) {
		String st = style.get();
		if (st == null || st.equals("Theme")) {
			Draw.panel(g, px, py, w, h, r, alpha);
			return;
		}
		float strength = switch (st) {
			case "Frosted" -> 0.55f * Theme.glassStyle.tintMul;
			case "Tinted" -> 0.78f * Theme.glassStyle.tintMul;
			default -> 0.32f * Theme.glassStyle.tintMul;
		};
		Draw.surface(g, px, py, w, h, r, Theme.tintRgb(), strength, alpha);
	}

	protected float opacity(float animAlpha) {
		return Easing.clamp01(animAlpha * opacity.getFloat());
	}

	protected static Minecraft mc() {
		return Minecraft.getInstance();
	}

	protected static int withAlpha(int rgb, float a) {
		return Theme.withAlpha(rgb, a);
	}

	public abstract void render(GuiGraphics g, float alpha);

	/** Small helper for a text chip value. */
	protected void text(GuiGraphics g, String s, float tx, float ty, float size, int color) {
		Text.draw(g, s, tx, ty, size, color);
	}
}
