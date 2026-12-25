package crolclient.client.modules.impl.hud;

import crolclient.client.modules.Category;
import crolclient.client.modules.Module;
import crolclient.client.modules.ModuleManager;
import crolclient.client.modules.impl.world.WaypointsModule;
import crolclient.client.modules.setting.BooleanSetting;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * DeathCoords: prints exact death coordinates and dimension in chat upon dying
 * (and optionally updates the Death waypoint). Inspired by srcxueta's DeathCordsModule.
 */
public final class DeathCoordsModule extends Module {
	public final BooleanSetting saveWaypoint = add(new BooleanSetting("Save Waypoint", true));
	private boolean wasDead;

	public DeathCoordsModule() {
		super("DeathCoords", "Prints death coordinates in chat", Category.UTILITY);
	}

	public static DeathCoordsModule instance() {
		return ModuleManager.get(DeathCoordsModule.class);
	}

	@Override
	protected void onTick() {
		if (mc.player == null || mc.level == null) {
			return;
		}
		boolean dead = mc.player.isDeadOrDying();
		if (dead && !wasDead) {
			double x = mc.player.getX();
			double y = mc.player.getY();
			double z = mc.player.getZ();
			String dim = mc.level.dimension() == Level.NETHER ? "Nether"
				: mc.level.dimension() == Level.END ? "End" : "Overworld";
			String msg = String.format(Locale.ROOT, "§c[DeathCoords] §f%.0f, %.0f, %.0f §7(%s)", x, y, z, dim);
			mc.player.displayClientMessage(Component.literal(msg), false);
			if (saveWaypoint.get()) {
				WaypointsModule.addWaypoint("Death", x, y + 1.0, z, 0xEF4444);
			}
		}
		wasDead = dead;
	}
}
