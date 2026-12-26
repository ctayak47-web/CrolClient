package crolclient.client.gui;

import crolclient.client.config.ConfigManager;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.BooleanSetting;
import crolclient.client.module.setting.ColorSetting;
import crolclient.client.module.setting.ModeSetting;
import crolclient.client.module.setting.NumberSetting;
import crolclient.client.module.setting.Setting;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfFonts;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleConsumer;

public class ClickGuiScreen extends Screen {

    private static final String[] CATS = {"HUD", "RENDER", "WORLD", "COSMETICS", "UTILITY", "MEDIA"};
    private static final String THEMES = "THEMES";
    private static final float OPEN_MS = 170f, CLOSE_MS = 110f, MORPH_MS = 180f;

    // Состояние, которое переживает закрытие экрана
    private static String tab = "HUD";
    private static Module selected;
    private static boolean liveRight = true;
    private static boolean compactRight = true;
    private static final Map<String, Float> scroll = new HashMap<>();

    private final Screen parent;
    private final Collection<? extends Module> modules;
    private final Runnable openWaypoints;
    private final Runnable saveConfig;

    private final List<Hit> hits = new ArrayList<>();
    private final List<Area> areas = new ArrayList<>();
    private final Map<String, Float> anims = new HashMap<>();

    private String query = "";
    private boolean searchFocused;
    private boolean inspector;
    private boolean live;
    private boolean closing;
    private Module binding;

    private long lastNanos;
    private float openT;
    private float morphT;
    private float dt;
    private float alpha = 1f;
    private int mx, my;
    private boolean hoverBlocked;
    private float clipX0, clipY0, clipX1, clipY1;

    private Hit press, dragging;
    private Area pressArea;
    private double pressX, pressY;
    private long pressTime;
    private boolean scrolled, horizontalDrag;

    public ClickGuiScreen() {
        this((Screen) null);
    }

    public ClickGuiScreen(Screen parent) {
        this(parent, ModuleManager.all(), null, ConfigManager::saveAsync);
    }

    public ClickGuiScreen(Collection<? extends Module> modules) {
        this(null, modules, null, null);
    }

    public ClickGuiScreen(Collection<? extends Module> modules, Runnable openWaypoints, Runnable saveConfig) {
        this(null, modules, openWaypoints, saveConfig);
    }

    private ClickGuiScreen(Screen parent, Collection<? extends Module> modules, Runnable openWaypoints, Runnable saveConfig) {
        super(Component.literal("CrolClient"));
        this.parent = parent;
        this.modules = modules;
        this.openWaypoints = openWaypoints;
        this.saveConfig = saveConfig;
    }

    private static final class Hit {
        float x, y, w, h;
        Runnable action, alt;
        DoubleConsumer drag;

        boolean has(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private record Area(String key, float x, float y, float w, float h, float max) {
        boolean has(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    // ───────────────────────── Кадр ─────────────────────────

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Ванильный blur/dim отключён: мир должен читаться сквозь стекло
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        float ms = lastNanos == 0 ? 16f : Math.min(100f, (now - lastNanos) / 1_000_000f);
        lastNanos = now;
        dt = ms / 1000f;

        openT = clamp(openT + (closing ? -ms / CLOSE_MS : ms / OPEN_MS), 0f, 1f);
        if (closing && openT <= 0f) {
            if (saveConfig != null) saveConfig.run();
            if (parent != null && this.minecraft != null) this.minecraft.setScreen(parent);
            else super.onClose();
            return;
        }
        morphT = clamp(morphT + (live ? ms : -ms) / MORPH_MS, 0f, 1f);

        alpha = ease(openT);
        mx = mouseX;
        my = mouseY;
        hits.clear();
        areas.clear();
        hoverBlocked = inspector;
        resetClip();

        float dim = 0.18f * (1f - morphT);
        if (dim > 0.005f) {
            SdfRenderer.rect(g, 0, 0, width, height, 0, col(0x000000, dim));
        }

        float slide = (1f - alpha) * 10f;
        if (live) {
            drawLive(g);
            return;
        }

        switch (ThemeManager.guiLayout()) {
            case MODERN -> drawModern(g, slide);
            case COLUMNS -> drawColumns(g, slide);
            case SIDEBAR -> drawSidebar(g, slide);
            case COMPACT -> drawCompact(g, slide);
        }

        if (inspector && selected != null) drawInspector(g, slide);
    }

    // ───────────────────────── MODERN ─────────────────────────

    private void drawModern(GuiGraphics g, float slide) {
        float w = Math.min(width - 16, 520), h = Math.min(height - 16, 330);
        float x = (width - w) / 2f, y = (height - h) / 2f + slide;
        panel(g, x, y, w, h, radius(18), 1f);

        bold(g, "CrolClient", x + 14, y + 11, 12, textMain());
        float liveW = 46;
        button(g, x + w - liveW - 8, y + 6, liveW, 22, "Live", true, this::enterLive);
        float searchW = Math.min(180, w - 160);
        searchField(g, x + w - liveW - 14 - searchW, y + 6, searchW, 22);

        // капсульный док
        float dockY = y + 34, dockW = w - 16;
        panel(g, x + 8, dockY, dockW, 24, 12, 0.7f);
        String[] tabs = allTabs();
        float tw = (dockW - 4) / tabs.length;
        for (int i = 0; i < tabs.length; i++) {
            tabPill(g, tabs[i], x + 10 + i * tw, dockY + 2, tw, 20);
        }

        float cy = dockY + 30, ch = y + h - 8 - cy;
        if (tab.equals(THEMES)) {
            drawThemes(g, x + 8, cy, w - 16, ch);
        } else {
            grid(g, "modern:" + tab, visible(tab), x + 8, cy, w - 16, ch, 2, 42, 0);
        }
    }

    // ───────────────────────── COLUMNS ─────────────────────────

    private void drawColumns(GuiGraphics g, float slide) {
        float barW = Math.min(width - 12, 520), barX = (width - barW) / 2f, barY = 5 + slide;
        panel(g, barX, barY, barW, 24, 12, 0.85f);
        float bw = Math.min(58, (barW - 100) / 4f);
        float bx = barX + barW - 3 - bw * 4;
        searchField(g, barX + 3, barY + 2, bx - barX - 6, 20);
        button(g, bx, barY + 2, bw - 2, 20, "Themes", tab.equals(THEMES),
                () -> tab = tab.equals(THEMES) ? CATS[0] : THEMES);
        button(g, bx + bw, barY + 2, bw - 2, 20, "Waypoints", false, this::waypoints);
        button(g, bx + bw * 2, barY + 2, bw - 2, 20, "Peek", false, this::enterLive);
        button(g, bx + bw * 3, barY + 2, bw - 2, 20, "Close", false, this::startClose);

        float top = barY + 30, maxH = height - top - 6 + slide;
        if (tab.equals(THEMES)) {
            float tw = Math.min(width - 16, 360), th = Math.min(maxH, 190);
            float tx = (width - tw) / 2f;
            panel(g, tx, top, tw, th, radius(16), 1f);
            drawThemes(g, tx + 6, top + 6, tw - 12, th - 12);
            return;
        }

        float gap = 6;
        float colW = Math.max(82, Math.min(118, (width - gap * (CATS.length + 1)) / CATS.length));
        float total = CATS.length * colW + (CATS.length - 1) * gap;
        float startX = (width - total) / 2f;
        if (total > width - 8) {
            // узкий экран: колонки листаются свайпом вбок или колесом над шапкой
            float max = total - (width - 12);
            startX = 6 - scrollValue("colsX", max);
            areas.add(new Area("colsX", 0, top, width, maxH, max));
        }

        for (int i = 0; i < CATS.length; i++) {
            float x = startX + i * (colW + gap);
            if (x + colW < 0 || x > width) continue;
            List<Module> list = visible(CATS[i]);
            float h = Math.min(maxH, 26 + Math.max(1, list.size()) * 31 + 4);
            panel(g, x, top, colW, h, radius(14), 0.95f);
            boldCentered(g, CATS[i], x + colW / 2f, top + 8, 9, textMain());
            SdfRenderer.rect(g, x + colW / 2f - 12, top + 21, 24, 2, 1,
                    col(ThemeManager.accentStartRgb(), 0.9f));
            grid(g, "col:" + CATS[i], list, x + 4, top + 26, colW - 8, h - 30, 1, 28, 1);
        }
    }

    // ───────────────────────── SIDEBAR ─────────────────────────

    private void drawSidebar(GuiGraphics g, float slide) {
        float w = Math.min(width - 12, 560), h = Math.min(height - 12, 340);
        float x = (width - w) / 2f, y = (height - h) / 2f + slide;
        float sw = w < 420 ? 82 : 104;

        panel(g, x, y, sw, h, radius(18), 1f);
        SdfRenderer.rect(g, x + 2, y + 2, sw - 4, h - 4, radius(16), col(0xFFFFFF, 0.05f)); // матовость
        bold(g, "Crol", x + 10, y + 10, 12, textMain());

        String[] tabs = allTabs();
        float navY = y + 28, navH = h - 32;
        float itemH = Math.max(24, Math.min(32, navH / tabs.length));
        float off = beginScroll(g, "side:nav", x, navY, sw, navH, tabs.length * itemH);
        for (int i = 0; i < tabs.length; i++) {
            String t = tabs[i];
            float iy = navY + i * itemH - off;
            boolean on = t.equals(tab);
            if (on) {
                CrolDraw.glow(g, x + 5, iy + 1, sw - 10, itemH - 3, 9,
                        ThemeManager.accentStartRgb(), 0.3f * alpha);
                panel(g, x + 5, iy + 1, sw - 10, itemH - 3, 9, 0.8f);
            }
            float badge = 16;
            SdfRenderer.rect(g, x + 9, iy + (itemH - badge) / 2f, badge, badge, 5,
                    col(on ? ThemeManager.accentStartRgb() : 0xFFFFFF, on ? 0.85f : 0.1f));
            navIcon(g, t, x + 9 + badge / 2f, iy + itemH / 2f, 10, textMain());
            float size = sw < 100 ? 7 : 8;
            text(g, fit(t, sw - 34, size), x + 29, iy + (itemH - size) / 2f, size,
                    on ? textMain() : textDim());
            hit(x, iy, sw, itemH, () -> selectTab(t), null);
        }
        endScroll(g);

        float cx = x + sw + 6, cw = w - sw - 6;
        panel(g, cx, y, cw, h, radius(18), 0.75f);
        searchField(g, cx + 8, y + 7, cw - 70, 22);
        button(g, cx + cw - 54, y + 7, 46, 22, "Live", true, this::enterLive);

        float stripH = 30;
        float gy = y + 35, gh = h - 35 - stripH - 6;
        if (tab.equals(THEMES)) {
            drawThemes(g, cx + 8, gy, cw - 16, gh);
        } else {
            int columns = cw >= 270 ? 3 : 2;
            grid(g, "side:" + tab, visible(tab), cx + 8, gy, cw - 16, gh, columns, 46, 2);
        }

        // превью активных модулей
        float sy = y + h - stripH - 3;
        panel(g, cx + 6, sy, cw - 12, stripH, 10, 0.65f);
        List<Module> on = new ArrayList<>();
        for (Module m : modules) if (m.enabled) on.add(m);
        float total = 0;
        for (Module m : on) total += textWidth(String.valueOf(m.name), 8) + 16;
        float max = Math.max(0, total - (cw - 24));
        float off2 = scrollValue("side:strip", max);
        areas.add(new Area("side:strip", cx + 6, sy, cw - 12, stripH, max));
        pushClip(g, cx + 10, sy, cx + cw - 10, sy + stripH);
        float chipX = cx + 12 - off2;
        if (on.isEmpty()) text(g, "No active modules", chipX, sy + 11, 8, textDim());
        for (Module m : on) {
            String name = String.valueOf(m.name);
            float chipW = textWidth(name, 8) + 12;
            SdfRenderer.rect(g, chipX, sy + 6, chipW, 18, 9, col(ThemeManager.accentStartRgb(), 0.22f));
            text(g, name, chipX + 6, sy + 11, 8, textMain());
            hit(chipX, sy + 3, chipW, 24, () -> inspect(m), null);
            chipX += chipW + 4;
        }
        popClip(g);
    }

    /** Значок вкладки по центру (cx, cy): lucide, а чего в нём нет — из icons.json. */
    private void navIcon(GuiGraphics g, String tabName, float cx, float cy, float size, int color) {
        String lucide = switch (tabName) {
            case "HUD" -> "\uE002";       // сетка
            case "RENDER" -> "\uE0BA";    // глаз
            case "COSMETICS" -> "\uE001"; // силуэт
            default -> null;
        };
        if (lucide != null) {
            MsdfText.icon(g, lucide, cx - size / 2f, cy - size * 0.4f, size, color);
            return;
        }
        String glyph = switch (tabName) {
            case "WORLD" -> "y";   // глобус
            case "UTILITY" -> "R"; // ползунки
            case "MEDIA" -> "e";   // звуковая волна
            default -> "J";        // кисть (THEMES)
        };
        // центр глифа: x = 0.5em, y = baseline - 0.4375em
        float s = size * 0.95f;
        MsdfText.drawWith(g, MsdfFonts.DELTA_ICONS, glyph, cx - s * 0.5f,
                cy - (MsdfFonts.DELTA_ICONS.baseline - 0.4375f) * s, s, color);
    }

    // ───────────────────────── COMPACT ─────────────────────────

    private void drawCompact(GuiGraphics g, float slide) {
        float w = Math.min(316, width - 8), h = height - 8;
        float x = compactRight ? width - w - 4 + slide * 2 : 4 - slide * 2;
        float y = 4;
        panel(g, x, y, w, h, radius(18), 1f);

        bold(g, "CrolClient", x + 12, y + 11, 11, textMain());
        button(g, x + w - 52, y + 6, 44, 22, "Live", true, this::enterLive);
        button(g, x + w - 82, y + 6, 26, 22, compactRight ? "<" : ">", false,
                () -> compactRight = !compactRight);
        searchField(g, x + 8, y + 32, w - 16, 22);

        String[] tabs = allTabs();
        for (int i = 0; i < tabs.length; i++) {
            int row = i / 4, column = i % 4;
            float tw = (w - 16) / 4f;
            float tx = x + 8 + column * tw, ty = y + 58 + row * 22;
            String t = tabs[i];
            boolean on = t.equals(tab);
            textCentered(g, fit(t, tw - 4, 8), tx + tw / 2f, ty + 6, 8, on ? textMain() : textDim());
            if (on) {
                CrolDraw.glow(g, tx + 8, ty + 18, tw - 16, 2, 1, ThemeManager.accentStartRgb(), 0.5f * alpha);
                SdfRenderer.rect(g, tx + 8, ty + 18, tw - 16, 2, 1, col(ThemeManager.accentStartRgb(), 1f));
            }
            hit(tx, ty, tw, 22, () -> selectTab(t), null);
        }

        float cy = y + 106, ch = y + h - 6 - cy;
        if (tab.equals(THEMES)) {
            drawThemes(g, x + 8, cy, w - 16, ch);
        } else {
            grid(g, "compact:" + tab, visible(tab), x + 8, cy, w - 16, ch, 1, 30, 3);
        }
    }

    // ───────────────────────── Карточки модулей ─────────────────────────

    /** style: 0 = карточка, 1 = колонка, 2 = плитка, 3 = строка */
    private void grid(GuiGraphics g, String key, List<Module> list, float x, float y, float w, float h,
                      int columns, float itemH, int style) {
        float gap = style == 3 ? 3 : 4;
        int rows = (list.size() + columns - 1) / columns;
        float off = beginScroll(g, key, x, y, w, h, rows * (itemH + gap));
        float itemW = (w - gap * (columns - 1)) / columns;
        if (list.isEmpty()) textCentered(g, "Nothing found", x + w / 2f, y + 12, 8, textDim());
        for (int i = 0; i < list.size(); i++) {
            float ix = x + (i % columns) * (itemW + gap);
            float iy = y + (i / columns) * (itemH + gap) - off;
            if (iy + itemH < y || iy > y + h) continue;
            moduleItem(g, key, list.get(i), ix, iy, itemW, itemH, style);
        }
        endScroll(g);
    }

    private void moduleItem(GuiGraphics g, String key, Module m, float x, float y, float w, float h, int style) {
        String name = String.valueOf(m.name);
        float hov = anim(key + name + ":h", hover(x, y, w, h) ? 1f : 0f);
        float on = anim(key + name + ":on", m.enabled ? 1f : 0f);
        int accent = ThemeManager.accentStartRgb();
        float r = radius(style == 3 ? 8 : 12);

        if (on > 0.02f && style != 3) {
            CrolDraw.glow(g, x, y, w, h, r, accent, 0.28f * on * alpha);
        }
        panel(g, x, y, w, h, r, 0.7f + 0.2f * hov);
        if (on > 0.02f) {
            SdfRenderer.rect(g, x + 1, y + 1, w - 2, h - 2, r, col(accent, 0.13f * on));
        }

        float gearW = 22;
        int nameColor = CrolDraw.lerpColor(textDim(), textMain(), Math.max(on, hov));
        switch (style) {
            case 0 -> {
                bold(g, fit(name, w - 66, 9), x + 9, y + 9, 9, nameColor);
                text(g, fit(String.valueOf(m.description), w - 66, 7), x + 9, y + 25, 7, textDim());
                CrolDraw.toggle(g, x + w - 56, y + h / 2f - 7, 26, 14, on, alpha);
                gear(g, x + w - gearW - 3, y + (h - gearW) / 2f, gearW);
            }
            case 1 -> {
                text(g, fit(name, w - gearW - 8, 8), x + 6, y + (h - 8) / 2f, 8, nameColor);
                gear(g, x + w - gearW - 1, y + (h - gearW) / 2f, gearW);
            }
            case 2 -> {
                SdfRenderer.rect(g, x + 8, y + 9, 6, 6, 3,
                        CrolDraw.lerpColor(col(0xFFFFFF, 0.2f), col(accent, 1f), on));
                gear(g, x + w - gearW - 2, y + 2, gearW);
                bold(g, fit(name, w - 14, 8), x + 8, y + h - 16, 8, nameColor);
            }
            default -> {
                if (on > 0.02f) {
                    CrolDraw.glow(g, x + 3, y + 6, 2, h - 12, 1, accent, 0.7f * on * alpha);
                }
                SdfRenderer.rect(g, x + 3, y + 6, 2, h - 12, 1,
                        CrolDraw.lerpColor(col(0xFFFFFF, 0.14f), col(accent, 1f), on));
                text(g, fit(name, w - 44, 9), x + 12, y + (h - 9) / 2f, 9, nameColor);
                gear(g, x + w - gearW - 3, y + (h - gearW) / 2f, gearW);
            }
        }

        Runnable open = () -> inspect(m);
        hit(x, y, w, h, () -> {
            selected = m;
            m.toggle();
        }, open);
        float gx = style == 2 ? x + w - 28 : x + w - 30;
        float gh = style == 2 ? 28 : h;
        hit(gx, y, x + w - gx, gh, open, open);
    }

    private void gear(GuiGraphics g, float x, float y, float size) {
        float cx = x + size / 2f, cy = y + size / 2f;
        int color = col(ThemeManager.textSecondary(), 0.9f);
        for (int i = -1; i <= 1; i++) {
            SdfRenderer.rect(g, cx - 5, cy + i * 4 - 0.5f, 10, 1, 0.5f, color);
            SdfRenderer.rect(g, cx + i * 3 - 1.5f, cy + i * 4 - 1.5f, 3, 3, 1.5f, color);
        }
    }

    // ───────────────────────── Темы ─────────────────────────

    private void drawThemes(GuiGraphics g, float x, float y, float w, float h) {
        ThemeManager.GuiLayout[] layouts = ThemeManager.GuiLayout.values();
        ThemeManager.Preset[] presets = ThemeManager.Preset.values();
        ThemeManager.GlassStyle[] styles = ThemeManager.GlassStyle.values();
        int columns = w >= 300 ? 4 : 2;
        int pCols = w >= 300 ? 3 : 2;
        int lRows = (layouts.length + columns - 1) / columns;
        int pRows = (presets.length + pCols - 1) / pCols;
        int sRows = (styles.length + columns - 1) / columns;
        float content = 18 + lRows * 38 + 20 + pRows * 30 + 20 + sRows * 30 + 66;
        float off = beginScroll(g, "themes", x, y, w, h, content);
        float top = y - off;

        bold(g, "Layout", x + 2, top + 4, 9, textMain());
        float bw = (w - (columns - 1) * 4) / columns;
        for (int i = 0; i < layouts.length; i++) {
            ThemeManager.GuiLayout layout = layouts[i];
            float bx = x + (i % columns) * (bw + 4);
            float by = top + 18 + (i / columns) * 38;
            button(g, bx, by, bw, 34, layout.title, ThemeManager.guiLayout() == layout, () -> {
                ThemeManager.setGuiLayout(layout);
                query = "";
            });
        }

        float py = top + 24 + lRows * 38;
        bold(g, "Preset", x + 2, py, 9, textMain());
        float pw = (w - (pCols - 1) * 4) / pCols;
        for (int i = 0; i < presets.length; i++) {
            ThemeManager.Preset preset = presets[i];
            float bx = x + (i % pCols) * (pw + 4);
            float by = py + 14 + (i / pCols) * 30;
            button(g, bx, by, pw, 26, preset.title, ThemeManager.preset() == preset,
                    () -> ThemeManager.setPreset(preset));
        }

        float sy = py + 20 + pRows * 30;
        bold(g, "Glass Style", x + 2, sy, 9, textMain());
        for (int i = 0; i < styles.length; i++) {
            ThemeManager.GlassStyle style = styles[i];
            float bx = x + (i % columns) * (bw + 4);
            float by = sy + 14 + (i / columns) * 30;
            button(g, bx, by, bw, 26, style.title, ThemeManager.glassStyle() == style,
                    () -> ThemeManager.setGlassStyle(style));
        }

        float cy = sy + 20 + sRows * 30;
        bold(g, "Theme colors", x + 2, cy, 9, textMain());
        int[] colors = {ThemeManager.glassRgb(), ThemeManager.accentStartRgb(),
                ThemeManager.accentEndRgb(), ThemeManager.accentHoverRgb()};
        String[] labels = {"Glass", "Accent A", "Accent B", "Hover"};
        float sw = (w - 12) / 4f;
        for (int i = 0; i < colors.length; i++) {
            float sx = x + i * (sw + 4);
            SdfRenderer.rect(g, sx, cy + 14, sw, 24, 8, col(colors[i], 1f));
            SdfRenderer.outline(g, sx, cy + 14, sw, 24, 8, col(0xFFFFFF, 0.3f));
            textCentered(g, labels[i], sx + sw / 2f, cy + 42, 7, textDim());
        }
        endScroll(g);
    }

    // ───────────────────────── Инспектор и Live ─────────────────────────

    private void drawInspector(GuiGraphics g, float slide) {
        hoverBlocked = false;
        hits.clear();
        areas.clear();
        g.nextStratum(); // текст карточек не должен проступать поверх инспектора
        hit(0, 0, width, height, this::closeInspector, null);
        SdfRenderer.rect(g, 0, 0, width, height, 0, col(0x000000, 0.22f));

        float w = Math.min(270, width - 16), h = Math.min(height - 16, 300);
        float x = (width - w) / 2f, y = (height - h) / 2f + slide;
        panel(g, x, y, w, h, radius(18), 1.15f);
        hit(x, y, w, h, () -> { }, null);

        bold(g, fit(String.valueOf(selected.name), w - 50, 11), x + 12, y + 11, 11, textMain());
        button(g, x + w - 30, y + 6, 22, 22, "X", false, this::closeInspector);
        text(g, fit(String.valueOf(selected.description), w - 24, 7), x + 12, y + 30, 7, textDim());

        settings(g, selected, x + 8, y + 42, w - 16, h - 42 - 36);
        button(g, x + 8, y + h - 32, w - 16, 26, "Live Preview", true, this::enterLive);
    }

    private void drawLive(GuiGraphics g) {
        float target = clamp(width * 0.34f, 220, 250);
        target = Math.min(target, width - 8);
        float t = ease(morphT);

        float fromW = Math.min(width - 16, 520), fromH = Math.min(height - 16, 330);
        float fromX = (width - fromW) / 2f, fromY = (height - fromH) / 2f;
        float toX = liveRight ? width - target - 4 : 4;

        float x = lerp(fromX, toX, t), y = lerp(fromY, 4, t);
        float w = lerp(fromW, target, t), h = lerp(fromH, height - 8, t);

        // почти прозрачное стекло: мир виден и под дровером
        panel(g, x, y, w, h, radius(16), 0.55f);
        pushClip(g, x, y, x + w, y + h);

        button(g, x + 6, y + 6, 44, 24, "Back", false, this::exitLive);
        button(g, x + w - 38, y + 6, 32, 24, liveRight ? "L" : "R", false, () -> liveRight = !liveRight);
        String title = selected == null ? "Choose a module" : String.valueOf(selected.name);
        boldCentered(g, fit(title, w - 104, 9), x + w / 2f + 3, y + 14, 9, textMain());

        if (selected == null) {
            List<Module> list = new ArrayList<>(modules);
            float off = beginScroll(g, "live:pick", x + 6, y + 36, w - 12, h - 42, list.size() * 30);
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                float iy = y + 36 + i * 30 - off;
                button(g, x + 6, iy, w - 12, 27, String.valueOf(m.name), m.enabled, () -> selected = m);
            }
            endScroll(g);
        } else {
            settings(g, selected, x + 6, y + 36, w - 12, h - 42);
        }
        popClip(g);
    }

    private void settings(GuiGraphics g, Module m, float x, float y, float w, float h) {
        float content = 2 * 32;
        for (Setting<?> s : m.settings) {
            if (!s.isVisible()) continue;
            content += s instanceof NumberSetting ? 40 : 32;
        }
        String key = "set:" + m.name;
        float off = beginScroll(g, key, x, y, w, h, content);
        float ry = y - off;

        row(g, x, ry, w, 29, "Enabled");
        float on = anim(key + ":enabled", m.enabled ? 1f : 0f);
        CrolDraw.toggle(g, x + w - 36, ry + 7, 28, 15, on, alpha);
        hit(x, ry, w, 29, m::toggle, null);
        ry += 32;

        row(g, x, ry, w, 29, "Bind");
        String bindText = binding == m ? "Press a key (Esc: none)" : "Key: " + m.bind.label();
        textRight(g, bindText, x + w - 8, ry + 10, 8, binding == m ? accentText() : textDim());
        hit(x, ry, w, 29, () -> binding = m, null);
        ry += 32;

        for (Setting<?> s : m.settings) {
            if (!s.isVisible()) continue;
            String label = s.name;
            if (s instanceof NumberSetting n) {
                panel(g, x, ry, w, 37, 9, 0.6f);
                String value = String.valueOf(n.formatted());
                text(g, fit(label, w - textWidth(value, 8) - 24, 8), x + 8, ry + 7, 8, textMain());
                textRight(g, value, x + w - 8, ry + 7, 8, accentText());
                float tx = x + 10, tw = w - 20, ty = ry + 25;
                float frac = clamp((float) n.normalized(), 0f, 1f);
                SdfRenderer.rect(g, tx, ty, tw, 4, 2, col(0xFFFFFF, 0.16f));
                if (frac > 0.01f) {
                    SdfRenderer.rect(g, tx, ty, tw * frac, 4, 2, col(ThemeManager.accentStartRgb(), 1f));
                }
                CrolDraw.glow(g, tx + tw * frac - 6, ty - 4, 12, 12, 6,
                        ThemeManager.accentStartRgb(), 0.4f * alpha);
                SdfRenderer.rect(g, tx + tw * frac - 5, ty - 3, 10, 10, 5, col(0xFFFFFF, 0.95f));
                // хитбокс только по нижней части: свайп по названию прокручивает список
                Hit slider = hit(x, ry + 17, w, 20, null, null);
                if (slider != null) slider.drag = px -> setNumber(n, (float) ((px - tx) / tw));
                ry += 40;
                continue;
            }
            row(g, x, ry, w, 29, fit(label, w * 0.55f, 8));
            if (s instanceof BooleanSetting b) {
                float a = anim(key + ":" + label, b.isEnabled() ? 1f : 0f);
                CrolDraw.toggle(g, x + w - 36, ry + 7, 28, 15, a, alpha);
                hit(x, ry, w, 29, b::toggle, null);
            } else if (s instanceof ModeSetting mode) {
                textRight(g, fit(String.valueOf(mode.get()), w * 0.4f, 8) + "  >",
                        x + w - 8, ry + 10, 8, accentText());
                hit(x, ry, w, 29, () -> mode.cycle(1), null);
            } else if (s instanceof ColorSetting c) {
                textRight(g, String.valueOf(c.hex()), x + w - 32, ry + 10, 8, textDim());
                SdfRenderer.rect(g, x + w - 26, ry + 5, 19, 19, 6, col(c.getRgb(), 1f));
                SdfRenderer.outline(g, x + w - 26, ry + 5, 19, 19, 6, col(0xFFFFFF, 0.4f));
                hit(x, ry, w, 29, c::cyclePreset, null);
            }
            ry += 32;
        }
        endScroll(g);
    }

    private static void setNumber(NumberSetting n, float fraction) {
        double min = n.min, max = n.max, step = n.step;
        double value = min + clamp(fraction, 0f, 1f) * (max - min);
        if (step > 0) value = min + Math.round((value - min) / step) * step;
        n.setDouble(Math.max(min, Math.min(max, value)));
    }

    // ───────────────────────── Общие элементы ─────────────────────────

    private void panel(GuiGraphics g, float x, float y, float w, float h, float r, float strength) {
        r = Math.min(r, Math.min(w, h) / 2f);
        float opacity = clamp((float) ThemeManager.glassOpacity() * strength, 0f, 0.95f);
        SdfRenderer.shadow(g, x, y + 2, w, h, r, col(0x000000, 0.24f * Math.min(1f, strength)));
        SdfRenderer.glass(g, x, y, w, h, r,
                CrolDraw.withAlpha(ThemeManager.glassRgb(), opacity), alpha);
        SdfRenderer.outline(g, x, y, w, h, r, col(0xFFFFFF, 0.22f));
        if (w > r * 2 + 2) {
            SdfRenderer.rect(g, x + r, y + 1, w - r * 2, 1, 0.5f, col(0xFFFFFF, 0.3f));
        }
    }

    private void button(GuiGraphics g, float x, float y, float w, float h, String label,
                        boolean primary, Runnable action) {
        float hov = anim("btn:" + label + ":" + (int) x, hover(x, y, w, h) ? 1f : 0f);
        float r = Math.min(h / 2f, radius(11));
        if (primary) CrolDraw.glow(g, x, y, w, h, r, ThemeManager.accentStartRgb(), 0.28f * alpha);
        panel(g, x, y, w, h, r, 0.7f + 0.2f * hov);
        if (primary || hov > 0.02f) {
            int tint = primary ? ThemeManager.accentStartRgb() : ThemeManager.accentHoverRgb();
            SdfRenderer.rect(g, x + 1, y + 1, w - 2, h - 2, r, col(tint, primary ? 0.3f : 0.18f * hov));
        }
        textCentered(g, fit(label, w - 4, 8), x + w / 2f, y + (h - 8) / 2f, 8, textMain());
        hit(x, y, w, h, action, null);
    }

    private void tabPill(GuiGraphics g, String t, float x, float y, float w, float h) {
        float a = anim("tab:" + t, t.equals(tab) ? 1f : 0f);
        if (a > 0.02f) {
            CrolDraw.glow(g, x + 1, y, w - 2, h, h / 2f, ThemeManager.accentStartRgb(), 0.35f * a * alpha);
            SdfRenderer.rect(g, x + 1, y, w - 2, h, h / 2f, col(ThemeManager.accentStartRgb(), 0.42f * a));
        }
        float size = w < 58 ? 7 : 8;
        textCentered(g, fit(t, w - 4, size), x + w / 2f, y + (h - size) / 2f, size,
                CrolDraw.lerpColor(textDim(), textMain(), a));
        hit(x, y - 2, w, h + 4, () -> selectTab(t), null);
    }

    private void row(GuiGraphics g, float x, float y, float w, float h, String label) {
        panel(g, x, y, w, h, 9, hover(x, y, w, h) ? 0.75f : 0.6f);
        text(g, label, x + 8, y + (h - 8) / 2f, 8, textMain());
    }

    private void searchField(GuiGraphics g, float x, float y, float w, float h) {
        panel(g, x, y, w, h, h / 2f, 0.7f);
        if (searchFocused) SdfRenderer.outline(g, x, y, w, h, h / 2f, col(ThemeManager.accentStartRgb(), 0.9f));
        String shown = query.isEmpty() && !searchFocused ? "Search" : query;
        if (searchFocused && (System.currentTimeMillis() / 450) % 2 == 0) shown += "|";
        text(g, fit(shown, w - 30, 8), x + 9, y + (h - 8) / 2f, 8, query.isEmpty() ? textDim() : textMain());
        hit(x, y, w, h, () -> searchFocused = true, null);
        if (!query.isEmpty()) {
            textCentered(g, "x", x + w - 11, y + (h - 9) / 2f, 9, textMain());
            hit(x + w - 24, y, 24, h, () -> query = "", null);
        }
    }

    // ───────────────────────── Действия ─────────────────────────

    private String[] allTabs() {
        String[] tabs = new String[CATS.length + 1];
        System.arraycopy(CATS, 0, tabs, 0, CATS.length);
        tabs[CATS.length] = THEMES;
        return tabs;
    }

    private void selectTab(String t) {
        tab = t;
        query = "";
        searchFocused = false;
    }

    private void inspect(Module m) {
        selected = m;
        inspector = true;
        searchFocused = false;
        binding = null;
    }

    private void closeInspector() {
        inspector = false;
        binding = null;
    }

    private void enterLive() {
        live = true;
        inspector = false;
        searchFocused = false;
        binding = null;
        dragging = null;
    }

    private void exitLive() {
        live = false;
        morphT = 0f;
        binding = null;
    }

    private void waypoints() {
        if (openWaypoints != null) {
            openWaypoints.run();
        } else {
            tab = CATS[0];
            query = "waypoint";
        }
    }

    private void startClose() {
        closing = true;
        searchFocused = false;
        dragging = null;
        press = null;
    }

    @Override
    public void onClose() {
        startClose();
    }

    private List<Module> visible(String category) {
        List<Module> out = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT).trim();
        boolean columns = ThemeManager.guiLayout() == ThemeManager.GuiLayout.COLUMNS;
        for (Module m : modules) {
            boolean inCategory = categoryName(m).equalsIgnoreCase(category);
            boolean matches = q.isEmpty()
                    || String.valueOf(m.name).toLowerCase(Locale.ROOT).contains(q);
            // в COLUMNS поиск фильтрует каждую колонку, в остальных ищет по всем категориям
            if (matches && (inCategory || (!q.isEmpty() && !columns))) out.add(m);
        }
        return out;
    }

    private static String categoryName(Module m) {
        Object c = m.category;
        return c instanceof Enum<?> e ? e.name() : String.valueOf(c);
    }

    // ───────────────────────── Хитбоксы и прокрутка ─────────────────────────

    private Hit hit(float x, float y, float w, float h, Runnable action, Runnable alt) {
        float x0 = Math.max(x, clipX0), y0 = Math.max(y, clipY0);
        float x1 = Math.min(x + w, clipX1), y1 = Math.min(y + h, clipY1);
        if (x1 <= x0 || y1 <= y0) return null;
        Hit hit = new Hit();
        hit.x = x0;
        hit.y = y0;
        hit.w = x1 - x0;
        hit.h = y1 - y0;
        hit.action = action;
        hit.alt = alt;
        hits.add(hit);
        return hit;
    }

    private boolean hover(float x, float y, float w, float h) {
        return !hoverBlocked && mx >= x && mx < x + w && my >= y && my < y + h
                && mx >= clipX0 && mx < clipX1 && my >= clipY0 && my < clipY1;
    }

    private float scrollValue(String key, float max) {
        float value = clamp(scroll.getOrDefault(key, 0f), 0f, Math.max(0f, max));
        scroll.put(key, value);
        return value;
    }

    private float beginScroll(GuiGraphics g, String key, float x, float y, float w, float h, float content) {
        float max = Math.max(0f, content - h);
        float value = scrollValue(key, max);
        areas.add(new Area(key, x, y, w, h, max));
        pushClip(g, x, y, x + w, y + h);
        return value;
    }

    private void endScroll(GuiGraphics g) {
        popClip(g);
    }

    // Стек отсечения: вложенные области пересекаются с внешними
    private final List<float[]> clips = new ArrayList<>();

    private void resetClip() {
        clips.clear();
        clipX0 = 0;
        clipY0 = 0;
        clipX1 = width;
        clipY1 = height;
    }

    private void pushClip(GuiGraphics g, float x0, float y0, float x1, float y1) {
        clips.add(new float[]{clipX0, clipY0, clipX1, clipY1});
        clipX0 = Math.max(clipX0, x0);
        clipY0 = Math.max(clipY0, y0);
        clipX1 = Math.max(clipX0, Math.min(clipX1, x1));
        clipY1 = Math.max(clipY0, Math.min(clipY1, y1));
        g.enableScissor((int) Math.floor(clipX0), (int) Math.floor(clipY0),
                (int) Math.ceil(clipX1), (int) Math.ceil(clipY1));
    }

    private void popClip(GuiGraphics g) {
        g.disableScissor();
        float[] c = clips.remove(clips.size() - 1);
        clipX0 = c[0];
        clipY0 = c[1];
        clipX1 = c[2];
        clipY1 = c[3];
    }

    // ───────────────────────── Ввод ─────────────────────────

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (closing) return true;
        double px = event.x(), py = event.y();
        press = null;
        pressArea = null;
        dragging = null;
        searchFocused = false;

        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.has(px, py)) continue;
            if (event.button() == 1) {
                if (h.alt != null) h.alt.run();
                return true;
            }
            if (event.button() != 0) return true;
            if (h.drag != null) {
                dragging = h;
                h.drag.accept(px);
                return true;
            }
            press = h;
            break;
        }
        for (int i = areas.size() - 1; i >= 0; i--) {
            if (areas.get(i).has(px, py)) {
                pressArea = areas.get(i);
                break;
            }
        }
        pressX = px;
        pressY = py;
        pressTime = System.currentTimeMillis();
        scrolled = false;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            dragging.drag.accept(event.x());
            return true;
        }
        if (!scrolled) {
            double totalX = Math.abs(event.x() - pressX), totalY = Math.abs(event.y() - pressY);
            if (totalX < 6 && totalY < 6) return true;
            scrolled = true;
            horizontalDrag = totalX > totalY;
        }
        Area area = pressArea;
        if (horizontalDrag) {
            for (Area a : areas) {
                boolean sideways = a.key().equals("colsX") || a.key().equals("side:strip");
                if (sideways && a.has(pressX, pressY)) area = a;
            }
        }
        if (area != null) {
            boolean sideways = area.key().equals("colsX") || area.key().equals("side:strip");
            if (sideways == horizontalDrag) {
                move(area, sideways ? -dx : -dy);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
            dragging = null;
            return true;
        }
        Hit h = press;
        press = null;
        if (h == null || scrolled || closing || !h.has(event.x(), event.y())) return true;
        // долгое нажатие на тач-экране = ПКМ
        boolean held = System.currentTimeMillis() - pressTime > 450;
        Runnable run = held && h.alt != null ? h.alt : h.action;
        if (run != null) run.run();
        return true;
    }

    @Override
    public boolean mouseScrolled(double px, double py, double scrollX, double scrollY) {
        for (int i = areas.size() - 1; i >= 0; i--) {
            Area a = areas.get(i);
            if (a.has(px, py) && a.max() > 0) {
                move(a, -(scrollY != 0 ? scrollY : scrollX) * 22);
                return true;
            }
        }
        // колесо над пустым местом в COLUMNS листает колонки вбок
        for (Area a : areas) {
            if (a.key().equals("colsX")) {
                move(a, -(scrollY != 0 ? scrollY : scrollX) * 30);
                break;
            }
        }
        return true;
    }

    private void move(Area area, double delta) {
        float value = scroll.getOrDefault(area.key(), 0f) + (float) delta;
        scroll.put(area.key(), clamp(value, 0f, area.max()));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (binding != null) {
            if (key == 256) binding.bind.clear();
            else binding.bind.setKey(key);
            binding = null;
            return true;
        }
        if (key == 256) { // Esc
            if (live) exitLive();
            else if (inspector) closeInspector();
            else startClose();
            return true;
        }
        if (searchFocused) {
            if (key == 259 && !query.isEmpty()) { // Backspace
                query = query.substring(0, query.offsetByCodePoints(query.length(), -1));
            } else if (key == 257 || key == 335) { // Enter
                searchFocused = false;
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!searchFocused || query.length() >= 32) return false;
        int code = event.codepoint();
        if (code >= 32 && code != 127) {
            query += new String(Character.toChars(code));
            if (tab.equals(THEMES) && ThemeManager.guiLayout() != ThemeManager.GuiLayout.COLUMNS) {
                tab = CATS[0];
            }
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ───────────────────────── Текст, цвет, математика ─────────────────────────

    private int col(int rgb, float a) {
        return CrolDraw.withAlpha(rgb, a * alpha);
    }

    private int textMain() {
        return col(ThemeManager.textPrimary(), 1f);
    }

    private int textDim() {
        return col(ThemeManager.textSecondary(), 0.9f);
    }

    private int accentText() {
        return col(ThemeManager.accentHoverRgb(), 1f);
    }

    private float radius(float max) {
        return Math.min(max, Math.max(4f, (float) ThemeManager.cornerRadius()));
    }

    private void text(GuiGraphics g, String s, float x, float y, float size, int color) {
        MsdfText.draw(g, s, x, y, size, color);
    }

    private void textRight(GuiGraphics g, String s, float right, float y, float size, int color) {
        MsdfText.draw(g, s, right - textWidth(s, size), y, size, color);
    }

    private void textCentered(GuiGraphics g, String s, float cx, float y, float size, int color) {
        MsdfText.drawCentered(g, s, cx, y, size, color);
    }

    private void bold(GuiGraphics g, String s, float x, float y, float size, int color) {
        MsdfText.drawBold(g, s, x, y, size, color);
    }

    private void boldCentered(GuiGraphics g, String s, float cx, float y, float size, int color) {
        MsdfText.drawBoldCentered(g, s, cx, y, size, color);
    }

    private static float textWidth(String s, float size) {
        return (float) MsdfText.width(s, size);
    }

    private static String fit(String s, float maxWidth, float size) {
        if (textWidth(s, size) <= maxWidth) return s;
        int end = s.length();
        while (end > 0 && textWidth(s.substring(0, end) + "..", size) > maxWidth) end--;
        return s.substring(0, end) + "..";
    }

    private float anim(String key, float target) {
        float value = anims.getOrDefault(key, target);
        value += (target - value) * Math.min(1f, dt * 14f);
        anims.put(key, value);
        return value;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float ease(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }
}
