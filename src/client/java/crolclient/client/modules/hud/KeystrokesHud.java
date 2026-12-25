package crolclient.client.modules.hud;

import crolclient.client.anim.AnimUtil;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class KeystrokesHud extends Module {
	private static final Deque<Long> LMB_CLICKS = new ArrayDeque<>();
	private static final Deque<Long> RMB_CLICKS = new ArrayDeque<>();

	public final ModeSetting style = add(new ModeSetting("Style", "Floating", "Floating", "Grouped"));
	public final BooleanSetting showCps = add(new BooleanSetting("CPS", true));
	public final BooleanSetting showSpace = add(new BooleanSetting("Space", true));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.35, 0.05, "x"));

	private final float[] anim = new float[7];

	public KeystrokesHud() {
		super("Keystrokes", "WASD, LMB/RMB, Space and CPS with press animation", Category.HUD);
		HudManager.register(new HudElement("Keystrokes", this, 10f, 130f) {
			@Override public float width() { return 86f * scale.getFloat(); }
			@Override public float height() { return (showSpace.isEnabled() ? 98f : 78f) * scale.getFloat(); }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderKeys(g, dx, dy, alpha);
			}
		});
	}

	public static void recordLeftClick() {
		LMB_CLICKS.addLast(System.currentTimeMillis());
	}

	public static void recordRightClick() {
		RMB_CLICKS.addLast(System.currentTimeMillis());
	}

	private static int countCps(Deque<Long> q) {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!q.isEmpty() && q.peekFirst() < cutoff) q.pollFirst();
		return q.size();
	}

	private void renderKeys(GuiGraphics g, float dx, float dy, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.options == null) return;
		float s = scale.getFloat();
		float k = 26f * s;
		float gap = 4f * s;

		if (style.is("Grouped")) {
			float totalW = k * 3f + gap * 2f + 8f * s;
			float totalH = (showSpace.isEnabled() ? 98f : 78f) * s;
			CrolDraw.glassPanel(g, dx - 4f * s, dy - 4f * s, totalW, totalH, ThemeManager.effectiveRadius(18f), alpha);
		}

		drawKey(g, 0, "W", dx + k + gap, dy, k, k, mc.options.keyUp.isDown(), alpha, s);
		drawKey(g, 1, "A", dx, dy + k + gap, k, k, mc.options.keyLeft.isDown(), alpha, s);
		drawKey(g, 2, "S", dx + k + gap, dy + k + gap, k, k, mc.options.keyDown.isDown(), alpha, s);
		drawKey(g, 3, "D", dx + (k + gap) * 2f, dy + k + gap, k, k, mc.options.keyRight.isDown(), alpha, s);

		float mw = (k * 3f + gap * 2f - gap) * 0.5f;
		float my = dy + (k + gap) * 2f;
		String lmbLabel = showCps.isEnabled() ? "LMB " + countCps(LMB_CLICKS) : "LMB";
		String rmbLabel = showCps.isEnabled() ? "RMB " + countCps(RMB_CLICKS) : "RMB";
		drawKey(g, 4, lmbLabel, dx, my, mw, 20f * s, mc.options.keyAttack.isDown(), alpha, s);
		drawKey(g, 5, rmbLabel, dx + mw + gap, my, mw, 20f * s, mc.options.keyUse.isDown(), alpha, s);

		if (showSpace.isEnabled()) {
			drawKey(g, 6, "—", dx, my + 20f * s + gap, k * 3f + gap * 2f, 16f * s, mc.options.keyJump.isDown(), alpha, s);
		}
	}

	private void drawKey(GuiGraphics g, int idx, String label, float x, float y, float w, float h, boolean down, float alpha, float s) {
		anim[idx] = AnimUtil.approach(anim[idx], down ? 1f : 0f, 20f);
		float a = anim[idx];
		float inset = (1f - (1f - 0.06f * a)) * Math.min(w, h) * 0.5f;
		float rx = x + inset;
		float ry = y + inset;
		float rw = w - inset * 2f;
		float rh = h - inset * 2f;
		float rad = Math.min(7f * s, ThemeManager.effectiveRadius(rh));

		if (style.is("Floating")) {
			CrolDraw.glassPanel(g, rx, ry, rw, rh, rad, alpha);
		} else {
			SdfRenderer.rect(g, rx, ry, rw, rh, rad, CrolDraw.withAlpha(0x16221C, 0.52f * alpha));
		}
		if (a > 0.01f) {
			SdfRenderer.rect(g, rx, ry, rw, rh, rad, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.72f * a * alpha));
		}
		SdfRenderer.outline(g, rx, ry, rw, rh, rad, CrolDraw.withAlpha(0xFFFFFF, (0.12f + 0.18f * a) * alpha));
		float fSize = (label.length() > 3 ? 7.2f : 8.5f) * s;
		MsdfText.drawBoldCentered(g, label, rx + rw * 0.5f, ry + (rh - fSize) * 0.5f, fSize, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
	}
}
