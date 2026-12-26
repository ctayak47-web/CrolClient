package crolclient.client.waypoints;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import crolclient.client.hud.HudElement;
import crolclient.client.hud.HudManager;
import crolclient.client.module.ModuleManager;
import crolclient.client.modules.hud.GpsOrbit;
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
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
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

	// ===== 2D GPS HUD =====

	private static final Identifier ARROW =
		Identifier.fromNamespaceAndPath("crolclient", "textures/ui/ingame/triangle.png");

	private static Waypoint arrowTarget;
	private static float arrowAngle; // градусы по часовой стрелке, 0 = вперёд
	private static long arrowNanos;

	public static void renderGpsHud(GuiGraphics g, int sw, int sh) {
		Waypoint wp = activeGps();
		if (wp == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return;

		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 p = mc.player.getPosition(partial);
		String dim = currentDimension();
		String wpDim = wp.dimension == null ? dim : wp.dimension;
		boolean other = !wpDim.equals(dim);

		// Нижний/Верхний мир пересчитываются 1:8, из Края (и в Край) направления нет
		boolean noDirection = other && (dim.equals("End") || wpDim.equals("End"));
		double k = !other || noDirection ? 1.0 : (dim.equals("Nether") ? 0.125 : 8.0);
		double dx = wp.x * k - p.x;
		double dy = other ? 0.0 : wp.y - p.y;
		double dz = wp.z * k - p.z;
		double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

		if (!noDirection) {
			float bearing = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
			updateArrow(wp, Mth.wrapDegrees(bearing - mc.gameRenderer.getMainCamera().yRot()));
		}

		// Пульсация вблизи цели
		float pulseScale = 1.0f;
		float alpha = noDirection ? 0.35f : 1.0f;
		if (!other && dist < 15.0) {
			float wave = (float) Math.sin((System.currentTimeMillis() % 100_000L) * 0.006);
			pulseScale += 0.10f * wave;
			alpha = 0.85f + 0.15f * wave;
		}
		int rgb = (wp.color & 0xFFFFFF) != 0 ? (wp.color & 0xFFFFFF) : ThemeManager.accentStartRgb();
		int tint = CrolDraw.withAlpha(rgb, alpha);

		GpsOrbit orbit = ModuleManager.get(GpsOrbit.class);
		boolean orbitOn = orbit != null && orbit.enabled;
		if (orbitOn && !noDirection && mc.screen == null) {
			float rad = (float) Math.toRadians(arrowAngle);
			float r = orbit.radius.getFloat();
			drawArrow(g, sw * 0.5f + Mth.sin(rad) * r, sh * 0.5f - Mth.cos(rad) * r,
				orbit.size.getInt(), arrowAngle, pulseScale, tint);
		}
		if (orbitOn && orbit.hidePill.isEnabled()) return;

		String name = wp.name == null ? "Waypoint" : wp.name;
		if (name.length() > 18) name = name.substring(0, 17) + "...";
		String info = noDirection ? "" : (other ? "~" : "") + Math.round(dist) + "m";
		if (other) info = (info.isEmpty() ? "" : info + "  ") + "[" + wpDim + "]";

		float font = 8.2f;
		float nameW = MsdfText.widthBold(name, font);
		float infoW = MsdfText.widthBold(info, font);
		float pw = (float) Math.ceil((38f + nameW + infoW) / 4f) * 4f;
		float ph = 22f;
		float px = (sw - pw) * 0.5f;
		float py = pillY(sh);

		SdfRenderer.glass(g, px, py, pw, ph, ph * 0.5f, CrolDraw.withAlpha(ThemeManager.glassRgb(), 0.72f), 0.9f);
		SdfRenderer.outline(g, px, py, pw, ph, ph * 0.5f, CrolDraw.withAlpha(rgb, 0.65f));
		drawArrow(g, px + 13f, py + ph * 0.5f, 20, noDirection ? 0f : arrowAngle, pulseScale, tint);
		MsdfText.drawBold(g, name, px + 26f, py + 7.0f, font, ThemeManager.textPrimary());
		MsdfText.drawBold(g, info, px + 32f + nameW, py + 7.0f, font, CrolDraw.withAlpha(rgb, 1.0f));
	}

	/** Пилл сверху; если там DynamicIsland, то под ним. */
	private static float pillY(int sh) {
		for (HudElement el : HudManager.all()) {
			if ("DynamicIsland".equals(el.id) && el.isVisible() && el.clampedY(sh) < 40f) {
				return el.clampedY(sh) + el.height() + 4f;
			}
		}
		return 8f;
	}

	private static void updateArrow(Waypoint wp, float target) {
		long now = System.nanoTime();
		float dt = (now - arrowNanos) / 1.0e9f;
		arrowNanos = now;
		if (wp != arrowTarget || dt > 0.5f) {
			arrowTarget = wp;
			arrowAngle = target;
			return;
		}
		float k = 1.0f - (float) Math.exp(-14.0f * dt);
		// Кратчайшая дуга, поэтому нет рывка на -180/180
		arrowAngle = Mth.wrapDegrees(arrowAngle + Mth.wrapDegrees(target - arrowAngle) * k);
	}

	private static void drawArrow(GuiGraphics g, float cx, float cy, int size, float angle, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) Math.toRadians(angle));
		g.pose().scale(scale, scale);
		g.pose().translate(-size * 0.5f, -size * 0.5f);
		g.blit(RenderPipelines.GUI_TEXTURED, ARROW, 0, 0, 0.0f, 0.0f, size, size, size, size, color);
		g.pose().popMatrix();
	}
}
