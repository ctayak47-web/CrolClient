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
import crolclient.client.modules.cosmetics.ItemSkins;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import crolclient.client.waypoints.WaypointManager;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class ClickGuiScreen extends Screen {
	private final Screen parent;
	private static final Identifier CROL_ICON = Identifier.fromNamespaceAndPath("crolclient", "textures/ui/crol_icon.png");
	private static final Category[] COLUMN_CATS = {
		Category.HUD, Category.RENDER, Category.WORLD, Category.COSMETICS, Category.UTILITY, Category.MEDIA
	};

	private Category activeCategory = Category.HUD;
	private boolean columnsOverlayOpen = false;
	private Category columnsOverlayCat = Category.THEMES;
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

	// ---- Geometry helpers per layout ----
	private float panelW() {
		return switch (ThemeManager.guiLayout()) {
			case SIDEBAR -> Math.min(640f, this.width - 18f);
			case COMPACT -> Math.min(316f, this.width - 20f);
			case COLUMNS -> Math.min(580f, this.width - 24f);
			default -> Math.min(620f, this.width - 20f);
		};
	}

	private float panelH() {
		return switch (ThemeManager.guiLayout()) {
			case SIDEBAR -> Math.min(326f, this.height - 18f);
			case COMPACT -> Math.min(350f, this.height - 16f);
			case COLUMNS -> Math.min(300f, this.height - 48f);
			default -> Math.min(312f, this.height - 18f);
		};
	}

	private float panelX() { return (this.width - panelW()) * 0.5f; }
	private float panelY() { return (this.height - panelH()) * 0.5f; }

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AnimUtil.tickFrame();
		openAnim = AnimUtil.approach(openAnim, 1f, 24f);
		scrollY = AnimUtil.approach(scrollY, targetScrollY, 26f);

		ThemeManager.GuiLayout layout = ThemeManager.guiLayout();
		float dimAlpha = layout == ThemeManager.GuiLayout.COLUMNS ? 0.20f : (layout == ThemeManager.GuiLayout.COMPACT ? 0.26f : 0.36f);
		SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x040906, dimAlpha * openAnim));

		switch (layout) {
			case COLUMNS -> renderColumnsLayout(g, mouseX, mouseY);
			case SIDEBAR -> renderSidebarLayout(g, mouseX, mouseY);
			case COMPACT -> renderCompactLayout(g, mouseX, mouseY);
			default -> renderModernLayout(g, mouseX, mouseY);
		}
	}

	// =========================================================================
	// 1. MODERN — Rounded centered glass hub, horizontal pill tabs, 2-col cards
	// =========================================================================
	private void renderModernLayout(GuiGraphics g, int mouseX, int mouseY) {
		float px = panelX();
		float py = panelY() + (1f - openAnim) * 12f;
		float pw = panelW();
		float ph = panelH();
		float r = Math.min(18f, ThemeManager.cornerRadius() + 4f);

		CrolDraw.glassPanel(g, px, py, pw, ph, r, openAnim);
		SdfRenderer.rect(g, px, py, pw, 40f, r, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.16f * openAnim));

		g.blit(RenderPipelines.GUI_TEXTURED, CROL_ICON, Math.round(px + 12f), Math.round(py + 12f), 0f, 0f, 18, 18, 128, 128, 128, 128);
		MsdfText.drawBold(g, "CrolClient", px + 34f, py + 14f, 12.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		MsdfText.draw(g, "1.21.11", px + 104f, py + 17f, 7.6f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));

		float sbW = Math.min(130f, pw * 0.23f);
		float sbX = px + pw - sbW - 204f;
		float sbY = py + 10f;
		drawSearchBox(g, sbX, sbY, sbW, 24f, 12f);

		drawActionBtn(g, px + pw - 196f, sbY, 50f, 24f, 12f, "Music", false, mouseX, mouseY, ThemeManager.accentHoverRgb());
		drawActionBtn(g, px + pw - 140f, sbY, 50f, 24f, 12f, "Skins", false, mouseX, mouseY, ThemeManager.textPrimary());
		drawActionBtn(g, px + pw - 84f, sbY, 72f, 24f, 12f, "Edit HUD", true, mouseX, mouseY, ThemeManager.textPrimary());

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

		float cx = px + 14f;
		float cy = py + 78f;
		float cw = pw - 28f;
		float ch = ph - 90f;
		renderCategoryContent(g, cx, cy, cw, ch, 2, false, mouseX, mouseY);
	}

	// =========================================================================
	// 2. COLUMNS — Classic floating multi-panel vertical columns (NO outer box)
	// =========================================================================
	private void renderColumnsLayout(GuiGraphics g, int mouseX, int mouseY) {
		float slide = (1f - openAnim) * 10f;

		// Top floating slim utility bar
		float barH = 24f;
		float barY = 8f + slide;
		float barW = Math.min(390f, this.width - 16f);
		float barX = (this.width - barW) * 0.5f;
		SdfRenderer.rect(g, barX, barY, barW, barH, 6f, CrolDraw.withAlpha(0x0B0F0D, 0.90f * openAnim));
		SdfRenderer.outline(g, barX, barY, barW, barH, 6f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.55f * openAnim));

		MsdfText.drawBold(g, "CrolClient", barX + 10f, barY + 7.5f, 8.2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
		String[] topBtns = {"Music", "Skins", "HUD", "Waypoints", "Themes"};
		float bx = barX + barW - 5f;
		for (int i = topBtns.length - 1; i >= 0; i--) {
			float bw = i >= 3 ? 58f : 42f;
			bx -= bw;
			boolean sel = columnsOverlayOpen && ((i == 3 && columnsOverlayCat == Category.WAYPOINTS) || (i == 4 && columnsOverlayCat == Category.THEMES));
			boolean hov = mouseX >= bx && mouseX <= bx + bw && mouseY >= barY + 3f && mouseY <= barY + barH - 3f;
			SdfRenderer.rect(g, bx, barY + 3f, bw, barH - 6f, 4f, CrolDraw.withAlpha(sel ? ThemeManager.accentStartRgb() : (hov ? 0x1D2822 : 0x121815), 0.95f * openAnim));
			MsdfText.drawBoldCentered(g, topBtns[i], bx + bw * 0.5f, barY + 8f, 6.8f, CrolDraw.withAlpha(sel ? 0xFFFFFF : ThemeManager.textPrimary(), openAnim));
			bx -= 4f;
		}

		// Side-by-side vertical category columns across the screen
		int n = COLUMN_CATS.length;
		float gap = 6f;
		float margin = 8f;
		float colW = Math.min(118f, (this.width - margin * 2f - gap * (n - 1)) / n);
		float totalW = colW * n + gap * (n - 1);
		float startX = (this.width - totalW) * 0.5f;
		float colTop = barY + barH + 8f;
		float maxBodyH = this.height - colTop - 28f;

		for (int c = 0; c < n; c++) {
			Category cat = COLUMN_CATS[c];
			float cx = startX + c * (colW + gap);
			List<Module> list = ModuleManager.byCategory(cat);

			// Column header (sharp top-bar style)
			float hdrH = 20f;
			SdfRenderer.rect(g, cx, colTop, colW, hdrH, 2f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.92f * openAnim));
			SdfRenderer.rect(g, cx, colTop, colW, 2f, 0f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
			MsdfText.drawBoldCentered(g, cat.title, cx + colW * 0.5f, colTop + 6.5f, 7.2f, CrolDraw.withAlpha(0xFFFFFFFF, openAnim));

			// Compute total rows height
			float contentH = 0f;
			for (Module m : list) {
				m.toggleAnim = AnimUtil.approach(m.toggleAnim, m.enabled ? 1f : 0f, 26f);
				m.expandAnim = AnimUtil.approach(m.expandAnim, m.expanded ? 1f : 0f, 22f);
				int vis = 0;
				if (m.expandAnim > 0.01f) {
					for (Setting<?> s : m.settings) if (s.isVisible()) vis++;
				}
				contentH += 19f + vis * 20f * m.expandAnim;
			}
			float bodyH = Math.min(maxBodyH, Math.max(22f, contentH));
			SdfRenderer.rect(g, cx, colTop + hdrH, colW, bodyH, 2f, CrolDraw.withAlpha(0x0B0E0D, 0.86f * openAnim));
			SdfRenderer.outline(g, cx, colTop, colW, hdrH + bodyH, 2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.32f * openAnim));

			HudClipRect.push(g, cx, colTop + hdrH, colW, bodyH);
			float ry = colTop + hdrH - scrollY;
			for (Module m : list) {
				boolean hov = !columnsOverlayOpen && mouseX >= cx && mouseX <= cx + colW && mouseY >= ry && mouseY <= ry + 19f && mouseY >= colTop + hdrH && mouseY <= colTop + hdrH + bodyH;
				if (m.enabled) {
					SdfRenderer.rect(g, cx + 1f, ry + 1f, colW - 2f, 17f, 1.5f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.68f * openAnim));
					SdfRenderer.rect(g, cx + 1f, ry + 1f, 2.5f, 17f, 0f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
				} else if (hov) {
					SdfRenderer.rect(g, cx + 1f, ry + 1f, colW - 2f, 17f, 1.5f, CrolDraw.withAlpha(0xFFFFFF, 0.08f * openAnim));
				}
				String mName = m.name.length() > 14 ? m.name.substring(0, 13) + "." : m.name;
				MsdfText.draw(g, mName, cx + 6f, ry + 5.5f, 6.9f, CrolDraw.withAlpha(m.enabled ? 0xFFFFFFFF : ThemeManager.textSecondary(), openAnim));
				if (!m.settings.isEmpty()) {
					MsdfText.draw(g, m.expanded ? "-" : "+", cx + colW - 9f, ry + 5.5f, 7.2f, CrolDraw.withAlpha(m.enabled ? 0xFFFFFFFF : ThemeManager.textSecondary(), openAnim));
				}
				ry += 19f;

				if (m.expandAnim > 0.05f) {
					for (Setting<?> s : m.settings) {
						if (!s.isVisible()) continue;
						SdfRenderer.rect(g, cx + 2f, ry, colW - 4f, 20f * m.expandAnim, 0f, CrolDraw.withAlpha(0x060807, 0.72f * openAnim));
						drawCompactSettingRow(g, s, cx + 5f, ry + 1f, colW - 10f);
						ry += 20f * m.expandAnim;
					}
				}
			}
			HudClipRect.pop(g);
		}

		// Optional modal overlay for Themes or Waypoints
		if (columnsOverlayOpen) {
			SdfRenderer.rect(g, 0, 0, this.width, this.height, 0f, CrolDraw.withAlpha(0x000000, 0.45f * openAnim));
			float ox = panelX();
			float oy = panelY() + 10f;
			float ow = panelW();
			float oh = panelH();
			SdfRenderer.rect(g, ox, oy, ow, oh, 6f, CrolDraw.withAlpha(0x0C100E, 0.96f * openAnim));
			SdfRenderer.outline(g, ox, oy, ow, oh, 6f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.75f * openAnim));
			MsdfText.drawBold(g, columnsOverlayCat == Category.THEMES ? "THEMES & GUI LAYOUT" : "WAYPOINTS & GPS", ox + 14f, oy + 11f, 9.2f, ThemeManager.textPrimary());
			drawActionBtn(g, ox + ow - 54f, oy + 7f, 44f, 18f, 4f, "Close", true, mouseX, mouseY, 0xFFFFFFFF);
			HudClipRect.push(g, ox + 12f, oy + 32f, ow - 24f, oh - 40f);
			if (columnsOverlayCat == Category.THEMES) {
				renderThemesTab(g, ox + 12f, oy + 34f, ow - 24f, mouseX, mouseY);
			} else {
				renderWaypointsTab(g, ox + 12f, oy + 34f, ow - 24f, mouseX, mouseY);
			}
			HudClipRect.pop(g);
		}
	}

	// =========================================================================
	// 3. SIDEBAR — Left navigation panel + wide right 3-col dark dashboard
	// =========================================================================
	private void renderSidebarLayout(GuiGraphics g, int mouseX, int mouseY) {
		float px = panelX();
		float py = panelY() + (1f - openAnim) * 10f;
		float pw = panelW();
		float ph = panelH();
		float sideW = 128f;

		// Outer split frame
		SdfRenderer.rect(g, px, py, pw, ph, 10f, CrolDraw.withAlpha(0x0A0D0C, 0.92f * openAnim));
		// Left sidebar darker zone
		SdfRenderer.rect(g, px, py, sideW, ph, 10f, CrolDraw.withAlpha(0x060807, 0.96f * openAnim));
		SdfRenderer.rect(g, px + sideW, py + 8f, 1f, ph - 16f, 0f, CrolDraw.withAlpha(0xFFFFFF, 0.10f * openAnim));
		SdfRenderer.outline(g, px, py, pw, ph, 10f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.28f * openAnim));

		// Brand header in sidebar
		g.blit(RenderPipelines.GUI_TEXTURED, CROL_ICON, Math.round(px + 10f), Math.round(py + 12f), 0f, 0f, 18, 18, 128, 128, 128, 128);
		MsdfText.drawBold(g, "CrolClient", px + 32f, py + 13f, 10.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		MsdfText.draw(g, "DASHBOARD", px + 32f, py + 24f, 5.8f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));

		// Vertical category items
		float cy = py + 44f;
		float rowH = 23f;
		for (Category cat : Category.values()) {
			boolean sel = activeCategory == cat;
			boolean hov = mouseX >= px + 8f && mouseX <= px + sideW - 8f && mouseY >= cy && mouseY <= cy + rowH;
			if (sel) {
				SdfRenderer.rect(g, px + 8f, cy, sideW - 16f, rowH - 2f, 5f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.34f * openAnim));
				SdfRenderer.rect(g, px + 8f, cy + 4f, 3f, rowH - 10f, 1.5f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
			} else if (hov) {
				SdfRenderer.rect(g, px + 8f, cy, sideW - 16f, rowH - 2f, 5f, CrolDraw.withAlpha(0xFFFFFF, 0.06f * openAnim));
			}
			MsdfText.drawBold(g, cat.title, px + 18f, cy + 6.5f, 7.2f, CrolDraw.withAlpha(sel ? 0xFFFFFF : ThemeManager.textSecondary(), openAnim));
			cy += rowH;
		}

		// Footer quick buttons in sidebar
		float fy = py + ph - 76f;
		drawActionBtn(g, px + 10f, fy, sideW - 20f, 20f, 5f, "Music", false, mouseX, mouseY, ThemeManager.accentHoverRgb());
		drawActionBtn(g, px + 10f, fy + 24f, sideW - 20f, 20f, 5f, "Skins", false, mouseX, mouseY, ThemeManager.textPrimary());
		drawActionBtn(g, px + 10f, fy + 48f, sideW - 20f, 20f, 5f, "Edit HUD", true, mouseX, mouseY, ThemeManager.textPrimary());

		// Right pane top bar
		float rx = px + sideW + 12f;
		float rw = pw - sideW - 24f;
		MsdfText.drawBold(g, activeCategory.title, rx, py + 14f, 11.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		int cnt = ModuleManager.search(activeCategory, searchQuery).size();
		if (activeCategory != Category.THEMES && activeCategory != Category.WAYPOINTS) {
			MsdfText.draw(g, cnt + " modules", rx + 2f, py + 28f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));
		}
		float sbW = Math.min(165f, rw * 0.42f);
		drawSearchBox(g, rx + rw - sbW, py + 11f, sbW, 22f, 6f);

		renderCategoryContent(g, rx, py + 44f, rw, ph - 54f, 3, true, mouseX, mouseY);
	}

	// =========================================================================
	// 4. COMPACT — Sleek narrow single-column drawer (mobile/Zalith friendly)
	// =========================================================================
	private void renderCompactLayout(GuiGraphics g, int mouseX, int mouseY) {
		float px = panelX();
		float py = panelY() + (1f - openAnim) * 14f;
		float pw = panelW();
		float ph = panelH();

		SdfRenderer.rect(g, px, py, pw, ph, 14f, CrolDraw.withAlpha(0x090C0B, 0.80f * openAnim));
		SdfRenderer.outline(g, px, py, pw, ph, 14f, CrolDraw.withAlpha(0xFFFFFF, 0.14f * openAnim));

		// Slim top header
		MsdfText.drawBold(g, "CrolClient", px + 14f, py + 11f, 10.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
		drawActionBtn(g, px + pw - 144f, py + 8f, 42f, 19f, 9.5f, "Music", false, mouseX, mouseY, ThemeManager.accentHoverRgb());
		drawActionBtn(g, px + pw - 98f, py + 8f, 42f, 19f, 9.5f, "Skins", false, mouseX, mouseY, ThemeManager.textPrimary());
		drawActionBtn(g, px + pw - 52f, py + 8f, 40f, 19f, 9.5f, "HUD", true, mouseX, mouseY, ThemeManager.textPrimary());

		// 2-row compact underline tabs
		Category[] cats = Category.values();
		float tabGap = 3f;
		float tabW = (pw - 24f - tabGap * 3f) / 4f;
		for (int i = 0; i < cats.length; i++) {
			int r = i / 4;
			int c = i % 4;
			float tx = px + 12f + c * (tabW + tabGap);
			float ty = py + 32f + r * 21f;
			boolean sel = activeCategory == cats[i];
			MsdfText.drawBoldCentered(g, cats[i].title, tx + tabW * 0.5f, ty + 5f, 6.2f, CrolDraw.withAlpha(sel ? ThemeManager.accentHoverRgb() : ThemeManager.textSecondary(), openAnim));
			if (sel) {
				SdfRenderer.rect(g, tx + 8f, ty + 16f, tabW - 16f, 2f, 1f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
			}
		}

		// Slim search line
		drawSearchBox(g, px + 12f, py + 76f, pw - 24f, 20f, 10f);

		// Single-column typographic list
		renderCategoryContent(g, px + 12f, py + 102f, pw - 24f, ph - 112f, 1, false, mouseX, mouseY);
	}

	// ---- Shared helpers ----
	private void drawSearchBox(GuiGraphics g, float x, float y, float w, float h, float r) {
		SdfRenderer.rect(g, x, y, w, h, r, CrolDraw.withAlpha(0x060A08, 0.72f * openAnim));
		SdfRenderer.outline(g, x, y, w, h, r, CrolDraw.withAlpha(searchFocused ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (searchFocused ? 0.80f : 0.16f) * openAnim));
		String txt = searchQuery.isEmpty() ? "Search..." : searchQuery;
		MsdfText.draw(g, txt, x + 9f, y + (h - 8f) * 0.5f, 7.6f, CrolDraw.withAlpha(searchQuery.isEmpty() ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), openAnim));
	}

	private void drawActionBtn(GuiGraphics g, float x, float y, float w, float h, float r, String label, boolean primary, int mx, int my, int textColor) {
		boolean hov = mx >= x && mx <= x + w && my >= y && my <= y + h;
		CrolDraw.button(g, x, y, w, h, r, primary, hov ? 1f : 0f, openAnim);
		MsdfText.drawBoldCentered(g, label, x + w * 0.5f, y + (h - 7.5f) * 0.5f, 7.2f, CrolDraw.withAlpha(textColor, openAnim));
	}

	private void renderCategoryContent(GuiGraphics g, float cx, float cy, float cw, float ch, int cols, boolean statusDots, int mouseX, int mouseY) {
		HudClipRect.push(g, cx, cy, cw, ch);
		if (activeCategory == Category.THEMES && searchQuery.isEmpty()) {
			renderThemesTab(g, cx, cy - scrollY, cw, mouseX, mouseY);
		} else if (activeCategory == Category.MEDIA && searchQuery.isEmpty()) {
			renderMediaTab(g, cx, cy - scrollY, cw, cols, statusDots, mouseX, mouseY);
		} else if (activeCategory == Category.WAYPOINTS && searchQuery.isEmpty()) {
			renderWaypointsTab(g, cx, cy - scrollY, cw, mouseX, mouseY);
		} else if (activeCategory == Category.COSMETICS && searchQuery.isEmpty()) {
			float catH = renderCosmeticsCatalog(g, cx, cy - scrollY, cw, mouseX, mouseY);
			renderModulesGrid(g, cx, cy - scrollY + catH + 8f, cw, cols, statusDots, mouseX, mouseY);
		} else {
			renderModulesGrid(g, cx, cy - scrollY, cw, cols, statusDots, mouseX, mouseY);
		}
		HudClipRect.pop(g);
	}

	private void renderModulesGrid(GuiGraphics g, float x, float y, float w, int cols, boolean statusDots, int mx, int my) {
		List<Module> list = ModuleManager.search(activeCategory, searchQuery);
		float gap = cols == 1 ? 3f : 7f;
		float colW = (w - gap * (cols - 1)) / cols;
		float[] colY = new float[cols];
		for (int c = 0; c < cols; c++) colY[c] = y;
		boolean compactRow = (cols == 1);
		float baseH = compactRow ? 28f : (statusDots ? 38f : 44f);

		for (Module m : list) {
			m.toggleAnim = AnimUtil.approach(m.toggleAnim, m.enabled ? 1f : 0f, 26f);
			m.expandAnim = AnimUtil.approach(m.expandAnim, m.expanded ? 1f : 0f, 22f);

			int col = 0;
			for (int c = 1; c < cols; c++) if (colY[c] < colY[col]) col = c;
			float mx0 = x + col * (colW + gap);
			float my0 = colY[col];

			float settingsH = 0f;
			if (m.expandAnim > 0.01f) {
				int vis = 0;
				for (Setting<?> s : m.settings) if (s.isVisible()) vis++;
				settingsH = vis * 22f * m.expandAnim + 6f * m.expandAnim;
			}
			float cardH = baseH + settingsH;
			boolean hov = mx >= mx0 && mx <= mx0 + colW && my >= my0 && my <= my0 + baseH;

			if (compactRow) {
				// Ultra-minimal flat row with left accent strip
				SdfRenderer.rect(g, mx0, my0, colW, cardH, 5f, CrolDraw.withAlpha(m.enabled ? ThemeManager.accentStartRgb() : 0xFFFFFF, (m.enabled ? 0.22f : (hov ? 0.07f : 0.03f)) * openAnim));
				if (m.enabled) {
					SdfRenderer.rect(g, mx0, my0 + 4f, 2.5f, baseH - 8f, 1.2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), openAnim));
				}
				MsdfText.drawBold(g, m.name, mx0 + 10f, my0 + 9.5f, 8.4f, CrolDraw.withAlpha(m.enabled ? 0xFFFFFF : ThemeManager.textSecondary(), openAnim));
				if (!m.settings.isEmpty()) {
					MsdfText.draw(g, m.expanded ? "v" : ">", mx0 + colW - 18f, my0 + 9.5f, 7.2f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));
				}
			} else if (statusDots) {
				// Dashboard flat dark tile with status dot
				SdfRenderer.rect(g, mx0, my0, colW, cardH, 6f, CrolDraw.withAlpha(m.enabled ? 0x16241D : 0x101412, (hov ? 0.96f : 0.88f) * openAnim));
				SdfRenderer.outline(g, mx0, my0, colW, cardH, 6f, CrolDraw.withAlpha(m.enabled ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (m.enabled ? 0.65f : 0.08f) * openAnim));
				SdfRenderer.rect(g, mx0 + 8f, my0 + 13f, 6f, 6f, 3f, CrolDraw.withAlpha(m.enabled ? ThemeManager.accentHoverRgb() : 0x555E5A, openAnim));
				String mn = m.name.length() > 14 ? m.name.substring(0, 13) + "." : m.name;
				MsdfText.drawBold(g, mn, mx0 + 19f, my0 + 9.5f, 7.6f, CrolDraw.withAlpha(m.enabled ? 0xFFFFFF : ThemeManager.textSecondary(), openAnim));
				MsdfText.draw(g, m.enabled ? "ON" : "OFF", mx0 + 19f, my0 + 21f, 6.0f, CrolDraw.withAlpha(m.enabled ? ThemeManager.accentHoverRgb() : ThemeManager.textSecondary(), openAnim));
				if (!m.settings.isEmpty()) {
					MsdfText.draw(g, m.expanded ? "v" : ">", mx0 + colW - 13f, my0 + 13f, 6.8f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));
				}
			} else {
				// Modern rounded glass card with toggle switch
				CrolDraw.card(g, mx0, my0, colW, cardH, ThemeManager.effectiveRadius(20f), m.enabled, hov ? 1f : 0f, openAnim);
				MsdfText.drawBold(g, m.name, mx0 + 10f, my0 + 9f, 9.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), openAnim));
				MsdfText.draw(g, m.description, mx0 + 10f, my0 + 23f, 7.2f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));
				if (!m.settings.isEmpty()) {
					MsdfText.draw(g, m.expanded ? "v" : ">", mx0 + colW - 52f, my0 + 15.5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textSecondary(), openAnim));
				}
				CrolDraw.toggle(g, mx0 + colW - 40f, my0 + 12f, 30f, 16f, m.toggleAnim, openAnim);
			}

			if (m.expandAnim > 0.05f) {
				float sy = my0 + baseH;
				for (Setting<?> s : m.settings) {
					if (!s.isVisible()) continue;
					drawSettingRow(g, s, mx0 + 8f, sy, colW - 16f, mx, my);
					sy += 22f * m.expandAnim;
				}
			}
			colY[col] += cardH + gap;
		}
	}

	private void drawCompactSettingRow(GuiGraphics g, Setting<?> s, float x, float y, float w) {
		if (s instanceof BooleanSetting bs) {
			MsdfText.draw(g, s.name, x, y + 5f, 6.2f, CrolDraw.withAlpha(bs.isEnabled() ? ThemeManager.accentHoverRgb() : ThemeManager.textSecondary(), openAnim));
			MsdfText.drawBold(g, bs.isEnabled() ? "ON" : "OFF", x + w - 16f, y + 5f, 6.0f, CrolDraw.withAlpha(bs.isEnabled() ? 0xFFFFFF : ThemeManager.textSecondary(), openAnim));
		} else if (s instanceof NumberSetting ns) {
			MsdfText.draw(g, s.name, x, y + 1f, 6.0f, ThemeManager.textSecondary());
			String v = ns.formatted();
			MsdfText.drawBold(g, v, x + w - MsdfText.widthBold(v, 6.0f), y + 1f, 6.0f, ThemeManager.textPrimary());
			SdfRenderer.rect(g, x, y + 11f, w, 3f, 1.5f, CrolDraw.withAlpha(0xFFFFFF, 0.14f));
			SdfRenderer.rect(g, x, y + 11f, w * ns.normalized(), 3f, 1.5f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.92f));
		} else if (s instanceof ModeSetting ms) {
			MsdfText.draw(g, s.name, x, y + 5f, 6.0f, ThemeManager.textSecondary());
			String v = ms.get();
			if (v.length() > 9) v = v.substring(0, 8) + ".";
			MsdfText.drawBold(g, v, x + w - MsdfText.widthBold(v, 6.0f), y + 5f, 6.0f, ThemeManager.accentHoverRgb());
		} else if (s instanceof ColorSetting cs) {
			MsdfText.draw(g, s.name, x, y + 5f, 6.0f, ThemeManager.textSecondary());
			SdfRenderer.rect(g, x + w - 12f, y + 4f, 12f, 10f, 3f, CrolDraw.withAlpha(cs.getRgb(), openAnim));
		} else if (s instanceof StringSetting ss) {
			MsdfText.draw(g, ss.get(), x, y + 5f, 6.0f, ThemeManager.textPrimary());
		}
	}

	private void drawSettingRow(GuiGraphics g, Setting<?> s, float x, float y, float w, int mx, int my) {
		float alpha = openAnim;
		if (s instanceof BooleanSetting bs) {
			bs.anim = AnimUtil.approach(bs.anim, bs.isEnabled() ? 1f : 0f, 26f);
			MsdfText.draw(g, s.name, x, y + 5f, 7.6f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			CrolDraw.toggle(g, x + w - 26f, y + 3f, 26f, 13f, bs.anim, alpha);
		} else if (s instanceof NumberSetting ns) {
			MsdfText.draw(g, s.name, x, y + 1f, 7.3f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			String val = ns.formatted();
			MsdfText.drawBold(g, val, x + w - MsdfText.widthBold(val, 7.3f), y + 1f, 7.3f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
			float barY = y + 13f;
			SdfRenderer.rect(g, x, barY, w, 4f, 2f, CrolDraw.withAlpha(0xFFFFFF, 0.14f * alpha));
			SdfRenderer.rect(g, x, barY, w * ns.normalized(), 4f, 2f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.90f * alpha));
		} else if (s instanceof ModeSetting ms) {
			MsdfText.draw(g, s.name, x, y + 5f, 7.4f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			String val = ms.get();
			float pw = MsdfText.width(val, 7.2f) + 12f;
			CrolDraw.pill(g, x + w - pw, y + 2f, pw, 16f, CrolDraw.withAlpha(ThemeManager.accentStartRgb(), 0.65f * alpha), 0.16f);
			MsdfText.drawBoldCentered(g, val, x + w - pw * 0.5f, y + 6f, 7.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		} else if (s instanceof ColorSetting cs) {
			MsdfText.draw(g, s.name, x, y + 5f, 7.4f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			SdfRenderer.rect(g, x + w - 18f, y + 2f, 18f, 15f, 5f, CrolDraw.withAlpha(cs.getRgb(), alpha));
			SdfRenderer.outline(g, x + w - 18f, y + 2f, 18f, 15f, 5f, CrolDraw.withAlpha(0xFFFFFF, 0.35f * alpha));
		} else if (s instanceof StringSetting ss) {
			MsdfText.draw(g, s.name + ": " + ss.get(), x, y + 5f, 7.2f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		} else if (s instanceof BindSetting bs) {
			MsdfText.draw(g, s.name, x, y + 5f, 7.4f, CrolDraw.withAlpha(ThemeManager.textSecondary(), alpha));
			String lbl = bs.label();
			float pw = Math.max(30f, MsdfText.width(lbl, 7.0f) + 10f);
			CrolDraw.pill(g, x + w - pw, y + 2f, pw, 16f, CrolDraw.withAlpha(0x16221C, 0.80f * alpha), 0.18f);
			MsdfText.drawCentered(g, lbl, x + w - pw * 0.5f, y + 6f, 7.0f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));
		}
	}

	// ---- THEMES tab (with prominent 4-way ClickGUI Layout picker!) ----
	private void renderThemesTab(GuiGraphics g, float x, float y, float w, int mx, int my) {
		// 1. ClickGUI Layout Selector (RIGHT AT THE TOP!)
		MsdfText.drawBold(g, "ClickGUI Layout", x, y, 9.0f, ThemeManager.textPrimary());
		y += 14f;
		ThemeManager.GuiLayout[] layouts = ThemeManager.GuiLayout.values();
		float lg = 6f;
		float lw = (w - lg * (layouts.length - 1)) / layouts.length;
		for (int i = 0; i < layouts.length; i++) {
			ThemeManager.GuiLayout gl = layouts[i];
			boolean sel = ThemeManager.guiLayout() == gl;
			float lx = x + i * (lw + lg);
			CrolDraw.button(g, lx, y, lw, 26f, 8f, sel, 0f, openAnim);
			MsdfText.drawBoldCentered(g, gl.title, lx + lw * 0.5f, y + 9f, 7.4f, sel ? 0xFFFFFFFF : ThemeManager.textPrimary());
		}
		y += 36f;

		// 2. Theme Presets
		MsdfText.drawBold(g, "Theme Presets", x, y, 8.8f, ThemeManager.textPrimary());
		y += 14f;
		float gap = 5f;
		ThemeManager.Preset[] presets = ThemeManager.Preset.values();
		float pw = (w - gap * (presets.length - 1)) / presets.length;
		for (ThemeManager.Preset p : presets) {
			boolean sel = ThemeManager.preset() == p;
			CrolDraw.button(g, x + (pw + gap) * p.ordinal(), y, pw, 22f, 7f, sel, 0f, openAnim);
			MsdfText.drawBoldCentered(g, p.title, x + (pw + gap) * p.ordinal() + pw * 0.5f, y + 7.5f, 6.4f, ThemeManager.textPrimary());
		}
		y += 32f;

		// 3. Theme Sliders
		drawThemeSlider(g, x, y, w, "Corner Radius", ThemeManager.cornerRadius(), 4f, 22f, (int) ThemeManager.cornerRadius() + "px"); y += 24f;
		drawThemeSlider(g, x, y, w, "Glass Opacity", ThemeManager.glassOpacity(), 0.08f, 0.65f, String.format("%.2f", ThemeManager.glassOpacity())); y += 24f;
		drawThemeSlider(g, x, y, w, "Blur Strength", ThemeManager.blurStrength(), 0f, 1f, Math.round(ThemeManager.blurStrength() * 100f) + "%"); y += 24f;
		drawThemeSlider(g, x, y, w, "Edge Fresnel", ThemeManager.edgeHighlight(), 0f, 1f, Math.round(ThemeManager.edgeHighlight() * 100f) + "%"); y += 24f;
		drawThemeSlider(g, x, y, w, "Shadow & Glow", ThemeManager.shadowGlow(), 0f, 1f, Math.round(ThemeManager.shadowGlow() * 100f) + "%"); y += 24f;
		drawThemeSlider(g, x, y, w, "UI Scale", ThemeManager.uiScale(), 0.75f, 1.35f, String.format("%.2fx", ThemeManager.uiScale())); y += 24f;
		drawThemeSlider(g, x, y, w, "Animation Speed", ThemeManager.animationSpeed(), 0.5f, 2.0f, String.format("%.1fx", ThemeManager.animationSpeed())); y += 28f;

		// 4. Quick toggles row
		float bw = (w - 18f) / 4f;
		CrolDraw.button(g, x, y, bw, 22f, 7f, false, 0f, openAnim);
		MsdfText.drawCentered(g, "Style: " + ThemeManager.glassStyle().title, x + bw * 0.5f, y + 7f, 7.0f, ThemeManager.textPrimary());
		CrolDraw.button(g, x + bw + 6f, y, bw, 22f, 7f, false, 0f, openAnim);
		MsdfText.drawCentered(g, "Qual: " + ThemeManager.qualityMode().title, x + bw * 1.5f + 6f, y + 7f, 7.0f, ThemeManager.textPrimary());
		CrolDraw.button(g, x + (bw + 6f) * 2f, y, bw, 22f, 7f, false, 0f, openAnim);
		MsdfText.drawCentered(g, "Font: " + ThemeManager.fontFamily(), x + bw * 2.5f + 12f, y + 7f, 6.6f, ThemeManager.textPrimary());
		CrolDraw.button(g, x + (bw + 6f) * 3f, y, bw, 22f, 7f, ThemeManager.uiSounds(), 0f, openAnim);
		MsdfText.drawCentered(g, "Snd: " + (ThemeManager.uiSounds() ? "ON" : "OFF"), x + bw * 3.5f + 18f, y + 7f, 7.0f, ThemeManager.textPrimary());
		y += 30f;

		// 5. Custom Accent Palette
		MsdfText.drawBold(g, "Custom Accent Palette", x, y, 8.4f, ThemeManager.textPrimary());
		y += 13f;
		int[] swatches = {
			0x19E06B, 0x00F5A0, 0x2DD4BF, 0x38BDF8, 0x60A5FA, 0x818CF8, 0xA78BFA, 0xE879F9,
			0xF472B6, 0xFB7185, 0xF87171, 0xFB923C, 0xFACC15, 0xA3E635, 0x4ADE80, 0x94A3B8
		};
		float swSize = Math.min(26f, (w - 15 * 4f) / 16f);
		for (int i = 0; i < swatches.length; i++) {
			float sx = x + i * (swSize + 4f);
			boolean sel = ThemeManager.preset() == ThemeManager.Preset.CUSTOM && ThemeManager.accentEndRgb() == swatches[i];
			SdfRenderer.rect(g, sx, y, swSize, 18f, 5f, CrolDraw.withAlpha(swatches[i], 0.94f));
			if (sel) {
				SdfRenderer.outline(g, sx - 1.5f, y - 1.5f, swSize + 3f, 21f, 6f, 0xFFFFFFFF);
			}
		}
	}

	private void drawThemeSlider(GuiGraphics g, float x, float y, float w, String label, float val, float min, float max, String txt) {
		float norm = Math.max(0f, Math.min(1f, (val - min) / (max - min)));
		MsdfText.draw(g, label, x, y, 7.8f, ThemeManager.textSecondary());
		MsdfText.drawBold(g, txt, x + w - MsdfText.widthBold(txt, 7.8f), y, 7.8f, ThemeManager.textPrimary());
		SdfRenderer.rect(g, x, y + 12f, w, 4.5f, 2.25f, CrolDraw.withAlpha(0xFFFFFF, 0.14f));
		SdfRenderer.rect(g, x, y + 12f, w * norm, 4.5f, 2.25f, CrolDraw.withAlpha(ThemeManager.accentHoverRgb(), 0.92f));
	}

	private void renderMediaTab(GuiGraphics g, float x, float y, float w, int cols, boolean statusDots, int mx, int my) {
		CrolDraw.glassPanel(g, x, y, w, 122f, 12f, openAnim);
		String track = LyricsManager.currentTrack().isEmpty() ? LocalAudioPlayer.trackName() : LyricsManager.currentTrack();
		MsdfText.drawBold(g, track, x + 14f, y + 10f, 10.0f, ThemeManager.textPrimary());
		MsdfText.draw(g, "Lyrics: " + LyricsManager.status() + "  ·  Local: " + LocalAudioPlayer.trackCount(), x + 14f, y + 24f, 7.2f, ThemeManager.textSecondary());

		float iy = y + 38f;
		float inputW = (w - 28f - 84f - 12f) * 0.5f;
		drawInputBox(g, x + 14f, iy, inputW, 24f, artistInput, "Artist...", mediaFocus == 1);
		drawInputBox(g, x + 14f + inputW + 6f, iy, inputW, 24f, trackInput, "Track...", mediaFocus == 2);
		float fx = x + 14f + (inputW + 6f) * 2f;
		CrolDraw.button(g, fx, iy, 84f, 24f, 8f, true, 0f, openAnim);
		MsdfText.drawBoldCentered(g, "Find Lyrics", fx + 42f, iy + 8f, 7.4f, ThemeManager.textPrimary());

		MsdfText.draw(g, LyricsManager.currentLine().isEmpty() ? "Tap Artist/Track, press Find Lyrics" : LyricsManager.currentLine(), x + 14f, y + 70f, 7.8f, ThemeManager.accentHoverRgb() | 0xFF000000);

		String[] btns = {"Prev", "Play/Pause", "Next", "Restart", "-1s", "+1s"};
		float bw = (w - 28f - 5 * 5f) / 6f;
		for (int i = 0; i < btns.length; i++) {
			float bx = x + 14f + i * (bw + 5f);
			CrolDraw.button(g, bx, y + 90f, bw, 22f, 7f, i == 1, 0f, openAnim);
			MsdfText.drawBoldCentered(g, btns[i], bx + bw * 0.5f, y + 97f, 6.6f, ThemeManager.textPrimary());
		}
		renderModulesGrid(g, x, y + 132f, w, cols, statusDots, mx, my);
	}

	private void drawInputBox(GuiGraphics g, float x, float y, float w, float h, String val, String placeholder, boolean focused) {
		SdfRenderer.rect(g, x, y, w, h, 8f, CrolDraw.withAlpha(0x060B08, 0.72f * openAnim));
		SdfRenderer.outline(g, x, y, w, h, 8f, CrolDraw.withAlpha(focused ? ThemeManager.accentHoverRgb() : 0xFFFFFF, focused ? 0.85f : 0.16f));
		String txt = val.isEmpty() ? placeholder : val;
		MsdfText.draw(g, txt, x + 8f, y + 8f, 7.6f, CrolDraw.withAlpha(val.isEmpty() ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), openAnim));
	}

	// =========================================================================
	// MOUSE CLICK ROUTING PER LAYOUT
	// =========================================================================
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		ThemeManager.GuiLayout layout = ThemeManager.guiLayout();

		return switch (layout) {
			case COLUMNS -> clickColumnsLayout(mx, my, button, event, doubleClick);
			case SIDEBAR -> clickSidebarLayout(mx, my, button, event, doubleClick);
			case COMPACT -> clickCompactLayout(mx, my, button, event, doubleClick);
			default -> clickModernLayout(mx, my, button, event, doubleClick);
		};
	}

	private boolean clickModernLayout(double mx, double my, int button, MouseButtonEvent event, boolean doubleClick) {
		float px = panelX();
		float py = panelY();
		float pw = panelW();

		float sbY = py + 10f;
		if (mx >= px + pw - 196f && mx <= px + pw - 146f && my >= sbY && my <= sbY + 24f) {
			if (this.minecraft != null) this.minecraft.setScreen(new CrolMusicScreen(this));
			return true;
		}
		if (mx >= px + pw - 140f && mx <= px + pw - 90f && my >= sbY && my <= sbY + 24f) {
			if (this.minecraft != null) this.minecraft.setScreen(new CrolSkinsScreen(this));
			return true;
		}
		if (mx >= px + pw - 84f && mx <= px + pw - 12f && my >= sbY && my <= sbY + 24f) {
			if (this.minecraft != null) this.minecraft.setScreen(new HudEditorScreen(this));
			return true;
		}

		float sbW = Math.min(130f, pw * 0.23f);
		float sbX = px + pw - sbW - 204f;
		searchFocused = (mx >= sbX && mx <= sbX + sbW && my >= sbY && my <= sbY + 24f);
		if (searchFocused) return true;

		float tabY = py + 42f;
		float tabX = px + 14f;
		float tabGap = 4f;
		float tabW = (pw - 28f - tabGap * (Category.values().length - 1)) / Category.values().length;
		for (Category cat : Category.values()) {
			if (mx >= tabX && mx <= tabX + tabW && my >= tabY && my <= tabY + 28f) {
				switchCategory(cat);
				return true;
			}
			tabX += tabW + tabGap;
		}
		return clickCategoryContent(px + 14f, py + 78f - scrollY, pw - 28f, 2, false, mx, my, button, event, doubleClick);
	}

	private boolean clickColumnsLayout(double mx, double my, int button, MouseButtonEvent event, boolean doubleClick) {
		if (columnsOverlayOpen) {
			float ox = panelX();
			float oy = panelY() + 10f;
			float ow = panelW();
			if (mx >= ox + ow - 54f && mx <= ox + ow - 10f && my >= oy + 7f && my <= oy + 25f) {
				columnsOverlayOpen = false;
				SoundManager.play(SoundManager.SWITCH_LEFT);
				return true;
			}
			if (columnsOverlayCat == Category.THEMES) {
				return clickThemes(ox + 12f, oy + 34f, ow - 24f, mx, my);
			}
			return clickWaypoints(ox + 12f, oy + 34f, ow - 24f, mx, my);
		}

		// Top floating bar
		float barH = 24f;
		float barY = 8f;
		float barW = Math.min(390f, this.width - 16f);
		float barX = (this.width - barW) * 0.5f;
		if (my >= barY && my <= barY + barH) {
			float bx = barX + barW - 5f;
			for (int i = 4; i >= 0; i--) {
				float bw = i >= 3 ? 58f : 42f;
				bx -= bw;
				if (mx >= bx && mx <= bx + bw) {
					switch (i) {
						case 0 -> { if (this.minecraft != null) this.minecraft.setScreen(new CrolMusicScreen(this)); }
						case 1 -> { if (this.minecraft != null) this.minecraft.setScreen(new CrolSkinsScreen(this)); }
						case 2 -> { if (this.minecraft != null) this.minecraft.setScreen(new HudEditorScreen(this)); }
						case 3 -> { columnsOverlayCat = Category.WAYPOINTS; columnsOverlayOpen = true; }
						case 4 -> { columnsOverlayCat = Category.THEMES; columnsOverlayOpen = true; }
					}
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					return true;
				}
				bx -= 4f;
			}
		}

		// Column rows
		int n = COLUMN_CATS.length;
		float gap = 6f;
		float margin = 8f;
		float colW = Math.min(118f, (this.width - margin * 2f - gap * (n - 1)) / n);
		float totalW = colW * n + gap * (n - 1);
		float startX = (this.width - totalW) * 0.5f;
		float colTop = barY + barH + 8f + 20f;

		for (int c = 0; c < n; c++) {
			Category cat = COLUMN_CATS[c];
			float cx = startX + c * (colW + gap);
			if (mx < cx || mx > cx + colW) continue;
			float ry = colTop - scrollY;
			for (Module m : ModuleManager.byCategory(cat)) {
				if (my >= ry && my <= ry + 19f) {
					if (button == 1 && !m.settings.isEmpty()) {
						m.setExpanded(!m.expanded);
						SoundManager.play(SoundManager.SWITCH_RIGHT);
					} else {
						m.toggle();
					}
					return true;
				}
				ry += 19f;
				if (m.expandAnim > 0.5f) {
					for (Setting<?> s : m.settings) {
						if (!s.isVisible()) continue;
						if (my >= ry && my <= ry + 20f) {
							handleSettingClick(s, cx + 5f, colW - 10f, mx, button);
							return true;
						}
						ry += 20f;
					}
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private boolean clickSidebarLayout(double mx, double my, int button, MouseButtonEvent event, boolean doubleClick) {
		float px = panelX();
		float py = panelY();
		float pw = panelW();
		float ph = panelH();
		float sideW = 128f;

		float cy = py + 44f;
		float rowH = 23f;
		for (Category cat : Category.values()) {
			if (mx >= px + 8f && mx <= px + sideW - 8f && my >= cy && my <= cy + rowH) {
				switchCategory(cat);
				return true;
			}
			cy += rowH;
		}
		float fy = py + ph - 76f;
		if (mx >= px + 10f && mx <= px + sideW - 10f) {
			if (my >= fy && my <= fy + 20f) { if (this.minecraft != null) this.minecraft.setScreen(new CrolMusicScreen(this)); return true; }
			if (my >= fy + 24f && my <= fy + 44f) { if (this.minecraft != null) this.minecraft.setScreen(new CrolSkinsScreen(this)); return true; }
			if (my >= fy + 48f && my <= fy + 68f) { if (this.minecraft != null) this.minecraft.setScreen(new HudEditorScreen(this)); return true; }
		}

		float rx = px + sideW + 12f;
		float rw = pw - sideW - 24f;
		float sbW = Math.min(165f, rw * 0.42f);
		searchFocused = (mx >= rx + rw - sbW && mx <= rx + rw && my >= py + 11f && my <= py + 33f);
		if (searchFocused) return true;

		return clickCategoryContent(rx, py + 44f - scrollY, rw, 3, true, mx, my, button, event, doubleClick);
	}

	private boolean clickCompactLayout(double mx, double my, int button, MouseButtonEvent event, boolean doubleClick) {
		float px = panelX();
		float py = panelY();
		float pw = panelW();

		if (my >= py + 8f && my <= py + 27f) {
			if (mx >= px + pw - 144f && mx <= px + pw - 102f) { if (this.minecraft != null) this.minecraft.setScreen(new CrolMusicScreen(this)); return true; }
			if (mx >= px + pw - 98f && mx <= px + pw - 56f) { if (this.minecraft != null) this.minecraft.setScreen(new CrolSkinsScreen(this)); return true; }
			if (mx >= px + pw - 52f && mx <= px + pw - 12f) { if (this.minecraft != null) this.minecraft.setScreen(new HudEditorScreen(this)); return true; }
		}

		Category[] cats = Category.values();
		float tabGap = 3f;
		float tabW = (pw - 24f - tabGap * 3f) / 4f;
		for (int i = 0; i < cats.length; i++) {
			int r = i / 4;
			int c = i % 4;
			float tx = px + 12f + c * (tabW + tabGap);
			float ty = py + 32f + r * 21f;
			if (mx >= tx && mx <= tx + tabW && my >= ty && my <= ty + 18f) {
				switchCategory(cats[i]);
				return true;
			}
		}

		searchFocused = (mx >= px + 12f && mx <= px + pw - 12f && my >= py + 76f && my <= py + 96f);
		if (searchFocused) return true;

		return clickCategoryContent(px + 12f, py + 102f - scrollY, pw - 24f, 1, false, mx, my, button, event, doubleClick);
	}

	private void switchCategory(Category cat) {
		activeCategory = cat;
		targetScrollY = 0f;
		scrollY = 0f;
		SoundManager.play(SoundManager.SWITCH_LEFT);
	}

	private boolean clickCategoryContent(float cx, float cy, float cw, int cols, boolean statusDots, double mx, double my, int button, MouseButtonEvent event, boolean doubleClick) {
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
				if (mx >= cx + 14f && mx <= cx + 14f + inputW) { mediaFocus = 1; searchFocused = false; return true; }
				float tx = cx + 14f + inputW + 6f;
				if (mx >= tx && mx <= tx + inputW) { mediaFocus = 2; searchFocused = false; return true; }
				float fx = cx + 14f + (inputW + 6f) * 2f;
				if (mx >= fx && mx <= fx + 84f) {
					LyricsManager.fetchFromLrclib(artistInput, trackInput);
					OnlineMusicSearch.search((artistInput + " " + trackInput).trim());
					return true;
				}
			}
			if (my >= cy + 90f && my <= cy + 112f) {
				float bw = (cw - 28f - 5 * 5f) / 6f;
				for (int i = 0; i < 6; i++) {
					float bx = cx + 14f + i * (bw + 5f);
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
			cy += 132f;
		}

		List<Module> list = ModuleManager.search(activeCategory, searchQuery);
		float gap = cols == 1 ? 3f : 7f;
		float colW = (cw - gap * (cols - 1)) / cols;
		float[] colY = new float[cols];
		for (int c = 0; c < cols; c++) colY[c] = cy;
		float baseH = (cols == 1) ? 28f : (statusDots ? 38f : 44f);

		for (Module m : list) {
			int col = 0;
			for (int c = 1; c < cols; c++) if (colY[c] < colY[col]) col = c;
			float mx0 = cx + col * (colW + gap);
			float my0 = colY[col];
			float settingsH = 0f;
			if (m.expandAnim > 0.01f) {
				int vis = 0;
				for (Setting<?> s : m.settings) if (s.isVisible()) vis++;
				settingsH = vis * 22f * m.expandAnim + 6f * m.expandAnim;
			}
			if (mx >= mx0 && mx <= mx0 + colW && my >= my0 && my <= my0 + baseH) {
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
				float sy = my0 + baseH;
				for (Setting<?> s : m.settings) {
					if (!s.isVisible()) continue;
					if (mx >= mx0 + 8f && mx <= mx0 + colW - 8f && my >= sy && my <= sy + 20f) {
						handleSettingClick(s, mx0 + 8f, colW - 16f, mx, button);
						return true;
					}
					sy += 22f;
				}
			}
			colY[col] += baseH + settingsH + gap;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void handleSettingClick(Setting<?> s, float x, float w, double mx, int button) {
		if (s instanceof BooleanSetting bs) {
			bs.toggle();
			ConfigManager.markDirty();
		} else if (s instanceof NumberSetting ns) {
			draggingSlider = ns;
			draggingSliderX = x;
			draggingSliderW = w;
			updateSlider(mx);
		} else if (s instanceof ModeSetting ms) {
			ms.cycle(button == 1 ? -1 : 1);
			SoundManager.play(SoundManager.SWITCH_RIGHT);
			ConfigManager.markDirty();
		} else if (s instanceof ColorSetting cs) {
			cs.cyclePreset();
			ConfigManager.markDirty();
		}
	}

	private boolean clickThemes(float x, float y, float w, double mx, double my) {
		// 1. ClickGUI Layout buttons (Modern / Columns / Sidebar / Compact)
		float ty = y + 14f;
		ThemeManager.GuiLayout[] layouts = ThemeManager.GuiLayout.values();
		float lg = 6f;
		float lw = (w - lg * (layouts.length - 1)) / layouts.length;
		if (my >= ty && my <= ty + 26f) {
			for (int i = 0; i < layouts.length; i++) {
				float lx = x + i * (lw + lg);
				if (mx >= lx && mx <= lx + lw) {
					ThemeManager.setGuiLayout(layouts[i]);
					columnsOverlayOpen = false;
					targetScrollY = 0f;
					scrollY = 0f;
					SoundManager.play(SoundManager.SWITCH_RIGHT);
					ConfigManager.markDirty();
					return true;
				}
			}
		}
		ty += 36f;

		// 2. Theme Presets
		ty += 14f;
		ThemeManager.Preset[] presets = ThemeManager.Preset.values();
		float gap = 5f;
		float pw = (w - gap * (presets.length - 1)) / presets.length;
		if (my >= ty && my <= ty + 22f) {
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
		ty += 32f;

		// 3. 7 Sliders
		for (int i = 0; i < 7; i++) {
			if (my >= ty && my <= ty + 20f && mx >= x && mx <= x + w) {
				themeDragging = i;
				themeDragX = x;
				themeDragW = w;
				applyThemeSlider(mx);
				return true;
			}
			ty += 24f;
		}
		ty += 4f;

		// 4. Quick toggles row
		if (my >= ty && my <= ty + 22f) {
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
		ty += 30f + 13f;

		// 5. Accent palette swatches
		if (my >= ty && my <= ty + 20f) {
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
		if (draggingSlider != null) { updateSlider(event.x()); return true; }
		if (themeDragging >= 0) { applyThemeSlider(event.x()); return true; }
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
			if (searchFocused) { searchQuery += ch; targetScrollY = 0f; return true; }
			if (mediaFocus == 1) { artistInput += ch; return true; }
			if (mediaFocus == 2) { trackInput += ch; return true; }
			if (wpFocus == 1) { wpNameInput += ch; return true; }
			if (wpFocus == 2) { wpXInput += ch; return true; }
			if (wpFocus == 3) { wpYInput += ch; return true; }
			if (wpFocus == 4) { wpZInput += ch; return true; }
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
				searchFocused = false; mediaFocus = 0; wpFocus = 0;
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				searchFocused = false; mediaFocus = 0; wpFocus = 0;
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
		MsdfText.drawBoldCentered(g, "Here", bx + bw * 0.5f, iy + 8f, 7.2f, ThemeManager.textPrimary());
		CrolDraw.button(g, bx + bw + gap, iy, bw, 24f, 8f, true, 0f, alpha);
		MsdfText.drawBoldCentered(g, "Add", bx + bw + gap + bw * 0.5f, iy + 8f, 7.2f, ThemeManager.textPrimary());

		float ly = y + 84f;
		List<WaypointManager.Waypoint> list = WaypointManager.all();
		for (int i = 0; i < list.size(); i++) {
			WaypointManager.Waypoint wp = list.get(i);
			boolean active = WaypointManager.gpsIndex() == i;
			CrolDraw.card(g, x, ly, w, 32f, 12f, active, 0f, alpha);
			String info = wp.name + "  [" + Math.round(wp.x) + ", " + Math.round(wp.y) + ", " + Math.round(wp.z) + "]";
			MsdfText.drawBold(g, info, x + 12f, ly + 11f, 7.8f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));

			float delX = x + w - 44f;
			float gpsX = delX - 46f;
			CrolDraw.button(g, gpsX, ly + 6f, 40f, 20f, 7f, active, 0f, alpha);
			MsdfText.drawBoldCentered(g, active ? "OFF" : "GPS", gpsX + 20f, ly + 12f, 7.0f, ThemeManager.textPrimary());
			CrolDraw.button(g, delX, ly + 6f, 36f, 20f, 7f, false, 0f, alpha);
			MsdfText.drawBoldCentered(g, "Del", delX + 18f, ly + 12f, 7.0f, 0xFFFF6B6B);
			ly += 38f;
		}
	}

	private void drawWpField(GuiGraphics g, float x, float y, float w, String text, boolean focused, boolean placeholder, float alpha) {
		SdfRenderer.rect(g, x, y, w, 24f, 7f, CrolDraw.withAlpha(0x000000, 0.35f * alpha));
		SdfRenderer.outline(g, x, y, w, 24f, 7f, CrolDraw.withAlpha(focused ? ThemeManager.accentHoverRgb() : 0xFFFFFF, (focused ? 0.9f : 0.2f) * alpha));
		MsdfText.draw(g, text, x + 7f, y + 8f, 7.2f, CrolDraw.withAlpha(placeholder ? ThemeManager.textSecondary() : ThemeManager.textPrimary(), alpha));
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
		List<WaypointManager.Waypoint> list = WaypointManager.all();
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

		MsdfText.drawBold(g, "3D Swords (" + (catalogPage + 1) + "/" + (maxPage + 1) + ")", x + 12f, y + 9f, 8.6f, CrolDraw.withAlpha(ThemeManager.textPrimary(), alpha));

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

			ItemStack preview = ItemSkins.previewStack(name);
			g.renderItem(preview, Math.round(ix + 6f), Math.round(iy + 11f));

			String label = name.length() > 11 ? name.substring(0, 10) + "." : name;
			MsdfText.drawBold(g, label, ix + 26f, iy + 15f, 6.6f, CrolDraw.withAlpha(sel ? 0xFFFFFF : ThemeManager.textPrimary(), alpha));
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
					if (!"None".equals(chosen) && !skins.enabled) skins.enabled = true;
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
		if (this.minecraft != null) this.minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
