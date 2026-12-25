package crolclient.client.modules.media;

import crolclient.client.media.LyricsManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import net.minecraft.client.gui.GuiGraphics;

public class SkyLyricsModule extends Module {
	private static SkyLyricsModule INSTANCE;
	public final NumberSetting fontSize = add(new NumberSetting("Size", 16.0, 10.0, 28.0, 1.0, "px"));
	public final NumberSetting heightPct = add(new NumberSetting("Height", 0.16, 0.06, 0.40, 0.02));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.85, 0.20, 1.0, 0.05));
	public final ColorSetting color = add(new ColorSetting("Color", 0xF2F5F3));

	public SkyLyricsModule() {
		super("SkyLyrics", "Large translucent synced lyrics in upper sky arc", Category.MEDIA);
		INSTANCE = this;
	}

	public static SkyLyricsModule instance() { return INSTANCE; }

	public static void renderOverlay(GuiGraphics g, int sw, int sh) {
		if (INSTANCE == null || !INSTANCE.enabled) return;
		String line = LyricsManager.currentLine();
		if (line.isEmpty()) return;
		String next = LyricsManager.nextLine();
		float s = INSTANCE.fontSize.getFloat();
		float cy = sh * INSTANCE.heightPct.getFloat();
		float a = INSTANCE.opacity.getFloat();
		int rgb = INSTANCE.color.getRgb();
		MsdfText.drawBoldCentered(g, line, sw * 0.5f, cy, s, CrolDraw.withAlpha(rgb, a));
		if (!next.isEmpty()) {
			MsdfText.drawCentered(g, next, sw * 0.5f, cy + s * 1.25f, s * 0.68f, CrolDraw.withAlpha(rgb, a * 0.42f));
		}
	}
}
