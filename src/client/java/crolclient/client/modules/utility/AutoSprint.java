package crolclient.client.modules.utility;

import crolclient.client.module.Category;
import crolclient.client.module.Module;
import crolclient.client.module.ModuleManager;
import net.minecraft.client.Minecraft;

public final class AutoSprint extends Module {
	public AutoSprint() {
		super("Auto Sprint", "Automatically sprint while moving forward", Category.UTILITY, false);
	}

	public static AutoSprint instance() {
		return ModuleManager.get(AutoSprint.class);
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null) return;
		if (mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown() && !mc.player.horizontalCollision) {
			mc.player.setSprinting(true);
		}
	}
}
