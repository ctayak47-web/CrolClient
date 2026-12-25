package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.config.ConfigManager;
import crolclient.client.media.CoverArtManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.media.LyricsManager;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.BackgroundManager;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Asymmetric left-rail floating glass Main Menu for CrolClient 1.21.11.
 * Leaves the wallpaper wide open, avoids Zalith's top-right FPS counter,
 * integrates quick Lock/Skins/Music/ClickGUI access, theme swatches,
 * a live mini-player card with cover art, and the 4x2 wallpaper picker.
 */
public class CrolTitleScreen extends Screen {
	private static final Identifier CROL_LOGO = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/crol_logo.png");
	private static final String[] NAV_LABELS = {"Singleplayer", "Multiplayer", "Skins", "Music", "Options", "ClickGUI", "Lock", "Quit"};

	private final float[] btnHover = new float[NAV_LABELS.length];
	private final float[] bgTileHover = new float[BackgroundManager.COUNT];
	private float openAnim;
	private float bgMenuAnim;
	private float bgBtnHover;
	private boolean bgMenuOpen;

	public CrolTitleScreen() {
		super(Component.literal("CrolClient"));
	}

	@Override
	protected void init() {
		SoundManager.playStartupOnce();
	}

	private static String clip(String s, int max) {
		if (s == null) return "";
		return s.length() > max ? s.substring(0, Math.max(1, max - 1)) + "…" : s;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 13f);
		bgMenuAnim = AnimUtil.approach(bgMenuAnim, bgMenuOpen ? 1f : 0f, 14f);
		float eased = AnimUtil.easeOutCubic(openAnim);
		int accent = ThemeManager.accentHoverRgb();
		int accStart = ThemeManager.accentStartRgb();

		BackgroundManager.renderBackground(g, this.width, this.height);

		// Subtle left vignette so sidebar pops cleanly over bright wallpapers
		SdfRenderer.rect(g, 0, 0, this.width * 0.48f, this.height, 0f, CrolDraw.withAlpha(0x040A07, 0.34f * eased));

		// --- LEFT FLOATING GLASS RAIL ---
		float railW = Math.min(198f, Math.max(164f, this.width * 0.27f));
		float railX = 14f - (1f - eased) * 24f;
		float railY = 14f;
		float railH = this.height - 28f;
		SdfRenderer.rect(g, railX, railY, railW, railH, 16f, CrolDraw.withAlpha(0x0A100D, 0.86f * eased));
		SdfRenderer.outline(g, railX, railY, railW, railH, 16f, CrolDraw.withAlpha(accent, 0.24f * eased));

		// Wordmark logo + version badge
		int lw = Math.round(Math.min(152f, railW - 28f));
		int lh = Math.round(lw * (96f / 512f));
		int lx = Math.round(railX + (railW - lw) * 0.5f);
		int ly = Math.round(railY + 14f);
		g.blit(RenderPipelines.GUI_TEXTURED, CROL_LOGO, lx, ly, 0f, 0f, lw, lh, 512, 96, 512, 96);
		MsdfText.drawCentered(g, "1.21.11 · Fabric", railX + railW * 0.5f, ly + lh + 3f, 7.2f, CrolDraw.withAlpha(ThemeManager.textSecondary(), eased));

		// Vertical hairline divider
		SdfRenderer.rect(g, railX + 14f, ly + lh + 17f, railW - 28f, 1f, 0.5f, CrolDraw.withAlpha(0xFFFFFF, 0.08f * eased));

		// Clean navigation buttons
		float navTop = ly + lh + 26f;
		float footerH = 38f;
		float availH = Math.max(120f, railY + railH - navTop - footerH - 6f);
		float btnGap = 4f;
		float btnH = Math.max(19f, Math.min(25f, (availH - btnGap * (NAV_LABELS.length - 1)) / NAV_LABELS.length));
		float bx = railX + 12f;
		float bw = railW - 24f;

		for (int i = 0; i < NAV_LABELS.length; i++) {
			float by = navTop + i * (btnH + btnGap);
			boolean primary = (i == 5); // ClickGUI
			boolean danger = (i == 7); // Quit
			boolean hov = !bgMenuOpen && mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + btnH;
			btnHover[i] = AnimUtil.approach(btnHover[i], hov ? 1f : 0f, 16f);
			float shift = btnHover[i] * 3.0f;

			int bgCol = primary
				? CrolDraw.lerpColor(0xFF000000 | accStart, 0xFF000000 | accent, btnHover[i] * 0.45f) & 0x00FFFFFF
				: (danger ? (hov ? 0x3D1A1E : 0x161D1A) : (hov ? 0x1C2B23 : 0x141B18));
			SdfRenderer.rect(g, bx, by, bw, btnH, 8f, CrolDraw.withAlpha(bgCol, (primary ? 0.92f : 0.78f) * eased));
			if (primary || hov) {
				SdfRenderer.outline(g, bx, by, bw, btnH, 8f, CrolDraw.withAlpha(danger && hov ? 0xFF6B6B : accent, (primary ? 0.70f : 0.45f) * eased));
			}
			// Crisp left indicator bar on hover/primary
			if (primary || btnHover[i] > 0.08f) {
				SdfRenderer.rect(g, bx + 4f, by + btnH * 0.25f, 2.2f, btnH * 0.5f, 1.1f, CrolDraw.withAlpha(danger && hov ? 0xFF6B6B : accent, (primary ? 1f : btnHover[i]) * eased));
			}
			MsdfText.drawBold(g, NAV_LABELS[i], bx + 13f + shift, by + (btnH - 8.2f) * 0.5f, 8.2f, CrolDraw.withAlpha(primary ? 0xFFFFFF : ThemeManager.textPrimary(), eased));
		}

		// Theme preset dots neatly inside sidebar footer
		ThemeManager.Preset[] presets = {
			ThemeManager.Preset.DARK_GREEN,
			ThemeManager.Preset.CLEAR_ICE,
			ThemeManager.Preset.SLATE_FOG,
			ThemeManager.Preset.MIDNIGHT_BLUE,
			ThemeManager.Preset.OBSIDIAN
		};
		float dotY = railY + railH - 22f;
		float dotStart = railX + (railW - (presets.length * 16f + (presets.length - 1) * 7f)) * 0.5f;
		for (int i = 0; i < presets.length; i++) {
			float dx = dotStart + i * 23f;
			boolean active = ThemeManager.preset() == presets[i];
			if (active) {
				SdfRenderer.outline(g, dx - 2f, dotY - 2f, 20f, 20f, 10f, CrolDraw.withAlpha(0xFFFFFF, 0.90f * eased));
			}
			SdfRenderer.rect(g, dx, dotY, 16f, 16f, 8f, CrolDraw.withAlpha(presets[i].accentEndRgb, 0.95f * eased));
		}

		// --- RIGHT SIDE: Wallpaper title & Background picker (below Zalith FPS badge!) ---
		float pbW = 96f, pbH = 22f;
		float pbX = this.width - pbW - 14f;
		float pbY = 34f; // shifted down below Zalith's top-right FPS: XX text
		boolean pbHov = mouseX >= pbX && mouseX <= pbX + pbW && mouseY >= pbY && mouseY <= pbY + pbH;
		bgBtnHover = AnimUtil.approach(bgBtnHover, (pbHov || bgMenuOpen) ? 1f : 0f, 16f);
		SdfRenderer.rect(g, pbX, pbY, pbW, pbH, 11f, CrolDraw.withAlpha(0x0B120E, 0.84f * eased));
		SdfRenderer.outline(g, pbX, pbY, pbW, pbH, 11f, CrolDraw.withAlpha(accent, (0.28f + 0.52f * bgBtnHover) * eased));
		MsdfText.drawBoldCentered(g, bgMenuOpen ? "Close" : "Background", pbX + pbW * 0.5f, pbY + 6.8f, 7.8f, CrolDraw.withAlpha(0xFFFFFF, eased));

		if (bgMenuAnim > 0.01f) {
			float bm = AnimUtil.easeOutCubic(bgMenuAnim);
			float panelW = Math.min(316f, this.width - railW - 36f);
			float tileGap = 6f;
			float pad = 8f;
			float tileW = (panelW - pad * 2f - tileGap * 3f) / 4f;
			float tileH = tileW * (9f / 16f);
			float panelH = pad * 2f + 16f + tileH * 2f + tileGap;
			float px = this.width - panelW - 14f;
			float py = pbY + pbH + 6f - (1f - bm) * 10f;

			SdfRenderer.rect(g, px, py, panelW, panelH, 12f, CrolDraw.withAlpha(0x0A100D, 0.94f * bm));
			SdfRenderer.outline(g, px, py, panelW, panelH, 12f, CrolDraw.withAlpha(accent, 0.28f * bm));
			MsdfText.drawBold(g, "Wallpapers · " + BackgroundManager.name(BackgroundManager.selected()), px + pad, py + 7f, 7.4f, CrolDraw.withAlpha(0xFFFFFF, bm));

			float gridY = py + pad + 15f;
			for (int i = 0; i < BackgroundManager.COUNT; i++) {
				int col = i % 4;
				int row = i / 4;
				float tx = px + pad + col * (tileW + tileGap);
				float ty = gridY + row * (tileH + tileGap);
				boolean active = BackgroundManager.selected() == i;
				boolean hov = bgMenuOpen && mouseX >= tx && mouseX <= tx + tileW && mouseY >= ty && mouseY <= ty + tileH;
				bgTileHover[i] = AnimUtil.approach(bgTileHover[i], hov ? 1f : 0f, 16f);
				BackgroundManager.drawThumbnail(g, i, Math.round(tx), Math.round(ty), Math.round(tileW), Math.round(tileH));
				int borderCol = active ? accent : (hov ? 0xFFFFFF : 0x000000);
				if (active || hov) {
					SdfRenderer.outline(g, tx, ty, tileW, tileH, 5f, CrolDraw.withAlpha(borderCol, (active ? 0.95f : 0.65f) * bm));
				}
			}
		}

		// --- BOTTOM-RIGHT: Floating Mini-Player Card ---
		float mpW = 196f, mpH = 42f;
		float mpX = this.width - mpW - 14f;
		float mpY = this.height - mpH - 14f;
		SdfRenderer.rect(g, mpX, mpY, mpW, mpH, 12f, CrolDraw.withAlpha(0x0A100D, 0.88f * eased));
		SdfRenderer.outline(g, mpX, mpY, mpW, mpH, 12f, CrolDraw.withAlpha(accent, 0.25f * eased));

		Identifier cov = CoverArtManager.currentTexture();
		if (cov != null) {
			g.blit(RenderPipelines.GUI_TEXTURED, cov, Math.round(mpX + 6f), Math.round(mpY + 6f), 0f, 0f, 30, 30, 30, 30);
		} else {
			SdfRenderer.rect(g, mpX + 6f, mpY + 6f, 30f, 30f, 7f, CrolDraw.withAlpha(accStart, 0.65f * eased));
			MsdfText.drawBoldCentered(g, "♪", mpX + 21f, mpY + 15f, 10f, CrolDraw.withAlpha(0xFFFFFF, eased));
		}
		String trTitle = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
		MsdfText.drawBold(g, clip(trTitle, 18), mpX + 42f, mpY + 10f, 7.6f, CrolDraw.withAlpha(0xFFFFFF, eased));
		MsdfText.draw(g, LocalAudioPlayer.isPlaying() ? "Playing · tap to open" : "Tap to open player", mpX + 42f, mpY + 23f, 6.2f, CrolDraw.withAlpha(accent, 0.82f * eased));

		float pBtnX = mpX + mpW - 26f, pBtnY = mpY + 11f;
		SdfRenderer.rect(g, pBtnX, pBtnY, 20f, 20f, 10f, CrolDraw.withAlpha(0x1DB954, eased));
		MsdfText.drawBoldCentered(g, LocalAudioPlayer.isPlaying() ? "||" : ">", pBtnX + 10f, pBtnY + 6f, 7.6f, CrolDraw.withAlpha(0x06120A, eased));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		float railW = Math.min(198f, Math.max(164f, this.width * 0.27f));
		float railX = 14f;
		float railY = 14f;
		float railH = this.height - 28f;

		// Top-right Background toggle
		float pbW = 96f, pbH = 22f;
		float pbX = this.width - pbW - 14f;
		float pbY = 34f;
		if (mx >= pbX && mx <= pbX + pbW && my >= pbY && my <= pbY + pbH) {
			bgMenuOpen = !bgMenuOpen;
			SoundManager.play(bgMenuOpen ? SoundManager.SETTINGS_OPEN : SoundManager.SETTINGS_CLOSE);
			return true;
		}

		// Wallpaper dropdown tiles
		if (bgMenuOpen) {
			float panelW = Math.min(316f, this.width - railW - 36f);
			float tileGap = 6f;
			float pad = 8f;
			float tileW = (panelW - pad * 2f - tileGap * 3f) / 4f;
			float tileH = tileW * (9f / 16f);
			float px = this.width - panelW - 14f;
			float py = pbY + pbH + 6f;
			float gridY = py + pad + 15f;
			for (int i = 0; i < BackgroundManager.COUNT; i++) {
				int col = i % 4;
				int row = i / 4;
				float tx = px + pad + col * (tileW + tileGap);
				float ty = gridY + row * (tileH + tileGap);
				if (mx >= tx && mx <= tx + tileW && my >= ty && my <= ty + tileH) {
					BackgroundManager.select(i);
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					return true;
				}
			}
			bgMenuOpen = false;
			return true;
		}

		// Mini-player click
		float mpW = 196f, mpH = 42f;
		float mpX = this.width - mpW - 14f;
		float mpY = this.height - mpH - 14f;
		if (mx >= mpX && mx <= mpX + mpW && my >= mpY && my <= mpY + mpH) {
			if (mx >= mpX + mpW - 30f) {
				LocalAudioPlayer.togglePlayPause();
				SoundManager.play(SoundManager.SWITCH_RIGHT);
			} else if (this.minecraft != null) {
				this.minecraft.setScreen(new CrolMusicScreen(this));
			}
			return true;
		}

		// Theme dots in sidebar footer
		ThemeManager.Preset[] presets = {
			ThemeManager.Preset.DARK_GREEN,
			ThemeManager.Preset.CLEAR_ICE,
			ThemeManager.Preset.SLATE_FOG,
			ThemeManager.Preset.MIDNIGHT_BLUE,
			ThemeManager.Preset.OBSIDIAN
		};
		float dotY = railY + railH - 22f;
		float dotStart = railX + (railW - (presets.length * 16f + (presets.length - 1) * 7f)) * 0.5f;
		for (int i = 0; i < presets.length; i++) {
			float dx = dotStart + i * 23f;
			if (mx >= dx - 2f && mx <= dx + 18f && my >= dotY - 2f && my <= dotY + 18f) {
				ThemeManager.setPreset(presets[i]);
				ConfigManager.markDirty();
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}

		// Sidebar navigation buttons
		int lw = Math.round(Math.min(152f, railW - 28f));
		int lh = Math.round(lw * (96f / 512f));
		int ly = Math.round(railY + 14f);
		float navTop = ly + lh + 26f;
		float footerH = 38f;
		float availH = Math.max(120f, railY + railH - navTop - footerH - 6f);
		float btnGap = 4f;
		float btnH = Math.max(19f, Math.min(25f, (availH - btnGap * (NAV_LABELS.length - 1)) / NAV_LABELS.length));
		float bx = railX + 12f;
		float bw = railW - 24f;

		for (int i = 0; i < NAV_LABELS.length; i++) {
			float by = navTop + i * (btnH + btnGap);
			if (mx >= bx && mx <= bx + bw && my >= by && my <= by + btnH) {
				SoundManager.play(SoundManager.SETTINGS_OPEN);
				if (this.minecraft == null) return true;
				switch (i) {
					case 0 -> this.minecraft.setScreen(new SelectWorldScreen(this));
					case 1 -> this.minecraft.setScreen(new JoinMultiplayerScreen(this));
					case 2 -> this.minecraft.setScreen(new CrolSkinsScreen(this));
					case 3 -> this.minecraft.setScreen(new CrolMusicScreen(this));
					case 4 -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
					case 5 -> this.minecraft.setScreen(new ClickGuiScreen());
					case 6 -> this.minecraft.setScreen(new CrolLockScreen(this));
					case 7 -> this.minecraft.stop();
				}
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}
}
