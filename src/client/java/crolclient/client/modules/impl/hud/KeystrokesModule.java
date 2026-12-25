package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.CpsTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Keystrokes: W A S D, LMB, RMB, Space + CPS. Floating or Grouped, 3.5px gaps, 0.94 press scale. */
public final class KeystrokesModule extends Module {
	public final ModeSetting layout = add(new ModeSetting("Layout", "Grouped", "Grouped", "Floating"));
	public final BooleanSetting showCps = add(new BooleanSetting("CPS", true));
	public final BooleanSetting showSpace = add(new BooleanSetting("Space", true));
	public final KeystrokesHud keys;

	public KeystrokesModule() {
		super("Keystrokes", "Keyboard and mouse display with CPS", Category.HUD);
		this.keys = new KeystrokesHud(this);
		HudManager.register(keys);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static KeystrokesModule instance() {
		return crolclient.client.modules.ModuleManager.get(KeystrokesModule.class);
	}

	public static final class KeystrokesHud extends HudElement {
		private static final float KEY = 24f;
		private static final float GAP = 3.5f;

		public KeystrokesHud(KeystrokesModule module) {
			super("keystrokes", module, 14f, 150f);
		}

		@Override
		public float width() {
			return KEY * 3f + GAP * 2f + 8f;
		}

		@Override
		public float height() {
			KeystrokesModule m = (KeystrokesModule) module;
			float h = KEY * 3f + GAP * 2f + 8f + (m.showSpace.get() ? KEY + GAP : 0f) + (m.showCps.get() ? 14f : 0f);
			return h;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			KeystrokesModule m = (KeystrokesModule) module;
			Minecraft mc = mc();
			if (mc.player == null || mc.options == null) {
				return;
			}
			boolean floating = m.layout.is("Floating");
			float pad = 4f;
			if (!floating) {
				Draw.panel(g, 0f, 0f, width(), height(), corner(height()), alpha * 0.9f);
			}
			float ox = pad;
			float oy = pad;
			float w = KEY;
			boolean wDown = mc.options.keyUp.isDown();
			boolean aDown = mc.options.keyLeft.isDown();
			boolean sDown = mc.options.keyDown.isDown();
			boolean dDown = mc.options.keyRight.isDown();
			boolean lmb = mc.options.keyAttack.isDown();
			boolean rmb = mc.options.keyUse.isDown();
			boolean space = mc.options.keyJump.isDown();

			key(g, "W", ox + KEY + GAP, oy, w, wDown, alpha, floating);
			float row2 = oy + KEY + GAP;
			key(g, "A", ox, row2, w, aDown, alpha, floating);
			key(g, "S", ox + KEY + GAP, row2, w, sDown, alpha, floating);
			key(g, "D", ox + KEY * 2f + GAP * 2f, row2, w, dDown, alpha, floating);
			float row3 = row2 + KEY + GAP;
			key(g, "LMB", ox, row3, w, lmb, alpha, floating);
			key(g, "RMB", ox + KEY * 2f + GAP * 2f, row3, w, rmb, alpha, floating);
			// center slot shows nothing (keeps WASD/LMB-RMB grid aligned, no overlaps)
			float y = row3 + KEY + GAP;
			if (m.showSpace.get()) {
				key(g, "SPACE", ox, y, KEY * 3f + GAP * 2f, space, alpha, floating);
				y += KEY + GAP;
			}
			if (m.showCps.get()) {
				String cps = "CPS " + CpsTracker.leftCps() + " / " + CpsTracker.rightCps();
				Text.drawCentered(g, cps, ox + (KEY * 3f + GAP * 2f) * 0.5f, y + 4.5f, 6.2f, Theme.withAlpha(Theme.textDimRgb(), alpha));
			}
		}

		private void key(GuiGraphics g, String label, float x, float y, float size, boolean down, float alpha, boolean floating) {
			float press = down ? 0.94f : 1f;
			float inset = size * (1f - press) * 0.5f;
			float kx = x + inset;
			float ky = y + inset;
			float ks = size * press;
			float r = Math.min(7f, corner(size));
			if (floating) {
				Draw.panel(g, kx, ky, ks, ks, r, alpha);
			}
			if (down) {
				SdfRenderer.shadow(g, kx, ky, ks, ks, r, Theme.withAlpha(Theme.accentEnd(), 0.3f * alpha));
				SdfRenderer.rect(g, kx, ky, ks, ks, r, Theme.withAlpha(Theme.accent(0.35f), 0.82f * alpha));
				SdfRenderer.outline(g, kx, ky, ks, ks, r, Theme.withAlpha(Theme.accentEnd(), 0.55f * alpha));
			} else if (!floating) {
				SdfRenderer.rect(g, kx, ky, ks, ks, r, Theme.withAlpha(0xFFFFFF, 0.06f * alpha));
				SdfRenderer.outline(g, kx, ky, ks, ks, r, Theme.withAlpha(Theme.borderRgb(), 0.16f * alpha));
			}
			float fs = label.length() > 2 ? 5.4f : 7.2f;
			Text.drawCentered(g, label, kx + ks * 0.5f, ky + ks * 0.5f, fs, Theme.withAlpha(down ? 0xFFFFFF : Theme.textRgb(), alpha));
		}
	}
}
