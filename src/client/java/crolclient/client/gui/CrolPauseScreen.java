package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.audio.SoundManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.media.LyricsManager;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class CrolPauseScreen extends Screen {
	private float openAnim;

	public CrolPauseScreen() {
		super(Component.literal("Pause"));
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 22f);

		// Subtle backdrop dim (plus real Kawase blur behind glass cards)
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x040806, 0.36f * openAnim));

		float cardW = Math.min(260f, this.width - 40f);
		float cardH = 222f;
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f;

		CrolDraw.glassPanel(g, cx, cy, cardW, cardH, ThemeManager.effectiveRadius(18f), openAnim);
		MsdfText.drawBoldCentered(g, "Paused", cx + cardW * 0.5f, cy + 12f, 12f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));

		String[] labels = {"Continue", "CrolClient Menu", "Options", "Advancements", "Statistics", "Exit to Menu"};
		float bx = cx + 16f;
		float bw = cardW - 32f;
		float bh = 22f;
		float by = cy + 32f;
		for (int i = 0; i < labels.length; i++) {
			float y = by + i * (bh + 4f);
			boolean hov = mouseX >= bx && mouseX <= bx + bw && mouseY >= y && mouseY <= y + bh;
			CrolDraw.button(g, bx, y, bw, bh, 8f, i == 0 || i == 1, hov ? 1f : 0f, openAnim);
			MsdfText.drawBoldCentered(g, labels[i], bx + bw * 0.5f, y + (bh - 8.2f) * 0.5f, 8.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		}

		// Live Media Widget at bottom of card
		float my = cy + cardH - 34f;
		String track = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
		String lyric = LyricsManager.currentLine();
		SdfRenderer.rect(g, bx, my, bw, 24f, 8f, CrolDraw.withAlpha(0x0A120E, 0.55f * openAnim));
		MsdfText.drawBold(g, track, bx + 8f, my + 4f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		MsdfText.draw(g, lyric.isEmpty() ? LyricsManager.status() : lyric, bx + 8f, my + 13f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));
		MsdfText.drawBold(g, "<   ||   >", bx + bw - 48f, my + 8f, 7.8f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		float cardW = Math.min(260f, this.width - 40f);
		float cardH = 222f;
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f;
		float bx = cx + 16f;
		float bw = cardW - 32f;
		float bh = 22f;
		float by = cy + 32f;

		for (int i = 0; i < 6; i++) {
			float y = by + i * (bh + 4f);
			if (mx >= bx && mx <= bx + bw && my >= y && my <= y + bh) {
				SoundManager.play(SoundManager.SETTINGS_OPEN);
				if (this.minecraft == null) return true;
				switch (i) {
					case 0 -> this.onClose();
					case 1 -> this.minecraft.setScreen(new ClickGuiScreen(this));
					case 2 -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
					case 3 -> {
						if (this.minecraft.player != null) this.minecraft.setScreen(new AdvancementsScreen(this.minecraft.player.connection.getAdvancements(), this));
					}
					case 4 -> {
						if (this.minecraft.player != null) this.minecraft.setScreen(new StatsScreen(this, this.minecraft.player.getStats()));
					}
					case 5 -> {
						if (this.minecraft.level != null) this.minecraft.disconnectFromWorld(Component.literal("Disconnected"));
						this.minecraft.setScreen(new CrolTitleScreen());
					}
				}
				return true;
			}
		}

		// Media widget Prev / Play / Next
		float wy = cy + cardH - 34f;
		if (my >= wy && my <= wy + 24f && mx >= bx + bw - 54f && mx <= bx + bw) {
			if (mx < bx + bw - 36f) LocalAudioPlayer.prev();
			else if (mx < bx + bw - 18f) LocalAudioPlayer.togglePlayPause();
			else LocalAudioPlayer.next();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) this.minecraft.setScreen(null);
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}
}
