package crolclient.client.gui;

import crolclient.client.audio.SoundManager;
import crolclient.client.bind.Bind;
import crolclient.client.config.ConfigManager;
import crolclient.client.hud.HudManager;
import crolclient.client.media.MediaManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.impl.hud.CommandBindModule;
import crolclient.client.modules.impl.media.MediaModule;
import crolclient.client.modules.setting.BindSetting;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.modules.setting.ColorSetting;
import crolclient.client.modules.setting.ModeSetting;
import crolclient.client.modules.setting.MultiSetting;
import crolclient.client.modules.setting.NumberSetting;
import crolclient.client.modules.setting.Setting;
import crolclient.client.modules.setting.StringSetting;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import crolclient.client.util.HudClipRect;
import crolclient.client.util.Ids;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * CrolClient ClickGUI - original dark-green glass layout for landscape phones:
 * left tab rail (HUD / RENDER / WORLD / MEDIA / THEMES), search, 2-column card grid with
 * touch-sized toggles, expanding settings and smooth swipe/wheel scrolling.
 */
public final class ClickGuiScreen extends Screen {
	private enum Tab {
		HUD("HUD", Category.HUD, "\uE001"),
		RENDER("RENDER", Category.RENDER, "\uE0BA"),
		COSMETICS("COSMETICS", Category.COSMETICS, "\uE004"),
		WORLD("WORLD", Category.WORLD, "\uE002"),
		UTILITY("UTILITY", Category.UTILITY, "\uE001"),
		WAYPOINTS("WAYPOINTS", Category.WAYPOINTS, "\uE002"),
		MUSIC("MUSIC", Category.MUSIC, "\uE003"),
		THEMES("THEMES", null, "\uE004");

		final String label;
		final Category category;
		final String icon;

		Tab(String label, Category category, String icon) {
			this.label = label;
			this.category = category;
			this.icon = icon;
		}
	}

	private static final Tab[] TABS = Tab.values();
	private static final float SIDEBAR_W = 86f;
	private static final float TAB_H = 22f;
	private static final float TAB_GAP = 3f;
	private static final float PAD = 6f;
	private static final float GAP = 6f;
	private static final float HEADER_H = 28f;

	// layout constants set each frame
	private float left, top, right, bottom;
	private float contentX, contentY, contentW, contentH;
	private final float[] tabX = new float[TABS.length];
	private final float[] tabY = new float[TABS.length];
	private float searchX, searchY, searchW, searchH;
	private float editX, editY, editW, editH;

	private Tab tab = Tab.HUD;
	private String query = "";
	private boolean searchFocused;
	private boolean swipeDrag;
	private float swipeLastY;
	private float scroll;
	private float scrollTarget;
	private float contentHeight;
	private long lastNanos = System.nanoTime();
	private float fade;

	// layout caches from last render
	private final List<CardHit> cards = new ArrayList<>();
	private final List<RowHit> rows = new ArrayList<>();
	private final List<ThemeHit> themeHits = new ArrayList<>();
	private final List<WpHit> wpHits = new ArrayList<>();
	private String wpName = "";
	private boolean wpNameFocused;
	private int wpColorIdx;
	private float[] themeColY = new float[2];
	private final Map<String, Float> hoverAnim = new HashMap<>();

	// interaction state
	private NumberSetting dragSlider;
	private float dragTrackX, dragTrackW;
	private ColorSetting dragColor;
	private int dragColorPart; // 0 wheel, 1 value
	private float colorWheelX, colorWheelY, colorWheelSize, colorValueX, colorValueY, colorValueW, colorValueH;
	private int themeDragSlider = -1;
	private int themeDragColor = -1;
	private float themeTrackX, themeTrackW;
	private float themeWheelX, themeWheelY, themeWheelSize, themeValX, themeValY, themeValW, themeValH;
	private int themeHueColor = -1;
	private boolean draggingThemeWheel;
	private Module listenModule;
	private BindSetting listenSetting;
	private CommandBindModule.Entry listenEntry;
	private StringSetting focusedString;
	private float stringTrackX, stringTrackW;

	private Screen returnScreen;

	private static final class CardHit {
		Module module;
		float x, y, w, h;
	}

	private static final class RowHit {
		int type;
		Setting<?> setting;
		CommandBindModule.Entry entry;
		float x, y, w, h;
		float bx, bw;
		float[] subs;
	}

	private static final class WpHit {
		int type; // 1=input, 2=color, 3=add, 4=toggleEnabled, 5=toggleDeath, 6=toggleDist, 7=clear, 8=toggleVis, 9=delete
		int index;
		float x, y, w, h;
	}

	private static final class ThemeHit {
		int type;
		int id;
		float x, y, w, h;
	}

	public ClickGuiScreen() {
		this(null);
	}

	public ClickGuiScreen(Screen returnScreen) {
		super(Component.literal("CrolClient"));
		this.returnScreen = returnScreen;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		ConfigManager.markDirty();
		ConfigManager.saveIfDirty();
	}

	@Override
	public void onClose() {
		if (returnScreen != null && minecraft != null) {
			minecraft.setScreen(returnScreen);
		} else {
			super.onClose();
		}
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// custom SDF backdrop, no vanilla dirt/pano
	}

	public static void open() {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (mc != null && mc.screen == null) {
			mc.setScreen(new ClickGuiScreen());
			SoundManager.settingsOpen();
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		fade += (1f - fade) * (1f - (float) Math.exp(-10f * dt * Theme.animSpeed));
		float winW = Math.min(width - 28f, 470f);
		float winH = Math.min(height - 24f, 290f);
		left = (width - winW) * 0.5f;
		top = (height - winH) * 0.5f;
		right = left + winW;
		bottom = top + winH;

		// backdrop dim (skip outer shadow in LITE mode for mobile FPS)
		SdfRenderer.rect(g, 0f, 0f, width, height, 0f, Theme.withAlpha(0x030605, 0.58f * fade));
		if (Theme.quality != Theme.Quality.LITE) {
			SdfRenderer.shadow(g, left - 6f, top - 6f, winW + 12f, winH + 12f, 20f, Theme.withAlpha(Theme.accentStart(), 0.16f * fade));
		}

		// main shell
		float shellA = fade;
		Draw.panel(g, left, top, right - left, bottom - top, 16f, shellA);

		// ---- sidebar ----
		float sx = left + 6f;
		float sy = top + 6f;
		float sw = SIDEBAR_W - 6f;
		float sh = bottom - top - 12f;
		Draw.surface(g, sx, sy, sw, sh, 13f, Theme.accentStart(), 0.22f, shellA);
		// logo
		Draw.image(g, Ids.id("textures/ui/logo.png"), sx + 10f, sy + 10f, 18f, 18f, 5f, Theme.withAlpha(0xFFFFFF, shellA));
		Text.draw(g, "CrolClient", sx + 32f, sy + 14f, 7.4f, Theme.withAlpha(Theme.textRgb(), shellA));
		float ty = sy + 32f;
		for (int i = 0; i < TABS.length; i++) {
			Tab t = TABS[i];
			tabX[i] = sx + 5f;
			tabY[i] = ty;
			float tw = sw - 10f;
			float th = TAB_H;
			boolean active = (t == tab);
			float hov = hoverAnim.computeIfAbsent("tab" + i, k -> 0f);
			boolean hovered = mouseX >= tabX[i] && mouseX <= tabX[i] + tw && mouseY >= ty && mouseY <= ty + th;
			hov += ((hovered ? 1f : 0f) - hov) * (1f - (float) Math.exp(-14f * dt));
			hoverAnim.put("tab" + i, hov);
			if (active) {
				Draw.surface(g, tabX[i], ty, tw, th, 9f, Theme.accent(0.35f), 0.62f, shellA);
				Draw.accentOutline(g, tabX[i], ty, tw, th, 9f, 0.9f, shellA);
				Draw.accent(g, tabX[i] + 1.5f, ty + 8f, 2.4f, th - 16f, 1.2f, 1f, shellA);
			} else if (hov > 0.02f) {
				Draw.surface(g, tabX[i], ty, tw, th, 9f, 0xFFFFFF, 0.07f * hov, shellA);
			}
			int col = active ? Theme.text() : Theme.mix(Theme.textDimRgb(), Theme.textRgb(), Math.max(hov * 0.6f, 0f));
			Text.icon(g, t.icon, tabX[i] + 6f, ty + th * 0.5f - 4f, 8.5f, Theme.withAlpha(col, shellA));
			Text.draw(g, t.label, tabX[i] + 19f, ty + th * 0.5f - 0.45f * 5.8f, 5.8f, Theme.withAlpha(col, shellA));
			ty += th + TAB_GAP;
		}
		// Edit HUD at the bottom of the sidebar (touch-sized)
		editX = sx + 6f;
		editW = sw - 12f;
		editH = 24f;
		editY = sy + sh - editH - 5f;
		boolean editHover = mouseX >= editX && mouseX <= editX + editW && mouseY >= editY && mouseY <= editY + editH;
		Draw.surface(g, editX, editY, editW, editH, 9f, Theme.accentEnd(), editHover ? 0.4f : 0.24f, shellA);
		Text.iconCentered(g, "\uE002", editX + 16f, editY + editH * 0.5f, 9f, Theme.withAlpha(Theme.accentEnd(), shellA));
		Text.draw(g, "Edit HUD", editX + 27f, editY + editH * 0.5f - 0.45f * 6.2f, 6.2f, Theme.withAlpha(Theme.textRgb(), shellA));

		// ---- content area ----
		contentX = left + SIDEBAR_W + 6f;
		contentY = top + 6f;
		contentW = right - contentX - 8f;
		contentH = bottom - contentY - 8f;

		// top bar: search + title
		searchH = 24f;
		searchY = contentY;
		searchX = contentX;
		editW = 0f; // not used on the right
		float titleW = 0f;
		searchW = Math.min(190f, Math.max(110f, contentW * 0.42f));
		Draw.surface(g, searchX, searchY, searchW, searchH, 9f, 0xFFFFFF, searchFocused ? 0.12f : 0.06f, shellA);
		Draw.accentOutline(g, searchX, searchY, searchW, searchH, 9f, searchFocused ? 0.9f : 0.25f, shellA);
		Text.icon(g, "\uE004", searchX + 8f, searchY + searchH * 0.5f - 4.5f, 9f, Theme.withAlpha(Theme.textDimRgb(), shellA));
		String shown = query.isEmpty() ? (searchFocused ? "Type to search..." : "Search modules") : query;
		Text.draw(g, shown, searchX + 22f, searchY + searchH * 0.5f - 0.45f * 6.4f, 6.4f, Theme.withAlpha(query.isEmpty() ? Theme.textDimRgb() : Theme.textRgb(), shellA));
		if (searchFocused) {
			float cw = query.isEmpty() ? 0f : Text.width(query, 6.4f);
			float blink = (float) (0.5 + 0.5 * Math.sin(now / 3.0e8));
			SdfRenderer.rect(g, searchX + 23f + cw, searchY + 6f, 0.8f, searchH - 12f, 0.4f, Theme.withAlpha(Theme.accentEnd(), blink * shellA));
		}
		if (searchFocused && !query.isEmpty()) {
			float cx = searchX + searchW - 14f;
			Draw.surface(g, cx, searchY + 4f, 16f, searchH - 8f, 6f, Theme.DANGER, 0.35f, shellA);
			Text.drawCentered(g, "x", cx + 8f, searchY + searchH * 0.5f, 6.4f, Theme.withAlpha(0xFFFFFF, shellA));
		}
		// tab title (right of search)
		float tx = searchX + searchW + 10f;
		Text.drawBold(g, tab.label, tx, searchY + searchH * 0.5f - 0.45f * 8f, 8f, Theme.withAlpha(Theme.textRgb(), shellA));
		// media mini status on the right
		if (MediaManager.hasTrack()) {
			String nowPlaying = Text.trim(MediaManager.title(), 6.2f, Math.max(40f, contentX + contentW - tx - 110f));
			String line = (MediaManager.playing() ? "\uE003  " : "II  ") + nowPlaying;
			float lw = Text.width(line, 6.2f);
			if (tx + 60f + lw < contentX + contentW) {
				Text.drawRight(g, line, contentX + contentW, searchY + searchH * 0.5f, 6.2f, Theme.withAlpha(Theme.accentEnd(), shellA * 0.9f));
			}
		}
		// content viewport
		float viewX = contentX;
		float viewY = contentY + searchH + 6f;
		float viewW = contentW;
		float viewH = contentH - searchH - 6f;
		HudClipRect clip = new HudClipRect(viewX - 2f, viewY - 2f, viewW + 4f, viewH + 4f);
		clip.clip(g, () -> {
			g.pose().pushMatrix();
			g.pose().translate(0f, -scroll);
			try {
				if (tab == Tab.THEMES) {
					renderThemes(g, viewX, viewY, viewW, viewH, mouseX, mouseY + scroll, shellA, dt);
				} else if (tab == Tab.MUSIC) {
					renderMedia(g, viewX, viewY, viewW, viewH, mouseX, mouseY + scroll, shellA, dt);
				} else if (tab == Tab.WAYPOINTS) {
					renderWaypoints(g, viewX, viewY, viewW, viewH, mouseX, mouseY + scroll, shellA, dt);
				} else {
					renderModules(g, viewX, viewY, viewW, viewH, mouseX, mouseY + scroll, shellA, dt);
				}
			} finally {
				g.pose().popMatrix();
			}
		});
		// scrollbar
		float maxScroll = Math.max(1f, contentHeight - viewH);
		if (contentHeight > viewH + 1f) {
			float barH = Math.max(24f, viewH * viewH / contentHeight);
			float barY = viewY + (viewH - barH) * Easing.clamp01(scroll / maxScroll);
			Draw.fill(g, contentX + contentW - 2.5f, viewY, 2.5f, viewH, 1.2f, Theme.withAlpha(0xFFFFFF, 0.06f * shellA));
			Draw.fill(g, contentX + contentW - 2.5f, barY, 2.5f, barH, 1.2f, Theme.withAlpha(Theme.accentEnd(), 0.55f * shellA));
		}
		scroll += (Easing.clamp(scrollTarget, 0f, Math.max(0f, contentHeight - viewH)) - scroll) * (1f - (float) Math.exp(-16f * dt * Theme.animSpeed));
		scrollTarget = Easing.clamp(scrollTarget, 0f, Math.max(0f, contentHeight - viewH));

		// bind listening hint
		if (listenModule != null || listenSetting != null || listenEntry != null) {
			String hint = "Press a key or mouse button... (Esc to cancel)";
			float hw = Text.width(hint, 6.6f) + 20f;
			float hx = (width - hw) * 0.5f;
			Draw.panel(g, hx, bottom - 30f, hw, 20f, 10f, shellA);
			Text.drawCentered(g, hint, width * 0.5f, bottom - 20f, 6.6f, Theme.withAlpha(Theme.accentEnd(), shellA));
		}
	}

	// ================= module cards =================
	private List<Module> filtered() {
		List<Module> out = new ArrayList<>();
		for (Module m : ModuleManager.of(tab.category)) {
			if (query.isBlank() || m.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) {
				out.add(m);
			}
		}
		return out;
	}

	private void renderModules(GuiGraphics g, float vx, float vy, float vw, float vh, float mouseX, float mouseY, float alpha, float dt) {
		cards.clear();
		rows.clear();
		List<Module> list = filtered();
		float colW = (vw - GAP - 6f) * 0.5f;
		float[] colY = {vy, vy};
		for (Module m : list) {
			m.toggleAnim += ((m.enabled ? 1f : 0f) - m.toggleAnim) * (1f - (float) Math.exp(-14f * dt * Theme.animSpeed));
			m.expandAnim += ((m.expanded ? 1f : 0f) - m.expandAnim) * (1f - (float) Math.exp(-13f * dt * Theme.animSpeed));
			int col = colY[0] <= colY[1] ? 0 : 1;
			float x = vx + col * (colW + GAP);
			float y = colY[col];
			// build rows to know height
			List<RowHit> moduleRows = buildRows(m, x + 8f, colW - 16f, y + HEADER_H);
			float rowsH = 0f;
			if (!moduleRows.isEmpty()) {
				RowHit lastRow = moduleRows.get(moduleRows.size() - 1);
				rowsH = lastRow.y + lastRow.h - (y + HEADER_H) + 4f;
			} else if (m.expanded) {
				rowsH = 8f;
			}
			float fullH = HEADER_H + rowsH;
			float drawH = HEADER_H + rowsH * m.expandAnim;
			CardHit hit = new CardHit();
			hit.module = m;
			hit.x = x;
			hit.y = y;
			hit.w = colW;
			hit.h = fullH;
			cards.add(hit);

			// hover
			boolean hovered = mouseX >= x && mouseX <= x + colW && mouseY >= y && mouseY <= y + drawH;
			float hov = hoverAnim.computeIfAbsent("card" + m.name, k -> 0f);
			hov += ((hovered ? 1f : 0f) - hov) * (1f - (float) Math.exp(-14f * dt));
			hoverAnim.put("card" + m.name, hov);
			float outlineBoost = Math.max(m.toggleAnim * 0.55f, hov * 0.4f);
			if (m.toggleAnim > 0.05f) {
				Draw.glow(g, x, y, colW, drawH, 11f, Theme.accent(0.4f), 0.22f * m.toggleAnim * alpha);
			}
			Draw.panel(g, x, y, colW, drawH, 11f, alpha * (0.86f + 0.14f * hov));
			if (outlineBoost > 0.02f) {
				Draw.accentOutline(g, x, y, colW, drawH, 11f, outlineBoost, alpha);
			}
			// header content
			float iconSize = 12f;
			Draw.surface(g, x + 8f, y + (HEADER_H - 24f) * 0.5f, 24f, 24f, 8f, Theme.accent(0.35f), 0.25f + 0.4f * m.toggleAnim, alpha);
			Text.drawCenteredBold(g, m.name.substring(0, 1), x + 20f, y + HEADER_H * 0.5f, 8f, Theme.withAlpha(m.toggleAnim > 0.5f ? 0xFFFFFF : Theme.textDimRgb(), alpha));
			String name = Text.trim(m.name, 7.2f, colW - 96f);
			Text.draw(g, name, x + 38f, y + 7f, 7.2f, Theme.withAlpha(Theme.textRgb(), alpha));
			String desc = Text.trim(m.description, 5.6f, colW - 50f);
			Text.draw(g, desc, x + 38f, y + 18f, 5.6f, Theme.withAlpha(Theme.textDimRgb(), alpha * 0.9f));
			// bind chip (key)
			String keyLabel = m.bind.label();
			float kw = Math.max(20f, Text.width(keyLabel, 5.6f) + 10f);
			float kx = x + colW - 40f - kw;
			boolean bindHover = mouseX >= kx && mouseX <= kx + kw && mouseY >= y + 8f && mouseY <= y + 26f;
			Draw.surface(g, kx, y + 8f, kw, 18f, 6f, bindHover ? Theme.accentEnd() : 0xFFFFFF, bindHover ? 0.35f : 0.07f, alpha);
			Text.drawCentered(g, keyLabel, kx + kw * 0.5f, y + 17f, 5.6f, Theme.withAlpha(bindHover ? 0xFFFFFF : Theme.textDimRgb(), alpha));
			// toggle switch (touch area 38x24)
			float tgW = 32f;
			float tgH = 18f;
			float tgX = x + colW - tgW - 6f;
			float tgY = y + 8f;
			Draw.toggle(g, tgX, tgY, tgW, tgH, m.toggleAnim, alpha);
			// chevron
			float chevX = x + colW - 16f;
			float chevY = y + HEADER_H - 8f;
			g.pose().pushMatrix();
			g.pose().translate(chevX, chevY);
			g.pose().rotate((float) Math.toRadians(90f * m.expandAnim));
			Draw.fill(g, -3f, -1.6f, 6f, 0.9f, 0.45f, Theme.withAlpha(Theme.textDimRgb(), alpha * 0.9f));
			Draw.fill(g, -1.6f, -3f, 0.9f, 6f, 0.45f, Theme.withAlpha(Theme.textDimRgb(), alpha * 0.9f));
			g.pose().popMatrix();
			// expanded rows (clipped by height animation)
			if (m.expandAnim > 0.02f && !moduleRows.isEmpty()) {
				float baseY = y + HEADER_H;
				HudClipRect rowClip = new HudClipRect(x + 2f, baseY - 2f, colW - 4f, Math.max(0f, rowsH * m.expandAnim + 2f));
				rowClip.clip(g, () -> {
					for (RowHit r : moduleRows) {
						renderRow(g, m, r, mouseX, mouseY, alpha * m.expandAnim, dt);
					}
				});
				// register hits only when fully open enough
				if (m.expandAnim > 0.6f) {
					rows.addAll(moduleRows);
				}
			}
			colY[col] = y + drawH + GAP;
		}
		contentHeight = Math.max(colY[0], colY[1]) - vy + 8f;
		if (list.isEmpty()) {
			Draw.panel(g, vx, vy, vw, 60f, 12f, alpha);
			Text.drawCentered(g, "No modules for \"" + query + "\"", vx + vw * 0.5f, vy + 30f, 7f, Theme.withAlpha(Theme.textDimRgb(), alpha));
			contentHeight = 68f;
		}
	}

	private List<RowHit> buildRows(Module m, float x, float w, float startY) {
		List<RowHit> out = new ArrayList<>();
		float y = startY;
		if (m instanceof CommandBindModule cm) {
			// add command row
			RowHit add = new RowHit();
			add.type = 7;
			add.setting = cm.newCommand;
			add.x = x;
			add.y = y;
			add.w = w;
			add.h = 26f;
			add.bx = x + w - 30f;
			add.bw = 30f;
			out.add(add);
			y += 28f;
			for (CommandBindModule.Entry e : cm.entries) {
				RowHit r = new RowHit();
				r.type = 8;
				r.entry = e;
				r.x = x;
				r.y = y;
				r.w = w;
				r.h = 26f;
				r.subs = new float[]{x + w - 68f, 36f, x + w - 28f, 22f}; // key chip x,w, touch x,w
				out.add(r);
				y += 28f;
			}
			return out;
		}
		for (Setting<?> s : m.settings) {
			if (!s.isVisible()) {
				continue;
			}
			RowHit r = new RowHit();
			r.setting = s;
			r.x = x;
			r.y = y;
			r.w = w;
			if (s instanceof BooleanSetting) {
				r.type = 1;
				r.h = 24f;
			} else if (s instanceof NumberSetting) {
				r.type = 2;
				r.h = 28f;
				r.bx = x + 70f;
				r.bw = Math.max(30f, w - 74f);
			} else if (s instanceof ModeSetting) {
				r.type = 3;
				r.h = 26f;
				r.bx = x + 78f;
				r.bw = Math.max(40f, w - 82f);
			} else if (s instanceof ColorSetting cs) {
				r.type = 4;
				r.h = cs.open ? 108f : 26f;
				r.bx = x + 78f;
				r.bw = Math.max(40f, w - 82f);
			} else if (s instanceof StringSetting) {
				r.type = 5;
				r.h = 26f;
				r.bx = x + 78f;
				r.bw = Math.max(40f, w - 82f);
			} else if (s instanceof BindSetting) {
				r.type = 6;
				r.h = 26f;
				r.bx = x + 78f;
				r.bw = Math.max(40f, w - 82f);
			} else if (s instanceof MultiSetting ms) {
				r.type = 11;
				r.h = 26f;
			} else {
				continue;
			}
			out.add(r);
			y += r.h + 3f;
		}
		if (m instanceof MediaModule mm) {
			RowHit b1 = new RowHit();
			b1.type = 9;
			b1.x = x;
			b1.y = y;
			b1.w = w;
			b1.h = 28f;
			out.add(b1);
			RowHit b2 = new RowHit();
			b2.type = 10;
			b2.x = x;
			b2.y = y + 31f;
			b2.w = w;
			b2.h = 28f;
			out.add(b2);
		}
		return out;
	}

	private void renderRow(GuiGraphics g, Module m, RowHit r, float mouseX, float mouseY, float alpha, float dt) {
		Setting<?> s = r.setting;
		if (r.type == 7 && s instanceof StringSetting str && m instanceof CommandBindModule cm) {
			Draw.surface(g, r.x, r.y, r.w - r.bw - 4f, 24f, 8f, 0xFFFFFF, focusedString == str ? 0.12f : 0.05f, alpha);
			if (focusedString == str) {
				Draw.accentOutline(g, r.x, r.y, r.w - r.bw - 4f, 24f, 8f, 0.8f, alpha);
			}
			String shownStr = str.get().isEmpty() ? "/command" : str.get();
			Text.draw(g, shownStr, r.x + 8f, r.y + 12f - 0.45f * 6.4f, 6.4f, Theme.withAlpha(str.get().isEmpty() ? Theme.textDimRgb() : Theme.textRgb(), alpha));
			boolean hov = mouseX >= r.bx && mouseX <= r.bx + r.bw && mouseY >= r.y && mouseY <= r.y + 24f;
			Draw.surface(g, r.bx, r.y, r.bw, 24f, 8f, Theme.accentEnd(), hov ? 0.55f : 0.32f, alpha);
			Text.drawCenteredBold(g, "+", r.bx + r.bw * 0.5f, r.y + 12f, 10f, Theme.withAlpha(0xFFFFFF, alpha));
			Text.draw(g, "Add command", r.x, r.y + 27f, 5.6f, Theme.withAlpha(Theme.textDimRgb(), alpha));
			return;
		}
		if (r.type == 8 && r.entry != null && m instanceof CommandBindModule cm) {
			CommandBindModule.Entry e = r.entry;
			Draw.surface(g, r.x, r.y, r.w, 24f, 8f, 0xFFFFFF, 0.05f, alpha);
			// remove button
			boolean delHov = mouseX >= r.x + 4f && mouseX <= r.x + 22f && mouseY >= r.y + 3f && mouseY <= r.y + 21f;
			Draw.surface(g, r.x + 4f, r.y + 3f, 18f, 18f, 6f, Theme.DANGER, delHov ? 0.6f : 0.3f, alpha);
			Text.drawCentered(g, "x", r.x + 13f, r.y + 12f, 7f, Theme.withAlpha(0xFFFFFF, alpha));
			Text.draw(g, Text.trim(e.command, 6.5f, r.subs[0] - r.x - 12f), r.x + 28f, r.y + 12f - 0.45f * 6.5f, 6.5f, Theme.withAlpha(Theme.textRgb(), alpha));
			// key chip
			boolean keyHov = mouseX >= r.subs[0] && mouseX <= r.subs[0] + r.subs[1] && mouseY >= r.y + 3f && mouseY <= r.y + 21f;
			boolean listening = listenEntry == e;
			Draw.surface(g, r.subs[0], r.y + 3f, r.subs[1], 18f, 6f, listening ? Theme.accentEnd() : 0xFFFFFF, listening ? 0.55f : (keyHov ? 0.25f : 0.08f), alpha);
			Text.drawCentered(g, listening ? "..." : e.bind.label(), r.subs[0] + r.subs[1] * 0.5f, r.y + 12f, 5.6f, Theme.withAlpha(Theme.textRgb(), alpha));
			// touch toggle
			boolean tHov = mouseX >= r.subs[2] && mouseX <= r.subs[2] + r.subs[3] && mouseY >= r.y + 3f && mouseY <= r.y + 21f;
			Draw.toggle(g, r.subs[2] + 2f, r.y + 5f, r.subs[3] - 4f, 14f, e.touch ? 1f : 0f, alpha);
			return;
		}
		if (r.type == 9 && m instanceof MediaModule mm) {
			String[] labels = {"Scan", MediaManager.playing() ? "Pause" : "Play", "Prev", "Next"};
			float bw = (r.w - 3 * 4f) / 4f;
			for (int i = 0; i < 4; i++) {
				float bx = r.x + i * (bw + 4f);
				boolean hov = mouseX >= bx && mouseX <= bx + bw && mouseY >= r.y && mouseY <= r.y + r.h;
				Draw.surface(g, bx, r.y, bw, r.h, 8f, i == 1 ? Theme.accentEnd() : 0xFFFFFF, hov ? (i == 1 ? 0.5f : 0.2f) : (i == 1 ? 0.3f : 0.06f), alpha);
				Text.drawCentered(g, labels[i], bx + bw * 0.5f, r.y + r.h * 0.5f, 6.2f, Theme.withAlpha(Theme.textRgb(), alpha));
			}
			return;
		}
		if (r.type == 10 && m instanceof MediaModule mm) {
			String[] labels = {"-1s", "+1s", "Restart", "Load"};
			float bw = (r.w - 3 * 4f) / 4f;
			for (int i = 0; i < 4; i++) {
				float bx = r.x + i * (bw + 4f);
				boolean hov = mouseX >= bx && mouseX <= bx + bw && mouseY >= r.y && mouseY <= r.y + r.h;
				Draw.surface(g, bx, r.y, bw, r.h, 8f, i == 3 ? Theme.accent(0.4f) : 0xFFFFFF, hov ? 0.3f : 0.06f, alpha);
				Text.drawCentered(g, labels[i], bx + bw * 0.5f, r.y + r.h * 0.5f, 6.2f, Theme.withAlpha(Theme.textRgb(), alpha));
			}
			return;
		}
		// generic settings rows
		float labelY = r.y + Math.min(r.h, 24f) * 0.5f;
		if (r.type == 1 && s instanceof BooleanSetting bs) {
			bs.anim += ((bs.get() ? 1f : 0f) - bs.anim) * (1f - (float) Math.exp(-14f * dt));
			Text.draw(g, bs.name, r.x, labelY - 0.45f * 6.3f, 6.3f, Theme.withAlpha(Theme.textRgb(), alpha));
			Draw.toggle(g, r.x + r.w - 34f, r.y + 3f, 32f, 18f, bs.anim, alpha);
		} else if (r.type == 2 && s instanceof NumberSetting ns) {
			ns.anim += (ns.fraction() - ns.anim) * (1f - (float) Math.exp(-18f * dt));
			Text.draw(g, ns.name, r.x, r.y + 5f, 6.3f, Theme.withAlpha(Theme.textRgb(), alpha));
			String val = ns.decimals() == 0 ? String.valueOf(ns.getInt()) : String.format(Locale.ROOT, "%." + ns.decimals() + "f", ns.get());
			Text.drawRight(g, val, r.x + r.w, r.y + 5f + 3.1f, 6f, Theme.withAlpha(Theme.accentEnd(), alpha));
			Draw.slider(g, r.bx, r.y + 17f, r.bw, 5f, ns.anim, 0f, alpha);
		} else if (r.type == 3 && s instanceof ModeSetting ms) {
			Text.draw(g, ms.name, r.x, labelY - 0.45f * 6.3f, 6.3f, Theme.withAlpha(Theme.textRgb(), alpha));
			Draw.surface(g, r.bx, r.y + 3f, r.bw, 20f, 7f, Theme.accent(0.3f), 0.28f, alpha);
			Text.drawCentered(g, ms.get(), r.bx + r.bw * 0.5f, r.y + 13f, 6.2f, Theme.withAlpha(Theme.textRgb(), alpha));
			Text.drawCentered(g, "<", r.bx + 8f, r.y + 13f, 7f, Theme.withAlpha(Theme.textDimRgb(), alpha));
			Text.drawCentered(g, ">", r.bx + r.bw - 8f, r.y + 13f, 7f, Theme.withAlpha(Theme.textDimRgb(), alpha));
		} else if (r.type == 4 && s instanceof ColorSetting cs) {
			Text.draw(g, cs.name, r.x, labelY - 0.45f * 6.3f, 6.3f, Theme.withAlpha(Theme.textRgb(), alpha));
			Draw.surface(g, r.bx, r.y + 3f, r.bw, 20f, 7f, cs.getRgb(), 0.85f, alpha);
			Draw.outline(g, r.bx, r.y + 3f, r.bw, 20f, 7f, Theme.withAlpha(0xFFFFFF, 0.25f * alpha));
			String hex = String.format(Locale.ROOT, "#%06X", cs.getRgb());
			Text.drawCentered(g, hex, r.bx + r.bw * 0.5f, r.y + 13f, 5.8f, Theme.withAlpha(0xFFFFFF, alpha));
			if (cs.open) {
				float ws = 72f;
				colorWheelX = r.x + 6f;
				colorWheelY = r.y + 30f;
				colorWheelSize = ws;
				SdfRenderer.wheel(g, colorWheelX, colorWheelY, ws, Theme.withAlpha(0xFFFFFFFF, alpha));
				Draw.ring(g, colorWheelX + ws * 0.5f, colorWheelY + ws * 0.5f, ws * 0.5f, 1f, Theme.withAlpha(0xFFFFFF, 0.25f * alpha));
				// markers
				float ang = cs.hue() * (float) (Math.PI * 2.0);
				float rpx = ws * 0.5f * cs.sat();
				float mx = colorWheelX + ws * 0.5f + (float) Math.cos(ang) * rpx;
				float my = colorWheelY + ws * 0.5f + (float) Math.sin(ang) * rpx;
				Draw.ring(g, mx, my, 3.4f, 1.4f, Theme.withAlpha(0x000000, 0.8f * alpha));
				Draw.ring(g, mx, my, 3.4f, 0.8f, Theme.withAlpha(0xFFFFFF, 0.9f * alpha));
				// value slider
				colorValueX = r.x + 86f;
				colorValueY = r.y + 38f;
				colorValueW = Math.max(40f, r.w - 92f);
				colorValueH = 10f;
				int full = ColorSetting.hsvToRgb(cs.hue(), cs.sat(), 1f);
				Draw.fill(g, colorValueX, colorValueY, colorValueW, colorValueH, 5f, Theme.withAlpha(full, alpha));
				SdfRenderer.gradient(g, colorValueX, colorValueY, colorValueW, colorValueH, 5f, Theme.withAlpha(0x000000, alpha));
				float knobX = colorValueX + (colorValueW - 8f) * cs.val();
				Draw.fill(g, knobX, colorValueY - 2f, 8f, colorValueH + 4f, 4f, Theme.withAlpha(0xFFFFFF, alpha));
				Draw.outline(g, knobX, colorValueY - 2f, 8f, colorValueH + 4f, 4f, Theme.withAlpha(0x000000, 0.5f * alpha));
				Draw.surface(g, colorValueX, colorValueY + 18f, 70f, 26f, 8f, cs.getRgb(), 0.95f, alpha);
				Text.draw(g, "Hue " + Math.round(cs.hue() * 360f) + "  Sat " + Math.round(cs.sat() * 100f), colorValueX + 78f, colorValueY + 24f, 6f, Theme.withAlpha(Theme.textDimRgb(), alpha));
				Text.draw(g, "Val " + Math.round(cs.val() * 100f), colorValueX + 78f, colorValueY + 34f, 6f, Theme.withAlpha(Theme.textDimRgb(), alpha));
			}
		} else if (r.type == 5 && s instanceof StringSetting ss) {
			Text.draw(g, ss.name, r.x, labelY - 0.45f * 6.3f, 6.3f, Theme.withAlpha(Theme.textRgb(), alpha));
			Draw.surface(g, r.bx, r.y + 3f, r.bw, 20f, 7f, 0xFFFFFF, focusedString == ss ? 0.14f : 0.06f, alpha);
			if (focusedString == ss) {
				Draw.accentOutline(g, r.bx, r.y + 3f, r.bw, 20f, 7f, 0.85f, alpha);
			}
			String shownStr = ss.get().isEmpty() ? "..." : Text.trim(ss.get(), 6.2f, r.bw - 10f);
			Text.draw(g, shownStr, r.bx + 6f, r.y + 13f - 0.45f * 6.2f, 6.2f, Theme.withAlpha(ss.get().isEmpty() ? Theme.textDimRgb() : Theme.textRgb(), alpha));
			stringTrackX = r.bx;
			stringTrackW = r.bw;
		} else if (r.type == 6 && s instanceof BindSetting bs) {
			Text.draw(g, bs.name, r.x, labelY - 0.45f * 6.3f, 6.3f, Theme.withAlpha(Theme.textRgb(), alpha));
			boolean listening = listenSetting == bs;
			Draw.surface(g, r.bx, r.y + 3f, r.bw, 20f, 7f, listening ? Theme.accentEnd() : Theme.accent(0.3f), listening ? 0.55f : 0.28f, alpha);
			Text.drawCentered(g, listening ? "Press key..." : bs.bind().label(), r.bx + r.bw * 0.5f, r.y + 13f, 6.1f, Theme.withAlpha(Theme.textRgb(), alpha));
		} else if (r.type == 11 && s instanceof MultiSetting ms) {
			Text.draw(g, ms.name, r.x, r.y + 5f, 6.3f, Theme.withAlpha(Theme.textRgb(), alpha));
			float bx = r.x + 70f;
			for (int i = 0; i < ms.options.size(); i++) {
				String opt = ms.options.get(i);
				float w = Text.width(opt, 5.6f) + 12f;
				boolean sel = ms.isSelected(i);
				Draw.surface(g, bx, r.y + 2f, w, 20f, 6f, sel ? Theme.accentEnd() : 0xFFFFFF, sel ? 0.45f : 0.06f, alpha);
				Text.drawCentered(g, opt, bx + w * 0.5f, r.y + 12f, 5.6f, Theme.withAlpha(Theme.textRgb(), alpha));
				bx += w + 4f;
			}
		}
	}

	// ================= MEDIA tab =================
	private void renderWaypoints(GuiGraphics g, float x, float y, float w, float h, double mx, double my, float alpha, float dt) {
		wpHits.clear();
		float curY = y;
		crolclient.client.modules.impl.world.WaypointsModule mod = crolclient.client.modules.impl.world.WaypointsModule.instance();
		int[] palette = crolclient.client.modules.impl.world.WaypointsModule.PALETTE;
		int selColor = palette[Math.floorMod(wpColorIdx, palette.length)];

		// Row 1: Name input + color dot + "+ Add" button
		float addW = 54f;
		float colBtn = 24f;
		float inW = Math.max(80f, w - addW - colBtn - 12f);
		float rowH = 24f;

		Draw.surface(g, x, curY, inW, rowH, 7f, 0xFFFFFF, wpNameFocused ? 0.14f : 0.07f, alpha);
		Draw.accentOutline(g, x, curY, inW, rowH, 7f, wpNameFocused ? 0.9f : 0.25f, alpha);
		String shownName = wpName.isEmpty() ? (wpNameFocused ? "Type name..." : "Waypoint name (e.g. Home)") : wpName;
		Text.draw(g, Text.trim(shownName, 6.4f, inW - 14f), x + 8f, curY + rowH * 0.5f - 0.45f * 6.4f, 6.4f,
			Theme.withAlpha(wpName.isEmpty() ? Theme.textDimRgb() : Theme.textRgb(), alpha));
		if (wpNameFocused) {
			float cw = wpName.isEmpty() ? 0f : Text.width(wpName, 6.4f);
			float blink = (float) (0.5 + 0.5 * Math.sin(System.nanoTime() / 3.0e8));
			SdfRenderer.rect(g, x + 9f + Math.min(cw, inW - 16f), curY + 6f, 0.9f, rowH - 12f, 0.4f, Theme.withAlpha(Theme.accentEnd(), blink * alpha));
		}
		WpHit hIn = new WpHit(); hIn.type = 1; hIn.x = x; hIn.y = curY; hIn.w = inW; hIn.h = rowH; wpHits.add(hIn);

		float cx = x + inW + 6f;
		Draw.surface(g, cx, curY, colBtn, rowH, 7f, 0xFFFFFF, 0.08f, alpha);
		SdfRenderer.circle(g, cx + colBtn * 0.5f, curY + rowH * 0.5f, 5.5f, Theme.withAlpha(selColor, alpha));
		WpHit hCol = new WpHit(); hCol.type = 2; hCol.x = cx; hCol.y = curY; hCol.w = colBtn; hCol.h = rowH; wpHits.add(hCol);

		float ax = cx + colBtn + 6f;
		boolean addHov = mx >= ax && mx <= ax + addW && my >= curY && my <= curY + rowH;
		Draw.surface(g, ax, curY, addW, rowH, 7f, Theme.accentEnd(), addHov ? 0.55f : 0.35f, alpha);
		Draw.accentOutline(g, ax, curY, addW, rowH, 7f, 0.7f, alpha);
		Text.drawCentered(g, "+ Add", ax + addW * 0.5f, curY + rowH * 0.5f, 6.4f, Theme.withAlpha(0xFFFFFF, alpha));
		WpHit hAdd = new WpHit(); hAdd.type = 3; hAdd.x = ax; hAdd.y = curY; hAdd.w = addW; hAdd.h = rowH; wpHits.add(hAdd);
		curY += rowH + 6f;

		// Row 2: Quick toggles & Clear All
		float chipH = 20f;
		float chipGap = 5f;
		float chipX = x;
		boolean on = mod != null && mod.enabled;
		boolean autoDeath = mod != null && mod.deathWaypoint.get();
		boolean showDist = mod != null && mod.showDistance.get();

		String[] chips = {on ? "Markers: ON" : "Markers: OFF", autoDeath ? "Auto Death: ON" : "Auto Death: OFF", showDist ? "Dist: ON" : "Dist: OFF", "Clear All"};
		boolean[] chipActive = {on, autoDeath, showDist, false};
		int[] chipTypes = {4, 5, 6, 7};
		for (int i = 0; i < chips.length; i++) {
			float cw = Text.width(chips[i], 5.8f) + 14f;
			boolean hov = mx >= chipX && mx <= chipX + cw && my >= curY && my <= curY + chipH;
			int bgCol = i == 3 ? Theme.DANGER : (chipActive[i] ? Theme.accentEnd() : 0xFFFFFF);
			float bgA = i == 3 ? (hov ? 0.45f : 0.25f) : (chipActive[i] ? 0.32f : (hov ? 0.12f : 0.06f));
			Draw.surface(g, chipX, curY, cw, chipH, 6f, bgCol, bgA, alpha);
			Text.drawCentered(g, chips[i], chipX + cw * 0.5f, curY + chipH * 0.5f, 5.8f,
				Theme.withAlpha(chipActive[i] || i == 3 ? 0xFFFFFF : Theme.textDimRgb(), alpha));
			WpHit ch = new WpHit(); ch.type = chipTypes[i]; ch.x = chipX; ch.y = curY; ch.w = cw; ch.h = chipH; wpHits.add(ch);
			chipX += cw + chipGap;
		}
		curY += chipH + 8f;

		// Waypoints list
		List<crolclient.client.modules.impl.world.WaypointsModule.Waypoint> list = crolclient.client.modules.impl.world.WaypointsModule.list();
		if (list.isEmpty()) {
			Draw.surface(g, x, curY, w, 46f, 9f, 0xFFFFFF, 0.04f, alpha);
			Text.drawCentered(g, "No waypoints yet — enter a name and tap + Add", x + w * 0.5f, curY + 23f, 6.2f, Theme.withAlpha(Theme.textDimRgb(), alpha));
			contentHeight = (curY - y) + 52f;
			return;
		}

		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		float cardH = 30f;
		for (int i = 0; i < list.size(); i++) {
			crolclient.client.modules.impl.world.WaypointsModule.Waypoint wp = list.get(i);
			Draw.surface(g, x, curY, w, cardH, 8f, 0xFFFFFF, wp.visible ? 0.07f : 0.03f, alpha);
			SdfRenderer.rect(g, x + 3f, curY + 6f, 2.5f, cardH - 12f, 1.2f, Theme.withAlpha(wp.color, wp.visible ? alpha : alpha * 0.35f));

			String distStr = "";
			if (mc != null && mc.player != null) {
				double d = Math.sqrt(mc.player.distanceToSqr(wp.x, wp.y, wp.z));
				distStr = String.format(Locale.ROOT, " · %.0fm", d);
			}
			Text.draw(g, Text.trim(wp.name, 6.8f, w - 120f), x + 11f, curY + 5.5f, 6.8f,
				Theme.withAlpha(wp.visible ? Theme.textRgb() : Theme.textDimRgb(), alpha));
			String coords = String.format(Locale.ROOT, "%.0f, %.0f, %.0f%s", wp.x, wp.y, wp.z, distStr);
			Text.draw(g, coords, x + 11f, curY + 17.5f, 5.6f, Theme.withAlpha(Theme.textDimRgb(), alpha));

			// Delete "x" button
			float delW = 20f;
			float delX = x + w - delW - 6f;
			float btnY = curY + 5f;
			float btnH = cardH - 10f;
			boolean delHov = mx >= delX && mx <= delX + delW && my >= btnY && my <= btnY + btnH;
			Draw.surface(g, delX, btnY, delW, btnH, 5f, Theme.DANGER, delHov ? 0.55f : 0.28f, alpha);
			Text.drawCentered(g, "x", delX + delW * 0.5f, btnY + btnH * 0.5f, 6.2f, Theme.withAlpha(0xFFFFFF, alpha));
			WpHit hDel = new WpHit(); hDel.type = 9; hDel.index = i; hDel.x = delX; hDel.y = btnY; hDel.w = delW; hDel.h = btnH; wpHits.add(hDel);

			// Show / Hide button
			float visW = 36f;
			float visX = delX - visW - 5f;
			boolean visHov = mx >= visX && mx <= visX + visW && my >= btnY && my <= btnY + btnH;
			Draw.surface(g, visX, btnY, visW, btnH, 5f, wp.visible ? Theme.accentEnd() : 0xFFFFFF, wp.visible ? 0.30f : (visHov ? 0.14f : 0.06f), alpha);
			Text.drawCentered(g, wp.visible ? "Hide" : "Show", visX + visW * 0.5f, btnY + btnH * 0.5f, 5.6f,
				Theme.withAlpha(wp.visible ? 0xFFFFFF : Theme.textDimRgb(), alpha));
			WpHit hVis = new WpHit(); hVis.type = 8; hVis.index = i; hVis.x = visX; hVis.y = btnY; hVis.w = visW; hVis.h = btnH; wpHits.add(hVis);

			curY += cardH + 5f;
		}
		contentHeight = (curY - y) + 6f;
	}

	private void renderMedia(GuiGraphics g, float vx, float vy, float vw, float vh, float mouseX, float mouseY, float alpha, float dt) {
		MediaModule mm = MediaModule.instance();
		if (mm == null) {
			return;
		}
		float y = vy;
		// now playing card
		float cardW = vw - 6f;
		float cardH = 104f;
		Draw.panel(g, vx, y, cardW, cardH, 12f, alpha);
		Draw.image(g, Ids.id("textures/ui/logo.png"), vx + 10f, y + 10f, 20f, 20f, 6f, Theme.withAlpha(0xFFFFFF, alpha));
		Text.draw(g, "Media & Subtitles", vx + 36f, y + 15f, 8f, Theme.withAlpha(Theme.textRgb(), alpha));
		String modeLabel = MediaManager.modeLabel() + "  -  " + (MediaManager.playing() ? "Playing" : "Paused");
		Text.drawRight(g, modeLabel, vx + cardW - 10f, y + 20f, 6f, Theme.withAlpha(Theme.accentEnd(), alpha));
		// track title / artist
		String title = MediaManager.hasTrack() ? MediaManager.title() : "No track selected";
		String artist = MediaManager.hasTrack() ? MediaManager.artist() : "Pick a file in config/crolclient/music or use Spotify Quick";
		Text.drawBold(g, Text.trim(title, 9f, cardW - 24f), vx + 12f, y + 36f, 9f, Theme.withAlpha(Theme.textRgb(), alpha));
		Text.draw(g, Text.trim(artist, 6.4f, cardW - 24f), vx + 12f, y + 49f, 6.4f, Theme.withAlpha(Theme.textDimRgb(), alpha));
		// progress
		float barX = vx + 12f;
		float barW = cardW - 24f;
		float barY = y + 62f;
		Draw.fill(g, barX, barY, barW, 4f, 2f, Theme.withAlpha(0xFFFFFF, 0.1f * alpha));
		float f = MediaManager.progress();
		if (f > 0.002f) {
			Draw.fill(g, barX, barY, Math.max(4f, barW * f), 4f, 2f, Theme.withAlpha(Theme.accentEnd(), 0.95f * alpha));
			Draw.circle(g, barX + Math.max(4f, barW * f) - 2f, barY + 2f, 3.6f, Theme.withAlpha(0xFFFFFF, alpha));
		}
		Text.draw(g, MediaManager.fmt(MediaManager.position()) + " / " + MediaManager.fmt(MediaManager.duration()), barX, barY + 9f, 6f, Theme.withAlpha(Theme.textDimRgb(), alpha));
		String lyric = MediaManager.lyricsPending() ? "Loading lyrics..." : (MediaManager.lyricNow().isBlank() ? (MediaManager.lyricNext().isBlank() ? "No lyrics loaded" : "Next: " + MediaManager.lyricNext()) : "\uE003 " + MediaManager.lyricNow());
		Text.draw(g, Text.trim(lyric, 6.6f, cardW - 24f), barX, barY + 21f, 6.6f, Theme.withAlpha(Theme.accentEnd(), alpha));
		y += cardH + 8f;
		// local playlist chips
		List<java.nio.file.Path> tracks = MediaManager.audio().tracks();
		Draw.surface(g, vx, y, cardW, 24f, 8f, Theme.accent(0.35f), 0.22f, alpha);
		Text.draw(g, "Local playlist (" + tracks.size() + ")  -  config/crolclient/music", vx + 10f, y + 12f - 0.45f * 6.2f, 6.2f, Theme.withAlpha(Theme.textRgb(), alpha));
		y += 28f;
		int shown = Math.min(tracks.size(), 10);
		for (int i = 0; i < shown; i++) {
			java.nio.file.Path p = tracks.get(i);
			boolean playing = MediaManager.mode == MediaManager.Mode.LOCAL && MediaManager.audio().current() == p;
			boolean hov = mouseX >= vx && mouseX <= vx + cardW && mouseY >= y && mouseY <= y + 26f;
			Draw.surface(g, vx, y, cardW, 26f, 8f, playing ? Theme.accentEnd() : 0xFFFFFF, playing ? 0.35f : (hov ? 0.16f : 0.05f), alpha);
			String nm = p.getFileName().toString();
			Text.draw(g, (playing ? "\uE003 " : "") + Text.trim(nm, 6.4f, cardW - 24f), vx + 10f, y + 13f - 0.45f * 6.4f, 6.4f, Theme.withAlpha(Theme.textRgb(), alpha));
			y += 29f;
		}
		contentHeight = y - vy + 8f;
	}

	// ================= THEMES tab =================
	private void renderThemes(GuiGraphics g, float vx, float vy, float vw, float vh, float mouseX, float mouseY, float alpha, float dt) {
		themeHits.clear();
		float y = vy;
		float cardW = vw - 6f;
		// presets
		Draw.surface(g, vx, y, cardW, 22f, 8f, Theme.accent(0.35f), 0.22f, alpha);
		Text.draw(g, "Theme Preset", vx + 10f, y + 11f - 0.45f * 6.4f, 6.4f, Theme.withAlpha(Theme.textRgb(), alpha));
		y += 26f;
		Theme.Preset[] presets = Theme.Preset.values();
		float chipW = (cardW - 5f * 5f) / 6f;
		for (int i = 0; i < presets.length; i++) {
			float cx = vx + i * (chipW + 5f);
			boolean active = Theme.preset == presets[i];
			boolean hov = mouseX >= cx && mouseX <= cx + chipW && mouseY >= y && mouseY <= y + 34f;
			Draw.surface(g, cx, y, chipW, 34f, 9f, presets[i].tint, active ? 0.9f : (hov ? 0.6f : 0.4f), alpha);
			Draw.outline(g, cx, y, chipW, 34f, 9f, active ? Theme.withAlpha(Theme.accentEnd(), 0.9f * alpha) : Theme.withAlpha(0xFFFFFF, 0.16f * alpha));
			Draw.circle(g, cx + 10f, y + 10f, 3.6f, Theme.withAlpha(presets[i].accentEnd, alpha));
			Text.drawCentered(g, presets[i].label, cx + chipW * 0.5f, y + 24f, 5.4f, Theme.withAlpha(active ? 0xFFFFFF : Theme.textRgb(), alpha));
			ThemeHit h = new ThemeHit();
			h.type = 0;
			h.id = i;
			h.x = cx;
			h.y = y;
			h.w = chipW;
			h.h = 34f;
			themeHits.add(h);
		}
		y += 42f;

		// sliders
		String[] names = {"Corner Radius", "Glass Opacity", "Blur Strength", "Edge Highlight (Fresnel)", "Soft Shadow & Glow", "UI Scale", "Animation Speed", "UI Sound Volume"};
		float[] vals = {Theme.pillRadius ? 1f : Easing.clamp01((Theme.cornerRadius - 4f) / 18f), (Theme.glassOpacity - 0.08f) / 0.57f, Theme.blurStrength, Theme.fresnel, Theme.shadowGlow, (Theme.uiScale - 0.75f) / 0.6f, (Theme.animSpeed - 0.5f) / 1.5f, Theme.soundVolume};
		String[] shown = {Theme.pillRadius ? "Pill" : Math.round(Theme.cornerRadius) + "px", String.format(Locale.ROOT, "%.2f", Theme.glassOpacity), Math.round(Theme.blurStrength * 100f) + "%", Math.round(Theme.fresnel * 100f) + "%", Math.round(Theme.shadowGlow * 100f) + "%", String.format(Locale.ROOT, "%.2fx", Theme.uiScale), String.format(Locale.ROOT, "%.2fx", Theme.animSpeed), Math.round(Theme.soundVolume * 100f) + "%"};
		for (int i = 0; i < names.length; i++) {
			float rowH = 28f;
			Text.draw(g, names[i], vx, y + 5f, 6.4f, Theme.withAlpha(Theme.textRgb(), alpha));
			Text.drawRight(g, shown[i], vx + cardW, y + 8f, 6.1f, Theme.withAlpha(Theme.accentEnd(), alpha));
			float trackX = vx + 118f;
			float trackW = Math.max(40f, cardW - 122f);
			Draw.slider(g, trackX, y + 16f, trackW, 5f, Easing.clamp01(vals[i]), 0f, alpha);
			ThemeHit h = new ThemeHit();
			h.type = 1;
			h.id = i;
			h.x = trackX;
			h.y = y + 6f;
			h.w = trackW;
			h.h = 22f;
			themeHits.add(h);
			y += rowH + 4f;
		}

		// pill toggle + sounds toggle
		String[] toggles = {"Pill Corners", "UI Sounds"};
		boolean[] tvals = {Theme.pillRadius, Theme.soundsEnabled};
		for (int i = 0; i < 2; i++) {
			Text.draw(g, toggles[i], vx, y + 12f - 0.45f * 6.4f, 6.4f, Theme.withAlpha(Theme.textRgb(), alpha));
			Draw.toggle(g, vx + cardW - 36f, y + 3f, 32f, 18f, tvals[i] ? 1f : 0f, alpha);
			ThemeHit h = new ThemeHit();
			h.type = 4;
			h.id = i;
			h.x = vx + cardW - 40f;
			h.y = y;
			h.w = 40f;
			h.h = 24f;
			themeHits.add(h);
			y += 30f;
		}

		// modes: glass style, quality, font family
		String[][] modeNames = {{"Glass Style", "Clear", "Frosted", "Tinted", "Minimal"}, {"Quality Mode", "Ultra", "Balanced", "Lite"}, {"Font Family", "Poppins MSDF", "SF Pro", "Inter"}};
		String[][] modeValues = {{Theme.glassStyle.label}, {Theme.quality.label}, {Theme.fontFamily.label}};
		for (int m = 0; m < 3; m++) {
			Text.draw(g, modeNames[m][0], vx, y + 12f - 0.45f * 6.4f, 6.4f, Theme.withAlpha(Theme.textRgb(), alpha));
			float bx = vx + 78f;
			float avail = cardW - 82f;
			float bw = (avail - (modeNames[m].length - 2) * 4f) / (modeNames[m].length - 1);
			for (int i = 1; i < modeNames[m].length; i++) {
				String opt = modeNames[m][i];
				boolean sel = modeValues[m][0].equals(opt);
				float x = bx + (i - 1) * (bw + 4f);
				boolean hov = mouseX >= x && mouseX <= x + bw && mouseY >= y && mouseY <= y + 24f;
				Draw.surface(g, x, y, bw, 24f, 7f, sel ? Theme.accentEnd() : 0xFFFFFF, sel ? 0.42f : (hov ? 0.16f : 0.05f), alpha);
				Text.drawCentered(g, opt, x + bw * 0.5f, y + 12f, 5.7f, Theme.withAlpha(Theme.textRgb(), alpha));
				ThemeHit h = new ThemeHit();
				h.type = 3;
				h.id = m * 10 + (i - 1);
				h.x = x;
				h.y = y;
				h.w = bw;
				h.h = 24f;
				themeHits.add(h);
			}
			y += 30f;
		}

		// accent color pickers
		int[] colors = {Theme.accentStart(), Theme.accentEnd()};
		String[] colorNames = {"Accent Start", "Accent End"};
		for (int i = 0; i < 2; i++) {
			Text.draw(g, colorNames[i], vx, y + 12f - 0.45f * 6.4f, 6.4f, Theme.withAlpha(Theme.textRgb(), alpha));
			boolean open = themeHueColor == i;
			float bx = vx + 82f;
			float bw = cardW - 86f;
			Draw.surface(g, bx, y, Math.min(120f, bw), 24f, 7f, colors[i], 0.9f, alpha);
			Draw.outline(g, bx, y, Math.min(120f, bw), 24f, 7f, open ? Theme.withAlpha(Theme.accentEnd(), 0.9f * alpha) : Theme.withAlpha(0xFFFFFF, 0.2f * alpha));
			Text.drawCentered(g, String.format(Locale.ROOT, "#%06X", colors[i]), bx + Math.min(120f, bw) * 0.5f, y + 12f, 6f, Theme.withAlpha(0xFFFFFF, alpha));
			ThemeHit h = new ThemeHit();
			h.type = 2;
			h.id = i;
			h.x = bx;
			h.y = y;
			h.w = Math.min(120f, bw);
			h.h = 24f;
			themeHits.add(h);
			y += 28f;
			if (open) {
				float[] hsv = rgbToHsv(colors[i]);
				float ws = 78f;
				themeWheelX = vx + 6f;
				themeWheelY = y;
				themeWheelSize = ws;
				SdfRenderer.wheel(g, themeWheelX, themeWheelY, ws, Theme.withAlpha(0xFFFFFFFF, alpha));
				Draw.ring(g, themeWheelX + ws * 0.5f, themeWheelY + ws * 0.5f, ws * 0.5f, 1f, Theme.withAlpha(0xFFFFFF, 0.28f * alpha));
				float ang = hsv[0] * (float) (Math.PI * 2.0);
				float rpx = ws * 0.5f * hsv[1];
				float mx = themeWheelX + ws * 0.5f + (float) Math.cos(ang) * rpx;
				float my = themeWheelY + ws * 0.5f + (float) Math.sin(ang) * rpx;
				Draw.ring(g, mx, my, 3.6f, 1.5f, Theme.withAlpha(0x000000, 0.85f * alpha));
				Draw.ring(g, mx, my, 3.6f, 0.8f, Theme.withAlpha(0xFFFFFF, alpha));
				themeValX = vx + 94f;
				themeValY = themeWheelY + 12f;
				themeValW = Math.max(60f, cardW - 100f);
				themeValH = 10f;
				int full = ColorSetting.hsvToRgb(hsv[0], hsv[1], 1f);
				Draw.fill(g, themeValX, themeValY, themeValW, themeValH, 5f, Theme.withAlpha(full, alpha));
				SdfRenderer.gradient(g, themeValX, themeValY, themeValW, themeValH, 5f, Theme.withAlpha(0x000000, alpha));
				float knobX = themeValX + (themeValW - 8f) * hsv[2];
				Draw.fill(g, knobX, themeValY - 2f, 8f, themeValH + 4f, 4f, Theme.withAlpha(0xFFFFFF, alpha));
				Text.draw(g, "RGB " + ((colors[i] >> 16) & 0xFF) + ", " + ((colors[i] >> 8) & 0xFF) + ", " + (colors[i] & 0xFF), themeValX, themeValY + 18f, 6f, Theme.withAlpha(Theme.textDimRgb(), alpha));
				Text.draw(g, "Preset switches to Custom", themeValX, themeValY + 28f, 5.6f, Theme.withAlpha(Theme.textDimRgb(), alpha));
				y += ws + 8f;
			}
		}
		// reset button
		boolean resetHov = mouseX >= vx && mouseX <= vx + 120f && mouseY >= y && mouseY <= y + 26f;
		Draw.surface(g, vx, y, 120f, 26f, 8f, Theme.DANGER, resetHov ? 0.5f : 0.25f, alpha);
		Text.drawCentered(g, "Reset to Defaults", vx + 60f, y + 13f, 6.2f, Theme.withAlpha(Theme.textRgb(), alpha));
		ThemeHit rh = new ThemeHit();
		rh.type = 5;
		rh.x = vx;
		rh.y = y;
		rh.w = 120f;
		rh.h = 26f;
		themeHits.add(rh);
		y += 34f;
		contentHeight = y - vy + 8f;
	}

	private static float[] rgbToHsv(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255f;
		float g = ((rgb >> 8) & 0xFF) / 255f;
		float b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h = 0f;
		if (d > 1e-6f) {
			if (max == r) {
				h = ((g - b) / d) % 6f;
			} else if (max == g) {
				h = (b - r) / d + 2f;
			} else {
				h = (r - g) / d + 4f;
			}
			h /= 6f;
			if (h < 0f) {
				h += 1f;
			}
		}
		float s = max <= 0f ? 0f : d / max;
		return new float[]{h, s, max};
	}

	// ================= input =================
	private ScreenHit hitTest(double mx, double my) {
		// sidebar tabs
		for (int i = 0; i < TABS.length; i++) {
			if (mx >= tabX[i] && mx <= tabX[i] + SIDEBAR_W - 16f && my >= tabY[i] && my <= tabY[i] + TAB_H) {
				return new ScreenHit(1, i, null, null);
			}
		}
		if (mx >= editX && mx <= editX + editW && my >= editY && my <= editY + editH) {
			return new ScreenHit(2, 0, null, null);
		}
		if (mx >= searchX && mx <= searchX + searchW && my >= searchY && my <= searchY + searchH) {
			return new ScreenHit(3, 0, null, null);
		}
		if (searchFocused && !query.isEmpty() && mx >= searchX + searchW - 16f && mx <= searchX + searchW - 2f && my >= searchY + 4f && my <= searchY + searchH - 4f) {
			return new ScreenHit(4, 0, null, null);
		}
		// theme hits (coords are scrolled)
		if (tab == Tab.THEMES) {
			double sy = my + scroll;
			for (ThemeHit h : themeHits) {
				if (mx >= h.x && mx <= h.x + h.w && sy >= h.y && sy <= h.y + h.h) {
					return new ScreenHit(20, h.type, null, null).withTheme(h);
				}
			}
			return null;
		}
		if (tab == Tab.WAYPOINTS) {
			double sy = my + scroll;
			for (WpHit h : wpHits) {
				if (mx >= h.x && mx <= h.x + h.w && sy >= h.y && sy <= h.y + h.h) {
					return new ScreenHit(30, h.type, null, null).withWp(h);
				}
			}
			return null;
		}
		// row hits (settings)
		double sy = my + scroll;
		for (RowHit r : rows) {
			if (mx >= r.x - 4f && mx <= r.x + r.w + 4f && sy >= r.y && sy <= r.y + r.h) {
				return new ScreenHit(11, r.type, r, null);
			}
		}
		// cards
		for (CardHit c : cards) {
			if (mx >= c.x && mx <= c.x + c.w && sy >= c.y && sy <= c.y + c.h) {
				return new ScreenHit(10, 0, null, c);
			}
		}
		return null;
	}

	private static final class ScreenHit {
		final int kind;
		final int sub;
		final RowHit row;
		final CardHit card;
		ThemeHit theme;
		WpHit wp;

		ScreenHit(int kind, int sub, RowHit row, CardHit card) {
			this.kind = kind;
			this.sub = sub;
			this.row = row;
			this.card = card;
		}

		ScreenHit withTheme(ThemeHit t) {
			this.theme = t;
			return this;
		}

		ScreenHit withWp(WpHit w) {
			this.wp = w;
			return this;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		ScreenHit hit = hitTest(mx, my);
		if (hit == null) {
			searchFocused = false;
			focusedString = null;
			wpNameFocused = false;
			// start swipe scroll when inside content
			if (mx >= contentX && my >= contentY) {
				swipeDrag = true;
				swipeLastY = (float) my;
			}
			return super.mouseClicked(event, doubleClick);
		}
		switch (hit.kind) {
			case 30 -> {
				WpHit wh = hit.wp;
				searchFocused = false;
				focusedString = null;
				wpNameFocused = (wh.type == 1);
				crolclient.client.modules.impl.world.WaypointsModule mod = crolclient.client.modules.impl.world.WaypointsModule.instance();
				switch (wh.type) {
					case 2 -> {
						wpColorIdx = (wpColorIdx + 1) % crolclient.client.modules.impl.world.WaypointsModule.PALETTE.length;
						SoundManager.click();
					}
					case 3 -> {
						int rgb = crolclient.client.modules.impl.world.WaypointsModule.PALETTE[Math.floorMod(wpColorIdx, crolclient.client.modules.impl.world.WaypointsModule.PALETTE.length)];
						crolclient.client.modules.impl.world.WaypointsModule.addAtPlayer(wpName, rgb);
						wpName = "";
						SoundManager.configSave();
					}
					case 4 -> { if (mod != null) { mod.toggle(); SoundManager.click(); } }
					case 5 -> { if (mod != null) { mod.deathWaypoint.set(!mod.deathWaypoint.get()); SoundManager.click(); } }
					case 6 -> { if (mod != null) { mod.showDistance.set(!mod.showDistance.get()); SoundManager.click(); } }
					case 7 -> { crolclient.client.modules.impl.world.WaypointsModule.clearWaypoints(); SoundManager.click(); }
					case 8 -> { crolclient.client.modules.impl.world.WaypointsModule.toggleVisible(wh.index); SoundManager.click(); }
					case 9 -> { crolclient.client.modules.impl.world.WaypointsModule.removeWaypoint(wh.index); SoundManager.click(); }
					default -> {}
				}
				return true;
			}
			case 1 -> {
				tab = TABS[hit.sub];
				scroll = 0f;
				scrollTarget = 0f;
				searchFocused = false;
				focusedString = null;
				SoundManager.switchRight();
				return true;
			}
			case 2 -> {
				SoundManager.settingsOpen();
				if (minecraft != null) {
					minecraft.setScreen(new HudEditorScreen(this));
				}
				return true;
			}
			case 3 -> {
				searchFocused = true;
				focusedString = null;
				SoundManager.click();
				return true;
			}
			case 4 -> {
				query = "";
				return true;
			}
			case 10 -> {
				searchFocused = false;
				focusedString = null;
				CardHit c = hit.card;
				if (c == null) {
					return true;
				}
				double sy = my + scroll;
				boolean onBind = mx >= c.x + c.w - 88f && mx <= c.x + c.w - 42f && sy >= c.y + 6f && sy <= c.y + 28f;
				if (button == 1) {
					// RMB opens/closes module settings without toggling the module.
					c.module.setExpanded(!c.module.expanded);
					SoundManager.click();
				} else if (onBind) {
					listenModule = c.module;
					listenSetting = null;
					listenEntry = null;
					listenModule.bind.setMode(listenModule.bind.mode());
					SoundManager.click();
				} else {
					// LMB / tap anywhere on the card toggles the module on/off.
					c.module.toggle();
					if (c.module.enabled) {
						SoundManager.enable();
					} else {
						SoundManager.disable();
					}
				}
				return true;
			}
			case 11 -> {
				handleRowClick(hit.row, mx, my + scroll, button);
				return true;
			}
			case 20 -> {
				handleThemeClick(hit.theme, mx, my + scroll);
				return true;
			}
			default -> {
				return true;
			}
		}
	}

	private void handleRowClick(RowHit r, double mx, double my, int button) {
		if (r == null) {
			return;
		}
		Setting<?> s = r.setting;
		switch (r.type) {
			case 1 -> {
				if (s instanceof BooleanSetting bs) {
					bs.toggle();
					SoundManager.click();
				}
			}
			case 2 -> {
				if (s instanceof NumberSetting ns) {
					dragSlider = ns;
					dragTrackX = r.bx;
					dragTrackW = r.bw;
					updateSlider(mx);
				}
			}
			case 3 -> {
				if (s instanceof ModeSetting ms) {
					boolean left = mx < r.bx + r.bw * 0.4f;
					if (left) {
						ms.prev();
						SoundManager.switchLeft();
					} else {
						ms.next();
						SoundManager.switchRight();
					}
				}
			}
			case 4 -> {
				if (s instanceof ColorSetting cs) {
					if (cs.open) {
						cs.open = false;
						dragColor = null;
					} else {
						for (RowHit other : rows) {
							if (other.setting instanceof ColorSetting oc) {
								oc.open = false;
							}
						}
						cs.open = true;
						SoundManager.settingsOpen();
					}
				}
			}
			case 5 -> {
				if (s instanceof StringSetting ss) {
					focusedString = ss;
					searchFocused = false;
					SoundManager.click();
				}
			}
			case 6 -> {
				if (s instanceof BindSetting bs) {
					listenSetting = bs;
					listenModule = null;
					listenEntry = null;
					SoundManager.click();
				}
			}
			case 7 -> {
				if (s instanceof StringSetting str) {
					if (mx >= r.bx && mx <= r.bx + r.bw) {
						if (moduleOfCommand() != null) {
							moduleOfCommand().addCommand(str.get());
							SoundManager.configSave();
						}
					} else {
						focusedString = str;
						SoundManager.click();
					}
				}
			}
			case 8 -> {
				CommandBindModule cm = CommandBindModule.instance();
				if (cm == null || r.entry == null) {
					return;
				}
				if (mx >= r.x + 4f && mx <= r.x + 22f) {
					cm.removeCommand(cm.entries.indexOf(r.entry));
					SoundManager.switchLeft();
				} else if (mx >= r.subs[0] && mx <= r.subs[0] + r.subs[1]) {
					listenEntry = r.entry;
					listenModule = null;
					listenSetting = null;
					SoundManager.click();
				} else if (mx >= r.subs[2] && mx <= r.subs[2] + r.subs[3]) {
					r.entry.touch = !r.entry.touch;
					r.entry.bind.snapAnims();
					ConfigManager.markDirty();
					SoundManager.click();
				}
			}
			case 9 -> {
				MediaModule mm = MediaModule.instance();
				if (mm == null) {
					return;
				}
				int idx = (int) Math.floor((mx - r.x) / ((r.w + 4f) / 4f));
				switch (idx) {
					case 0 -> mm.refreshLocal();
					case 1 -> mm.togglePlay();
					case 2 -> mm.prevTrack();
					case 3 -> mm.nextTrack();
					default -> {
					}
				}
			}
			case 10 -> {
				MediaModule mm = MediaModule.instance();
				if (mm == null) {
					return;
				}
				int idx = (int) Math.floor((mx - r.x) / ((r.w + 4f) / 4f));
				switch (idx) {
					case 0 -> mm.minusOne();
					case 1 -> mm.plusOne();
					case 2 -> mm.restartTrack();
					case 3 -> mm.applySpotify();
					default -> {
					}
				}
			}
			case 11 -> {
				if (s instanceof MultiSetting ms) {
					float bx = r.x + 70f;
					for (int i = 0; i < ms.options.size(); i++) {
						float w = Text.width(ms.options.get(i), 5.6f) + 12f;
						if (mx >= bx && mx <= bx + w) {
							ms.toggle(i);
							SoundManager.click();
							return;
						}
						bx += w + 4f;
					}
				}
			}
			default -> {
			}
		}
	}

	private CommandBindModule moduleOfCommand() {
		CommandBindModule cm = CommandBindModule.instance();
		return cm;
	}

	private void updateSlider(double mx) {
		if (dragSlider == null) {
			return;
		}
		float f = Easing.clamp01((float) ((mx - dragTrackX) / Math.max(1f, dragTrackW)));
		dragSlider.set(dragSlider.min + (dragSlider.max - dragSlider.min) * f);
	}

	private void handleThemeClick(ThemeHit h, double mx, double my) {
		if (h == null) {
			return;
		}
		switch (h.type) {
			case 0 -> {
				Theme.applyPreset(Theme.Preset.values()[h.id]);
				ConfigManager.markDirty();
				SoundManager.switchRight();
			}
			case 2 -> {
				if (themeHueColor == h.id) {
					themeHueColor = -1;
				} else {
					themeHueColor = h.id;
					SoundManager.click();
				}
			}
			case 3 -> {
				int m = h.id / 10;
				int idx = h.id % 10;
				if (m == 0) {
					Theme.glassStyle = Theme.GlassStyle.values()[idx];
				} else if (m == 1) {
					Theme.quality = Theme.Quality.values()[idx];
				} else {
					Theme.fontFamily = Theme.FontFamily.values()[idx];
				}
				ConfigManager.markDirty();
				SoundManager.click();
			}
			case 4 -> {
				if (h.id == 0) {
					Theme.pillRadius = !Theme.pillRadius;
				} else {
					Theme.soundsEnabled = !Theme.soundsEnabled;
				}
				ConfigManager.markDirty();
				SoundManager.click();
			}
			case 5 -> {
				ConfigManager.resetAll();
				SoundManager.configLoad();
			}
			default -> {
			}
		}
	}

	private void updateThemeSlider(double mx) {
		float f = Easing.clamp01((float) ((mx - themeTrackX) / Math.max(1f, themeTrackW)));
		switch (themeDragSlider) {
			case 0 -> {
				Theme.pillRadius = false;
				Theme.cornerRadius = Math.round(4f + 18f * f);
			}
			case 1 -> Theme.glassOpacity = 0.08f + 0.57f * f;
			case 2 -> Theme.blurStrength = f;
			case 3 -> Theme.fresnel = f;
			case 4 -> Theme.shadowGlow = f;
			case 5 -> Theme.uiScale = 0.75f + 0.6f * f;
			case 6 -> Theme.animSpeed = 0.5f + 1.5f * f;
			case 7 -> Theme.soundVolume = f;
			default -> {
			}
		}
		ConfigManager.markDirty();
	}

	private void updateThemeColor(double mx, double my) {
		if (themeHueColor < 0) {
			return;
		}
		int current = themeHueColor == 0 ? Theme.accentStart() : Theme.accentEnd();
		float[] hsv = rgbToHsv(current);
		if (draggingThemeWheel) {
			float cx = themeWheelX + themeWheelSize * 0.5f;
			float cy = themeWheelY + themeWheelSize * 0.5f;
			float dx = (float) mx - cx;
			float dy = (float) my - cy;
			float ang = (float) (Math.atan2(dy, dx) / (Math.PI * 2.0));
			if (ang < 0f) {
				ang += 1f;
			}
			float sat = Easing.clamp01((float) Math.hypot(dx, dy) / (themeWheelSize * 0.5f));
			hsv[0] = ang;
			hsv[1] = sat;
		} else {
			hsv[2] = Easing.clamp01((float) ((mx - themeValX) / Math.max(1f, themeValW)));
		}
		int rgb = ColorSetting.hsvToRgb(hsv[0], hsv[1], hsv[2]);
		if (themeHueColor == 0) {
			Theme.setCustomAccent(rgb, Theme.accentEnd());
		} else {
			Theme.setCustomAccent(Theme.accentStart(), rgb);
		}
		ConfigManager.markDirty();
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		double mx = event.x();
		double my = event.y();
		if (dragSlider != null) {
			updateSlider(mx);
			return true;
		}
		if (dragColor != null) {
			double sy = my + scroll;
			if (dragColorPart == 0) {
				float cx = colorWheelX + colorWheelSize * 0.5f;
				float cy = colorWheelY + colorWheelSize * 0.5f;
				float dx = (float) mx - cx;
				float dy = (float) sy - cy;
				float ang = (float) (Math.atan2(dy, dx) / (Math.PI * 2.0));
				if (ang < 0f) {
					ang += 1f;
				}
				float sat = Easing.clamp01((float) Math.hypot(dx, dy) / (colorWheelSize * 0.5f));
				dragColor.setHsb(ang, sat, dragColor.val());
			} else {
				float val = Easing.clamp01((float) ((mx - colorValueX) / Math.max(1f, colorValueW)));
				dragColor.setHsb(dragColor.hue(), dragColor.sat(), val);
			}
			return true;
		}
		if (themeDragSlider >= 0) {
			updateThemeSlider(mx);
			return true;
		}
		if (themeHueColor >= 0 && (draggingThemeWheel || my + scroll >= themeValY - 6f)) {
			updateThemeColor(mx, my + scroll);
			return true;
		}
		if (swipeDrag) {
			float dy = (float) my - swipeLastY;
			swipeLastY = (float) my;
			scrollTarget = Easing.clamp(scrollTarget - dy * 1.15f, 0f, Math.max(0f, contentHeight - (bottom - contentY - searchH - 14f)));
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragSlider != null || dragColor != null || themeDragSlider >= 0 || draggingThemeWheel || swipeDrag) {
			if (themeDragSlider >= 0 || themeHueColor >= 0 || dragColor != null) {
				SoundManager.click();
			}
			dragSlider = null;
			dragColor = null;
			themeDragSlider = -1;
			draggingThemeWheel = false;
			swipeDrag = false;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		float viewH = bottom - contentY - searchH - 14f;
		scrollTarget = Easing.clamp(scrollTarget - (float) scrollY * 26f, 0f, Math.max(0f, contentHeight - viewH));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (listenModule != null || listenSetting != null || listenEntry != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				listenModule = null;
				listenSetting = null;
				listenEntry = null;
				return true;
			}
			if (listenModule != null) {
				listenModule.bind.setKeyboard(key);
				listenModule = null;
				ConfigManager.markDirty();
				SoundManager.click();
				return true;
			}
			if (listenSetting != null) {
				listenSetting.bind().setKeyboard(key);
				listenSetting = null;
				ConfigManager.markDirty();
				SoundManager.click();
				return true;
			}
			if (listenEntry != null) {
				listenEntry.bind.setKeyboard(key);
				listenEntry = null;
				ConfigManager.markDirty();
				SoundManager.click();
				return true;
			}
		}
		if (key == GLFW.GLFW_KEY_ESCAPE) {
			onClose();
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE) {
			if (wpNameFocused && !wpName.isEmpty()) {
				wpName = wpName.substring(0, wpName.length() - 1);
				return true;
			}
			if (searchFocused && !query.isEmpty()) {
				query = query.substring(0, query.length() - 1);
				scrollTarget = 0f;
				return true;
			}
			if (focusedString != null) {
				String v = focusedString.get();
				if (!v.isEmpty()) {
					focusedString.set(v.substring(0, v.length() - 1));
				}
				return true;
			}
		}
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
			if (wpNameFocused) {
				int rgb = crolclient.client.modules.impl.world.WaypointsModule.PALETTE[Math.floorMod(wpColorIdx, crolclient.client.modules.impl.world.WaypointsModule.PALETTE.length)];
				crolclient.client.modules.impl.world.WaypointsModule.addAtPlayer(wpName, rgb);
				wpName = "";
				wpNameFocused = false;
				SoundManager.configSave();
				return true;
			}
			if (focusedString != null) {
				if (focusedString == moduleOfCommand().newCommand) {
					moduleOfCommand().addCommand(focusedString.get());
					SoundManager.configSave();
				}
				focusedString = null;
				return true;
			}
			searchFocused = false;
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		int cp = event.codepoint();
		if (cp < 32 || cp == 127) {
			return false;
		}
		String ch = new String(Character.toChars(cp));
		if (wpNameFocused) {
			if (wpName.length() < 24) {
				wpName += ch;
			}
			return true;
		}
		if (searchFocused) {
			if (query.length() < 32) {
				query += ch;
				scrollTarget = 0f;
			}
			return true;
		}
		if (focusedString != null) {
			focusedString.set(focusedString.get() + ch);
			return true;
		}
		return super.charTyped(event);
	}
}
