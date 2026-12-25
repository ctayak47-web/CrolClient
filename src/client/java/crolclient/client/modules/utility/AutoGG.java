package crolclient.client.modules.utility;

import crolclient.client.anim.ToastManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.module.setting.StringSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class AutoGG extends Module {
	public final StringSetting message = add(new StringSetting("Message", "gg wp"));
	public final NumberSetting cooldown = add(new NumberSetting("Cooldown", 4.0, 1.0, 20.0, 0.5, "s"));
	public final BooleanSetting touchButton = add(new BooleanSetting("Touch Button", true));
	private long lastSendMs;

	public AutoGG() {
		super("AutoGG", "Quick-send GG phrase with anti-spam cooldown", Category.UTILITY, false);
	}

	public static AutoGG instance() {
		return ModuleManager.get(AutoGG.class);
	}

	public void sendNow() {
		long now = System.currentTimeMillis();
		if (now - lastSendMs < (long) (cooldown.get() * 1000.0)) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.player.connection == null) return;
		String msg = message.get().trim();
		if (msg.isEmpty()) return;
		lastSendMs = now;
		if (msg.startsWith("/")) {
			mc.player.connection.sendCommand(msg.substring(1));
		} else {
			mc.player.connection.sendChat(msg);
		}
		ToastManager.show(ToastManager.Type.INFO, "AutoGG", "Sent: " + msg, 1200L);
	}

	public static void renderTouchButton(GuiGraphics g, int sw, int sh) {
		AutoGG ag = instance();
		if (ag == null || !ag.enabled || !ag.touchButton.isEnabled()) return;
		float w = 34f, h = 22f;
		float x = sw - w - 14f;
		float y = sh * 0.56f + 40f;
		CrolDraw.glassPanel(g, x, y, w, h, 7f, 0.90f);
		SdfRenderer.outline(g, x, y, w, h, 7f, CrolDraw.withAlpha(ThemeManager.accentEndRgb(), 0.62f));
		float tw = MsdfText.width("GG", 8.0f);
		MsdfText.drawBold(g, "GG", x + (w - tw) * 0.5f, y + (h - 8.0f) * 0.5f, 8.0f, ThemeManager.textPrimary());
	}

	public static boolean handleTouchClick(double mx, double my, int sw, int sh) {
		AutoGG ag = instance();
		if (ag == null || !ag.enabled || !ag.touchButton.isEnabled()) return false;
		float w = 34f, h = 22f;
		float x = sw - w - 14f;
		float y = sh * 0.56f + 40f;
		if (mx >= x && mx <= x + w && my >= y && my <= y + h) {
			ag.sendNow();
			return true;
		}
		return false;
	}
}
