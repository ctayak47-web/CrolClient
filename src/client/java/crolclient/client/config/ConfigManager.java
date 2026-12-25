package crolclient.client.config;

import crolclient.client.bind.Bind;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.Setting;
import crolclient.client.theme.Theme;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Config JSON: config/crolclient/config.json (themes, modules, settings, HUD positions, command binds). */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path ROOT_DIR = FabricLoader.getInstance().getConfigDir().resolve("crolclient");
	private static final Path FILE = ROOT_DIR.resolve("config.json");
	private static final long AUTOSAVE_NS = 4_000_000_000L;

	private static boolean dirty;
	private static boolean suppressDirty;
	private static boolean initialized;
	private static long lastSaveNs = System.nanoTime();

	private ConfigManager() {
	}

	public static Path rootDir() {
		return ROOT_DIR;
	}

	public static void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		try {
			Files.createDirectories(ROOT_DIR);
		} catch (IOException ignored) {
		}
		if (Files.exists(FILE)) {
			load();
		} else {
			save();
		}
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (dirty && System.nanoTime() - lastSaveNs >= AUTOSAVE_NS) {
				saveIfDirty();
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> saveIfDirty());
	}

	public static void markDirty() {
		if (!suppressDirty) {
			dirty = true;
		}
	}

	public static void saveIfDirty() {
		if (dirty) {
			save();
		}
	}

	public static boolean save() {
		lastSaveNs = System.nanoTime();
		try {
			Files.createDirectories(ROOT_DIR);
			JsonObject root = new JsonObject();
			root.addProperty("version", 1);

			JsonObject theme = new JsonObject();
			theme.addProperty("preset", Theme.preset.name());
			theme.addProperty("glassStyle", Theme.glassStyle.name());
			theme.addProperty("quality", Theme.quality.name());
			theme.addProperty("fontFamily", Theme.fontFamily.name());
			theme.addProperty("cornerRadius", Theme.cornerRadius);
			theme.addProperty("pillRadius", Theme.pillRadius);
			theme.addProperty("glassOpacity", Theme.glassOpacity);
			theme.addProperty("blurStrength", Theme.blurStrength);
			theme.addProperty("fresnel", Theme.fresnel);
			theme.addProperty("shadowGlow", Theme.shadowGlow);
			theme.addProperty("uiScale", Theme.uiScale);
			theme.addProperty("animSpeed", Theme.animSpeed);
			theme.addProperty("soundsEnabled", Theme.soundsEnabled);
			theme.addProperty("soundVolume", Theme.soundVolume);
			theme.addProperty("customTint", String.format(Locale.ROOT, "#%06X", Theme.customTint & 0xFFFFFF));
			theme.addProperty("customAccentStart", String.format(Locale.ROOT, "#%06X", Theme.customAccentStart & 0xFFFFFF));
			theme.addProperty("customAccentEnd", String.format(Locale.ROOT, "#%06X", Theme.customAccentEnd & 0xFFFFFF));
			theme.addProperty("customText", String.format(Locale.ROOT, "#%06X", Theme.customText & 0xFFFFFF));
			theme.addProperty("customTextDim", String.format(Locale.ROOT, "#%06X", Theme.customTextDim & 0xFFFFFF));
			root.add("theme", theme);

			JsonObject modules = new JsonObject();
			for (Module module : ModuleManager.all()) {
				JsonObject m = new JsonObject();
				m.addProperty("enabled", module.enabled);
				m.addProperty("expanded", module.expanded);
				JsonObject bind = new JsonObject();
				bind.addProperty("key", module.bind.serializeKey());
				bind.addProperty("mode", module.bind.mode().name());
				m.add("bind", bind);
				JsonObject settings = new JsonObject();
				for (Setting<?> setting : module.settings) {
					try {
						settings.add(setting.name, setting.serialize());
					} catch (Throwable ignored) {
					}
				}
				m.add("settings", settings);
				JsonObject extra = new JsonObject();
				try {
					module.writeExtra(extra);
				} catch (Throwable ignored) {
				}
				if (extra.size() > 0) {
					m.add("extra", extra);
				}
				modules.add(module.name, m);
			}
			root.add("modules", modules);

			JsonObject hud = new JsonObject();
			for (HudElement element : HudManager.all()) {
				JsonObject pos = new JsonObject();
				pos.addProperty("x", element.x());
				pos.addProperty("y", element.y());
				hud.add(element.id, pos);
			}
			root.add("hud", hud);

			Files.writeString(FILE, GSON.toJson(root));
			dirty = false;
			return true;
		} catch (Throwable ignored) {
			return false;
		}
	}

	public static boolean load() {
		if (!Files.exists(FILE)) {
			return false;
		}
		JsonObject root;
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(FILE));
			if (!parsed.isJsonObject()) {
				return false;
			}
			root = parsed.getAsJsonObject();
		} catch (Throwable ignored) {
			return false;
		}
		suppressDirty = true;
		try {
			if (root.has("theme") && root.get("theme").isJsonObject()) {
				readTheme(root.getAsJsonObject("theme"));
			}
			for (Module module : ModuleManager.all()) {
				module.resetToDefaults();
			}
			for (HudElement element : HudManager.all()) {
				element.resetPosition();
			}
			if (root.has("modules") && root.get("modules").isJsonObject()) {
				JsonObject modules = root.getAsJsonObject("modules");
				for (Module module : ModuleManager.all()) {
					JsonElement el = findIgnoreCase(modules, module.name);
					if (el == null || !el.isJsonObject()) {
						continue;
					}
					JsonObject m = el.getAsJsonObject();
					if (m.has("expanded") && m.get("expanded").isJsonPrimitive()) {
						module.setExpanded(m.get("expanded").getAsBoolean());
					}
					if (m.has("bind") && m.get("bind").isJsonObject()) {
						JsonObject b = m.getAsJsonObject("bind");
						if (b.has("key") && b.get("key").isJsonPrimitive()) {
							module.bind.deserializeKey(b.get("key").getAsString());
						}
						if (b.has("mode") && b.get("mode").isJsonPrimitive()) {
							try {
								module.bind.setMode(Bind.Mode.valueOf(b.get("mode").getAsString().toUpperCase(Locale.ROOT)));
							} catch (IllegalArgumentException ignored) {
							}
						}
						module.bind.snapAnims();
					}
					if (m.has("settings") && m.get("settings").isJsonObject()) {
						JsonObject settings = m.getAsJsonObject("settings");
						for (Setting<?> setting : module.settings) {
							JsonElement val = findIgnoreCase(settings, setting.name);
							if (val != null) {
								try {
									setting.deserialize(val);
								} catch (Throwable ignored) {
								}
							}
						}
					}
					if (m.has("extra") && m.get("extra").isJsonObject()) {
						try {
							module.readExtra(m.getAsJsonObject("extra"));
						} catch (Throwable ignored) {
						}
					}
					if (m.has("enabled") && m.get("enabled").isJsonPrimitive()) {
						module.setEnabled(m.get("enabled").getAsBoolean());
					}
				}
			}
			if (root.has("hud") && root.get("hud").isJsonObject()) {
				JsonObject hud = root.getAsJsonObject("hud");
				for (HudElement element : HudManager.all()) {
					JsonElement el = findIgnoreCase(hud, element.id);
					if (el == null || !el.isJsonObject()) {
						continue;
					}
					JsonObject p = el.getAsJsonObject();
					float hx = p.has("x") && p.get("x").isJsonPrimitive() ? p.get("x").getAsFloat() : element.defaultX;
					float hy = p.has("y") && p.get("y").isJsonPrimitive() ? p.get("y").getAsFloat() : element.defaultY;
					element.setPositionSilent(hx, hy);
					element.snapAnim();
				}
			}
			dirty = false;
			return true;
		} finally {
			suppressDirty = false;
		}
	}

	private static void readTheme(JsonObject t) {
		try {
			if (t.has("preset")) {
				Theme.preset = Theme.Preset.valueOf(t.get("preset").getAsString());
			}
			if (t.has("glassStyle")) {
				Theme.glassStyle = Theme.GlassStyle.valueOf(t.get("glassStyle").getAsString());
			}
			if (t.has("quality")) {
				Theme.quality = Theme.Quality.valueOf(t.get("quality").getAsString());
			}
			if (t.has("fontFamily")) {
				Theme.fontFamily = Theme.FontFamily.valueOf(t.get("fontFamily").getAsString());
			}
			Theme.cornerRadius = clampF(readF(t, "cornerRadius", Theme.cornerRadius), 4f, 22f);
			Theme.pillRadius = t.has("pillRadius") && t.get("pillRadius").getAsBoolean();
			Theme.glassOpacity = clampF(readF(t, "glassOpacity", Theme.glassOpacity), 0.08f, 0.65f);
			Theme.blurStrength = clampF(readF(t, "blurStrength", Theme.blurStrength), 0f, 1f);
			Theme.fresnel = clampF(readF(t, "fresnel", Theme.fresnel), 0f, 1f);
			Theme.shadowGlow = clampF(readF(t, "shadowGlow", Theme.shadowGlow), 0f, 1f);
			Theme.uiScale = clampF(readF(t, "uiScale", Theme.uiScale), 0.75f, 1.35f);
			Theme.animSpeed = clampF(readF(t, "animSpeed", Theme.animSpeed), 0.5f, 2.0f);
			Theme.soundsEnabled = !t.has("soundsEnabled") || t.get("soundsEnabled").getAsBoolean();
			Theme.soundVolume = clampF(readF(t, "soundVolume", Theme.soundVolume), 0f, 1f);
			Theme.customTint = readHex(t, "customTint", Theme.customTint);
			Theme.customAccentStart = readHex(t, "customAccentStart", Theme.customAccentStart);
			Theme.customAccentEnd = readHex(t, "customAccentEnd", Theme.customAccentEnd);
			Theme.customText = readHex(t, "customText", Theme.customText);
			Theme.customTextDim = readHex(t, "customTextDim", Theme.customTextDim);
		} catch (Throwable ignored) {
		}
	}

	private static float readF(JsonObject o, String key, float def) {
		try {
			return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsFloat() : def;
		} catch (Throwable ignored) {
			return def;
		}
	}

	private static int readHex(JsonObject o, String key, int def) {
		try {
			if (!o.has(key) || !o.get(key).isJsonPrimitive()) {
				return def;
			}
			String s = o.get(key).getAsString().trim();
			if (s.startsWith("#")) {
				s = s.substring(1);
			}
			return Integer.parseInt(s, 16) & 0xFFFFFF;
		} catch (Throwable ignored) {
			return def;
		}
	}

	private static float clampF(float v, float lo, float hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	public static void resetAll() {
		suppressDirty = true;
		try {
			Theme.applyPreset(Theme.Preset.DARK_GREEN);
			Theme.glassStyle = Theme.GlassStyle.FROSTED;
			Theme.quality = Theme.Quality.BALANCED;
			Theme.fontFamily = Theme.FontFamily.POPPINS;
			Theme.cornerRadius = 12f;
			Theme.pillRadius = false;
			Theme.glassOpacity = 0.42f;
			Theme.blurStrength = 0.65f;
			Theme.fresnel = 0.6f;
			Theme.shadowGlow = 0.5f;
			Theme.uiScale = 1.0f;
			Theme.animSpeed = 1.0f;
			Theme.soundsEnabled = true;
			Theme.soundVolume = 0.7f;
			for (Module module : ModuleManager.all()) {
				module.resetToDefaults();
			}
			for (HudElement element : HudManager.all()) {
				element.resetPosition();
			}
		} finally {
			suppressDirty = false;
		}
		markDirty();
		save();
	}

	private static JsonElement findIgnoreCase(JsonObject obj, String key) {
		if (obj.has(key)) {
			return obj.get(key);
		}
		for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
			if (e.getKey().equalsIgnoreCase(key)) {
				return e.getValue();
			}
		}
		return null;
	}
}
