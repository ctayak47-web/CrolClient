package crolclient.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import crolclient.client.anim.ToastManager;
import crolclient.client.audio.SoundManager;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.module.setting.Setting;
import crolclient.client.modules.hud.CommandBind;
import crolclient.client.theme.ThemeManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("crolclient");
	private static final Path FILE = ROOT.resolve("config.json");
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "CrolClient-Config");
		t.setDaemon(true);
		return t;
	});

	private static boolean dirty;
	private static long lastSaveMs;

	private ConfigManager() {
	}

	public static void init() {
		load();
	}

	public static void markDirty() {
		dirty = true;
	}

	public static void tickAutoSave() {
		if (dirty && System.currentTimeMillis() - lastSaveMs >= 4000L) {
			saveAsync();
		}
	}

	public static void saveAsync() {
		dirty = false;
		lastSaveMs = System.currentTimeMillis();
		String json = GSON.toJson(snapshot());
		IO.execute(() -> {
			try {
				Files.createDirectories(ROOT);
				Files.writeString(FILE, json, StandardCharsets.UTF_8);
			} catch (Throwable ignored) {
			}
		});
	}

	public static void saveWithToast() {
		saveAsync();
		SoundManager.play(SoundManager.CONFIG_SAVE);
		ToastManager.show(ToastManager.Type.CONFIG, "Config", "Saved", 1800L);
	}

	public static void load() {
		try {
			if (!Files.exists(FILE)) {
				saveAsync();
				return;
			}
			String raw = Files.readString(FILE, StandardCharsets.UTF_8);
			JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
			if (root.has("theme") && root.get("theme").isJsonObject()) {
				ThemeManager.fromJson(root.getAsJsonObject("theme"));
			}
			if (root.has("modules") && root.get("modules").isJsonObject()) {
				JsonObject mods = root.getAsJsonObject("modules");
				for (Module m : ModuleManager.all()) {
					if (!mods.has(m.name)) continue;
					JsonObject mo = mods.getAsJsonObject(m.name);
					if (mo.has("enabled")) {
						m.enabled = mo.get("enabled").getAsBoolean();
						m.toggleAnim = m.enabled ? 1f : 0f;
					}
					if (mo.has("bind")) {
						m.bind.setKey(mo.get("bind").getAsInt());
					}
					if (mo.has("settings") && mo.get("settings").isJsonObject()) {
						JsonObject so = mo.getAsJsonObject("settings");
						for (Setting<?> s : m.settings) {
							if (so.has(s.name)) {
								JsonElement el = so.get(s.name);
								try { s.fromJson(el); } catch (Throwable ignored) {}
							}
						}
					}
				}
			}
			if (root.has("hud") && root.get("hud").isJsonObject()) {
				JsonObject ho = root.getAsJsonObject("hud");
				for (HudElement el : HudManager.all()) {
					if (!ho.has(el.id)) continue;
					JsonObject eo = ho.getAsJsonObject(el.id);
					if (eo.has("x") && eo.has("y")) {
						el.setPositionSilent(eo.get("x").getAsFloat(), eo.get("y").getAsFloat());
					}
				}
			}
			if (root.has("commandBinds") && root.get("commandBinds").isJsonArray()) {
				CommandBind.fromJson(root.getAsJsonArray("commandBinds"));
			}
			SoundManager.play(SoundManager.CONFIG_LOAD);
		} catch (Throwable ignored) {
		}
	}

	private static JsonObject snapshot() {
		JsonObject root = new JsonObject();
		root.add("theme", ThemeManager.toJson());

		JsonObject mods = new JsonObject();
		for (Module m : ModuleManager.all()) {
			JsonObject mo = new JsonObject();
			mo.addProperty("enabled", m.enabled);
			mo.addProperty("bind", m.bind.key());
			JsonObject so = new JsonObject();
			for (Setting<?> s : m.settings) {
				so.add(s.name, s.toJson());
			}
			mo.add("settings", so);
			mods.add(m.name, mo);
		}
		root.add("modules", mods);

		JsonObject hud = new JsonObject();
		for (HudElement el : HudManager.all()) {
			JsonObject eo = new JsonObject();
			eo.addProperty("x", el.x());
			eo.addProperty("y", el.y());
			hud.add(el.id, eo);
		}
		root.add("hud", hud);
		root.add("commandBinds", CommandBind.toJson());
		return root;
	}
}
