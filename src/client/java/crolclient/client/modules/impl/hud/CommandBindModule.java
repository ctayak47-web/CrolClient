package crolclient.client.modules.impl.hud;

import crolclient.client.audio.SoundManager;
import crolclient.client.bind.Bind;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.setting.StringSetting;
import crolclient.client.render.font.Text;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import crolclient.client.util.Easing;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

/**
 * CommandBind: list of commands (/spawn, /home, /hub ...) bound to a key or to a draggable
 * glass touch button on screen. Stored in the config JSON.
 */
public final class CommandBindModule extends Module {
	public static final class Entry {
		public String command;
		public final Bind bind = new Bind();
		public boolean touch;

		public Entry(String command, boolean touch) {
			this.command = command;
			this.touch = touch;
		}
	}

	public final StringSetting newCommand = add(new StringSetting("New Command", "/home", 48));
	public final List<Entry> entries = new ArrayList<>();
	public final CommandBindHud hud;

	public CommandBindModule() {
		super("Command Bind", "Commands on keys or draggable touch buttons", Category.HUD);
		entries.add(new Entry("/spawn", true));
		entries.add(new Entry("/home", true));
		entries.add(new Entry("/hub", false));
		this.hud = new CommandBindHud(this);
		hud.setPositionSilent(14f, 250f);
		HudManager.register(hud);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static CommandBindModule instance() {
		return crolclient.client.modules.ModuleManager.get(CommandBindModule.class);
	}

	public void addCommand(String raw) {
		String cmd = normalize(raw);
		if (cmd.isEmpty()) {
			return;
		}
		for (Entry e : entries) {
			if (e.command.equalsIgnoreCase(cmd)) {
				return;
			}
		}
		entries.add(new Entry(cmd, true));
		hud.onChanged();
		crolclient.client.config.ConfigManager.markDirty();
	}

	public void removeCommand(int index) {
		if (index >= 0 && index < entries.size()) {
			entries.remove(index);
			hud.onChanged();
			crolclient.client.config.ConfigManager.markDirty();
		}
	}

	public static String normalize(String raw) {
		if (raw == null) {
			return "";
		}
		String s = raw.trim();
		if (s.isEmpty()) {
			return "";
		}
		if (!s.startsWith("/")) {
			s = "/" + s;
		}
		s = s.replaceAll("\\s+", " ");
		if (s.length() > 48) {
			s = s.substring(0, 48);
		}
		return s;
	}

	public void send(Entry e) {
		if (e == null || mc.player == null || mc.player.connection == null) {
			return;
		}
		String cmd = e.command.startsWith("/") ? e.command.substring(1) : e.command;
		if (cmd.isBlank()) {
			return;
		}
		try {
			mc.player.connection.sendCommand(cmd);
			SoundManager.click();
		} catch (Throwable ignored) {
		}
	}

	@Override
	public void writeExtra(JsonObject object) {
		JsonArray arr = new JsonArray();
		for (Entry e : entries) {
			JsonObject o = new JsonObject();
			o.addProperty("command", e.command);
			o.addProperty("key", e.bind.serializeKey());
			o.addProperty("touch", e.touch);
			arr.add(o);
		}
		object.add("commands", arr);
	}

	@Override
	public void readExtra(JsonObject object) {
		if (object == null || !object.has("commands") || !object.get("commands").isJsonArray()) {
			return;
		}
		try {
			List<Entry> loaded = new ArrayList<>();
			for (JsonElement el : object.getAsJsonArray("commands")) {
				if (!el.isJsonObject()) {
					continue;
				}
				JsonObject o = el.getAsJsonObject();
				String cmd = normalize(o.has("command") ? o.get("command").getAsString() : "");
				if (cmd.isEmpty()) {
					continue;
				}
				Entry e = new Entry(cmd, !o.has("touch") || o.get("touch").getAsBoolean());
				if (o.has("key")) {
					e.bind.deserializeKey(o.get("key").getAsString());
				}
				loaded.add(e);
			}
			if (!loaded.isEmpty()) {
				entries.clear();
				entries.addAll(loaded);
			}
			hud.onChanged();
		} catch (Throwable ignored) {
		}
	}

	@Override
	protected void onDisable() {
		// nothing persistent; close menu screens do not use this list
	}

	public static void onKey(int key, int action) {
		CommandBindModule m = instance();
		if (m == null || !m.enabled || action != GLFW.GLFW_PRESS) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null) {
			return;
		}
		for (Entry e : m.entries) {
			if (!e.bind.isUnbound() && !e.bind.isMouse() && e.bind.matchesKeyboard(key)) {
				m.send(e);
				return;
			}
		}
	}

	public static void onMouse(int button, int action) {
		CommandBindModule m = instance();
		if (m == null || !m.enabled || action != GLFW.GLFW_PRESS) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null) {
			return;
		}
		for (Entry e : m.entries) {
			if (!e.bind.isUnbound() && e.bind.isMouse() && e.bind.matchesMouse(button)) {
				m.send(e);
				return;
			}
		}
	}

	public static boolean onHudClick(double mx, double my) {
		CommandBindModule m = instance();
		if (m == null || !m.enabled) {
			return false;
		}
		return m.hud.click(mx, my);
	}

	public static final class CommandBindHud extends HudElement {
		private static final float W = 86f;
		private static final float BTN_H = 26f;
		private static final float GAP = 4f;
		private int touchCount = 3;
		private float pressAnim;

		public CommandBindHud(CommandBindModule module) {
			super("command_bind", module, 14f, 250f);
		}

		public void onChanged() {
			touchCount = Math.max(1, countTouch());
		}

		private int countTouch() {
			CommandBindModule m = (CommandBindModule) module;
			int n = 0;
			for (Entry e : m.entries) {
				if (e.touch) {
					n++;
				}
			}
			return n;
		}

		@Override
		public float width() {
			return W;
		}

		@Override
		public float height() {
			int n = Math.max(1, countTouch());
			return n * BTN_H + (n - 1) * GAP;
		}

		@Override
		public void render(GuiGraphics g, float alpha) {
			CommandBindModule m = (CommandBindModule) module;
			int visible = countTouch();
			if (visible == 0) {
				return;
			}
			int idx = 0;
			for (Entry e : m.entries) {
				if (!e.touch) {
					continue;
				}
				float y = idx * (BTN_H + GAP);
				Draw.glow(g, 0f, y, W, BTN_H, corner(BTN_H), Theme.accent(0.4f), 0.18f * alpha);
				panel(g, 0f, y, W, BTN_H, corner(BTN_H), alpha);
				Draw.ring(g, 12f, y + BTN_H * 0.5f, 7f, 1.2f, Theme.withAlpha(Theme.accentEnd(), 0.55f * alpha));
				Text.drawCenteredBold(g, "\uE001", 12f, y + BTN_H * 0.5f, 6.2f, Theme.withAlpha(Theme.accentEnd(), alpha));
				String label = Text.trim(e.command, 6.6f, W - 30f);
				Text.draw(g, label, 23f, y + BTN_H * 0.5f - 0.45f * 6.6f, 6.6f, Theme.withAlpha(Theme.textRgb(), alpha));
				idx++;
			}
		}

		public boolean click(double mx, double my) {
			CommandBindModule m = (CommandBindModule) module;
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.player == null || mc.screen != null || mc.options.hideGui) {
				return false;
			}
			int sw = mc.getWindow().getGuiScaledWidth();
			int sh = mc.getWindow().getGuiScaledHeight();
			float s = scale.getFloat();
			float ex = clampedX(sw);
			float ey = clampedY(sh);
			int idx = 0;
			for (Entry e : m.entries) {
				if (!e.touch) {
					continue;
				}
				float y = ey + idx * (BTN_H + GAP) * s;
				if (mx >= ex && mx <= ex + W * s && my >= y && my <= y + BTN_H * s) {
					pressAnim = 1f;
					m.send(e);
					return true;
				}
				idx++;
			}
			return false;
		}

		@Override
		protected float opacity(float animAlpha) {
			return Easing.clamp01(super.opacity(animAlpha));
		}
	}
}
