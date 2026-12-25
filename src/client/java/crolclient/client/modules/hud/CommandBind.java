package crolclient.client.modules.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import crolclient.client.anim.ToastManager;
import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class CommandBind extends Module {
	public static final class Entry {
		public String label;
		public String command;
		public int key;
		public boolean showTouchButton;
		public float x;
		public float y;
		public float size;
		public int colorRgb;

		public Entry(String label, String command, int key, boolean showTouchButton, float x, float y, float size, int colorRgb) {
			this.label = label;
			this.command = command;
			this.key = key;
			this.showTouchButton = showTouchButton;
			this.x = x;
			this.y = y;
			this.size = size;
			this.colorRgb = colorRgb;
		}
	}

	private static CommandBind INSTANCE;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	public CommandBind() {
		super("CommandBind", "Quick command keybinds & touch buttons (/spawn, /home)", Category.UTILITY);
		INSTANCE = this;
		if (ENTRIES.isEmpty()) {
			ENTRIES.add(new Entry("Spawn", "/spawn", -1, true, 12f, 240f, 34f, 0x1F4A37));
			ENTRIES.add(new Entry("Home", "/home", -1, true, 54f, 240f, 34f, 0x2F5E72));
			ENTRIES.add(new Entry("Hub", "/hub", -1, false, 96f, 240f, 34f, 0x3A4554));
		}
	}

	public static CommandBind instance() { return INSTANCE; }
	public static List<Entry> entries() { return ENTRIES; }

	public static void execute(Entry e) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.getConnection() == null || e == null || e.command == null || e.command.isEmpty()) {
			return;
		}
		String cmd = e.command.startsWith("/") ? e.command.substring(1) : e.command;
		mc.getConnection().sendCommand(cmd);
		ToastManager.show(ToastManager.Type.INFO, e.label, "/" + cmd, 1500L);
	}

	public static void handleKey(int key) {
		if (INSTANCE == null || !INSTANCE.enabled || key < 0) return;
		for (Entry e : ENTRIES) {
			if (e.key == key) execute(e);
		}
	}

	public static void renderTouchButtons(GuiGraphics g, int sw, int sh) {
		if (INSTANCE == null || !INSTANCE.enabled) return;
		for (Entry e : ENTRIES) {
			if (!e.showTouchButton) continue;
			float x = Math.max(0f, Math.min(sw - e.size, e.x));
			float y = Math.max(0f, Math.min(sh - e.size, e.y));
			float r = ThemeManager.effectiveRadius(e.size);
			CrolDraw.glassPanel(g, x, y, e.size, e.size, r, 0.90f);
			SdfRenderer.outline(g, x, y, e.size, e.size, r, CrolDraw.withAlpha(e.colorRgb, 0.65f));
			MsdfText.drawBoldCentered(g, e.label.length() > 4 ? e.label.substring(0, 4) : e.label, x + e.size * 0.5f, y + (e.size - 8f) * 0.5f, 7.6f, ThemeManager.textPrimary());
		}
	}

	public static boolean handleTouchClick(double mx, double my, int sw, int sh) {
		if (INSTANCE == null || !INSTANCE.enabled) return false;
		for (Entry e : ENTRIES) {
			if (!e.showTouchButton) continue;
			float x = Math.max(0f, Math.min(sw - e.size, e.x));
			float y = Math.max(0f, Math.min(sh - e.size, e.y));
			if (mx >= x && mx <= x + e.size && my >= y && my <= y + e.size) {
				execute(e);
				return true;
			}
		}
		return false;
	}

	public static JsonArray toJson() {
		JsonArray arr = new JsonArray();
		for (Entry e : ENTRIES) {
			JsonObject o = new JsonObject();
			o.addProperty("label", e.label);
			o.addProperty("command", e.command);
			o.addProperty("key", e.key);
			o.addProperty("showTouchButton", e.showTouchButton);
			o.addProperty("x", e.x);
			o.addProperty("y", e.y);
			o.addProperty("size", e.size);
			o.addProperty("colorRgb", e.colorRgb);
			arr.add(o);
		}
		return arr;
	}

	public static void fromJson(JsonArray arr) {
		if (arr == null || arr.isEmpty()) return;
		ENTRIES.clear();
		for (JsonElement el : arr) {
			if (!el.isJsonObject()) continue;
			JsonObject o = el.getAsJsonObject();
			ENTRIES.add(new Entry(
				o.has("label") ? o.get("label").getAsString() : "Cmd",
				o.has("command") ? o.get("command").getAsString() : "/spawn",
				o.has("key") ? o.get("key").getAsInt() : -1,
				o.has("showTouchButton") && o.get("showTouchButton").getAsBoolean(),
				o.has("x") ? o.get("x").getAsFloat() : 12f,
				o.has("y") ? o.get("y").getAsFloat() : 240f,
				o.has("size") ? o.get("size").getAsFloat() : 34f,
				o.has("colorRgb") ? o.get("colorRgb").getAsInt() : 0x1F4A37
			));
		}
	}
}
