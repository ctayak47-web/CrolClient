package crolclient.client.gui;

import crolclient.client.audio.SoundManager;
import crolclient.client.media.MediaManager;
import crolclient.client.render.GuiBlur;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.HudClipRect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * CrolPauseScreen: real Kawase blur (GuiBlur, falls back to a dark SDF overlay in Lite mode
 * or when blur is off), glass card with Continue / CrolClient Menu / Options / Achievements /
 * Statistics / Exit to Menu and a live Media widget (track, progress, lyric, Prev/Play/Next).
 */
public final class CrolPauseScreen extends Screen {
	private static final class Hit {
		final int kind;
		float x, y, w, h;

		Hit(int kind) {
			this.kind = kind;
		}
	}

	private final List<Hit> hits = new ArrayList<>();
	private final float[] bx = new float[6];
	private final float[] by = new float[6];
	private final float[] bw = new float[6];
	private final float[] bh = new float[6];
	private long lastNanos = System.nanoTime();
	private float fade;

	public CrolPauseScreen() {
		super(Component.literal("Game Paused"));
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// custom backdrop; blur comes from GuiBlur / glass panels
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		fade += (1f - fade) * (1f - (float) Math.exp(-12f * dt));
		boolean blurActive = Theme.quality != Theme.Quality.LITE && Theme.blurStrength > 0.001f && GuiBlur.available();
		if (blurActive) {
			GuiBlur.request();
			SdfRenderer.rect(g, 0f, 0f, width, height, 0f, Theme.withAlpha(0x030605, 0.34f * fade));
		} else {
			// Lite fallback: soft dark SDF overlay instead of blur
			SdfRenderer.rect(g, 0f, 0f, width, height, 0f, Theme.withAlpha(0x030605, 0.62f * fade));
			SdfRenderer.gradient(g, 0f, 0f, width, height * 0.6f, 0f, Theme.withAlpha(Theme.accentStart(), 0.22f * fade));
		}
		hits.clear();
		float a = fade;
		float cardW = Math.min(width - 20f, 268f);
		float cardH = Math.min(height - 12f, 208f);
		float cardX = (width - cardW) * 0.5f;
		float cardY = Math.max(6f, (height - cardH) * 0.5f);
		Draw.glow(g, cardX - 8f, cardY - 8f, cardW + 16f, cardH + 16f, 24f, Theme.accentStart(), 0.2f * a);
		Draw.panel(g, cardX, cardY, cardW, cardH, 16f, a);

		// title
		Text.drawBold(g, "Game Paused", cardX + 14f, cardY + 11f, 11f, Theme.withAlpha(Theme.textRgb(), a));
		String badge = "CrolClient";
		float badW = Text.width(badge, 5.6f) + 12f;
		Draw.surface(g, cardX + cardW - badW - 12f, cardY + 11f, badW, 13f, 6.5f, Theme.accent(0.4f), 0.32f, a);
		Text.drawCentered(g, badge, cardX + cardW - badW * 0.5f - 12f, cardY + 17.5f, 5.6f, Theme.withAlpha(Theme.accentEnd(), a));

		// buttons
		float x0 = cardX + 12f;
		float top = cardY + 30f;
		float fullW = cardW - 24f;
		float halfW = (fullW - 6f) * 0.5f;
		float h = 24f;
		float gap = 5f;
		bx[0] = x0;
		by[0] = top;
		bw[0] = fullW;
		bh[0] = h;
		bx[1] = x0;
		by[1] = top + (h + gap);
		bw[1] = halfW;
		bh[1] = h;
		bx[2] = x0 + halfW + 6f;
		by[2] = by[1];
		bw[2] = halfW;
		bh[2] = h;
		bx[3] = x0;
		by[3] = top + (h + gap) * 2f;
		bw[3] = halfW;
		bh[3] = h;
		bx[4] = x0 + halfW + 6f;
		by[4] = by[3];
		bw[4] = halfW;
		bh[4] = h;
		bx[5] = x0;
		by[5] = top + (h + gap) * 3f;
		bw[5] = fullW;
		bh[5] = h;
		String[] labels = {"Continue Game", "CrolClient Menu", "Options", "Achievements", "Statistics", "Exit to Menu"};
		String[] icons = {"\uE003", "\uE001", "\uE004", "\uE002", "\uE0BA", "\uE005"};
		for (int i = 0; i < 6; i++) {
			boolean hov = mouseX >= bx[i] && mouseX <= bx[i] + bw[i] && mouseY >= by[i] && mouseY <= by[i] + bh[i];
			if (i == 0) {
				Draw.glow(g, bx[i], by[i], bw[i], bh[i], 9f, Theme.accentEnd(), (hov ? 0.4f : 0.22f) * a);
				Draw.surface(g, bx[i], by[i], bw[i], bh[i], 9f, Theme.accent(0.4f), hov ? 0.62f : 0.45f, a);
				Draw.accentOutline(g, bx[i], by[i], bw[i], bh[i], 9f, 0.9f, a);
			} else if (i == 5) {
				Draw.surface(g, bx[i], by[i], bw[i], bh[i], 9f, Theme.DANGER, hov ? 0.32f : 0.14f, a);
			} else {
				Draw.surface(g, bx[i], by[i], bw[i], bh[i], 9f, 0xFFFFFF, hov ? 0.16f : 0.06f, a);
				if (hov) {
					Draw.accentOutline(g, bx[i], by[i], bw[i], bh[i], 9f, 0.7f, a);
				}
			}
			float cy = by[i] + bh[i] * 0.5f;
			Text.icon(g, icons[i], bx[i] + 8f, cy - 4.2f, 8.4f, Theme.withAlpha(i == 0 || hov ? 0xFFFFFF : Theme.textDimRgb(), a));
			Text.draw(g, labels[i], bx[i] + 21f, cy - 0.45f * 6.9f, 6.9f, Theme.withAlpha(Theme.textRgb(), a));
			Hit hit = new Hit(i);
			hit.x = bx[i];
			hit.y = by[i];
			hit.w = bw[i];
			hit.h = bh[i];
			hits.add(hit);
		}

		// live media widget
		float mw = fullW;
		float mh = 46f;
		float mx = x0;
		float my = top + (h + gap) * 4f - 1f;
		if (my + mh > cardY + cardH - 4f) {
			mh = Math.max(30f, cardY + cardH - 4f - my);
		}
		Draw.surface(g, mx, my, mw, mh, 10f, Theme.accent(0.3f), 0.2f, a);
		Draw.outline(g, mx, my, mw, mh, 10f, Theme.withAlpha(Theme.borderRgb(), 0.12f * a));
		// prev / play / next (28x28 touch targets at right)
		float btnS = 22f;
		float pnx = mx + mw - btnS * 3f - 8f;
		float pny = my + (mh - btnS) * 0.5f;
		int[] kinds = {20, 21, 22};
		String[] glyph = {"\uE010", MediaManager.playing() ? "\uE012" : "\uE003", "\uE011"};
		for (int i = 0; i < 3; i++) {
			float bbx = pnx + i * (btnS + 2f);
			boolean hov = mouseX >= bbx && mouseX <= bbx + btnS && mouseY >= pny && mouseY <= pny + btnS;
			Draw.surface(g, bbx, pny, btnS, btnS, btnS * 0.5f, i == 1 ? Theme.accentEnd() : 0xFFFFFF, hov ? 0.45f : (i == 1 ? 0.32f : 0.07f), a);
			Text.drawCentered(g, glyph[i], bbx + btnS * 0.5f, pny + btnS * 0.5f, 7f, Theme.withAlpha(0xFFFFFF, a));
			Hit hit = new Hit(kinds[i]);
			hit.x = bbx;
			hit.y = pny;
			hit.w = btnS;
			hit.h = btnS;
			hits.add(hit);
		}
		float infoW = mw - btnS * 3f - 22f;
		String title = MediaManager.hasTrack() ? MediaManager.title() : "No track playing";
		String artist = MediaManager.hasTrack() && !MediaManager.artist().isBlank() ? MediaManager.artist() : "config/crolclient/music";
		Text.draw(g, Text.trim(title, 6.6f, infoW), mx + 8f, my + 5f, 6.6f, Theme.withAlpha(MediaManager.hasTrack() ? Theme.textRgb() : Theme.textDimRgb(), a));
		Text.draw(g, Text.trim(artist, 5.4f, infoW), mx + 8f, my + 15f, 5.4f, Theme.withAlpha(Theme.textDimRgb(), a));
		// progress
		float pr = MediaManager.progress();
		float pbx = mx + 8f;
		float pbW = infoW;
		float pby = my + 26f;
		Draw.fill(g, pbx, pby, pbW, 3f, 1.5f, Theme.withAlpha(0xFFFFFF, 0.1f * a));
		if (pr > 0.005f) {
			Draw.fill(g, pbx, pby, Math.max(3f, pbW * pr), 3f, 1.5f, Theme.withAlpha(Theme.accentEnd(), 0.95f * a));
		}
		HudClipRect clip = new HudClipRect(mx, my, infoW + 12f, mh);
		String lyric = MediaManager.lyricNow();
		String line = lyric != null && !lyric.isBlank() ? lyric : (MediaManager.lyricsPending() ? "Loading lyrics..." : "No lyric line");
		Text.draw(g, Text.trim(line, 5.4f, pbW), pbx, pby + 6f, 5.4f, Theme.withAlpha(lyric != null && !lyric.isBlank() ? Theme.accentEnd() : Theme.textDimRgb(), a * 0.9f));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		for (Hit h : hits) {
			if (mx >= h.x && mx <= h.x + h.w && my >= h.y && my <= h.y + h.h) {
				click(h.kind);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void click(int kind) {
		if (minecraft == null) {
			return;
		}
		switch (kind) {
			case 0 -> {
				SoundManager.settingsClose();
				minecraft.setScreen(null);
			}
			case 1 -> {
				SoundManager.settingsOpen();
				minecraft.setScreen(new ClickGuiScreen(this));
			}
			case 2 -> {
				SoundManager.settingsOpen();
				minecraft.setScreen(new OptionsScreen(this, minecraft.options));
			}
			case 3 -> {
				SoundManager.click();
				if (minecraft.player != null && minecraft.player.connection != null) {
					minecraft.setScreen(new AdvancementsScreen(minecraft.player.connection.getAdvancements(), this));
				}
			}
			case 4 -> {
				SoundManager.click();
				if (minecraft.player != null) {
					minecraft.setScreen(new StatsScreen(this, minecraft.player.getStats()));
				}
			}
			case 5 -> {
				SoundManager.settingsClose();
				try {
					minecraft.disconnect(new CrolTitleScreen(), false);
				} catch (Throwable ignored) {
					minecraft.setScreen(new CrolTitleScreen());
				}
			}
			case 20 -> {
				MediaManager.prev();
				SoundManager.switchLeft();
			}
			case 21 -> {
				MediaManager.toggle();
				SoundManager.click();
			}
			case 22 -> {
				MediaManager.next();
				SoundManager.switchRight();
			}
			default -> {
			}
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
