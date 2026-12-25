package crolclient.client.modules.impl.hud;

import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.hud.ToastManager;
import crolclient.client.media.MediaManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.Ids;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Dynamic Island: top-center pill with smooth lerp. Idle: logo + FPS + time.
 * Music: title, artist, progress and subtitle line. Shows toasts with soft glow.
 */
public final class DynamicIslandModule extends Module {
	public final BooleanSetting showLogo = add(new BooleanSetting("Logo", true));
	public final BooleanSetting showFps = add(new BooleanSetting("FPS", true));
	public final BooleanSetting showTime = add(new BooleanSetting("Time", true));
	public final BooleanSetting showMusic = add(new BooleanSetting("Music", true));
	public final BooleanSetting showLyrics = add(new BooleanSetting("Subtitles", true));
	public final BooleanSetting showToasts = add(new BooleanSetting("Toasts", true));
	public final BooleanSetting glow = add(new BooleanSetting("Glow", true));
	public final IslandHud island;

	public DynamicIslandModule() {
		super("Dynamic Island", "Top pill: logo, FPS, time, music, subtitles and toasts", Category.HUD);
		this.island = new IslandHud(this);
		HudManager.register(island);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static DynamicIslandModule instance() {
		return crolclient.client.modules.ModuleManager.get(DynamicIslandModule.class);
	}

	public static final class IslandHud extends HudElement {
		private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
		private float curW = 120f;
		private float curH = 26f;
		private float musicAnim;
		private float toastAnim;

		public IslandHud(DynamicIslandModule module) {
			super("dynamic_island", module, 0f, 8f);
		}

		@Override
		public boolean autoCenterX() {
			return true;
		}

		@Override
		public float width() {
			return curW;
		}

		@Override
		public float height() {
			return curH;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			DynamicIslandModule m = (DynamicIslandModule) module;
			Minecraft mc = mc();
			float dt = HudManager.dt();
			boolean toast = m.showToasts.get() && ToastManager.latest() != null;
			boolean music = !toast && m.showMusic.get() && MediaManager.hasTrack();
			boolean lyric = music && m.showLyrics.get() && !MediaManager.lyricNow().isBlank();
			toastAnim += ((toast ? 1f : 0f) - toastAnim) * (1f - (float) Math.exp(-10f * dt));
			musicAnim += ((music ? 1f : 0f) - musicAnim) * (1f - (float) Math.exp(-9f * dt));

			float targetW;
			float targetH;
			if (toast) {
				ToastManager.Toast t = ToastManager.latest();
				float tw = Math.max(Text.width(t.title, 6.6f), Text.width(Text.trim(t.text, 6.2f, 150f), 6.2f));
				targetW = Math.min(210f, 54f + tw + 14f);
				targetH = 30f;
			} else if (music) {
				targetW = 196f;
				targetH = lyric ? 47f : 38f;
			} else {
				float w = 0f;
				if (m.showLogo.get()) {
					w += 20f + Text.width("CrolClient", 7f) + 8f;
				}
				if (m.showFps.get()) {
					w += 30f;
				}
				if (m.showTime.get()) {
					w += 34f;
				}
				targetW = Math.max(64f, w + 16f);
				targetH = 26f;
			}
			float k = 1f - (float) Math.exp(-12f * dt * Theme.animSpeed);
			curW += (targetW - curW) * k;
			curH += (targetH - curH) * k;
			float w = curW;
			float h = curH;
			float r = h * 0.5f;
			if (m.glow.get()) {
				Draw.glow(g, 0f, 0f, w, h, r, Theme.accent(0.4f), 0.3f * alpha);
			}
			Draw.panel(g, 0f, 0f, w, h, corner(h), alpha);

			if (toast && toastAnim > 0.05f) {
				ToastManager.Toast t = ToastManager.latest();
				float a = alpha * t.alpha() * Easing.clamp01(toastAnim);
				renderToast(g, t, w, h, a);
			} else if (music && musicAnim > 0.05f) {
				float a = alpha * Easing.clamp01(musicAnim);
				renderMusic(g, m, w, h, lyric, a);
			} else {
				float a = alpha * (1f - Math.max(toastAnim, musicAnim));
				renderIdle(g, m, w, h, a);
			}
		}

		private void renderIdle(GuiGraphics g, DynamicIslandModule m, float w, float h, float a) {
			if (a <= 0.02f) {
				return;
			}
			float cy = h * 0.5f;
			float x = 10f;
			if (m.showLogo.get()) {
				Draw.image(g, Ids.id("textures/ui/logo.png"), x, cy - 7f, 14f, 14f, 4f, Theme.withAlpha(0xFFFFFF, a));
				x += 18f;
				Text.draw(g, "CrolClient", x, cy - 0.45f * 7f, 7f, Theme.withAlpha(Theme.textRgb(), a));
				x += Text.width("CrolClient", 7f) + 8f;
			}
			if (m.showFps.get()) {
				int fps = Minecraft.getInstance().getFps();
				String s = fps + " fps";
				Text.draw(g, s, x, cy - 0.45f * 6.4f, 6.4f, Theme.withAlpha(Theme.accentEnd(), a));
				x += Text.width(s, 6.4f) + 8f;
			}
			if (m.showTime.get()) {
				String t = LocalTime.now().format(TIME_FMT);
				float tw = Text.width(t, 6.4f);
				Text.draw(g, t, w - tw - 11f, cy - 0.45f * 6.4f, 6.4f, Theme.withAlpha(Theme.textDimRgb(), a));
			}
		}

		private void renderMusic(GuiGraphics g, DynamicIslandModule m, float w, float h, boolean lyric, float a) {
			String title = Text.trim(MediaManager.title(), 6.8f, w - 62f);
			String artist = Text.trim(MediaManager.artist(), 6f, w - 62f);
			Draw.image(g, Ids.id("textures/ui/widgets/icons/speedometer.png"), 9f, h * 0.5f - 7f, 14f, 14f, 4f, Theme.withAlpha(Theme.accentEnd(), a));
			Text.draw(g, title, 28f, 6.5f, 6.8f, Theme.withAlpha(Theme.textRgb(), a));
			if (!artist.isBlank()) {
				Text.drawRight(g, artist, w - 10f, 6.5f + 3.1f, 6f, Theme.withAlpha(Theme.textDimRgb(), a));
			}
			float barY = lyric ? 20f : h - 11f;
			float barX = 12f;
			float barW = w - 24f;
			drawProgress(g, barX, barY, barW, 3f, MediaManager.progress(), a);
			if (lyric) {
				String l = Text.trim(MediaManager.lyricNow(), 6.2f, w - 16f);
				Text.drawCentered(g, l, w * 0.5f, h - 10.5f, 6.2f, Theme.withAlpha(Theme.textRgb(), a * 0.95f));
			}
		}

		private void renderToast(GuiGraphics g, ToastManager.Toast t, float w, float h, float a) {
			String icon = switch (t.type) {
				case MUSIC -> "\uE003";
				case SUCCESS -> "\uE001";
				case WARN -> "\uE004";
				case ERROR -> "\uE005";
				default -> "\uE002";
			};
			int tint = switch (t.type) {
				case WARN -> 0xE0B36A;
				case ERROR -> 0xE06A6A;
				case SUCCESS -> Theme.SUCCESS;
				default -> Theme.accentEnd();
			};
			Text.icon(g, icon, 11f, h * 0.5f - 5f, 10f, Theme.withAlpha(tint, a));
			Text.drawBold(g, t.title, 27f, 6f, 6.4f, Theme.withAlpha(Theme.textRgb(), a));
			Text.draw(g, Text.trim(t.text, 6.2f, w - 40f), 27f, 15f, 6.2f, Theme.withAlpha(Theme.textDimRgb(), a));
		}

		private void drawProgress(GuiGraphics g, float x, float y, float w, float h, float frac, float a) {
			float f = Easing.clamp01(frac);
			Draw.fill(g, x, y, w, h, h * 0.5f, Theme.withAlpha(0xFFFFFF, 0.12f * a));
			if (f > 0.002f) {
				Draw.fill(g, x, y, Math.max(h, w * f), h, h * 0.5f, Theme.withAlpha(Theme.accentEnd(), 0.9f * a));
				Draw.circle(g, x + Math.max(h, w * f) - h * 0.5f, y + h * 0.5f, h * 0.9f, Theme.withAlpha(0xFFFFFF, 0.9f * a));
			}
		}
	}
}
