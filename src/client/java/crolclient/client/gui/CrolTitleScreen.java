package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.config.ConfigManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.media.LyricsManager;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class CrolTitleScreen extends Screen {
	private static final Identifier CROL_LOGO = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/crol_logo.png");
	private final long startNs = System.nanoTime();
	private float openAnim;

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
		openAnim = AnimUtil.approach(openAnim, 1f, 20f);
		float t = (System.nanoTime() - startNs) * 1.0e-9f;

		// Calm animated dark-green backdrop (100% SDF, zero flat fill)
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, 0xFF060B08);
		SdfRenderer.gradient(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.28f + 0.05f * (float) Math.sin(t * 0.6f)));
		float orb1x = this.width * (0.25f + 0.06f * (float) Math.sin(t * 0.4));
		float orb1y = this.height * (0.30f + 0.05f * (float) Math.cos(t * 0.35));
		SdfRenderer.shadow(g, orb1x - 90f, orb1y - 90f, 180f, 180f, 90f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.24f));

		float cardW = Math.min(276f, this.width - 32f);
		float cardH = Math.min(228f, this.height - 54f);
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f - 8f + (1f - openAnim) * 6f;
		float r = Math.min(18f, ThemeManager.cornerRadius() + 4f);

		CrolDraw.glassPanel(g, cx, cy, cardW, cardH, r, openAnim);

		// Glowing emerald CrolClient wordmark (512x96, alpha-cleaned)
		int lw = Math.round(Math.min(168f, cardW - 44f));
		int lh = Math.round(lw * (96f / 512f));
		int lx = Math.round(cx + (cardW - lw) * 0.5f);
		int ly = Math.round(cy + 10f);
		g.blit(RenderPipelines.GUI_TEXTURED, CROL_LOGO, lx, ly, 0f, 0f, lw, lh, 512, 96, 512, 96);
		MsdfText.drawCentered(g, "1.21.11 · Fabric", cx + cardW * 0.5f, ly + lh + 2f, 7.6f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));

		String[] labels = {"Singleplayer", "Multiplayer", "Options", "CrolClient", "Quit"};
		float btnX = cx + 16f;
		float btnW = cardW - 32f;
		float btnH = Math.max(24f, Math.min(28f, (cardH - 68f) / 5f - 4f));
		float by = cy + 50f;
		for (int i = 0; i < labels.length; i++) {
			float y = by + i * (btnH + 4.5f);
			boolean hov = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= y && mouseY <= y + btnH;
			CrolDraw.button(g, btnX, y, btnW, btnH, Math.min(10f, btnH * 0.45f), i == 3, hov ? 1f : 0f, openAnim);
			MsdfText.drawBoldCentered(g, labels[i], btnX + btnW * 0.5f, y + (btnH - 8.8f) * 0.5f, 8.8f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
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
			LocalAudioPlayer.togglePlayPause();
			return true;
		}

		float cardW = Math.min(276f, this.width - 32f);
		float cardH = Math.min(228f, this.height - 54f);
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f - 8f;
		float btnX = cx + 16f;
		float btnW = cardW - 32f;
		float btnH = Math.max(24f, Math.min(28f, (cardH - 68f) / 5f - 4f));
		float by = cy + 50f;

		for (int i = 0; i < 5; i++) {
			float y = by + i * (btnH + 4.5f);
			if (mx >= btnX && mx <= btnX + btnW && my >= y && my <= y + btnH) {
				SoundManager.play(SoundManager.SETTINGS_OPEN);
				if (this.minecraft == null) return true;
				switch (i) {
					case 0 -> this.minecraft.setScreen(new SelectWorldScreen(this));
					case 1 -> this.minecraft.setScreen(new JoinMultiplayerScreen(this));
					case 2 -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
					case 3 -> this.minecraft.setScreen(new ClickGuiScreen(this));
					case 4 -> this.minecraft.stop();
				}
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
