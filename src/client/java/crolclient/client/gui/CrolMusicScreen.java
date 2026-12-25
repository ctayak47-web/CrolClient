package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.media.LyricsManager;
import crolclient.client.media.OnlineMusicSearch;
import crolclient.client.media.OnlineMusicSearch.TrackResult;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.BackgroundManager;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Full-screen Spotify-inspired Dark Green Glass music player for CrolClient.
 * Combines LocalAudioPlayer (.wav/.ogg), OnlineMusicSearch (iTunes API),
 * animated equalizer bars, and live synchronized lyrics via LyricsManager (lrclib.net).
 */
public class CrolMusicScreen extends Screen {
	private final Screen parent;
	private final long startNs = System.nanoTime();
	private float openAnim = 0f;
	private float playBtnHover = 0f;
	private String searchInput = "";
	private boolean searchFocused = false;
	private boolean showOnline = false;

	public CrolMusicScreen(Screen parent) {
		super(Component.literal("CrolMusic"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		LocalAudioPlayer.scan();
	}

	private static String fmtTime(long ms) {
		long totalSec = Math.max(0L, ms / 1000L);
		return String.format("%d:%02d", totalSec / 60L, totalSec % 60L);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 15f);
		float eased = AnimUtil.easeOutCubic(openAnim);
		float t = (System.nanoTime() - startNs) * 1.0e-9f;
		boolean isPlaying = LocalAudioPlayer.isPlaying() || LyricsManager.isTimerRunning();

		BackgroundManager.renderBackground(g, this.width, this.height);
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x030806, 0.48f * eased));

		float panelW = Math.min(640f, this.width - 20f);
		float panelH = Math.min(350f, this.height - 20f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f + (1f - eased) * 10f;
		CrolDraw.glassPanel(g, px, py, panelW, panelH, 16f, eased);

		// Top bar: Brand + Search box + Search button + Back button
		MsdfText.drawBold(g, "CrolMusic", px + 16f, py + 12f, 12.2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), eased));
		float backW = 48f;
		float searchBtnW = 54f;
		float barY = py + 10f;
		float backX = px + panelW - backW - 12f;
		float sBtnX = backX - searchBtnW - 6f;
		float inW = Math.min(200f, Math.max(96f, panelW - 260f));
		float inX = sBtnX - inW - 6f;

		SdfRenderer.rect(g, inX, barY, inW, 21f, 10f, CrolDraw.withAlpha(0x060C09, 0.78f * eased));
		SdfRenderer.outline(g, inX, barY, inW, 21f, 10f, CrolDraw.withAlpha(searchFocused ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (searchFocused ? 0.85f : 0.16f) * eased));
		String inTxt = searchInput.isEmpty() ? "Search song or artist..." : searchInput;
		MsdfText.draw(g, inTxt, inX + 10f, barY + 6.8f, 7.6f, CrolDraw.withAlpha(searchInput.isEmpty() ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), eased));

		boolean sHov = mouseX >= sBtnX && mouseX <= sBtnX + searchBtnW && mouseY >= barY && mouseY <= barY + 21f;
		CrolDraw.button(g, sBtnX, barY, searchBtnW, 21f, 10f, true, sHov ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, "Search", sBtnX + searchBtnW * 0.5f, barY + 6.5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		boolean bHov = mouseX >= backX && mouseX <= backX + backW && mouseY >= barY && mouseY <= barY + 21f;
		CrolDraw.button(g, backX, barY, backW, 21f, 10f, false, bHov ? 1f : 0f, eased);
		MsdfText.drawBoldCentered(g, "Back", backX + backW * 0.5f, barY + 6.5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		// Layout columns
		float bodyY = py + 40f;
		float bodyH = panelH - 52f;
		float sideW = Math.min(156f, panelW * 0.25f);
		float lyricsW = Math.min(182f, panelW * 0.29f);
		float centerW = panelW - sideW - lyricsW - 40f;
		float sideX = px + 12f;
		float centerX = sideX + sideW + 8f;
		float lyricsX = centerX + centerW + 8f;

		// --- LEFT SIDEBAR: Library / Search Results ---
		CrolDraw.card(g, sideX, bodyY, sideW, bodyH, 12f, false, 0f, eased);
		float tabW = (sideW - 18f) * 0.5f;
		CrolDraw.button(g, sideX + 6f, bodyY + 6f, tabW, 18f, 7f, !showOnline, 0f, eased);
		MsdfText.drawBoldCentered(g, "Local", sideX + 6f + tabW * 0.5f, bodyY + 11.5f, 7.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		CrolDraw.button(g, sideX + 12f + tabW, bodyY + 6f, tabW, 18f, 7f, showOnline, 0f, eased);
		MsdfText.drawBoldCentered(g, "Online", sideX + 12f + tabW + tabW * 0.5f, bodyY + 11.5f, 7.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		float listY = bodyY + 32f;
		if (showOnline) {
			List<TrackResult> res = OnlineMusicSearch.results();
			if (res.isEmpty()) {
				MsdfText.drawCentered(g, OnlineMusicSearch.status(), sideX + sideW * 0.5f, listY + 16f, 7.4f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));
			} else {
				for (int i = 0; i < Math.min(6, res.size()); i++) {
					TrackResult tr = res.get(i);
					float ry = listY + i * 38f;
					boolean hov = mouseX >= sideX + 6f && mouseX <= sideX + sideW - 6f && mouseY >= ry && mouseY <= ry + 34f;
					SdfRenderer.rect(g, sideX + 6f, ry, sideW - 12f, 34f, 7f, CrolDraw.withAlpha(hov ? ThemeManager.accentStartRgb() : 0x0B1510, (hov ? 0.34f : 0.60f) * eased));
					String tt = tr.title().length() > 19 ? tr.title().substring(0, 18) + "…" : tr.title();
					String ar = tr.artist().length() > 21 ? tr.artist().substring(0, 20) + "…" : tr.artist();
					MsdfText.drawBold(g, tt, sideX + 12f, ry + 7f, 7.4f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
					MsdfText.draw(g, ar, sideX + 12f, ry + 19f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));
				}
			}
		} else {
			MsdfText.draw(g, "Tracks: " + LocalAudioPlayer.trackCount(), sideX + 10f, listY, 7.4f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));
			MsdfText.draw(g, "Folder: config/", sideX + 10f, listY + 14f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), 0.75f * eased));
			MsdfText.draw(g, "crolclient/music/", sideX + 10f, listY + 25f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), 0.75f * eased));
			MsdfText.draw(g, "Formats: .ogg .wav", sideX + 10f, listY + 40f, 6.8f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.85f * eased));

			// Active track mini pill
			String cur = LocalAudioPlayer.trackName();
			if (cur != null && !cur.isEmpty()) {
				SdfRenderer.rect(g, sideX + 6f, listY + 60f, sideW - 12f, 34f, 8f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.25f * eased));
				SdfRenderer.outline(g, sideX + 6f, listY + 60f, sideW - 12f, 34f, 8f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.45f * eased));
				String shortCur = cur.length() > 18 ? cur.substring(0, 17) + "…" : cur;
				MsdfText.drawBold(g, shortCur, sideX + 12f, listY + 68f, 7.4f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
				MsdfText.draw(g, isPlaying ? "Playing" : "Paused", sideX + 12f, listY + 80f, 6.6f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), eased));
			}

			// Loop toggle pill
			float lpY = bodyY + bodyH - 28f;
			boolean loopOn = LocalAudioPlayer.isLoop();
			CrolDraw.button(g, sideX + 6f, lpY, sideW - 12f, 22f, 8f, loopOn, 0f, eased);
			MsdfText.drawBoldCentered(g, "Loop: " + (loopOn ? "ON" : "OFF"), sideX + sideW * 0.5f, lpY + 7f, 7.4f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		}

		// --- CENTER: Spotify Now Playing Card ---
		CrolDraw.card(g, centerX, bodyY, centerW, bodyH, 12f, false, 0f, eased);
		float artSize = Math.min(116f, Math.min(centerW - 56f, bodyH * 0.44f));
		float artX = centerX + (centerW - artSize) * 0.5f;
		float artY = bodyY + 18f;

		// Album art card with animated emerald equalizer bars
		SdfRenderer.shadow(g, artX, artY + 4f, artSize, artSize, 14f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), (isPlaying ? 0.40f : 0.16f) * eased));
		SdfRenderer.rect(g, artX, artY, artSize, artSize, 14f, CrolDraw.withAlpha(0x0A1610, 0.94f * eased));
		SdfRenderer.gradient(g, artX, artY, artSize, artSize, 14f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.30f * eased));
		SdfRenderer.outline(g, artX, artY, artSize, artSize, 14f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.42f * eased));

		int bars = 9;
		float barGap = 4f;
		float eqW = artSize - 32f;
		float bw = (eqW - barGap * (bars - 1)) / bars;
		float eqBaseY = artY + artSize - 18f;
		for (int i = 0; i < bars; i++) {
			float amp = isPlaying
				? (0.28f + 0.68f * Math.abs((float) Math.sin(t * (3.2f + i * 0.47f) + i * 0.9f)))
				: 0.14f;
			float bh = Math.max(4f, (artSize * 0.56f) * amp);
			float bx = artX + 16f + i * (bw + barGap);
			int barCol = CrolDraw.lerpColor(ThemeManager.accentStartRgb(), ThemeManager.accentHoverRgb(), i / (float) bars);
			SdfRenderer.rect(g, bx, eqBaseY - bh, bw, bh, bw * 0.5f, CrolDraw.withAlpha(barCol, 0.92f * eased));
		}

		// Track Title & Artist
		String trackTitle = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
		String artistName = LyricsManager.currentArtist().isEmpty() ? "CrolClient Audio" : LyricsManager.currentArtist();
		float titleY = artY + artSize + 14f;
		if (trackTitle.length() > 26) trackTitle = trackTitle.substring(0, 25) + "…";
		MsdfText.drawBoldCentered(g, trackTitle, centerX + centerW * 0.5f, titleY, 11.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		MsdfText.drawCentered(g, artistName, centerX + centerW * 0.5f, titleY + 14f, 8.2f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));

		// Progress bar + timestamps
		float progX = centerX + 18f;
		float progW = centerW - 36f;
		float progY = titleY + 34f;
		long posMs = LyricsManager.positionMs();
		long durMs = LocalAudioPlayer.isPlaying() ? Math.max(1L, LocalAudioPlayer.lengthMs()) : LyricsManager.durationMs();
		float frac = Math.max(0f, Math.min(1f, posMs / (float) durMs));

		SdfRenderer.rect(g, progX, progY, progW, 4f, 2f, CrolDraw.withAlpha(0xFFFFFF, 0.16f * eased));
		SdfRenderer.rect(g, progX, progY, Math.max(4f, progW * frac), 4f, 2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), eased));
		float knobX = progX + progW * frac - 4f;
		SdfRenderer.rect(g, knobX, progY - 2f, 8f, 8f, 4f, CrolDraw.withAlpha(0xFFFFFF, eased));
		MsdfText.draw(g, fmtTime(posMs), progX, progY + 8f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));
		String durTxt = fmtTime(durMs);
		MsdfText.draw(g, durTxt, progX + progW - MsdfText.width(durTxt, 6.8f), progY + 8f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));

		// Spotify Controls: Prev | Big Play/Pause Circle | Next
		float ctrlY = bodyY + bodyH - 46f;
		float midX = centerX + centerW * 0.5f;
		float playR = 19f;
		boolean playHov = Math.hypot(mouseX - midX, mouseY - (ctrlY + playR)) <= playR;
		playBtnHover = AnimUtil.approach(playBtnHover, playHov ? 1f : 0f, 16f);

		SdfRenderer.shadow(g, midX - playR, ctrlY, playR * 2f, playR * 2f, playR, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), (0.28f + playBtnHover * 0.25f) * eased));
		SdfRenderer.rect(g, midX - playR, ctrlY, playR * 2f, playR * 2f, playR, CrolDraw.withAlpha(CrolDraw.lerpColor(ThemeManager.accentStartRgb(), ThemeManager.accentHoverRgb(), playBtnHover), eased));
		MsdfText.drawBoldCentered(g, isPlaying ? "||" : ">", midX, ctrlY + 13.5f, 11f, CrolDraw.withAlpha(0x06120B, eased));

		// Prev / Next pills
		CrolDraw.button(g, midX - 66f, ctrlY + 8f, 34f, 22f, 11f, false, 0f, eased);
		MsdfText.drawBoldCentered(g, "<<", midX - 49f, ctrlY + 15f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		CrolDraw.button(g, midX + 32f, ctrlY + 8f, 34f, 22f, 11f, false, 0f, eased);
		MsdfText.drawBoldCentered(g, ">>", midX + 49f, ctrlY + 15f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

		// --- RIGHT: Live Synchronized Lyrics Panel ---
		CrolDraw.card(g, lyricsX, bodyY, lyricsW, bodyH, 12f, false, 0f, eased);
		MsdfText.drawBold(g, "Lyrics", lyricsX + 12f, bodyY + 10f, 9.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		MsdfText.draw(g, LyricsManager.status(), lyricsX + 12f, bodyY + 23f, 6.8f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.85f * eased));

		String curLine = LyricsManager.currentLine();
		String nxtLine = LyricsManager.nextLine();
		float lMidY = bodyY + bodyH * 0.44f;
		if (curLine.isEmpty()) {
			MsdfText.drawCentered(g, "No lyrics loaded", lyricsX + lyricsW * 0.5f, lMidY, 8.0f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));
			MsdfText.drawCentered(g, "Search a song above", lyricsX + lyricsW * 0.5f, lMidY + 14f, 7.0f, CrolDraw.withAlpha(ThemeManager.textSecondary(), 0.72f * eased));
		} else {
			String curTrim = curLine.length() > 26 ? curLine.substring(0, 25) + "…" : curLine;
			MsdfText.drawBoldCentered(g, curTrim, lyricsX + lyricsW * 0.5f, lMidY, 8.6f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), eased));
			if (!nxtLine.isEmpty()) {
				String nxtTrim = nxtLine.length() > 28 ? nxtLine.substring(0, 27) + "…" : nxtLine;
				MsdfText.drawCentered(g, nxtTrim, lyricsX + lyricsW * 0.5f, lMidY + 22f, 7.4f, CrolDraw.withAlpha(ThemeManager.textSecondary(), 0.78f * eased));
			}
		}

		// Sync nudge buttons at bottom of lyrics panel
		float nY = bodyY + bodyH - 28f;
		float nw = (lyricsW - 24f) / 3f;
		CrolDraw.button(g, lyricsX + 8f, nY, nw, 20f, 7f, false, 0f, eased);
		MsdfText.drawBoldCentered(g, "-1s", lyricsX + 8f + nw * 0.5f, nY + 6.5f, 7.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		CrolDraw.button(g, lyricsX + 12f + nw, nY, nw, 20f, 7f, false, 0f, eased);
		MsdfText.drawBoldCentered(g, "0s", lyricsX + 12f + nw * 1.5f, nY + 6.5f, 7.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
		CrolDraw.button(g, lyricsX + 16f + nw * 2f, nY, nw, 20f, 7f, false, 0f, eased);
		MsdfText.drawBoldCentered(g, "+1s", lyricsX + 16f + nw * 2.5f, nY + 6.5f, 7.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));
	}

	private void doSearch() {
		String q = searchInput.trim();
		if (q.isEmpty()) return;
		showOnline = true;
		SoundManager.play(SoundManager.SETTINGS_OPEN);
		OnlineMusicSearch.search(q);
		LyricsManager.fetchFromLrclib("", q);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		float panelW = Math.min(640f, this.width - 20f);
		float panelH = Math.min(350f, this.height - 20f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f;

		float backW = 48f;
		float searchBtnW = 54f;
		float barY = py + 10f;
		float backX = px + panelW - backW - 12f;
		float sBtnX = backX - searchBtnW - 6f;
		float inW = Math.min(200f, Math.max(96f, panelW - 260f));
		float inX = sBtnX - inW - 6f;

		searchFocused = (mx >= inX && mx <= inX + inW && my >= barY && my <= barY + 21f);
		if (searchFocused) return true;
		if (mx >= sBtnX && mx <= sBtnX + searchBtnW && my >= barY && my <= barY + 21f) {
			doSearch();
			return true;
		}
		if (mx >= backX && mx <= backX + backW && my >= barY && my <= barY + 21f) {
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			if (this.minecraft != null) this.minecraft.setScreen(parent);
			return true;
		}

		float bodyY = py + 40f;
		float bodyH = panelH - 52f;
		float sideW = Math.min(156f, panelW * 0.25f);
		float lyricsW = Math.min(182f, panelW * 0.29f);
		float centerW = panelW - sideW - lyricsW - 40f;
		float sideX = px + 12f;
		float centerX = sideX + sideW + 8f;
		float lyricsX = centerX + centerW + 8f;

		// Left sidebar Local / Online switch
		float tabW = (sideW - 18f) * 0.5f;
		if (my >= bodyY + 6f && my <= bodyY + 24f) {
			if (mx >= sideX + 6f && mx <= sideX + 6f + tabW) {
				showOnline = false;
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
			if (mx >= sideX + 12f + tabW && mx <= sideX + 12f + tabW * 2f) {
				showOnline = true;
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}

		if (showOnline) {
			List<TrackResult> res = OnlineMusicSearch.results();
			float listY = bodyY + 32f;
			for (int i = 0; i < Math.min(6, res.size()); i++) {
				float ry = listY + i * 38f;
				if (mx >= sideX + 6f && mx <= sideX + sideW - 6f && my >= ry && my <= ry + 34f) {
					OnlineMusicSearch.selectAndDownload(res.get(i));
					LyricsManager.restartTimer();
					SoundManager.play(SoundManager.SETTINGS_OPEN);
					return true;
				}
			}
		} else {
			float lpY = bodyY + bodyH - 28f;
			if (mx >= sideX + 6f && mx <= sideX + sideW - 6f && my >= lpY && my <= lpY + 22f) {
				LocalAudioPlayer.setLoop(!LocalAudioPlayer.isLoop());
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}

		// Center controls
		float ctrlY = bodyY + bodyH - 46f;
		float midX = centerX + centerW * 0.5f;
		if (Math.hypot(mx - midX, my - (ctrlY + 19f)) <= 19f) {
			if (LocalAudioPlayer.trackCount() > 0) LocalAudioPlayer.togglePlayPause();
			else LyricsManager.toggleTimer();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}
		if (mx >= midX - 66f && mx <= midX - 32f && my >= ctrlY + 8f && my <= ctrlY + 30f) {
			LocalAudioPlayer.prev();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}
		if (mx >= midX + 32f && mx <= midX + 66f && my >= ctrlY + 8f && my <= ctrlY + 30f) {
			LocalAudioPlayer.next();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}

		// Lyrics sync buttons
		float nY = bodyY + bodyH - 28f;
		float nw = (lyricsW - 24f) / 3f;
		if (my >= nY && my <= nY + 20f) {
			if (mx >= lyricsX + 8f && mx <= lyricsX + 8f + nw) {
				LyricsManager.nudgeOffset(-1000L);
				return true;
			}
			if (mx >= lyricsX + 12f + nw && mx <= lyricsX + 12f + nw * 2f) {
				LyricsManager.restartTimer();
				return true;
			}
			if (mx >= lyricsX + 16f + nw * 2f && mx <= lyricsX + 16f + nw * 3f) {
				LyricsManager.nudgeOffset(1000L);
				return true;
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (searchFocused) {
			String s = event.codepointAsString();
			if (s != null && !s.isEmpty() && searchInput.length() < 48) {
				char c = s.charAt(0);
				if (c >= 32) searchInput += c;
			}
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (searchFocused) {
			int key = event.key();
			if (key == GLFW.GLFW_KEY_BACKSPACE && !searchInput.isEmpty()) {
				searchInput = searchInput.substring(0, searchInput.length() - 1);
				return true;
			}
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				doSearch();
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		if (this.minecraft != null) this.minecraft.setScreen(parent);
		return false;
	}
}
