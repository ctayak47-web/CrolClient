package crolclient.client.waypoints;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import crolclient.client.render.CrolDraw;
import crolclient.client.render.font.MsdfText;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.ThemeManager;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;

public final class WaypointManager {
	public static class Waypoint {
		public String name;
		public double x;
		public double y;
		public double z;
		public String dimension;
		public int color;

		public Waypoint() {
		}

		public Waypoint(String name, double x, double y, double z, String dimension, int color) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.dimension = dimension;
			this.color = color;
		}
	}

	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("crolclient").resolve("waypoints.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type LIST_TYPE = new TypeToken<List<Waypoint>>() {}.getType();
	private static final List<Waypoint> WAYPOINTS = new ArrayList<>();
	private static int gpsIndex = -1;
	private static boolean loaded;

	private WaypointManager() {
	}

	public static void load() {
		if (loaded) return;
		loaded = true;
		try {
			if (Files.exists(FILE)) {
				try (Reader r = Files.newBufferedReader(FILE)) {
					List<Waypoint> data = GSON.fromJson(r, LIST_TYPE);
					if (data != null) {
						WAYPOINTS.clear();
						WAYPOINTS.addAll(data);
					}
				}
			}
		} catch (Throwable ignored) {
		}
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(WAYPOINTS, w);
			}
		} catch (Throwable ignored) {
		}
	}

	public static List<Waypoint> all() {
		load();
		return Collections.unmodifiableList(WAYPOINTS);
	}

	public static String currentDimension() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.level == null) return "Overworld";
		String id = mc.level.dimension().identifier().getPath();
		if (id.contains("nether")) return "Nether";
		if (id.contains("end")) return "End";
		return "Overworld";
	}

	public static void add(String name, double x, double y, double z, int color) {
		load();
		String clean = (name == null || name.isBlank()) ? "Waypoint " + (WAYPOINTS.size() + 1) : name.trim();
		WAYPOINTS.add(new Waypoint(clean, x, y, z, currentDimension(), color));
		if (gpsIndex < 0) gpsIndex = WAYPOINTS.size() - 1;
		save();
	}

	public static void remove(int index) {
		load();
		if (index < 0 || index >= WAYPOINTS.size()) return;
		WAYPOINTS.remove(index);
		if (gpsIndex == index) gpsIndex = -1;
		else if (gpsIndex > index) gpsIndex--;
		save();
	}

	public static void rename(int index, String newName) {
		load();
		if (index < 0 || index >= WAYPOINTS.size()) return;
		if (newName == null || newName.isBlank()) return;
		WAYPOINTS.get(index).name = newName.trim();
		save();
	}

	public static void setGps(int index) {
		load();
		if (index == gpsIndex) {
			gpsIndex = -1;
		} else if (index >= 0 && index < WAYPOINTS.size()) {
			gpsIndex = index;
		}
	}

	public static int gpsIndex() {
		return gpsIndex;
	}

	public static Waypoint activeGps() {
		load();
		if (gpsIndex < 0 || gpsIndex >= WAYPOINTS.size()) return null;
		return WAYPOINTS.get(gpsIndex);
	}

	public static void renderGpsHud(GuiGraphics g, int sw, int sh) {
		Waypoint wp = activeGps();
		if (wp == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return;

		Vec3 p = mc.player.position();
		double dx = wp.x - p.x;
		double dy = wp.y - p.y;
		double dz = wp.z - p.z;
		double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

		double targetYaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
		double relYaw = wrapDegrees(targetYaw - mc.player.getYRot());
		String arrow = directionGlyph(relYaw);

		String text = arrow + "  " + wp.name + "  " + Math.round(dist) + "m";
		float tw = MsdfText.widthBold(text, 8.2f);
		float pw = Math.max(108f, tw + 24f);
		float ph = 20f;
		float px = (sw - pw) * 0.5f;
		float py = 8f;

		SdfRenderer.glass(g, px, py, pw, ph, 10f, CrolDraw.withAlpha(ThemeManager.glassRgb(), 0.78f), 0.9f);
		SdfRenderer.outline(g, px, py, pw, ph, 10f, CrolDraw.withAlpha(wp.color, 0.75f));
		MsdfText.drawBoldCentered(g, text, px + pw * 0.5f, py + 6.0f, 8.2f, ThemeManager.textPrimary());
	}

	private static String directionGlyph(double relYaw) {
		double a = relYaw;
		if (a >= -22.5 && a < 22.5) return "▲";
		if (a >= 22.5 && a < 67.5) return "↗";
		if (a >= 67.5 && a < 112.5) return "▶";
		if (a >= 112.5 && a < 157.5) return "↘";
		if (a >= -67.5 && a < -22.5) return "↖";
		if (a >= -112.5 && a < -67.5) return "◀";
		if (a >= -157.5 && a < -112.5) return "↙";
		return "▼";
	}

	private static double wrapDegrees(double deg) {
		deg %= 360.0;
		if (deg >= 180.0) deg -= 360.0;
		if (deg < -180.0) deg += 360.0;
		return deg;
	}
}
