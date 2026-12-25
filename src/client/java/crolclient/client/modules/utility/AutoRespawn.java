package crolclient.client.modules.utility;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import crolclient.client.waypoints.WaypointManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;

public final class AutoRespawn extends Module {
	private boolean savedDeath;

	public AutoRespawn() {
		super("Auto Respawn", "Instant respawn and optional death waypoint", Category.UTILITY, false);
	}

	public static AutoRespawn instance() {
		return ModuleManager.get(AutoRespawn.class);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) return;
		if (mc.screen instanceof DeathScreen) {
			if (!savedDeath) {
				WaypointManager.add("Death", mc.player.getX(), mc.player.getY(), mc.player.getZ(), 0xFF4F64);
				savedDeath = true;
			}
			mc.player.respawn();
			mc.setScreen(null);
		} else {
			savedDeath = false;
		}
	}
}
