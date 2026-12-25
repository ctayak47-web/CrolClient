package crolclient.client.modules.impl.world;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.setting.BooleanSetting;
import crolclient.client.render.WorldFx;
import crolclient.client.render.font.Text;
import crolclient.client.render.sdf.SdfRenderer;
import crolclient.client.theme.Draw;
import crolclient.client.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Waypoints: in-world distance markers managed from the dedicated WAYPOINTS tab in ClickGUI.
 * Supports custom names, colors, show/hide toggle, deletion, clear all, and auto Death waypoint.
 */
public final class WaypointsModule extends Module {
	public static final int[] PALETTE = {
		0x34D399, 0x60A5FA, 0xFBBF24, 0xA855F7, 0xF43F5E, 0x38BDF8
	};

	public static final class Waypoint {
		public String name;
		public String dimension;
		public double x;
		public double y;
		public double z;
		public int color;
		public boolean visible = true;

		public Waypoint(String name, String dimension, double x, double y, double z, int color) {
			this.name = name;
			this.dimension = dimension;
			this.x = x;
			this.y = y;
			this.z = z;
			this.color = color;
		}
	}

	public final BooleanSetting deathWaypoint = add(new BooleanSetting("Auto Death", true));
	public final BooleanSetting showDistance = add(new BooleanSetting("Show Distance", true));

	private static final List<Waypoint> WAYPOINTS = new ArrayList<>();
	private boolean wasDead;

	public WaypointsModule() {
		super("Waypoints", "In-world markers and auto death waypoint", Category.WAYPOINTS);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static WaypointsModule instance() {
		return ModuleManager.get(WaypointsModule.class);
	}

	public static List<Waypoint> list() {
		return WAYPOINTS;
	}

	public static void addWaypoint(String name, double x, double y, double z, int rgb) {
		String clean = (name == null || name.isBlank()) ? "Point " + (WAYPOINTS.size() + 1) : name.trim();
		Minecraft mc = Minecraft.getInstance();
		String dim = (mc != null && mc.level != null) ? mc.level.dimension().toString() : "";
		WAYPOINTS.removeIf(w -> w.name.equalsIgnoreCase(clean));
		WAYPOINTS.add(new Waypoint(clean, dim, x, y, z, rgb));
	}

	public static void addAtPlayer(String name, int rgb) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) {
			return;
		}
		addWaypoint(name, mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ(), rgb);
	}

	public static void removeWaypoint(int index) {
		if (index >= 0 && index < WAYPOINTS.size()) {
			WAYPOINTS.remove(index);
		}
	}

	public static void toggleVisible(int index) {
		if (index >= 0 && index < WAYPOINTS.size()) {
			WAYPOINTS.get(index).visible = !WAYPOINTS.get(index).visible;
		}
	}

	public static void clearWaypoints() {
		WAYPOINTS.clear();
	}

	@Override
	protected void onTick() {
		if (!deathWaypoint.get() || mc.player == null || mc.level == null) {
			return;
		}
		boolean dead = mc.player.isDeadOrDying();
		if (dead && !wasDead) {
			addWaypoint("Death", mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ(), 0xEF4444);
		}
		wasDead = dead;
	}

	public void renderWorld(GuiGraphics g, float dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || g == null || mc == null || mc.player == null || mc.level == null || WAYPOINTS.isEmpty()) {
			return;
		}
		String dim = mc.level.dimension().toString();
		for (Waypoint wp : WAYPOINTS) {
			if (!wp.visible) {
				continue;
			}
			if (!wp.dimension.isEmpty() && !wp.dimension.equals(dim)) {
				continue;
			}
			float[] pr = WorldFx.project(wp.x, wp.y, wp.z);
			if (pr == null) {
				continue;
			}
			double dist = Math.sqrt(mc.player.distanceToSqr(wp.x, wp.y, wp.z));
			String label = showDistance.get()
				? String.format(Locale.ROOT, "%s · %.0fm", wp.name, dist)
				: wp.name;
			float tw = Text.width(label, 7.2f);
			float w = tw + 12f;
			float h = 15f;
			float x = pr[0] - w * 0.5f;
			float y = pr[1] - h - 6f;

			SdfRenderer.circle(g, pr[0], pr[1], 3.0f, Theme.withAlpha(wp.color, 0.92f));
			Draw.panel(g, x, y, w, h, 4.0f, 0.85f);
			SdfRenderer.rect(g, x + 1f, y + 3f, 2f, h - 6f, 1f, Theme.withAlpha(wp.color, 0.95f));
			Text.draw(g, label, x + 6f, y + 3.6f, 7.2f, Theme.withAlpha(Theme.textRgb(), 0.95f));
		}
	}
}
