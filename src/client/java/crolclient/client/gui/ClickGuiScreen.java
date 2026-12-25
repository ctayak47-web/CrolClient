package crolclient.client.gui;

import crolclient.client.anim.AnimUtil;
import crolclient.client.anim.HudClipRect;
import crolclient.client.audio.SoundManager;
import crolclient.client.config.ConfigManager;
import crolclient.client.media.LocalAudioPlayer;
import crolclient.client.media.LyricsManager;
import crolclient.client.media.OnlineMusicSearch;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.*;
import crolclient.client.modules.hud.CommandBind;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import crolclient.client.modules.cosmetics.ItemSkins;
import crolclient.client.waypoints.WaypointManager;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class ClickGuiScreen extends Screen {
	private final Screen parent;
	private static final Identifier CROL_ICON = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/crol_icon.png");
	private Category activeCategory = Category.HUD;
	private int catalogPage;
	private int wpFocus;
	private String wpNameInput = "";
	private String wpXInput = "";
	private String wpYInput = "";
	private String wpZInput = "";
	private String searchQuery = "";
	private boolean searchFocused;
	private String artistInput = "";
	private String trackInput = "";
	private int mediaFocus; // 0=none, 1=artist, 2=track
	private float scrollY;
	private float targetScrollY;
	private float openAnim;
	private NumberSetting draggingSlider;
	private float draggingSliderX;
	private float draggingSliderW;
	private int themeDragging = -1;
	private float themeDragX, themeDragW;

	public ClickGuiScreen() {
		this(null);
	}

	public ClickGuiScreen(Screen parent) {
		super(Component.literal("CrolClient"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		SoundManager.play(SoundManager.SETTINGS_OPEN);
	}

	private float panelX() { return (this.width - panelW()) * 0.5f; }
	private float panelY() { return (this.height - panelH()) * 0.5f; }
	private float panelW() { return Math.min(620f, this.width - 20f); }
	private float panelH() { return Math.min(312f, this.height - 18f); }

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 24f);
		scrollY = AnimUtil.approach(scrollY, targetScrollY, 26f);

		// Soft dim
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x040906, 0.34f * openAnim));

		float px = panelX();
		float py = panelY() + (1f - openAnim) * 12f;
		float pw = panelW();
		float ph = panelH();
		float r = Math.min(18f, ThemeManager.cornerRadius() + 4f);

		CrolDraw.glassPanel(g, px, py, pw, ph, r, openAnim);

		// Top bar: brand + search box + Edit HUD button
		g.blit(RenderPipelines.GUI_TEXTURED, CROL_ICON, Math.round(px + 12f), Math.round(py + 12f), 0f, 0f, 18, 18, 128, 128, 128, 128);
		MsdfText.drawBold(g, "CrolClient", px + 34f, py + 14f, 12.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		MsdfText.draw(g, "1.21.11", px + 104f, py + 17f, 7.6f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));

		float sbW = Math.min(130f, pw * 0.23f);
		float sbX = px + pw - sbW - 204f;
		float sbY = py + 10f;
		CrolDraw.glassPanel(g, sbX, sbY, sbW, 24f, 12f, openAnim);
		if (searchFocused) {
			SdfRenderer.outline(g, sbX, sbY, sbW, 24f, 12f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.70f));
		}
		String sbTxt = searchQuery.isEmpty() ? "Search..." : searchQuery;
		MsdfText.draw(g, sbTxt, sbX + 10f, sbY + 7.5f, 8.2f, CrolDraw.withAlpha(searchQuery.isEmpty() ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), openAnim));

		// Music button
		float muX = px + pw - 196f;
		boolean muHov = mouseX >= muX && mouseX <= muX + 50f && mouseY >= sbY && mouseY <= sbY + 24f;
		CrolDraw.button(g, muX, sbY, 50f, 24f, 12f, false, muHov ? 1f : 0f, openAnim);
		MsdfText.drawBoldCentered(g, "Music", muX + 25f, sbY + 7.5f, 8.0f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));

		// Skins button
		float skX = px + pw - 140f;
		boolean skHov = mouseX >= skX && mouseX <= skX + 50f && mouseY >= sbY && mouseY <= sbY + 24f;
		CrolDraw.button(g, skX, sbY, 50f, 24f, 12f, false, skHov ? 1f : 0f, openAnim);
		MsdfText.drawBoldCentered(g, "Skins", skX + 25f, sbY + 7.5f, 8.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));

		// Edit HUD button
		float ehX = px + pw - 84f;
		boolean ehHov = mouseX >= ehX && mouseX <= ehX + 72f && mouseY >= sbY && mouseY <= sbY + 24f;
		CrolDraw.button(g, ehX, sbY, 72f, 24f, 12f, true, ehHov ? 1f : 0f, openAnim);
		MsdfText.drawBoldCentered(g, "Edit HUD", ehX + 36f, sbY + 7.5f, 8.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));

		// Horizontal Category Tabs (touch-friendly >= 30px height)
		float tabY = py + 42f;
		float tabX = px + 14f;
		float tabGap = 4f;
		float tabW = (pw - 28f - tabGap * (Category.values().length - 1)) / Category.values().length;
		for (Category cat : Category.values()) {
			boolean sel = activeCategory == cat;
			boolean hov = mouseX >= tabX && mouseX <= tabX + tabW && mouseY >= tabY && mouseY <= tabY + 28f;
			CrolDraw.button(g, tabX, tabY, tabW, 28f, 9f, sel, hov ? 0.7f : 0f, openAnim);
			MsdfText.drawBoldCentered(g, cat.title, tabX + tabW * 0.5f, tabY + 10.5f, 6.8f, CrolDraw.withAlpha(sel ? ThemeManager.textPrimary() : ThemeManager.textSecondary(), openAnim));
			tabX += tabW + tabGap;
		}

		// Content area
		float cx = px + 14f;
		float cy = py + 78f;
		float cw = pw - 28f;
		float ch = ph - 90f;

		HudClipRect.push(g, cx, cy, cw, ch);
		if (activeCategory == Category.THEMES && searchQuery.isEmpty()) {
			renderThemesTab(g, cx, cy - scrollY, cw, mouseX, mouseY);
		} else if (activeCategory == Category.MEDIA && searchQuery.isEmpty()) {
			renderMediaTab(g, cx, cy - scrollY, cw, mouseX, mouseY);
		} else if (activeCategory == Category.WAYPOINTS && searchQuery.isEmpty()) {
			renderWaypointsTab(g, cx, cy - scrollY, cw, mouseX, mouseY);
		} else if (activeCategory == Category.COSMETICS && searchQuery.isEmpty()) {
			float catH = renderCosmeticsCatalog(g, cx, cy - scrollY, cw, mouseX, mouseY);
			renderModulesGrid(g, cx, cy - scrollY + catH + 8f, cw, mouseX, mouseY);
		} else {
			renderModulesGrid(g, cx, cy - scrollY, cw, mouseX, mouseY);
		}
		HudClipRect.pop(g);
	}

	private void renderModulesGrid(GuiGraphics g, float x, float y, float w, int mx, int my) {
		List<Module> list = ModuleManager.search(activeCategory, searchQuery);
		float gap = 8f;
		float colW = (w - gap) * 0.5f;
		float[] colY = {y, y};

		for (int i = 0; i < list.size(); i++) {
			Module m = list.get(i);
			m.toggleAnim = AnimUtil.approach(m.toggleAnim, m.enabled ? 1f : 0f, 26f);
			m.expandAnim = AnimUtil.approach(m.expandAnim, m.expanded ? 1f : 0f, 22f);

			int col = colY[0] <= colY[1] ? 0 : 1;
			float mx0 = x + col * (colW + gap);
			float my0 = colY[col];

			float settingsH = 0f;
			if (m.expandAnim > 0.01f) {
				int vis = 0;
				for (Setting<?> s : m.settings) if (s.isVisible()) vis++;
				settingsH = vis * 22f * m.expandAnim + 6f * m.expandAnim;
			}
			float cardH = 44f + settingsH;
			boolean hov = mx >= mx0 && mx <= mx0 + colW && my >= my0 && my <= my0 + 44f;

			CrolDraw.card(g, mx0, my0, colW, cardH, ThemeManager.effectiveRadius(20f), m.enabled, hov ? 1f : 0f, openAnim);
			MsdfText.drawBold(g, m.name, mx0 + 10f, my0 + 9f, 9.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
			MsdfText.draw(g, m.description, mx0 + 10f, my0 + 23f, 7.2f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));

			// Toggle switch (touch friendly)
			if (!m.settings.isEmpty()) {
				MsdfText.draw(g, m.expanded ? "v" : ">", mx0 + colW - 52f, my0 + 15.5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));
			}
			CrolDraw.toggle(g, mx0 + colW - 40f, my0 + 12f, 30f, 16f, m.toggleAnim, openAnim);

			// Expanded settings
			if (m.expandAnim > 0.05f) {
				float sy = my0 + 44f;
				for (Setting<?> s : m.settings) {
					if (!s.isVisible()) continue;
					drawSettingRow(g, s, mx0 + 10f, sy, colW - 20f, mx, my);
					sy += 22f * m.expandAnim;
				}
			}
			colY[col] += cardH + gap;
		}
	}

	private void drawSettingRow(GuiGraphics g, Setting<?> s, float x, float y, float w, int mx, int my) {
		float alpha = openAnim;
		if (s instanceof BooleanSetting bs) {
			bs.anim = AnimUtil.approach(bs.anim, bs.isEnabled() ? 1f : 0f, 26f);
			MsdfText.draw(g, s.name, x, y + 5f, 7.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			CrolDraw.toggle(g, x + w - 26f, y + 3f, 26f, 13f, bs.anim, alpha);
		} else if (s instanceof NumberSetting ns) {
			MsdfText.draw(g, s.name, x, y + 1f, 7.5f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			String val = ns.formatted();
			MsdfText.drawBold(g, val, x + w - MsdfText.widthBold(val, 7.5f), y + 1f, 7.5f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
			float barY = y + 13f;
			SdfRenderer.rect(g, x, barY, w, 4f, 2f, CrolDraw.withAlpha(0xFFFFFF, 0.14f * alpha));
			SdfRenderer.rect(g, x, barY, w * ns.normalized(), 4f, 2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.90f * alpha));
		} else if (s instanceof ModeSetting ms) {
			MsdfText.draw(g, s.name, x, y + 5f, 7.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			String val = ms.get();
			float pw = MsdfText.width(val, 7.6f) + 14f;
			CrolDraw.pill(g, x + w - pw, y + 2f, pw, 16f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.65f * alpha), 0.16f);
			MsdfText.drawBoldCentered(g, val, x + w - pw * 0.5f, y + 6f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		} else if (s instanceof ColorSetting cs) {
			MsdfText.draw(g, s.name, x, y + 5f, 7.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			SdfRenderer.rect(g, x + w - 18f, y + 2f, 18f, 15f, 5f, CrolDraw.withAlpha(cs.getRgb(), alpha));
			SdfRenderer.outline(g, x + w - 18f, y + 2f, 18f, 15f, 5f, CrolDraw.withAlpha(0xFFFFFF, 0.35f * alpha));
		} else if (s instanceof StringSetting ss) {
			MsdfText.draw(g, s.name + ": " + ss.get(), x, y + 5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		} else if (s instanceof BindSetting bs) {
			MsdfText.draw(g, s.name, x, y + 5f, 7.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			String lbl = bs.label();
			float pw = Math.max(32f, MsdfText.width(lbl, 7.4f) + 12f);
			CrolDraw.pill(g, x + w - pw, y + 2f, pw, 16f, CrolDraw.withAlpha(0x16221C, 0.80f * alpha), 0.18f);
			MsdfText.drawCentered(g, lbl, x + w - pw * 0.5f, y + 6f, 7.4f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		}
	}

	private void renderThemesTab(GuiGraphics g, float x, float y, float w, int mx, int my) {
		MsdfText.drawBold(g, "Theme Presets", x, y, 9.2f, ThemeManager.textPrimary());
		y += 16f;
		float gap = 6f;
		ThemeManager.Preset[] presets = ThemeManager.Preset.values();
		float pw = (w - gap * (presets.length - 1)) / presets.length;
		for (ThemeManager.Preset p : presets) {
			boolean sel = ThemeManager.preset() == p;
			CrolDraw.button(g, x + (pw + gap) * p.ordinal(), y, pw, 26f, 8f, sel, 0f, openAnim);
			MsdfText.drawBoldCentered(g, p.title, x + (pw + gap) * p.ordinal() + pw * 0.5f, y + 9f, 7.2f, ThemeManager.textPrimary());
		}
		y += 38f;

		drawThemeSlider(g, x, y, w, "Corner Radius", ThemeManager.cornerRadius(), 4f, 22f, (int) ThemeManager.cornerRadius() + "px"); y += 26f;
		drawThemeSlider(g, x, y, w, "Glass Opacity", ThemeManager.glassOpacity(), 0.08f, 0.65f, String.format("%.2f", ThemeManager.glassOpacity())); y += 26f;
		drawThemeSlider(g, x, y, w, "Blur Strength", ThemeManager.blurStrength(), 0f, 1f, Math.round(ThemeManager.blurStrength() * 100f) + "%"); y += 26f;
		drawThemeSlider(g, x, y, w, "Edge Fresnel", ThemeManager.edgeHighlight(), 0f, 1f, Math.round(ThemeManager.edgeHighlight() * 100f) + "%"); y += 26f;
		drawThemeSlider(g, x, y, w, "Shadow & Glow", ThemeManager.shadowGlow(), 0f, 1f, Math.round(ThemeManager.shadowGlow() * 100f) + "%"); y += 26f;
		drawThemeSlider(g, x, y, w, "UI Scale", ThemeManager.uiScale(), 0.75f, 1.35f, String.format("%.2fx", ThemeManager.uiScale())); y += 26f;
		drawThemeSlider(g, x, y, w, "Animation Speed", ThemeManager.animationSpeed(), 0.5f, 2.0f, String.format("%.1fx", ThemeManager.animationSpeed())); y += 30f;

		// Quick toggles row
		float bw = (w - 18f) / 4f;
		CrolDraw.button(g, x, y, bw, 24f, 8f, false, 0f, openAnim);
		MsdfText.drawCentered(g, "Style: " + ThemeManager.glassStyle().title, x + bw * 0.5f, y + 8f, 7.6f, ThemeManager.textPrimary());

		CrolDraw.button(g, x + bw + 6f, y, bw, 24f, 8f, false, 0f, openAnim);
		MsdfText.drawCentered(g, "Quality: " + ThemeManager.qualityMode().title, x + bw * 1.5f + 6f, y + 8f, 7.6f, ThemeManager.textPrimary());

		CrolDraw.button(g, x + (bw + 6f) * 2f, y, bw, 24f, 8f, false, 0f, openAnim);
		MsdfText.drawCentered(g, "Font: " + ThemeManager.fontFamily(), x + bw * 2.5f + 12f, y + 8f, 7.6f, ThemeManager.textPrimary());

		CrolDraw.button(g, x + (bw + 6f) * 3f, y, bw, 24f, 8f, ThemeManager.uiSounds(), 0f, openAnim);
		MsdfText.drawCentered(g, "Sounds: " + (ThemeManager.uiSounds() ? "ON" : "OFF"), x + bw * 3.5f + 18f, y + 8f, 7.6f, ThemeManager.textPrimary());
		y += 34f;

		// Interactive Custom Theme Color Palette (click any swatch to set custom accent!)
		MsdfText.drawBold(g, "Custom Accent Palette", x, y, 8.6f, ThemeManager.textPrimary());
		y += 14f;
		int[] swatches = {
			0x19E06B, 0x00F5A0, 0x2DD4BF, 0x38BDF8, 0x60A5FA, 0x818CF8, 0xA78BFA, 0xE879F9,
			0xF472B6, 0xFB7185, 0xF87171, 0xFB923C, 0xFACC15, 0xA3E635, 0x4ADE80, 0x94A3B8
		};
		float swSize = Math.min(26f, (w - 15 * 4f) / 16f);
		for (int i = 0; i < swatches.length; i++) {
			float sx = x + i * (swSize + 4f);
			boolean sel = ThemeManager.preset() == ThemeManager.Preset.CUSTOM && ThemeManager.accentEndRgb() == swatches[i];
			SdfRenderer.rect(g, sx, y, swSize, 20f, 6f, CrolDraw.withAlpha(swatches[i], 0.94f));
			if (sel) {
				SdfRenderer.outline(g, sx - 1.5f, y - 1.5f, swSize + 3f, 23f, 7f, 0xFFFFFFFF);
			}
		}
	}

	private void drawThemeSlider(GuiGraphics g, float x, float y, float w, String label, float val, float min, float max, String txt) {
		float norm = Math.max(0f, Math.min(1f, (val - min) / (max - min)));
		MsdfText.draw(g, label, x, y, 8.2f, ThemeManager.textSecondary());
		MsdfText.drawBold(g, txt, x + w - MsdfText.widthBold(txt, 8.2f), y, 8.2f, ThemeManager.textPrimary());
		SdfRenderer.rect(g, x, y + 13f, w, 5f, 2.5f, CrolDraw.withAlpha(0xFFFFFF, 0.14f));
		SdfRenderer.rect(g, x, y + 13f, w * norm, 5f, 2.5f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.92f));
	}

	private void renderMediaTab(GuiGraphics g, float x, float y, float w, int mx, int my) {
		CrolDraw.glassPanel(g, x, y, w, 122f, 12f, openAnim);
		String track = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
		MsdfText.drawBold(g, track, x + 14f, y + 10f, 10.5f, ThemeManager.textPrimary());
		MsdfText.draw(g, "Lyrics: " + LyricsManager.status() + "  ·  Online: " + OnlineMusicSearch.status() + "  ·  Local: " + LocalAudioPlayer.trackCount(), x + 14f, y + 24f, 7.4f, ThemeManager.textSecondary());

		// Interactive Artist & Track inputs + Fetch button
		float iy = y + 38f;
		float inputW = (w - 28f - 84f - 12f) * 0.5f;
		drawInputBox(g, x + 14f, iy, inputW, 24f, artistInput, "Artist...", mediaFocus == 1);
		drawInputBox(g, x + 14f + inputW + 6f, iy, inputW, 24f, trackInput, "Track title...", mediaFocus == 2);
		float fx = x + 14f + (inputW + 6f) * 2f;
		CrolDraw.button(g, fx, iy, 84f, 24f, 8f, true, 0f, openAnim);
		MsdfText.drawBoldCentered(g, "Find Lyrics", fx + 42f, iy + 8f, 7.8f, ThemeManager.textPrimary());

		MsdfText.draw(g, LyricsManager.currentLine().isEmpty() ? "Tap Artist/Track, type name, press Find Lyrics" : LyricsManager.currentLine(), x + 14f, y + 70f, 8.2f, ThemeManager.accentHoverRgb() | 0xFF000000);

		String[] btns = {"Prev", "Play/Pause", "Next", "Restart", "-1s", "+1s"};
		float bw = (w - 28f - 5 * 6f) / 6f;
		for (int i = 0; i < btns.length; i++) {
			float bx = x + 14f + i * (bw + 6f);
			CrolDraw.button(g, bx, y + 90f, bw, 22f, 7f, i == 1, 0f, openAnim);
			MsdfText.drawBoldCentered(g, btns[i], bx + bw * 0.5f, y + 97f, 7.4f, ThemeManager.textPrimary());
		}

		renderModulesGrid(g, x, y + 134f, w, mx, my);
	}

	private void drawInputBox(GuiGraphics g, float x, float y, float w, float h, String val, String placeholder, boolean focused) {
		SdfRenderer.rect(g, x, y, w, h, 8f, CrolDraw.withAlpha(0x060B08, 0.72f * openAnim));
		SdfRenderer.outline(g, x, y, w, h, 8f, CrolDraw.withAlpha(focused ? ThemeManager.accentHoverRgb() : 0xFFFFFF, focused ? 0.85f : 0.16f));
		String txt = val.isEmpty() ? placeholder : val;
		MsdfText.draw(g, txt, x + 8f, y + 8f, 7.8f, CrolDraw.withAlpha(val.isEmpty() ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), openAnim));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		float px = panelX();
		float py = panelY();
		float pw = panelW();
		float ph = panelH();

		// Music button
		float sbY = py + 10f;
		float muX = px + pw - 196f;
		if (mx >= muX && mx <= muX + 50f && my >= sbY && my <= sbY + 24f) {
			if (this.minecraft != null) this.minecraft.setScreen(new CrolMusicScreen(this));
			return true;
		}

		// Skins button
		float skX = px + pw - 140f;
		if (mx >= skX && mx <= skX + 50f && my >= sbY && my <= sbY + 24f) {
			if (this.minecraft != null) this.minecraft.setScreen(new CrolSkinsScreen(this));
			return true;
		}

		// Edit HUD button
		float ehX = px + pw - 84f;
		if (mx >= ehX && mx <= ehX + 72f && my >= sbY && my <= sbY + 24f) {
			if (this.minecraft != null) this.minecraft.setScreen(new HudEditorScreen(this));
			return true;
		}

		// Search box
		float sbW = Math.min(165f, pw * 0.28f);
		float sbX = px + pw - sbW - 204f;
		searchFocused = (mx >= sbX && mx <= sbX + sbW && my >= sbY && my <= sbY + 24f);
		if (searchFocused) return true;

		// Category Tabs
		float tabY = py + 42f;
		float tabX = px + 14f;
		float tabGap = 4f;
		float tabW = (pw - 28f - tabGap * (Category.values().length - 1)) / Category.values().length;
		for (Category cat : Category.values()) {
			if (mx >= tabX && mx <= tabX + tabW && my >= tabY && my <= tabY + 28f) {
				activeCategory = cat;
				targetScrollY = 0f;
				scrollY = 0f;
				SoundManager.play(SoundManager.SWITCH_LEFT);
				return true;
			}
			tabX += tabW + tabGap;
		}

		float cx = px + 14f;
		float cy = py + 78f - scrollY;
		float cw = pw - 28f;

		if (activeCategory == Category.THEMES && searchQuery.isEmpty()) {
			return clickThemes(cx, cy, cw, mx, my);
		}
		if (activeCategory == Category.WAYPOINTS && searchQuery.isEmpty()) {
			return clickWaypoints(cx, cy, cw, mx, my);
		}
		if (activeCategory == Category.COSMETICS && searchQuery.isEmpty()) {
			if (clickCosmeticsCatalog(cx, cy, cw, mx, my)) return true;
			cy += 126f;
		}
		if (activeCategory == Category.MEDIA && searchQuery.isEmpty()) {
			mediaFocus = 0;
			float iy = cy + 38f;
			float inputW = (cw - 28f - 84f - 12f) * 0.5f;
			if (my >= iy && my <= iy + 24f) {
				if (mx >= cx + 14f && mx <= cx + 14f + inputW) {
					mediaFocus = 1; searchFocused = false; return true;
				}
				float tx = cx + 14f + inputW + 6f;
				if (mx >= tx && mx <= tx + inputW) {
					mediaFocus = 2; searchFocused = false; return true;
				}
				float fx = cx + 14f + (inputW + 6f) * 2f;
				if (mx >= fx && mx <= fx + 84f) {
					LyricsManager.fetchFromLrclib(artistInput, trackInput);
				OnlineMusicSearch.search((artistInput + " " + trackInput).trim());
					return true;
				}
			}
			if (my >= cy + 90f && my <= cy + 112f) {
				float bw = (cw - 28f - 5 * 6f) / 6f;
				for (int i = 0; i < 6; i++) {
					float bx = cx + 14f + i * (bw + 6f);
					if (mx >= bx && mx <= bx + bw) {
						switch (i) {
							case 0 -> LocalAudioPlayer.prev();
							case 1 -> LocalAudioPlayer.togglePlayPause();
							case 2 -> LocalAudioPlayer.next();
							case 3 -> LyricsManager.restartTimer();
							case 4 -> LyricsManager.nudgeOffset(-1000L);
							case 5 -> LyricsManager.nudgeOffset(1000L);
						}
						return true;
					}
				}
			}
			cy += 134f;
		}

		// Module grid clicks
		List<Module> list = ModuleManager.search(activeCategory, searchQuery);
		float gap = 8f;
		float colW = (cw - gap) * 0.5f;
		float[] colY = {cy, cy};
		for (Module m : list) {
			int col = colY[0] <= colY[1] ? 0 : 1;
			float mx0 = cx + col * (colW + gap);
			float my0 = colY[col];
			float settingsH = 0f;
			if (m.expandAnim > 0.01f) {
				int vis = 0;
				for (Setting<?> s : m.settings) if (s.isVisible()) vis++;
				settingsH = vis * 22f * m.expandAnim + 6f * m.expandAnim;
			}
			if (mx >= mx0 && mx <= mx0 + colW && my >= my0 && my <= my0 + 44f) {
				if (button == 1) {
					if (!m.settings.isEmpty()) {
						m.setExpanded(!m.expanded);
						SoundManager.play(SoundManager.SWITCH_RIGHT);
					}
				} else {
					m.toggle();
				}
				return true;
			}
			if (m.expandAnim > 0.5f) {
				float sy = my0 + 44f;
				for (Setting<?> s : m.settings) {
					if (!s.isVisible()) continue;
					if (mx >= mx0 + 10f && mx <= mx0 + colW - 10f && my >= sy && my <= sy + 20f) {
						if (s instanceof BooleanSetting bs) {
							bs.toggle();
							ConfigManager.markDirty();
						} else if (s instanceof NumberSetting ns) {
							draggingSlider = ns;
							draggingSliderX = mx0 + 10f;
							draggingSliderW = colW - 20f;
							updateSlider(mx);
						} else if (s instanceof ModeSetting ms) {
							ms.cycle(button == 1 ? -1 : 1);
							SoundManager.play(SoundManager.SWITCH_RIGHT);
							ConfigManager.markDirty();
						} else if (s instanceof ColorSetting cs) {
							cs.cyclePreset();
							ConfigManager.markDirty();
						}
						return true;
					}
					sy += 22f;
				}
			}
			colY[col] += 44f + settingsH + gap;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private boolean clickThemes(float x, float y, float w, double mx, double my) {
		float ty = y + 16f;
		ThemeManager.Preset[] presets = ThemeManager.Preset.values();
		float gap = 6f;
		float pw = (w - gap * (presets.length - 1)) / presets.length;
		if (my >= ty && my <= ty + 26f) {
			for (ThemeManager.Preset p : presets) {
				float px = x + (pw + gap) * p.ordinal();
				if (mx >= px && mx <= px + pw) {
					ThemeManager.setPreset(p);
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					ConfigManager.markDirty();
					return true;
				}
			}
		}
		ty += 38f;
		for (int i = 0; i < 7; i++) {
			if (my >= ty && my <= ty + 22f && mx >= x && mx <= x + w) {
				themeDragging = i;
				themeDragX = x;
				themeDragW = w;
				applyThemeSlider(mx);
				return true;
			}
			ty += 26f;
		}
		ty += 4f;
		if (my >= ty && my <= ty + 24f) {
			float bw = (w - 18f) / 4f;
			if (mx >= x && mx <= x + bw) {
				ThemeManager.GlassStyle[] st = ThemeManager.GlassStyle.values();
				ThemeManager.setGlassStyle(st[(ThemeManager.glassStyle().ordinal() + 1) % st.length]);
				ConfigManager.markDirty();
				return true;
			}
			if (mx >= x + bw + 6f && mx <= x + bw * 2f + 6f) {
				ThemeManager.QualityMode[] qm = ThemeManager.QualityMode.values();
				ThemeManager.setQualityMode(qm[(ThemeManager.qualityMode().ordinal() + 1) % qm.length]);
				ConfigManager.markDirty();
				return true;
			}
			if (mx >= x + (bw + 6f) * 2f && mx <= x + bw * 3f + 12f) {
				String[] f = ThemeManager.FONT_FAMILIES;
				int idx = 0;
				for (int k = 0; k < f.length; k++) if (f[k].equals(ThemeManager.fontFamily())) idx = k;
				ThemeManager.setFontFamily(f[(idx + 1) % f.length]);
				ConfigManager.markDirty();
				return true;
			}
			if (mx >= x + (bw + 6f) * 3f && mx <= x + w) {
				ThemeManager.setUiSounds(!ThemeManager.uiSounds());
				ConfigManager.markDirty();
				return true;
			}
		}
		// Interactive Custom Accent Palette clicks
		float palY = y + 34f + 14f;
		if (my >= palY && my <= palY + 22f) {
			int[] swatches = {
				0x19E06B, 0x00F5A0, 0x2DD4BF, 0x38BDF8, 0x60A5FA, 0x818CF8, 0xA78BFA, 0xE879F9,
				0xF472B6, 0xFB7185, 0xF87171, 0xFB923C, 0xFACC15, 0xA3E635, 0x4ADE80, 0x94A3B8
			};
			float swSize = Math.min(26f, (w - 15 * 4f) / 16f);
			for (int i = 0; i < swatches.length; i++) {
				float sx = x + i * (swSize + 4f);
				if (mx >= sx && mx <= sx + swSize) {
					int endRgb = swatches[i];
					int startRgb = CrolDraw.lerpColor(0xFF000000 | endRgb, 0xFF050A08, 0.45f) & 0xFFFFFF;
					ThemeManager.setAccentStartRgb(startRgb);
					ThemeManager.setAccentEndRgb(endRgb);
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					ConfigManager.markDirty();
					return true;
				}
			}
		}
		return false;
	}

	private void applyThemeSlider(double mx) {
		float t = (float) Math.max(0.0, Math.min(1.0, (mx - themeDragX) / Math.max(1.0, themeDragW)));
		switch (themeDragging) {
			case 0 -> ThemeManager.setCornerRadius(4f + t * 18f);
			case 1 -> ThemeManager.setGlassOpacity(0.08f + t * 0.57f);
			case 2 -> ThemeManager.setBlurStrength(t);
			case 3 -> ThemeManager.setEdgeHighlight(t);
			case 4 -> ThemeManager.setShadowGlow(t);
			case 5 -> ThemeManager.setUiScale(0.75f + t * 0.60f);
			case 6 -> ThemeManager.setAnimationSpeed(0.5f + t * 1.5f);
		}
		ConfigManager.markDirty();
	}

	private void updateSlider(double mx) {
		if (draggingSlider == null) return;
		double t = Math.max(0.0, Math.min(1.0, (mx - draggingSliderX) / Math.max(1.0, draggingSliderW)));
		draggingSlider.setDouble(draggingSlider.min + (draggingSlider.max - draggingSlider.min) * t);
		ConfigManager.markDirty();
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (draggingSlider != null) {
			updateSlider(event.x());
			return true;
		}
		if (themeDragging >= 0) {
			applyThemeSlider(event.x());
			return true;
		}
		// Touch swipe scrolling
		targetScrollY = Math.max(0f, Math.min(600f, targetScrollY - (float) dy));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingSlider = null;
		themeDragging = -1;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		targetScrollY = Math.max(0f, Math.min(600f, targetScrollY - (float) scrollY * 22f));
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		int cp = event.codepoint();
		if (cp >= 32) {
			String ch = new String(Character.toChars(cp));
			if (searchFocused) {
				searchQuery += ch; targetScrollY = 0f; return true;
			} else if (mediaFocus == 1) {
				artistInput += ch; return true;
			} else if (mediaFocus == 2) {
				trackInput += ch; return true;
			} else if (wpFocus == 1) {
				wpNameInput += ch; return true;
			} else if (wpFocus == 2) {
				wpXInput += ch; return true;
			} else if (wpFocus == 3) {
				wpYInput += ch; return true;
			} else if (wpFocus == 4) {
				wpZInput += ch; return true;
			}
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (searchFocused || mediaFocus > 0 || wpFocus > 0) {
			if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
				if (searchFocused && !searchQuery.isEmpty()) searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
				else if (mediaFocus == 1 && !artistInput.isEmpty()) artistInput = artistInput.substring(0, artistInput.length() - 1);
				else if (mediaFocus == 2 && !trackInput.isEmpty()) trackInput = trackInput.substring(0, trackInput.length() - 1);
				else if (wpFocus == 1 && !wpNameInput.isEmpty()) wpNameInput = wpNameInput.substring(0, wpNameInput.length() - 1);
				else if (wpFocus == 2 && !wpXInput.isEmpty()) wpXInput = wpXInput.substring(0, wpXInput.length() - 1);
				else if (wpFocus == 3 && !wpYInput.isEmpty()) wpYInput = wpYInput.substring(0, wpYInput.length() - 1);
				else if (wpFocus == 4 && !wpZInput.isEmpty()) wpZInput = wpZInput.substring(0, wpZInput.length() - 1);
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ENTER) {
				if (mediaFocus > 0) LyricsManager.fetchFromLrclib(artistInput, trackInput);
				searchFocused = false;
				mediaFocus = 0;
				wpFocus = 0;
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				searchFocused = false;
				mediaFocus = 0;
				return true;
			}
		}
		return super.keyPressed(event);
	}

	private void renderWaypointsTab(GuiGraphics g, float x, float y, float w, int mx, int my) {
		float alpha = openAnim;
		CrolDraw.card(g, x, y, w, 74f, ThemeManager.effectiveRadius(18f), false, 0f, alpha);
		MsdfText.drawBold(g, "Waypoints & GPS", x + 12f, y + 9f, 9.5f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));

		float iy = y + 30f;
		float nw = w * 0.30f;
		float cw = w * 0.13f;
		float gap = 5f;
		drawWpField(g, x + 12f, iy, nw, wpNameInput.isEmpty() ? "Name..." : wpNameInput, wpFocus == 1, wpNameInput.isEmpty(), alpha);
		drawWpField(g, x + 12f + nw + gap, iy, cw, wpXInput, wpFocus == 2, false, alpha);
		drawWpField(g, x + 12f + nw + cw + gap * 2f, iy, cw, wpYInput, wpFocus == 3, false, alpha);
		drawWpField(g, x + 12f + nw + cw * 2f + gap * 3f, iy, cw, wpZInput, wpFocus == 4, false, alpha);

		float bx = x + 12f + nw + cw * 3f + gap * 4f;
		float bw = (x + w - 12f - bx - gap) * 0.5f;
		CrolDraw.button(g, bx, iy, bw, 24f, 8f, false, 0f, alpha);
		MsdfText.drawBoldCentered(g, "Here", bx + bw * 0.5f, iy + 8f, 7.6f, ThemeManager.textPrimary());
		CrolDraw.button(g, bx + bw + gap, iy, bw, 24f, 8f, true, 0f, alpha);
		MsdfText.drawBoldCentered(g, "Add", bx + bw + gap + bw * 0.5f, iy + 8f, 7.6f, ThemeManager.textPrimary());

		float ly = y + 84f;
		java.util.List<WaypointManager.Waypoint> list = WaypointManager.all();
		for (int i = 0; i < list.size(); i++) {
			WaypointManager.Waypoint wp = list.get(i);
			boolean active = WaypointManager.gpsIndex() == i;
			CrolDraw.card(g, x, ly, w, 32f, 12f, active, 0f, alpha);
			String info = wp.name + "  [" + Math.round(wp.x) + ", " + Math.round(wp.y) + ", " + Math.round(wp.z) + "]  (" + wp.dimension + ")";
			MsdfText.drawBold(g, info, x + 12f, ly + 11f, 8.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));

			float delX = x + w - 44f;
			float gpsX = delX - 46f;
			CrolDraw.button(g, gpsX, ly + 6f, 40f, 20f, 7f, active, 0f, alpha);
			MsdfText.drawBoldCentered(g, active ? "OFF" : "GPS", gpsX + 20f, ly + 12f, 7.2f, ThemeManager.textPrimary());
			CrolDraw.button(g, delX, ly + 6f, 36f, 20f, 7f, false, 0f, alpha);
			MsdfText.drawBoldCentered(g, "Del", delX + 18f, ly + 12f, 7.2f, 0xFFFF6B6B);
			ly += 38f;
		}
	}

	private void drawWpField(GuiGraphics g, float x, float y, float w, String text, boolean focused, boolean placeholder, float alpha) {
		SdfRenderer.rect(g, x, y, w, 24f, 7f, CrolDraw.withAlpha(0x000000, 0.35f * alpha));
		SdfRenderer.outline(g, x, y, w, 24f, 7f, CrolDraw.withAlpha(focused ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (focused ? 0.9f : 0.2f) * alpha));
		MsdfText.draw(g, text, x + 7f, y + 8f, 7.4f, CrolDraw.withAlpha(placeholder ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), alpha));
	}

	private boolean clickWaypoints(float x, float y, float w, double mx, double my) {
		wpFocus = 0;
		float iy = y + 30f;
		float nw = w * 0.30f;
		float cw = w * 0.13f;
		float gap = 5f;
		if (my >= iy && my <= iy + 24f) {
			if (mx >= x + 12f && mx <= x + 12f + nw) { wpFocus = 1; searchFocused = false; return true; }
			float x0 = x + 12f + nw + gap;
			if (mx >= x0 && mx <= x0 + cw) { wpFocus = 2; searchFocused = false; return true; }
			float y0 = x0 + cw + gap;
			if (mx >= y0 && mx <= y0 + cw) { wpFocus = 3; searchFocused = false; return true; }
			float z0 = y0 + cw + gap;
			if (mx >= z0 && mx <= z0 + cw) { wpFocus = 4; searchFocused = false; return true; }
			float bx = z0 + cw + gap;
			float bw = (x + w - 12f - bx - gap) * 0.5f;
			if (mx >= bx && mx <= bx + bw && this.minecraft != null && this.minecraft.player != null) {
				wpXInput = String.valueOf((int) Math.round(this.minecraft.player.getX()));
				wpYInput = String.valueOf((int) Math.round(this.minecraft.player.getY()));
				wpZInput = String.valueOf((int) Math.round(this.minecraft.player.getZ()));
				return true;
			}
			if (mx >= bx + bw + gap && mx <= bx + bw * 2f + gap) {
				try {
					double wx = Double.parseDouble(wpXInput.trim());
					double wy = Double.parseDouble(wpYInput.trim());
					double wz = Double.parseDouble(wpZInput.trim());
					WaypointManager.add(wpNameInput, wx, wy, wz, ThemeManager.accentHoverRgb());
					wpNameInput = "";
				} catch (NumberFormatException ignored) {
				}
				return true;
			}
		}

		float ly = y + 84f;
		java.util.List<WaypointManager.Waypoint> list = WaypointManager.all();
		for (int i = 0; i < list.size(); i++) {
			if (my >= ly && my <= ly + 32f) {
				float delX = x + w - 44f;
				float gpsX = delX - 46f;
				if (mx >= gpsX && mx <= gpsX + 40f) { WaypointManager.setGps(i); return true; }
				if (mx >= delX && mx <= delX + 36f) { WaypointManager.remove(i); return true; }
			}
			ly += 38f;
		}
		return false;
	}

	private float renderCosmeticsCatalog(GuiGraphics g, float x, float y, float w, int mx, int my) {
		float alpha = openAnim;
		float boxH = 118f;
		CrolDraw.card(g, x, y, w, boxH, ThemeManager.effectiveRadius(16f), false, 0f, alpha);

		ItemSkins skins = ItemSkins.instance();
		String active = skins != null ? skins.sword.get() : "None";
		String[] all = ItemSkins.swordNames();
		int perPage = 8;
		int maxPage = Math.max(0, (all.length - 1) / perPage);
		if (catalogPage > maxPage) catalogPage = maxPage;
		if (catalogPage < 0) catalogPage = 0;

		MsdfText.drawBold(g, "3D Swords Catalog  (" + (catalogPage + 1) + "/" + (maxPage + 1) + ")", x + 12f, y + 9f, 8.8f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		MsdfText.draw(g, "Selected: " + active, x + 185f, y + 10f, 7.6f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), alpha));

		// Prev / Next buttons
		float prevX = x + w - 58f;
		float nextX = x + w - 30f;
		CrolDraw.button(g, prevX, y + 6f, 22f, 18f, 6f, false, 0f, alpha);
		MsdfText.drawBoldCentered(g, "<", prevX + 11f, y + 10.5f, 8f, ThemeManager.textPrimary());
		CrolDraw.button(g, nextX, y + 6f, 22f, 18f, 6f, false, 0f, alpha);
		MsdfText.drawBoldCentered(g, ">", nextX + 11f, y + 10.5f, 8f, ThemeManager.textPrimary());

		int start = catalogPage * perPage;
		int cols = 4;
		float gap = 6f;
		float cw = (w - 24f - gap * (cols - 1)) / cols;
		float ch = 38f;
		for (int i = 0; i < perPage && start + i < all.length; i++) {
			String name = all[start + i];
			int col = i % cols;
			int row = i / cols;
			float ix = x + 12f + col * (cw + gap);
			float iy = y + 30f + row * (ch + 5f);
			boolean sel = name.equals(active);
			boolean hov = mx >= ix && mx <= ix + cw && my >= iy && my <= iy + ch;

			SdfRenderer.rect(g, ix, iy, cw, ch, 8f, CrolDraw.withAlpha(sel ? ThemeManager.accentRgb() : 0x000000, (sel ? 0.42f : (hov ? 0.36f : 0.24f)) * alpha));
			SdfRenderer.outline(g, ix, iy, cw, ch, 8f, CrolDraw.withAlpha(sel ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (sel ? 0.92f : (hov ? 0.38f : 0.14f)) * alpha));

			// Render real 3D model item preview from assets/mre/
			ItemStack preview = ItemSkins.previewStack(name);
			g.renderItem(preview, Math.round(ix + 6f), Math.round(iy + 11f));

			String label = name.length() > 13 ? name.substring(0, 12) + "." : name;
			MsdfText.drawBold(g, label, ix + 26f, iy + 15f, 7.0f, CrolDraw.withAlpha(sel ? 0xFFFFFF : ThemeManager.textPrimary(), alpha));
		}
		return boxH;
	}

	private boolean clickCosmeticsCatalog(float x, float y, float w, double mx, double my) {
		String[] all = ItemSkins.swordNames();
		int perPage = 8;
		int maxPage = Math.max(0, (all.length - 1) / perPage);

		float prevX = x + w - 58f;
		float nextX = x + w - 30f;
		if (my >= y + 6f && my <= y + 24f) {
			if (mx >= prevX && mx <= prevX + 22f) {
				catalogPage = Math.max(0, catalogPage - 1);
				SoundManager.play(SoundManager.SWITCH_LEFT);
				return true;
			}
			if (mx >= nextX && mx <= nextX + 22f) {
				catalogPage = Math.min(maxPage, catalogPage + 1);
				SoundManager.play(SoundManager.SWITCH_RIGHT);
				return true;
			}
		}

		int start = catalogPage * perPage;
		int cols = 4;
		float gap = 6f;
		float cw = (w - 24f - gap * (cols - 1)) / cols;
		float ch = 38f;
		for (int i = 0; i < perPage && start + i < all.length; i++) {
			int col = i % cols;
			int row = i / cols;
			float ix = x + 12f + col * (cw + gap);
			float iy = y + 30f + row * (ch + 5f);
			if (mx >= ix && mx <= ix + cw && my >= iy && my <= iy + ch) {
				ItemSkins skins = ItemSkins.instance();
				if (skins != null) {
					String chosen = all[start + i];
					skins.sword.set(chosen);
					if (!"None".equals(chosen) && !skins.enabled) {
						skins.enabled = true;
					}
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					ConfigManager.markDirty();
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public void onClose() {
		SoundManager.play(SoundManager.SETTINGS_CLOSE);
		ConfigManager.saveAsync();
		if (this.minecraft != null) {
			this.minecraft.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
