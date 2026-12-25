package crolclient.client.gui;

import crolclient.client.audio.SoundManager;
import crolclient.client.config.ConfigManager;
import crolclient.client.media.MediaManager;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.HudClipRect;
import crolclient.client.util.Ids;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * CrolTitleScreen: compact centered glass card that fits a phone screen height, real
 * crolclient icon, title + "1.21.11 . Fabric" badge, 5 main buttons, bottom theme chips and
 * a mini player. startup.ogg plays once when the title first opens.
 */
public final class CrolTitleScreen extends Screen {
	private static boolean startupPlayed;

	private static final class Hit {
		final int kind; // 0..4 main buttons, 10 theme chip, 11 prev, 12 play, 13 next
		final int index;
		float x, y, w, h;

		Hit(int kind, int index) {
			this.kind = kind;
			this.index = index;
		}
	}

	private final List<Hit> hits = new ArrayList<>();
	private long lastNanos = System.nanoTime();
	private float fade;
	private float[] btnX = new float[5];
	private float[] btnY = new float[5];
	private float[] btnW = new float[5];
	private float[] btnH = new float[5];
	private float cardX, cardY, cardW, cardH;

	public CrolTitleScreen() {
		super(Component.literal("CrolClient"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// custom SDF backdrop (no vanilla panorama/dirt)
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		if (!startupPlayed) {
			startupPlayed = true;
			SoundManager.startup();
		}
		fade += (1f - fade) * (1f - (float) Math.exp(-8f * dt));
		hits.clear();

		// deep dark-green backdrop
		SdfRenderer.rect(g, 0f, 0f, width, height, 0f, Theme.withAlpha(0x060A08, 1f));
		SdfRenderer.gradient(g, 0f, 0f, width, height * 0.75f, 0f, Theme.withAlpha(Theme.accentStart(), 0.38f));
		SdfRenderer.gradient(g, 0f, height * 0.45f, width, height * 0.55f, 0f, Theme.withAlpha(0x030605, 0.75f));
		// soft floating orbs
		float t = now / 1e9f;
		Draw.glow(g, width * 0.14f + (float) Math.sin(t * 0.3f) * 16f, height * 0.12f, 120f, 120f, 60f, Theme.accentEnd(), 0.28f * fade);
		Draw.glow(g, width * 0.74f + (float) Math.cos(t * 0.24f) * 14f, height * 0.5f, 150f, 150f, 75f, Theme.accentStart(), 0.22f * fade);

		// ---- compact centered card ----
		cardW = Math.min(width - 20f, 292f);
		cardH = Math.min(height - 12f, 186f);
		cardX = (width - cardW) * 0.5f;
		cardY = Math.max(6f, (height - cardH) * 0.5f - 4f);
		float a = fade;
		Draw.panel(g, cardX, cardY, cardW, cardH, 16f, a);

		// header: logo + name + badge
		float lx = cardX + 14f;
		float ly = cardY + 13f;
		Draw.glow(g, lx, ly, 30f, 30f, 10f, Theme.accentEnd(), 0.35f * a);
		Draw.image(g, Ids.id("textures/ui/logo.png"), lx, ly, 30f, 30f, 9f, Theme.withAlpha(0xFFFFFF, a));
		Text.drawBold(g, "CrolClient", lx + 38f, ly + 1f, 15f, Theme.withAlpha(Theme.textRgb(), a));
		String badge = "1.21.11 \u00B7 Fabric";
		float bw = Text.width(badge, 5.8f) + 14f;
		Draw.surface(g, lx + 38f, ly + 18f, bw, 13f, 6.5f, Theme.accent(0.4f), 0.35f, a);
		Text.drawCentered(g, badge, lx + 38f + bw * 0.5f, ly + 24.5f, 5.8f, Theme.withAlpha(Theme.accentEnd(), a));
		// right side small hint
		Text.drawRight(g, "RShift \u00B7 Menu", cardX + cardW - 14f, ly + 24.5f, 5.6f, Theme.withAlpha(Theme.textDimRgb(), a * 0.9f));

		// buttons
		float bx = cardX + 12f;
		float bTop = cardY + 52f;
		float fullW = cardW - 24f;
		float halfW = (fullW - 6f) * 0.5f;
		float bh = 25f;
		float gap = 5f;
		// Singleplayer (primary, full width)
		setBtn(0, bx, bTop, fullW, bh);
		setBtn(1, bx, bTop + bh + gap, halfW, bh);
		setBtn(2, bx + halfW + 6f, bTop + bh + gap, halfW, bh);
		setBtn(3, bx, bTop + (bh + gap) * 2f, halfW, bh);
		setBtn(4, bx + halfW + 6f, bTop + (bh + gap) * 2f, halfW, bh);
		String[] labels = {"Singleplayer", "Multiplayer", "Options", "CrolClient", "Quit Game"};
		String[] icons = {"\uE0BA", "\uE002", "\uE004", "\uE001", "\uE005"};
		for (int i = 0; i < 5; i++) {
			boolean hov = inRect(mouseX, mouseY, btnX[i], btnY[i], btnW[i], btnH[i]);
			if (i == 0) {
				Draw.glow(g, btnX[i], btnY[i], btnW[i], btnH[i], 10f, Theme.accentEnd(), (hov ? 0.4f : 0.22f) * a);
				Draw.surface(g, btnX[i], btnY[i], btnW[i], btnH[i], 10f, Theme.accent(0.4f), hov ? 0.62f : 0.45f, a);
				Draw.accentOutline(g, btnX[i], btnY[i], btnW[i], btnH[i], 10f, 0.9f, a);
			} else if (i == 4) {
				Draw.surface(g, btnX[i], btnY[i], btnW[i], btnH[i], 10f, Theme.DANGER, hov ? 0.34f : 0.16f, a);
			} else {
				Draw.surface(g, btnX[i], btnY[i], btnW[i], btnH[i], 10f, 0xFFFFFF, hov ? 0.16f : 0.06f, a);
				if (hov) {
					Draw.accentOutline(g, btnX[i], btnY[i], btnW[i], btnH[i], 10f, 0.7f, a);
				}
			}
			float cy = btnY[i] + btnH[i] * 0.5f;
			Text.icon(g, icons[i], btnX[i] + 9f, cy - 4.5f, 9f, Theme.withAlpha(i == 0 || hov ? 0xFFFFFF : Theme.textDimRgb(), a));
			Text.draw(g, labels[i], btnX[i] + 23f, cy - 0.45f * 7.2f, 7.2f, Theme.withAlpha(Theme.textRgb(), a));
			hits.add(makeHit(i, 0, btnX[i], btnY[i], btnW[i], btnH[i]));
		}
		// tiny footer line inside the card
		Text.drawCentered(g, "CrolClient 1.0.0  \u00B7  Dark Green Glass", cardX + cardW * 0.5f, cardY + cardH - 11f, 5.6f, Theme.withAlpha(Theme.textDimRgb(), a * 0.85f));

		// ---- bottom strip: theme chips (left) + mini player (right) ----
		float stripY = height - 24f;
		Theme.Preset[] presets = Theme.Preset.values();
		float chipX = 10f;
		for (int i = 0; i < presets.length; i++) {
			Theme.Preset p = presets[i];
			boolean active = Theme.preset == p;
			boolean hov = inRect(mouseX, mouseY, chipX, stripY, 22f, 16f);
			float lift = active ? 0f : (hov ? -1.5f : 0f);
			Draw.glow(g, chipX, stripY + lift, 22f, 16f, 8f, p.accentEnd, (active ? 0.45f : 0.12f) * a);
			Draw.surface(g, chipX, stripY + lift, 22f, 16f, 8f, p.tint, 0.95f, a);
			Draw.circle(g, chipX + 11f, stripY + lift + 8f, 4.2f, Theme.withAlpha(p.accentEnd, a));
			Draw.outline(g, chipX, stripY + lift, 22f, 16f, 8f, active ? Theme.withAlpha(Theme.accentEnd(), 0.95f * a) : Theme.withAlpha(0xFFFFFF, 0.18f * a));
			hits.add(makeHit(10, i, chipX, stripY, 22f, 16f));
			chipX += 26f;
		}
		// active theme label
		Text.draw(g, Theme.preset.label, chipX + 4f, stripY + 8f - 0.45f * 5.6f, 5.6f, Theme.withAlpha(Theme.textDimRgb(), a * 0.9f));

		// mini player pill on the right
		float mpW = 158f;
		float mpX = width - mpW - 10f;
		float mpY = stripY - 2f;
		Draw.panel(g, mpX, mpY, mpW, 20f, 10f, a);
		// buttons prev / play / next
		float bxs = mpX + 4f;
		int[] kinds = {11, 12, 13};
		String[] glyph = {"\uE010", MediaManager.playing() ? "\uE012" : "\uE003", "\uE011"};
		for (int i = 0; i < 3; i++) {
			boolean hov = inRect(mouseX, mouseY, bxs + i * 17f, mpY + 2f, 16f, 16f);
			Draw.surface(g, bxs + i * 17f, mpY + 2f, 16f, 16f, 8f, i == 1 ? Theme.accentEnd() : 0xFFFFFF, hov ? 0.4f : (i == 1 ? 0.3f : 0.06f), a);
			Text.drawCentered(g, glyph[i], bxs + i * 17f + 8f, mpY + 10f, 6.2f, Theme.withAlpha(0xFFFFFF, a));
			hits.add(makeHit(kinds[i], 0, bxs + i * 17f, mpY + 2f, 16f, 16f));
		}
		float tx = bxs + 54f;
		float tw = mpX + mpW - tx - 6f;
		String titleLine = MediaManager.hasTrack() ? (MediaManager.title() + (MediaManager.artist().isBlank() ? "" : " - " + MediaManager.artist())) : "Nothing playing";
		Text.draw(g, Text.trim(titleLine, 5.6f, tw), tx, mpY + 3.5f, 5.6f, Theme.withAlpha(MediaManager.hasTrack() ? Theme.textRgb() : Theme.textDimRgb(), a));
		// progress bar
		float pr = MediaManager.progress();
		float pbx = tx;
		float pby = mpY + 13f;
		float pbW = tw;
		HudClipRect clip = new HudClipRect(pbx, mpY, tw + 4f, 20f);
		Draw.fill(g, pbx, pby, pbW, 2.6f, 1.3f, Theme.withAlpha(0xFFFFFF, 0.1f * a));
		if (pr > 0.01f) {
			Draw.fill(g, pbx, pby, Math.max(2.6f, pbW * pr), 2.6f, 1.3f, Theme.withAlpha(Theme.accentEnd(), 0.95f * a));
		}
		String lyric = MediaManager.lyricNow();
		if (lyric != null && !lyric.isBlank()) {
			Text.draw(g, Text.trim(lyric, 5.2f, tw), tx, mpY + 17f, 5.0f, Theme.withAlpha(Theme.accentEnd(), a * 0.8f));
		}
	}

	private static boolean inRect(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	private void setBtn(int i, float x, float y, float w, float h) {
		btnX[i] = x;
		btnY[i] = y;
		btnW[i] = w;
		btnH[i] = h;
	}

	private static Hit makeHit(int kind, int index, float x, float y, float w, float h) {
		Hit hit = new Hit(kind, index);
		hit.x = x;
		hit.y = y;
		hit.w = w;
		hit.h = h;
		return hit;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		for (Hit h : hits) {
			if (!inRect(mx, my, h.x, h.y, h.w, h.h)) {
				continue;
			}
			if (h.kind >= 0 && h.kind <= 4) {
				clickMain(h.kind);
			} else if (h.kind == 10) {
				Theme.applyPreset(Theme.Preset.values()[h.index]);
				ConfigManager.markDirty();
				ConfigManager.saveIfDirty();
				SoundManager.switchRight();
			} else if (h.kind == 11) {
				MediaManager.prev();
				SoundManager.switchLeft();
			} else if (h.kind == 12) {
				MediaManager.toggle();
				SoundManager.click();
			} else if (h.kind == 13) {
				MediaManager.next();
				SoundManager.switchRight();
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void clickMain(int kind) {
		if (minecraft == null) {
			return;
		}
		switch (kind) {
			case 0 -> {
				SoundManager.click();
				minecraft.setScreen(new SelectWorldScreen(this));
			}
			case 1 -> {
				SoundManager.click();
				minecraft.setScreen(new JoinMultiplayerScreen(this));
			}
			case 2 -> {
				SoundManager.settingsOpen();
				minecraft.setScreen(new OptionsScreen(this, minecraft.options));
			}
			case 3 -> {
				SoundManager.settingsOpen();
				minecraft.setScreen(new ClickGuiScreen(this));
			}
			case 4 -> {
				SoundManager.shutdown();
				minecraft.stop();
			}
			default -> {
			}
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return super.keyPressed(event);
	}
}
