package crolclient.client.modules.render;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.GuiGraphics;

public final class DamageNumbers extends Module {
	private record Popup(String text, float xOffset, long bornMs) {}
	private static final List<Popup> POPUPS = new CopyOnWriteArrayList<>();

	public final ColorSetting color = add(new ColorSetting("Color", 0xFF6B6B));

	public DamageNumbers() {
		super("Damage Numbers", "Floating hit markers near crosshair", Category.RENDER, false);
	}

	public static DamageNumbers instance() {
		return ModuleManager.get(DamageNumbers.class);
	}

	public static void spawn(String label) {
		DamageNumbers dn = instance();
		if (dn == null || !dn.enabled) return;
		float jitter = (float) ((Math.random() - 0.5) * 44.0);
		POPUPS.add(new Popup(label, jitter, System.currentTimeMillis()));
		if (POPUPS.size() > 8) POPUPS.remove(0);
	}

	public static void render(GuiGraphics g, int sw, int sh) {
		DamageNumbers dn = instance();
		if (dn == null || !dn.enabled || POPUPS.isEmpty()) return;
		long now = System.currentTimeMillis();
		POPUPS.removeIf(p -> now - p.bornMs() > 750L);
		for (Popup p : POPUPS) {
			float t = (now - p.bornMs()) / 750f;
			float x = sw * 0.5f + p.xOffset();
			float y = sh * 0.5f - 18f - t * 28f;
			MsdfText.drawBoldCentered(g, p.text(), x, y, 8.8f, CrolDraw.withAlpha(dn.color.getRgb(), 1f - t * t));
		}
	}
}
