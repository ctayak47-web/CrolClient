package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.media.CoverArtManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.media.LyricsManager;
import crolclient.client.media.OnlineMusicSearch;
import crolclient.client.media.OnlineMusicSearch.TrackResult;
import crolclient.client.modules.media.Playlist;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.BackgroundManager;
import crolclient.client.theme.ThemeManager;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Spotify-inspired Dark Obsidian & Emerald Glass music player for CrolClient.
 * Features smooth open/close animation, auto-downloaded album covers by song title
 * (CoverArtManager via iTunes API), clickable library queue, Shuffle/Repeat,
 * clickable progress seek bar, volume slider, and synced LRCLIB lyrics.
 */
public class CrolMusicScreen extends Screen {
	private final Screen parent;
	private final long startNs = System.nanoTime();
	private float openAnim = 0f;
	private boolean closing = false;
	private long closeStartNs = 0L;
	private float playBtnHover = 0f;
	private String searchInput = "";
	private boolean searchFocused = false;
	private boolean showOnline = false;
	private int libScroll = 0;
	private int onlineScroll = 0;

	public CrolMusicScreen(Screen parent) {
		super(Component.literal("CrolMusic"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		LocalAudioPlayer.scan();
		String t = LyricsManager.currentTrack();
		String a = LyricsManager.currentArtist();
		if (t == null || t.isEmpty()) {
			String[] meta = new String[]{"", LocalAudioPlayer.trackName()};
			CoverArtManager.request(meta[0], meta[1]);
		} else {
			CoverArtManager.request(a, t);
		}
	}

	private void beginClose() {
		if (!closing) {
			closing = true;
			closeStartNs = System.nanoTime();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
		}
	}

	private static String fmtTime(long ms) {
		long totalSec = Math.max(0L, ms / 1000L);
		return String.format("%d:%02d", totalSec / 60L, totalSec % 60L);
	}

	private static String clip(String s, int max) {
		if (s == null) return "";
		return s.length() > max ? s.substring(0, Math.max(1, max - 1)) + "…" : s;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		if (closing) {
			float closeFrac = (System.nanoTime() - closeStartNs) / 90_000_000f; // crisp 90ms at any FPS
			if (closeFrac >= 1f) {
				if (this.minecraft != null) this.minecraft.setScreen(parent);
				return;
			}
			openAnim = 1f - closeFrac;
		} else {
			openAnim = AnimUtil.approach(openAnim, 1f, 22f);
		}
		float eased = AnimUtil.easeOutCubic(Math.max(0f, Math.min(1f, openAnim)));
		float t = (System.nanoTime() - startNs) * 1.0e-9f;
		boolean isPlaying = LocalAudioPlayer.isPlaying() || LyricsManager.isTimerRunning();
		int accent = ThemeManager.accentHoverRgb();
		int spotifyGreen = 0x1DB954;

		// Subtle backdrop & dimmed overlay
		BackgroundManager.renderBackground(g, this.width, this.height);
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x040605, 0.72f * eased));

		float panelW = Math.min(680f, this.width - 18f);
		float panelH = Math.min(368f, this.height - 18f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f + (1f - eased) * 22f;

		// Spotify obsidian main frame with emerald top wash
		SdfRenderer.rect(g, px, py, panelW, panelH, 16f, CrolDraw.withAlpha(0x0D0F0E, 0.96f * eased));
		SdfRenderer.rect(g, px, py, panelW, 92f, 16f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.20f * eased));
		SdfRenderer.outline(g, px, py, panelW, panelH, 16f, CrolDraw.withAlpha(accent, 0.28f * eased));

		// Top bar: Spotify-style brand pill + Search input + Search + Close
		SdfRenderer.rect(g, px + 14f, py + 11f, 10f, 10f, 5f, CrolDraw.withAlpha(spotifyGreen, eased));
		MsdfText.drawBold(g, "CrolMusic", px + 29f, py + 11.5f, 11.2f, CrolDraw.withAlpha(0xFFFFFF, eased));

		float barY = py + 9f;
		float backW = 46f;
		float sBtnW = 54f;
		float backX = px + panelW - backW - 12f;
		float sBtnX = backX - sBtnW - 6f;
		float inW = Math.min(220f, Math.max(100f, panelW - 260f));
		float inX = sBtnX - inW - 6f;

		SdfRenderer.rect(g, inX, barY, inW, 21f, 10.5f, CrolDraw.withAlpha(0x1A1E1C, 0.92f * eased));
		SdfRenderer.outline(g, inX, barY, inW, 21f, 10.5f, CrolDraw.withAlpha(searchFocused ? spotifyGreen : 0xFFFFFF, (searchFocused ? 0.92f : 0.14f) * eased));
		String inTxt = searchInput.isEmpty() ? "What do you want to play?" : searchInput;
		MsdfText.draw(g, clip(inTxt, 28), inX + 10f, barY + 6.6f, 7.5f, CrolDraw.withAlpha(searchInput.isEmpty() ? 0x99A59F : 0xFFFFFF, eased));

		boolean sHov = mouseX >= sBtnX && mouseX <= sBtnX + sBtnW && mouseY >= barY && mouseY <= barY + 21f;
		SdfRenderer.rect(g, sBtnX, barY, sBtnW, 21f, 10.5f, CrolDraw.withAlpha(spotifyGreen, (sHov ? 1.0f : 0.85f) * eased));
		MsdfText.drawBoldCentered(g, "Search", sBtnX + sBtnW * 0.5f, barY + 6.5f, 7.5f, CrolDraw.withAlpha(0x06120A, eased));

		boolean bHov = mouseX >= backX && mouseX <= backX + backW && mouseY >= barY && mouseY <= barY + 21f;
		SdfRenderer.rect(g, backX, barY, backW, 21f, 10.5f, CrolDraw.withAlpha(0x1E2321, (bHov ? 0.95f : 0.78f) * eased));
		MsdfText.drawBoldCentered(g, "Close", backX + backW * 0.5f, barY + 6.5f, 7.5f, CrolDraw.withAlpha(0xFFFFFF, eased));

		// Layout columns above bottom playback bar
		float footH = 58f;
		float bodyY = py + 38f;
		float bodyH = panelH - 38f - footH - 8f;
		float sideW = Math.min(170f, panelW * 0.255f);
		float lyricsW = Math.min(188f, panelW * 0.285f);
		float centerW = panelW - sideW - lyricsW - 40f;
		float sideX = px + 12f;
		float centerX = sideX + sideW + 8f;
		float lyricsX = centerX + centerW + 8f;

		// --- LEFT SIDEBAR: Library / Online Queue ---
		SdfRenderer.rect(g, sideX, bodyY, sideW, bodyH, 12f, CrolDraw.withAlpha(0x131615, 0.94f * eased));
		float tabW = (sideW - 16f) * 0.5f;
		SdfRenderer.rect(g, sideX + 5f, bodyY + 6f, tabW, 18f, 9f, CrolDraw.withAlpha(!showOnline ? spotifyGreen : 0x202523, eased));
		MsdfText.drawBoldCentered(g, "Lib (" + LocalAudioPlayer.trackCount() + ")", sideX + 5f + tabW * 0.5f, bodyY + 11.2f, 7.2f, CrolDraw.withAlpha(!showOnline ? 0x051008 : 0xCFD6D2, eased));
		SdfRenderer.rect(g, sideX + 11f + tabW, bodyY + 6f, tabW, 18f, 9f, CrolDraw.withAlpha(showOnline ? spotifyGreen : 0x202523, eased));
		MsdfText.drawBoldCentered(g, "Online", sideX + 11f + tabW + tabW * 0.5f, bodyY + 11.2f, 7.2f, CrolDraw.withAlpha(showOnline ? 0x051008 : 0xCFD6D2, eased));

		float listY = bodyY + 30f;
		float listAvailH = bodyH - 36f - 20f; // leave 20px footer for scroll buttons
		if (showOnline) {
			List<TrackResult> res = OnlineMusicSearch.results();
			int rowStep = 34;
			int visRows = Math.max(1, (int) (listAvailH / rowStep));
			int maxScroll = Math.max(0, res.size() - visRows);
			onlineScroll = Math.max(0, Math.min(maxScroll, onlineScroll));
			if (res.isEmpty()) {
				MsdfText.drawCentered(g, OnlineMusicSearch.status(), sideX + sideW * 0.5f, listY + 24f, 7.4f, CrolDraw.withAlpha(0x9BA6A0, eased));
			} else {
				float rowW = maxScroll > 0 ? sideW - 15f : sideW - 10f;
				int end = Math.min(res.size(), onlineScroll + visRows);
				for (int i = onlineScroll; i < end; i++) {
					TrackResult tr = res.get(i);
					float ry = listY + (i - onlineScroll) * rowStep;
					boolean hov = mouseX >= sideX + 5f && mouseX <= sideX + 5f + rowW && myIn(mouseY, ry, 30f);
					SdfRenderer.rect(g, sideX + 5f, ry, rowW, 30f, 7f, CrolDraw.withAlpha(hov ? 0x222A26 : 0x181C1A, eased));
					MsdfText.drawBold(g, clip(tr.title(), 20), sideX + 10f, ry + 5.5f, 7.2f, CrolDraw.withAlpha(0xFFFFFF, eased));
					MsdfText.draw(g, clip(tr.artist(), 22), sideX + 10f, ry + 16.5f, 6.4f, CrolDraw.withAlpha(0x98A39D, eased));
				}
				if (maxScroll > 0) {
					drawListScrollbar(g, sideX + sideW - 7f, listY, listAvailH, onlineScroll, maxScroll, visRows, res.size(), spotifyGreen, eased);
					drawScrollFooter(g, sideX + 5f, bodyY + bodyH - 22f, sideW - 10f, (onlineScroll + 1) + "-" + end + "/" + res.size(), spotifyGreen, eased);
				}
			}
		} else {
			List<String> names = LocalAudioPlayer.trackNames();
			int rowStep = 24;
			int visRows = Math.max(1, (int) (listAvailH / rowStep));
			int maxScroll = Math.max(0, names.size() - visRows);
			libScroll = Math.max(0, Math.min(maxScroll, libScroll));
			if (names.isEmpty()) {
				MsdfText.drawCentered(g, "No local tracks", sideX + sideW * 0.5f, listY + 22f, 7.6f, CrolDraw.withAlpha(0xB4BEB8, eased));
				MsdfText.drawCentered(g, "config/crolclient/music", sideX + sideW * 0.5f, listY + 36f, 6.4f, CrolDraw.withAlpha(0x7D8882, eased));
			} else {
				int curIdx = LocalAudioPlayer.currentIndex();
				float rowW = maxScroll > 0 ? sideW - 15f : sideW - 10f;
				int end = Math.min(names.size(), libScroll + visRows);
				for (int i = libScroll; i < end; i++) {
					float ry = listY + (i - libScroll) * rowStep;
					boolean active = (i == curIdx);
					boolean hov = mouseX >= sideX + 5f && mouseX <= sideX + 5f + rowW && myIn(mouseY, ry, 21f);
					SdfRenderer.rect(g, sideX + 5f, ry, rowW, 21f, 5.5f, CrolDraw.withAlpha(active ? 0x1B3224 : (hov ? 0x222826 : 0x171B19), eased));
					if (active) {
						SdfRenderer.rect(g, sideX + 5f, ry + 4f, 2.5f, 13f, 1.2f, CrolDraw.withAlpha(spotifyGreen, eased));
					}
					String label = (i + 1) + ". " + names.get(i);
					MsdfText.drawBold(g, clip(label, maxScroll > 0 ? 19 : 21), sideX + 10.5f, ry + 6.8f, 6.9f, CrolDraw.withAlpha(active ? spotifyGreen : 0xE6ECE9, eased));
				}
				if (maxScroll > 0) {
					drawListScrollbar(g, sideX + sideW - 7f, listY, listAvailH, libScroll, maxScroll, visRows, names.size(), spotifyGreen, eased);
					drawScrollFooter(g, sideX + 5f, bodyY + bodyH - 22f, sideW - 10f, (libScroll + 1) + "-" + end + "/" + names.size(), spotifyGreen, eased);
				} else {
					MsdfText.drawCentered(g, names.size() + " tracks", sideX + sideW * 0.5f, bodyY + bodyH - 15f, 6.2f, CrolDraw.withAlpha(0x7D8882, eased));
				}
			}
		}

		// --- CENTER: Hero Album Cover Art + Meta ---
		SdfRenderer.rect(g, centerX, bodyY, centerW, bodyH, 12f, CrolDraw.withAlpha(0x131615, 0.94f * eased));
		float artSize = Math.min(132f, Math.min(centerW - 44f, bodyH - 78f));
		float artX = centerX + (centerW - artSize) * 0.5f;
		float artY = bodyY + 14f;

		SdfRenderer.shadow(g, artX, artY + 4f, artSize, artSize, 12f, CrolDraw.withAlpha(spotifyGreen, (isPlaying ? 0.34f : 0.12f) * eased));
		Identifier coverId = CoverArtManager.currentTexture();
		if (coverId != null) {
			SdfRenderer.rect(g, artX - 2f, artY - 2f, artSize + 4f, artSize + 4f, 11f, CrolDraw.withAlpha(0xFFFFFF, 0.12f * eased));
			g.blit(RenderPipelines.GUI_TEXTURED, coverId, (int) artX, (int) artY, 0f, 0f, (int) artSize, (int) artSize, (int) artSize, (int) artSize);
		} else {
			// Sleek animated equalizer fallback while cover art fetches
			SdfRenderer.rect(g, artX, artY, artSize, artSize, 12f, CrolDraw.withAlpha(0x0B1912, 0.96f * eased));
			SdfRenderer.outline(g, artX, artY, artSize, artSize, 12f, CrolDraw.withAlpha(spotifyGreen, 0.38f * eased));
			int bars = 9;
			float gap = 4f;
			float eqW = artSize - 32f;
			float bw = (eqW - gap * (bars - 1)) / bars;
			float baseEq = artY + artSize - 20f;
			for (int i = 0; i < bars; i++) {
				float amp = isPlaying ? (0.28f + 0.68f * Math.abs((float) Math.sin(t * (3.1f + i * 0.45f) + i * 0.8f))) : 0.14f;
				float bh = Math.max(4f, (artSize * 0.52f) * amp);
				float bx = artX + 16f + i * (bw + gap);
				int col = CrolDraw.lerpColor(0xFF0F7A3A, 0xFF1DB954, i / (float) bars) & 0x00FFFFFF;
				SdfRenderer.rect(g, bx, baseEq - bh, bw, bh, bw * 0.5f, CrolDraw.withAlpha(col, 0.94f * eased));
			}
		}

		String trackTitle = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
		String artistName = LyricsManager.currentArtist().isEmpty() ? LocalAudioPlayer.status() : LyricsManager.currentArtist();
		float metaY = artY + artSize + 12f;
		MsdfText.drawBoldCentered(g, clip(trackTitle, 28), centerX + centerW * 0.5f, metaY, 10.6f, CrolDraw.withAlpha(0xFFFFFF, eased));
		MsdfText.drawCentered(g, clip(artistName, 32), centerX + centerW * 0.5f, metaY + 13.5f, 7.8f, CrolDraw.withAlpha(0x9BA6A0, eased));
		MsdfText.drawCentered(g, "Cover: " + CoverArtManager.status(), centerX + centerW * 0.5f, metaY + 26f, 6.4f, CrolDraw.withAlpha(spotifyGreen, 0.72f * eased));

		// --- RIGHT: Live Synchronized Lyrics Panel ---
		SdfRenderer.rect(g, lyricsX, bodyY, lyricsW, bodyH, 12f, CrolDraw.withAlpha(0x131615, 0.94f * eased));
		MsdfText.drawBold(g, "Lyrics", lyricsX + 12f, bodyY + 10f, 9.0f, CrolDraw.withAlpha(0xFFFFFF, eased));
		MsdfText.draw(g, LyricsManager.status(), lyricsX + 12f, bodyY + 22f, 6.6f, CrolDraw.withAlpha(spotifyGreen, 0.85f * eased));

		String curLine = LyricsManager.currentLine();
		String nxtLine = LyricsManager.nextLine();
		float lMidY = bodyY + bodyH * 0.43f;
		if (curLine.isEmpty()) {
			MsdfText.drawCentered(g, "No lyrics loaded", lyricsX + lyricsW * 0.5f, lMidY, 7.8f, CrolDraw.withAlpha(0x9BA6A0, eased));
			MsdfText.drawCentered(g, "Name: Artist - Track", lyricsX + lyricsW * 0.5f, lMidY + 14f, 6.7f, CrolDraw.withAlpha(0x6D7872, eased));
		} else {
			MsdfText.drawBoldCentered(g, clip(curLine, 26), lyricsX + lyricsW * 0.5f, lMidY, 8.6f, CrolDraw.withAlpha(0xFFFFFF, eased));
			if (!nxtLine.isEmpty()) {
				MsdfText.drawCentered(g, clip(nxtLine, 28), lyricsX + lyricsW * 0.5f, lMidY + 20f, 7.3f, CrolDraw.withAlpha(0x8D9993, eased));
			}
		}

		float nY = bodyY + bodyH - 26f;
		float nw = (lyricsW - 24f) / 3f;
		for (int i = 0; i < 3; i++) {
			String lbl = i == 0 ? "-1s" : i == 1 ? "0s" : "+1s";
			float bx = lyricsX + 8f + i * (nw + 4f);
			SdfRenderer.rect(g, bx, nY, nw, 19f, 6f, CrolDraw.withAlpha(0x202623, eased));
			MsdfText.drawBoldCentered(g, lbl, bx + nw * 0.5f, nY + 6f, 6.8f, CrolDraw.withAlpha(0xDCE4DF, eased));
		}

		// --- BOTTOM SPOTIFY PLAYBACK BAR ---
		float footY = py + panelH - footH;
		SdfRenderer.rect(g, px + 8f, footY, panelW - 16f, footH - 6f, 12f, CrolDraw.withAlpha(0x141716, 0.98f * eased));
		SdfRenderer.outline(g, px + 8f, footY, panelW - 16f, footH - 6f, 12f, CrolDraw.withAlpha(0xFFFFFF, 0.08f * eased));

		// Left chips: Shuffle & Repeat (wired to Playlist)
		Playlist pl = Playlist.instance();
		boolean shufOn = pl != null && pl.shuffle.isEnabled();
		boolean loopOn = LocalAudioPlayer.isLoop();
		SdfRenderer.rect(g, px + 18f, footY + 16f, 44f, 19f, 9f, CrolDraw.withAlpha(shufOn ? spotifyGreen : 0x222826, eased));
		MsdfText.drawBoldCentered(g, "SHUF", px + 40f, footY + 22f, 6.8f, CrolDraw.withAlpha(shufOn ? 0x06120A : 0xCFD6D2, eased));
		SdfRenderer.rect(g, px + 68f, footY + 16f, 44f, 19f, 9f, CrolDraw.withAlpha(loopOn ? spotifyGreen : 0x222826, eased));
		MsdfText.drawBoldCentered(g, "LOOP", px + 90f, footY + 22f, 6.8f, CrolDraw.withAlpha(loopOn ? 0x06120A : 0xCFD6D2, eased));

		// Center controls + clickable progress bar
		float midX = px + panelW * 0.5f;
		float playR = 14f;
		float playY = footY + 5f;
		boolean playHov = Math.hypot(mouseX - midX, mouseY - (playY + playR)) <= playR;
		playBtnHover = AnimUtil.approach(playBtnHover, playHov ? 1f : 0f, 16f);
		SdfRenderer.rect(g, midX - playR, playY, playR * 2f, playR * 2f, playR, CrolDraw.withAlpha(CrolDraw.lerpColor(0xFF1DB954, 0xFF28D466, playBtnHover) & 0x00FFFFFF, eased));
		MsdfText.drawBoldCentered(g, isPlaying ? "||" : ">", midX, playY + 9.2f, 9.5f, CrolDraw.withAlpha(0x06120A, eased));

		SdfRenderer.rect(g, midX - 54f, playY + 5f, 30f, 18f, 9f, CrolDraw.withAlpha(0x222826, eased));
		MsdfText.drawBoldCentered(g, "<<", midX - 39f, playY + 10.6f, 6.8f, CrolDraw.withAlpha(0xFFFFFF, eased));
		SdfRenderer.rect(g, midX + 24f, playY + 5f, 30f, 18f, 9f, CrolDraw.withAlpha(0x222826, eased));
		MsdfText.drawBoldCentered(g, ">>", midX + 39f, playY + 10.6f, 6.8f, CrolDraw.withAlpha(0xFFFFFF, eased));

		// Seek bar
		float seekW = Math.min(270f, panelW * 0.42f);
		float seekX = midX - seekW * 0.5f;
		float seekY = footY + 39f;
		long posMs = LyricsManager.positionMs();
		long durMs = LocalAudioPlayer.isPlaying() ? Math.max(1L, LocalAudioPlayer.lengthMs()) : LyricsManager.durationMs();
		float frac = Math.max(0f, Math.min(1f, posMs / (float) durMs));
		SdfRenderer.rect(g, seekX, seekY, seekW, 4f, 2f, CrolDraw.withAlpha(0xFFFFFF, 0.16f * eased));
		SdfRenderer.rect(g, seekX, seekY, Math.max(4f, seekW * frac), 4f, 2f, CrolDraw.withAlpha(spotifyGreen, eased));
		SdfRenderer.rect(g, seekX + seekW * frac - 4f, seekY - 2f, 8f, 8f, 4f, CrolDraw.withAlpha(0xFFFFFF, eased));
		MsdfText.draw(g, fmtTime(posMs), seekX - 24f, seekY - 1.8f, 6.4f, CrolDraw.withAlpha(0x9BA6A0, eased));
		MsdfText.draw(g, fmtTime(durMs), seekX + seekW + 6f, seekY - 1.8f, 6.4f, CrolDraw.withAlpha(0x9BA6A0, eased));

		// Right clickable Volume bar
		float volW = 76f;
		float volX = px + panelW - volW - 22f;
		float volY = footY + 24f;
		float vol = LocalAudioPlayer.volume();
		MsdfText.draw(g, "VOL " + Math.round(vol * 100f) + "%", volX, volY - 12f, 6.4f, CrolDraw.withAlpha(0x9BA6A0, eased));
		SdfRenderer.rect(g, volX, volY, volW, 4f, 2f, CrolDraw.withAlpha(0xFFFFFF, 0.16f * eased));
		SdfRenderer.rect(g, volX, volY, Math.max(4f, volW * vol), 4f, 2f, CrolDraw.withAlpha(spotifyGreen, eased));
		SdfRenderer.rect(g, volX + volW * vol - 3.5f, volY - 1.8f, 7f, 7f, 3.5f, CrolDraw.withAlpha(0xFFFFFF, eased));
	}

	private static boolean myIn(double my, float y, float h) {
		return my >= y && my <= y + h;
	}

	private void doSearch() {
		String q = searchInput.trim();
		if (q.isEmpty()) return;
		showOnline = true;
		SoundManager.play(SoundManager.SETTINGS_OPEN);
		OnlineMusicSearch.search(q);
		LyricsManager.fetchFromLrclib("", q);
		CoverArtManager.request("", q);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		float panelW = Math.min(680f, this.width - 18f);
		float panelH = Math.min(368f, this.height - 18f);
		float px = (this.width - panelW) * 0.5f;
		float py = (this.height - panelH) * 0.5f;

		float barY = py + 9f;
		float backW = 46f;
		float sBtnW = 54f;
		float backX = px + panelW - backW - 12f;
		float sBtnX = backX - sBtnW - 6f;
		float inW = Math.min(220f, Math.max(100f, panelW - 260f));
		float inX = sBtnX - inW - 6f;

		searchFocused = (mx >= inX && mx <= inX + inW && myIn(my, barY, 21f));
		if (searchFocused) return true;
		if (mx >= sBtnX && mx <= sBtnX + sBtnW && myIn(my, barY, 21f)) {
			doSearch();
			return true;
		}
		if (mx >= backX && mx <= backX + backW && myIn(my, barY, 21f)) {
			beginClose();
			return true;
		}

		float footH = 58f;
		float bodyY = py + 38f;
		float bodyH = panelH - 38f - footH - 8f;
		float sideW = Math.min(170f, panelW * 0.255f);
		float lyricsW = Math.min(188f, panelW * 0.285f);
		float centerW = panelW - sideW - lyricsW - 40f;
		float sideX = px + 12f;
		float centerX = sideX + sideW + 8f;
		float lyricsX = centerX + centerW + 8f;

		// Left tabs
		float tabW = (sideW - 16f) * 0.5f;
		if (myIn(my, bodyY + 6f, 18f)) {
			if (mx >= sideX + 5f && mx <= sideX + 5f + tabW) {
				showOnline = false;
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
			if (mx >= sideX + 11f + tabW && mx <= sideX + 11f + tabW * 2f) {
				showOnline = true;
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}

		float listY = bodyY + 30f;
		float listAvailH = bodyH - 36f - 20f;
		float sfY = bodyY + bodyH - 22f;
		if (myIn(my, sfY, 17f) && mx >= sideX + 5f && mx <= sideX + sideW - 5f) {
			if (mx < sideX + 35f) {
				if (showOnline) onlineScroll = Math.max(0, onlineScroll - 3);
				else libScroll = Math.max(0, libScroll - 3);
				return true;
			}
			if (mx > sideX + sideW - 35f) {
				if (showOnline) onlineScroll += 3;
				else libScroll += 3;
				return true;
			}
		}
		if (showOnline) {
			List<TrackResult> res = OnlineMusicSearch.results();
			int rowStep = 34;
			int visRows = Math.max(1, (int) (listAvailH / rowStep));
			int maxScroll = Math.max(0, res.size() - visRows);
			onlineScroll = Math.max(0, Math.min(maxScroll, onlineScroll));
			int end = Math.min(res.size(), onlineScroll + visRows);
			for (int i = onlineScroll; i < end; i++) {
				float ry = listY + (i - onlineScroll) * rowStep;
				if (mx >= sideX + 5f && mx <= sideX + sideW - 5f && myIn(my, ry, 30f)) {
					TrackResult tr = res.get(i);
					OnlineMusicSearch.selectAndDownload(tr);
					CoverArtManager.request(tr.artist(), tr.title());
					LyricsManager.restartTimer();
					SoundManager.play(SoundManager.SETTINGS_OPEN);
					return true;
				}
			}
		} else {
			List<String> names = LocalAudioPlayer.trackNames();
			int rowStep = 24;
			int visRows = Math.max(1, (int) (listAvailH / rowStep));
			int maxScroll = Math.max(0, names.size() - visRows);
			libScroll = Math.max(0, Math.min(maxScroll, libScroll));
			int end = Math.min(names.size(), libScroll + visRows);
			for (int i = libScroll; i < end; i++) {
				float ry = listY + (i - libScroll) * rowStep;
				if (mx >= sideX + 5f && mx <= sideX + sideW - 5f && myIn(my, ry, 21f)) {
					LocalAudioPlayer.playIndex(i);
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					return true;
				}
			}
		}

		// Lyrics sync buttons
		float nY = bodyY + bodyH - 26f;
		float nw = (lyricsW - 24f) / 3f;
		if (myIn(my, nY, 19f)) {
			if (mx >= lyricsX + 8f && mx <= lyricsX + 8f + nw) { LyricsManager.nudgeOffset(-1000L); return true; }
			if (mx >= lyricsX + 12f + nw && mx <= lyricsX + 12f + nw * 2f) { LyricsManager.restartTimer(); return true; }
			if (mx >= lyricsX + 16f + nw * 2f && mx <= lyricsX + 16f + nw * 3f) { LyricsManager.nudgeOffset(1000L); return true; }
		}

		// Bottom playback bar interactions
		float footY = py + panelH - footH;
		// SHUF / LOOP
		if (myIn(my, footY + 16f, 19f)) {
			if (mx >= px + 18f && mx <= px + 62f) {
				Playlist pl = Playlist.instance();
				if (pl != null) {
					pl.shuffle.set(!pl.shuffle.isEnabled());
					SoundManager.play(SoundManager.SWITCH_RIGHT);
				}
				return true;
			}
			if (mx >= px + 68f && mx <= px + 112f) {
				LocalAudioPlayer.setLoop(!LocalAudioPlayer.isLoop());
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}
		float midX = px + panelW * 0.5f;
		float playY = footY + 5f;
		if (Math.hypot(mx - midX, my - (playY + 14f)) <= 14f) {
			if (LocalAudioPlayer.trackCount() > 0) LocalAudioPlayer.togglePlayPause();
			else LyricsManager.toggleTimer();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}
		if (mx >= midX - 54f && mx <= midX - 24f && myIn(my, playY + 5f, 18f)) {
			LocalAudioPlayer.prev();
			ensureCurrentVisible();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}
		if (mx >= midX + 24f && mx <= midX + 54f && myIn(my, playY + 5f, 18f)) {
			LocalAudioPlayer.next();
			ensureCurrentVisible();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			return true;
		}

		// Clickable seek bar
		float seekW = Math.min(270f, panelW * 0.42f);
		float seekX = midX - seekW * 0.5f;
		float seekY = footY + 39f;
		if (mx >= seekX && mx <= seekX + seekW && myIn(my, seekY - 6f, 16f)) {
			float f = (float) ((mx - seekX) / seekW);
			long durMs = LocalAudioPlayer.isPlaying() ? Math.max(1L, LocalAudioPlayer.lengthMs()) : LyricsManager.durationMs();
			LocalAudioPlayer.seekTo((long) (durMs * f));
			return true;
		}

		// Clickable volume bar
		float volW = 76f;
		float volX = px + panelW - volW - 22f;
		float volY = footY + 24f;
		if (mx >= volX && mx <= volX + volW && myIn(my, volY - 6f, 16f)) {
			LocalAudioPlayer.setVolume((float) ((mx - volX) / volW));
			return true;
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
		if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
			beginClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		beginClose();
		return false;
	}

	private static void drawListScrollbar(GuiGraphics g, float x, float y, float h, int scroll, int maxScroll, int visRows, int total, int accent, float eased) {
		SdfRenderer.rect(g, x, y, 2.5f, h, 1.25f, CrolDraw.withAlpha(0xFFFFFF, 0.12f * eased));
		float thumbH = Math.max(16f, h * (visRows / (float) Math.max(1, total)));
		float frac = maxScroll <= 0 ? 0f : (scroll / (float) maxScroll);
		float thumbY = y + (h - thumbH) * frac;
		SdfRenderer.rect(g, x, thumbY, 2.5f, thumbH, 1.25f, CrolDraw.withAlpha(accent, 0.85f * eased));
	}

	private static void drawScrollFooter(GuiGraphics g, float x, float y, float w, String label, int accent, float eased) {
		SdfRenderer.rect(g, x, y, 26f, 16f, 5f, CrolDraw.withAlpha(0x202623, eased));
		MsdfText.drawBoldCentered(g, "UP", x + 13f, y + 4.8f, 5.8f, CrolDraw.withAlpha(accent, eased));
		MsdfText.drawCentered(g, label, x + w * 0.5f, y + 4.8f, 6.0f, CrolDraw.withAlpha(0x9BA6A0, eased));
		SdfRenderer.rect(g, x + w - 26f, y, 26f, 16f, 5f, CrolDraw.withAlpha(0x202623, eased));
		MsdfText.drawBoldCentered(g, "DN", x + w - 13f, y + 4.8f, 5.8f, CrolDraw.withAlpha(accent, eased));
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		int delta = scrollY > 0 ? -1 : 1;
		if (showOnline) {
			onlineScroll = Math.max(0, onlineScroll + delta);
		} else {
			libScroll = Math.max(0, libScroll + delta);
		}
		return true;
	}

	private void ensureCurrentVisible() {
		int idx = LocalAudioPlayer.currentIndex();
		if (idx < 0) return;
		float panelH = Math.min(368f, this.height - 18f);
		float bodyH = panelH - 38f - 58f - 8f;
		int visRows = Math.max(1, (int) ((bodyH - 56f) / 24f));
		if (idx < libScroll) libScroll = idx;
		else if (idx >= libScroll + visRows) libScroll = idx - visRows + 1;
	}
}
