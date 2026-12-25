package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.config.ConfigManager;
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

public class CrolTitleScreen extends Screen {
	private static final Identifier CROL_LOGO = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/crol_logo.png");
	private final float[] btnHover = new float[6];
	private final float[] bgTileHover = new float[BackgroundManager.COUNT];
	private float openAnim;
	private float bgMenuAnim;
	private float bgBtnHover;
	private float lockBtnHover;
	private boolean bgMenuOpen;

	public CrolTitleScreen() {
		super(Component.literal("CrolClient"));
	}

	@Override
	protected void init() {
		SoundManager.playStartupOnce();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 14f);
		bgMenuAnim = AnimUtil.approach(bgMenuAnim, bgMenuOpen ? 1f : 0f, 14f);

		BackgroundManager.renderBackground(g, this.width, this.height);

		float cardW = Math.min(276f, this.width - 32f);
		float cardH = Math.min(256f, this.height - 54f);
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f - 8f + (1f - AnimUtil.easeOutCubic(openAnim)) * 12f;
		float r = Math.min(18f, ThemeManager.cornerRadius() + 4f);

		CrolDraw.glassPanel(g, cx, cy, cardW, cardH, r, openAnim);

		// Glowing emerald CrolClient wordmark (512x96, alpha-cleaned)
		int lw = Math.round(Math.min(168f, cardW - 44f));
		int lh = Math.round(lw * (96f / 512f));
		int lx = Math.round(cx + (cardW - lw) * 0.5f);
		int ly = Math.round(cy + 10f);
		g.blit(RenderPipelines.GUI_TEXTURED, CROL_LOGO, lx, ly, 0f, 0f, lw, lh, 512, 96, 512, 96);
		MsdfText.drawCentered(g, "1.21.11 · Fabric", cx + cardW * 0.5f, ly + lh + 2f, 7.6f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));

		String[] labels = {"Singleplayer", "Multiplayer", "Skins Catalog", "Options", "CrolClient", "Quit"};
		float btnX = cx + 16f;
		float btnW = cardW - 32f;
		float btnH = Math.max(22f, Math.min(26f, (cardH - 68f) / 6f - 4f));
		float by = cy + 50f;
		for (int i = 0; i < labels.length; i++) {
			float y = by + i * (btnH + 4.2f);
			boolean hov = !bgMenuOpen && mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= y && mouseY <= y + btnH;
			btnHover[i] = AnimUtil.approach(btnHover[i], hov ? 1f : 0f, 16f);
			float lift = btnHover[i] * 1.0f;
			boolean primary = (i == 4);
			CrolDraw.button(g, btnX, y - lift, btnW, btnH, Math.min(10f, btnH * 0.45f), primary, btnHover[i], openAnim);
			MsdfText.drawBoldCentered(g, labels[i], btnX + btnW * 0.5f, y - lift + (btnH - 8.4f) * 0.5f, 8.4f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		}

		// Top-left Lock pill button
		float lkW = 54f, lkH = 22f, lkX = 12f, lkY = 12f;
		boolean lkHov = mouseX >= lkX && mouseX <= lkX + lkW && mouseY >= lkY && mouseY <= lkY + lkH;
		lockBtnHover = AnimUtil.approach(lockBtnHover, lkHov ? 1f : 0f, 16f);
		CrolDraw.glassPanel(g, lkX, lkY, lkW, lkH, 11f, openAnim);
		if (lockBtnHover > 0.01f) {
			SdfRenderer.outline(g, lkX, lkY, lkW, lkH, 11f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.55f * lockBtnHover * openAnim));
		}
		MsdfText.drawBoldCentered(g, "Lock", lkX + lkW * 0.5f, lkY + 7f, 8.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));

		// Top-left Music pill button (opens Spotify-style player)
		float muW = 60f, muX = lkX + lkW + 6f;
		boolean muHov = mouseX >= muX && mouseX <= muX + muW && mouseY >= lkY && mouseY <= lkY + lkH;
		CrolDraw.glassPanel(g, muX, lkY, muW, lkH, 11f, openAnim);
		if (muHov) {
			SdfRenderer.outline(g, muX, lkY, muW, lkH, 11f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.72f * openAnim));
		}
		MsdfText.drawBoldCentered(g, "Music", muX + muW * 0.5f, lkY + 7f, 8.0f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));

		// Top-right Backgrounds selector pill + smooth animated 4x2 thumbnail dropdown
		float pbW = 92f;
		float pbH = 22f;
		float pbX = this.width - pbW - 12f;
		float pbY = 12f;
		boolean pbHov = mouseX >= pbX && mouseX <= pbX + pbW && mouseY >= pbY && mouseY <= pbY + pbH;
		bgBtnHover = AnimUtil.approach(bgBtnHover, (pbHov || bgMenuOpen) ? 1f : 0f, 16f);
		CrolDraw.glassPanel(g, pbX, pbY, pbW, pbH, 11f, openAnim);
		if (bgBtnHover > 0.01f) {
			SdfRenderer.outline(g, pbX, pbY, pbW, pbH, 11f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.55f * bgBtnHover * openAnim));
		}
		MsdfText.drawBoldCentered(g, bgMenuOpen ? "Close" : "Background", pbX + pbW * 0.5f, pbY + 7f, 8.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));

		if (bgMenuAnim > 0.01f) {
			float eased = AnimUtil.easeOutCubic(bgMenuAnim);
			float panelW = Math.min(316f, this.width - 24f);
			float tileGap = 6f;
			float pad = 8f;
			float tileW = (panelW - pad * 2f - tileGap * 3f) / 4f;
			float tileH = tileW * (9f / 16f);
			float panelH = pad * 2f + 16f + tileH * 2f + tileGap;
			float px = this.width - panelW - 12f;
			float py = pbY + pbH + 6f - (1f - eased) * 10f;

			CrolDraw.glassPanel(g, px, py, panelW, panelH, 12f, eased);
			String activeName = BackgroundManager.name(BackgroundManager.selected());
			MsdfText.drawBold(g, "Wallpapers · " + activeName, px + pad, py + 7f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), eased));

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
				int borderCol = active
					? ThemeManager.accentHoverRgb()
					: (bgTileHover[i] > 0.05f ? ThemeManager.accentStartRgb() : 0xFFFFFF);
				float borderAlpha = active ? 0.95f : (0.18f + bgTileHover[i] * 0.50f);
				SdfRenderer.outline(g, tx, ty, tileW, tileH, 4f, CrolDraw.withAlpha(borderCol, borderAlpha * eased));
			}
		}

		// Bottom strip: theme chips on left, mini-player pill on right
		float stripY = this.height - 28f;
		float tx = 12f;
		for (ThemeManager.Preset p : ThemeManager.Preset.values()) {
			if (p == ThemeManager.Preset.CUSTOM) continue;
			boolean active = ThemeManager.preset() == p;
			float cw = 18f;
			SdfRenderer.rect(g, tx, stripY + 2f, cw, cw, cw * 0.5f, CrolDraw.withAlpha(p.accentEndRgb, active ? 1f : 0.65f));
			if (active) {
				SdfRenderer.outline(g, tx - 2f, stripY, cw + 4f, cw + 4f, (cw + 4f) * 0.5f, CrolDraw.withAlpha(0xFFFFFF, 0.70f));
			}
			tx += 24f;
		}

		String track = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
		float mpW = Math.min(190f, Math.max(120f, MsdfText.width(track, 8f) + 56f));
		float mpX = this.width - mpW - 12f;
		CrolDraw.glassPanel(g, mpX, stripY, mpW, 22f, 11f, openAnim);
		MsdfText.draw(g, track, mpX + 12f, stripY + 7f, 8f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		String playTxt = (LocalAudioPlayer.isPlaying() || LyricsManager.isTimerRunning()) ? "||" : ">";
		MsdfText.drawBold(g, playTxt, mpX + mpW - 16f, stripY + 7f, 8.5f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		// Top-left Lock pill
		if (mx >= 12f && mx <= 66f && my >= 12f && my <= 34f) {
			CrolLockScreen.lock();
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			if (this.minecraft != null) this.minecraft.setScreen(new CrolLockScreen());
			return true;
		}

		// Top-left Music pill
		if (mx >= 72f && mx <= 132f && my >= 12f && my <= 34f) {
			SoundManager.play(SoundManager.SETTINGS_OPEN);
			if (this.minecraft != null) this.minecraft.setScreen(new CrolMusicScreen(this));
			return true;
		}

		// Top-right Background toggle button
		float pbW = 92f;
		float pbH = 22f;
		float pbX = this.width - pbW - 12f;
		float pbY = 12f;
		if (mx >= pbX && mx <= pbX + pbW && my >= pbY && my <= pbY + pbH) {
			bgMenuOpen = !bgMenuOpen;
			SoundManager.play(bgMenuOpen ? SoundManager.SETTINGS_OPEN : SoundManager.SWITCH_RIGHT);
			return true;
		}

		// Background dropdown grid clicks
		if (bgMenuOpen) {
			float panelW = Math.min(316f, this.width - 24f);
			float tileGap = 6f;
			float pad = 8f;
			float tileW = (panelW - pad * 2f - tileGap * 3f) / 4f;
			float tileH = tileW * (9f / 16f);
			float panelH = pad * 2f + 16f + tileH * 2f + tileGap;
			float px = this.width - panelW - 12f;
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

			if (mx < px || mx > px + panelW || my < py || my > py + panelH) {
				bgMenuOpen = false;
				return true;
			}
			return true;
		}

		float stripY = this.height - 28f;
		float tx = 12f;
		for (ThemeManager.Preset p : ThemeManager.Preset.values()) {
			if (p == ThemeManager.Preset.CUSTOM) continue;
			if (mx >= tx && mx <= tx + 20f && my >= stripY && my <= stripY + 22f) {
				ThemeManager.setPreset(p);
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				ConfigManager.markDirty();
				return true;
			}
			tx += 24f;
		}

		if (mx >= this.width - 202f && mx <= this.width - 12f && my >= stripY && my <= stripY + 22f) {
			if (this.minecraft != null) this.minecraft.setScreen(new CrolMusicScreen(this));
			return true;
		}

		float cardW = Math.min(276f, this.width - 32f);
		float cardH = Math.min(256f, this.height - 54f);
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f - 8f;
		float btnX = cx + 16f;
		float btnW = cardW - 32f;
		float btnH = Math.max(22f, Math.min(26f, (cardH - 68f) / 6f - 4f));
		float by = cy + 50f;

		for (int i = 0; i < 6; i++) {
			float y = by + i * (btnH + 4.2f);
			if (mx >= btnX && mx <= btnX + btnW && my >= y && my <= y + btnH) {
				SoundManager.play(SoundManager.SETTINGS_OPEN);
				if (this.minecraft == null) return true;
				switch (i) {
					case 0 -> this.minecraft.setScreen(new SelectWorldScreen(this));
					case 1 -> this.minecraft.setScreen(new JoinMultiplayerScreen(this));
					case 2 -> this.minecraft.setScreen(new CrolSkinsScreen(this));
					case 3 -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
					case 4 -> this.minecraft.setScreen(new ClickGuiScreen(this));
					case 5 -> this.minecraft.stop();
				}
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		if (bgMenuOpen) {
			bgMenuOpen = false;
			return false;
		}
		return false;
	}
}
