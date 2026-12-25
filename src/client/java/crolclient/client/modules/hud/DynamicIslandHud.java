package crolclient.client.modules.hud;

import crolclient.client.anim.AnimUtil;
import crolclient.client.anim.ToastManager;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.media.LyricsManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class DynamicIslandHud extends Module {
	private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
	public final BooleanSetting showLyrics = add(new BooleanSetting("Show Lyrics", true));
	public final BooleanSetting showGlow = add(new BooleanSetting("Soft Glow", true));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.75, 1.35, 0.05, "x"));

	private float curW = 148f;
	private float curH = 22f;

	public DynamicIslandHud() {
		super("DynamicIsland", "Top-center pill for clock, music, lyrics and toasts", Category.HUD);
		HudManager.register(new HudElement("DynamicIsland", this, 320f, 6f) {
			@Override public float width() { return curW * scale.getFloat(); }
			@Override public float height() { return curH * scale.getFloat(); }
			@Override public float clampedX(int sw) { return (sw - width()) * 0.5f; }
			@Override public void render(GuiGraphics g, float dx, float dy, float alpha) {
				renderIsland(g, dx, dy, alpha);
			}
		});
	}

	@Override protected boolean defaultEnabled() { return true; }

	private void renderIsland(GuiGraphics g, float dx, float dy, float alpha) {
		Minecraft mc = Minecraft.getInstance();
		ToastManager.Toast toast = ToastManager.current();
		String lyric = showLyrics.isEnabled() ? LyricsManager.currentLine() : "";
		boolean mediaActive = LocalAudioPlayer.isPlaying() || LyricsManager.isTimerRunning() || !lyric.isEmpty();

		float targetW;
		float targetH;
		String line1;
		String line2 = "";
		int dotColor = ThemeManager.accentHoverRgb();

		if (toast != null) {
			line1 = toast.title() + " · " + toast.detail();
			targetW = Math.max(120f, MsdfText.width(line1, 9f) + 34f);
			targetH = 24f;
			dotColor = switch (toast.type()) {
				case ENABLE -> 0x4EA375;
				case DISABLE -> 0xA85858;
				case CONFIG -> 0x6296BA;
				case WARNING -> 0xC99E57;
				default -> ThemeManager.accentHoverRgb();
			};
		} else if (mediaActive) {
			String track = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
			line1 = track;
			line2 = lyric.isEmpty() ? LyricsManager.status() : lyric;
			targetW = Math.max(176f, Math.min(340f, Math.max(MsdfText.width(line1, 8.8f), MsdfText.width(line2, 8.2f)) + 34f));
			targetH = 34f;
			dotColor = 0x5CC28C;
		} else {
			int fps = mc != null ? mc.getFps() : 0;
			line1 = "CrolClient  ·  " + fps + " FPS  ·  " + LocalTime.now().format(TIME_FMT);
			targetW = Math.max(146f, MsdfText.width(line1, 8.8f) + 28f);
			targetH = 22f;
		}

		curW = AnimUtil.approach(curW, targetW, 12f);
		curH = AnimUtil.approach(curH, targetH, 12f);

		float s = scale.getFloat();
		float w = curW * s;
		float h = curH * s;
		float r = h * 0.5f;

		if (showGlow.isEnabled()) {
			CrolDraw.glow(g, dx, dy, w, h, r, dotColor, 0.22f * alpha);
		}
		CrolDraw.glassPanel(g, dx, dy, w, h, r, alpha);

		// Status accent dot
		float dotSize = 6f * s;
		SdfRenderer.rect(g, dx + 9f * s, dy + (mediaActive && toast == null ? 10f * s : (h - dotSize) * 0.5f), dotSize, dotSize, dotSize * 0.5f, CrolDraw.withAlpha(dotColor, alpha));

		if (mediaActive && toast == null) {
			MsdfText.drawBold(g, line1, dx + 20f * s, dy + 6.5f * s, 8.6f * s, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
			MsdfText.draw(g, line2, dx + 20f * s, dy + 17.5f * s, 7.8f * s, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			// Progress bar
			float barX = dx + 18f * s;
			float barY = dy + h - 4.5f * s;
			float barW = w - 36f * s;
			SdfRenderer.rect(g, barX, barY, barW, 2f * s, 1f * s, CrolDraw.withAlpha(0xFFFFFF, 0.14f * alpha));
			float prog = LyricsManager.progress();
			if (prog > 0.005f) {
				SdfRenderer.rect(g, barX, barY, barW * prog, 2f * s, 1f * s, CrolDraw.withAlpha(dotColor, 0.90f * alpha));
			}
		} else {
			MsdfText.drawCentered(g, line1, dx + w * 0.5f + 4f * s, dy + (h - 8.8f * s) * 0.5f, 8.8f * s, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		}
	}
}
